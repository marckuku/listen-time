package io.github.marckuku.listentime.core.speech

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Shared downloader/verifier for on-demand offline model packs (ASR pack, optional speaker separation pack).
 *
 * Fetches files from ordered mirrors (China mirror primary, origin fallback), supports HTTP Range resume,
 * verifies exact byte size and SHA-256 before moving into place, and stores files in app-private storage.
 */
internal class OnDemandAssetPackManager(
    val directory: File,
    private val assets: List<AssetSpec>,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    legacyDirectories: List<File> = emptyList(),
    private val extraInstalledCheck: (directory: File) -> Boolean = { true },
    private val postInstall: suspend (directory: File) -> Boolean = { true },
) {
    internal data class Mirror(
        val url: String,
        val sizeBytes: Long,
        val sha256: String,
    )

    internal data class AssetSpec(
        val fileName: String,
        val mirrors: List<Mirror>,
    ) {
        val nominalSizeBytes: Long get() = mirrors.first().sizeBytes
    }

    init {
        if (legacyDirectories.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                legacyDirectories.forEach { legacy ->
                    if (legacy.exists()) runCatching { legacy.deleteRecursively() }
                }
            }
        }
    }

    private val client by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val lock = Any()
    private var downloadJob: Job? = null
    private val mutableState = MutableStateFlow(initialState())
    val state: StateFlow<ModelDownloadState> = mutableState.asStateFlow()

    val packSizeBytes: Long = assets.sumOf { it.nominalSizeBytes }

    fun isInstalled(): Boolean = assets.all { spec ->
        val file = File(directory, spec.fileName)
        file.isFile && spec.mirrors.any { it.sizeBytes == file.length() }
    } && extraInstalledCheck(directory)

    fun startDownload() {
        synchronized(lock) {
            if (downloadJob?.isActive == true) return
            if (isInstalled()) {
                mutableState.value = ModelDownloadState.Ready(installedSizeBytes())
                return
            }
            downloadJob = scope.launch {
                runDownload()
            }
        }
    }

    fun cancelDownload() {
        synchronized(lock) {
            downloadJob?.cancel()
            downloadJob = null
            mutableState.value = initialState()
        }
    }

    fun deleteModel() {
        synchronized(lock) {
            downloadJob?.cancel()
            downloadJob = null
            directory.deleteRecursively()
            mutableState.value = ModelDownloadState.NotInstalled
        }
    }

    private fun initialState(): ModelDownloadState =
        if (isInstalled()) ModelDownloadState.Ready(installedSizeBytes()) else ModelDownloadState.NotInstalled

    private fun installedSizeBytes(): Long =
        assets.sumOf { File(directory, it.fileName).takeIf(File::isFile)?.length() ?: 0L }

    private suspend fun runDownload() {
        try {
            directory.mkdirs()
            val totalExpected = assets.sumOf { it.nominalSizeBytes }
            val remainingNeeded = assets.sumOf { spec ->
                val target = File(directory, spec.fileName)
                if (target.isFile && spec.mirrors.any { it.sizeBytes == target.length() }) 0L else spec.nominalSizeBytes
            }
            if (directory.usableSpace < remainingNeeded + FreeSpaceMarginBytes) {
                mutableState.value = ModelDownloadState.Failed(ModelError.Storage)
                return
            }

            var completedBefore = 0L
            for (spec in assets) {
                kotlin.coroutines.coroutineContext.ensureActive()
                val target = File(directory, spec.fileName)
                if (target.isFile && spec.mirrors.any { it.sizeBytes == target.length() }) {
                    completedBefore += target.length()
                    mutableState.value = ModelDownloadState.Downloading(completedBefore, totalExpected)
                    continue
                }
                downloadAsset(spec, target, completedBefore, totalExpected)
                completedBefore += target.length()
                mutableState.value = ModelDownloadState.Downloading(completedBefore, totalExpected)
            }

            val postOk = postInstall(directory)
            val size = installedSizeBytes()
            mutableState.value = if (postOk && isInstalled()) {
                ModelDownloadState.Ready(size)
            } else {
                ModelDownloadState.Failed(ModelError.Checksum)
            }
        } catch (cancelled: CancellationException) {
            mutableState.value = initialState()
            throw cancelled
        } catch (error: DownloadFailure) {
            mutableState.value = ModelDownloadState.Failed(error.reason)
        } catch (_: IOException) {
            mutableState.value = ModelDownloadState.Failed(ModelError.Network)
        } catch (_: Exception) {
            mutableState.value = ModelDownloadState.Failed(ModelError.Unknown)
        }
    }

    private suspend fun downloadAsset(
        spec: AssetSpec,
        target: File,
        completedBefore: Long,
        totalExpected: Long,
    ) {
        val part = File(directory, "${spec.fileName}.part")
        var lastError = ModelError.Network
        for ((index, mirror) in spec.mirrors.withIndex()) {
            kotlin.coroutines.coroutineContext.ensureActive()
            if (index > 0 && part.exists() && mirror.sha256 != spec.mirrors[index - 1].sha256) {
                part.delete()
            }
            try {
                fetchMirror(mirror, part, completedBefore, totalExpected)
                if (part.length() != mirror.sizeBytes || !sha256(part).equals(mirror.sha256, ignoreCase = true)) {
                    part.delete()
                    lastError = ModelError.Checksum
                    continue
                }
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                return
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: DownloadFailure) {
                lastError = failure.reason
                if (failure.reason == ModelError.Storage) throw failure
            } catch (_: IOException) {
                lastError = ModelError.Network
            }
        }
        throw DownloadFailure(lastError)
    }

    private suspend fun fetchMirror(
        mirror: Mirror,
        part: File,
        completedBefore: Long,
        totalExpected: Long,
    ) {
        val existing = if (part.isFile && part.length() in 1 until mirror.sizeBytes) part.length() else 0L
        if (part.exists() && existing == 0L && part.length() != mirror.sizeBytes) {
            part.delete()
        }
        if (part.isFile && part.length() == mirror.sizeBytes) {
            mutableState.value = ModelDownloadState.Downloading(completedBefore + mirror.sizeBytes, totalExpected)
            return
        }

        val requestBuilder = Request.Builder().url(mirror.url).header("User-Agent", "listen-time/1.0")
        if (existing > 0L) requestBuilder.header("Range", "bytes=$existing-")

        val call = client.newCall(requestBuilder.build())
        call.execute().use { response ->
            val resumed = existing > 0L && response.code == 206
            if (!response.isSuccessful && !resumed) throw DownloadFailure(ModelError.Network)
            val body = response.body
            val startOffset = if (resumed) existing else 0L
            if (!resumed && part.exists()) part.delete()

            val buffer = ByteArray(64 * 1024)
            var written = startOffset
            var lastEmit = 0L
            mutableState.value = ModelDownloadState.Downloading(completedBefore + written, totalExpected)

            FileOutputStream(part, resumed).use { output ->
                body.byteStream().use { input ->
                    while (true) {
                        kotlin.coroutines.coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        try {
                            output.write(buffer, 0, read)
                        } catch (io: IOException) {
                            if (isOutOfSpace(io)) throw DownloadFailure(ModelError.Storage)
                            throw io
                        }
                        written += read
                        if (written - lastEmit >= ProgressStepBytes || written >= mirror.sizeBytes) {
                            lastEmit = written
                            mutableState.value = ModelDownloadState.Downloading(
                                (completedBefore + written).coerceAtMost(totalExpected),
                                totalExpected,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isOutOfSpace(error: IOException): Boolean {
        val msg = error.message.orEmpty()
        return msg.contains("ENOSPC", ignoreCase = true) || msg.contains("No space", ignoreCase = true)
    }

    private class DownloadFailure(val reason: ModelError) : IOException()

    companion object {
        private const val ProgressStepBytes = 256 * 1024L
        private const val FreeSpaceMarginBytes = 64L * 1024 * 1024
    }
}
