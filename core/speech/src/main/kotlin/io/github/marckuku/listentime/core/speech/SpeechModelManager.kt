package io.github.marckuku.listentime.core.speech

import android.content.Context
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

data class SpeechModelPaths(
    val senseVoiceModel: File,
    val tokens: File,
    val sileroVad: File,
)

/**
 * Manages the on-demand offline speech recognition pack (SenseVoiceSmall int8 + Silero VAD).
 *
 * Files are fetched on demand (ModelScope primary, HuggingFace/GitHub fallback), verified by size and SHA-256,
 * and stored inside app-private storage so they can be removed cleanly at any time.
 */
class SpeechModelManager(
    private val directory: File,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    constructor(context: Context, scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)) : this(
        File(context.applicationContext.filesDir, "speech/models/sense-voice-int8"),
        scope,
    )

    private data class Mirror(
        val url: String,
        val sizeBytes: Long,
        val sha256: String,
    )

    private data class AssetSpec(
        val fileName: String,
        val mirrors: List<Mirror>,
    ) {
        val nominalSizeBytes: Long get() = mirrors.first().sizeBytes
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

    /** Total nominal size of the offline pack in bytes, for UI hints before downloading. */
    val packSizeBytes: Long = Assets.sumOf { it.nominalSizeBytes }

    fun isInstalled(): Boolean = modelPaths() != null

    fun modelPaths(): SpeechModelPaths? {
        val model = File(directory, SenseVoiceFile)
        val tokens = File(directory, TokensFile)
        val vad = File(directory, VadFile)
        val allReady = Assets.all { spec ->
            val file = File(directory, spec.fileName)
            file.isFile && spec.mirrors.any { it.sizeBytes == file.length() }
        }
        return if (allReady) SpeechModelPaths(model, tokens, vad) else null
    }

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
        Assets.sumOf { File(directory, it.fileName).takeIf(File::isFile)?.length() ?: 0L }

    private suspend fun runDownload() {
        try {
            directory.mkdirs()
            val totalExpected = Assets.sumOf { it.nominalSizeBytes }
            val remainingNeeded = Assets.sumOf { spec ->
                val target = File(directory, spec.fileName)
                if (target.isFile && spec.mirrors.any { it.sizeBytes == target.length() }) 0L else spec.nominalSizeBytes
            }
            if (directory.usableSpace < remainingNeeded + FreeSpaceMarginBytes) {
                mutableState.value = ModelDownloadState.Failed(ModelError.Storage)
                return
            }

            var completedBefore = 0L
            for (spec in Assets) {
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

            val size = installedSizeBytes()
            mutableState.value = if (isInstalled()) {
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
            // Different mirror may have a different build (e.g., Silero VAD v4 vs stripped v4), so clear mismatched part.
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
            val body = response.body ?: throw DownloadFailure(ModelError.Network)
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
        private const val SenseVoiceFile = "model.int8.onnx"
        private const val TokensFile = "tokens.txt"
        private const val VadFile = "silero_vad.onnx"
        private const val ProgressStepBytes = 256 * 1024L
        private const val FreeSpaceMarginBytes = 64L * 1024 * 1024

        private val Assets = listOf(
            AssetSpec(
                fileName = TokensFile,
                mirrors = listOf(
                    Mirror(
                        url = "https://modelscope.cn/models/pengzhendong/sherpa-onnx-sense-voice-zh-en-ja-ko-yue/resolve/master/tokens.txt",
                        sizeBytes = 315_894L,
                        sha256 = "f449eb28dc567533d7fa59be34e2abca8784f771850c78a47fb731a31429a1dc",
                    ),
                    Mirror(
                        url = "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17/resolve/main/tokens.txt",
                        sizeBytes = 315_894L,
                        sha256 = "f449eb28dc567533d7fa59be34e2abca8784f771850c78a47fb731a31429a1dc",
                    ),
                ),
            ),
            AssetSpec(
                fileName = VadFile,
                mirrors = listOf(
                    Mirror(
                        url = "https://modelscope.cn/models/manyeyes/silero-vad-onnx/resolve/master/silero_vad.onnx",
                        sizeBytes = 1_807_522L,
                        sha256 = "a35ebf52fd3ce5f1469b2a36158dba761bc47b973ea3382b3186ca15b1f5af28",
                    ),
                    Mirror(
                        url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/silero_vad.onnx",
                        sizeBytes = 643_854L,
                        sha256 = "9e2449e1087496d8d4caba907f23e0bd3f78d91fa552479bb9c23ac09cbb1fd6",
                    ),
                ),
            ),
            AssetSpec(
                fileName = SenseVoiceFile,
                mirrors = listOf(
                    Mirror(
                        url = "https://modelscope.cn/models/pengzhendong/sherpa-onnx-sense-voice-zh-en-ja-ko-yue/resolve/master/model.int8.onnx",
                        sizeBytes = 239_233_841L,
                        sha256 = "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51",
                    ),
                    Mirror(
                        url = "https://huggingface.co/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17/resolve/main/model.int8.onnx",
                        sizeBytes = 239_233_841L,
                        sha256 = "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51",
                    ),
                ),
            ),
        )
    }
}
