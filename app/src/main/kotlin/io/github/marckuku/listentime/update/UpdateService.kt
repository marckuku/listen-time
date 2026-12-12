package io.github.marckuku.listentime.update

import android.content.Context
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** A published release newer than the installed app. */
data class UpdateRelease(
    val tag: String,
    val version: String,
    val notes: String,
    val assetName: String,
    val assetUrl: String,
    val size: Long,
    /** Lowercase hex SHA-256 of the APK, as GitHub reports it for the uploaded file. */
    val digest: String?,
)

internal const val ReleaseOwner = "marckuku"
internal const val ReleaseRepository = "listen-time"
internal const val ProjectPage = "https://github.com/$ReleaseOwner/$ReleaseRepository"
internal const val IssuesPage = "$ProjectPage/issues"
internal const val ReleasesPage = "$ProjectPage/releases"
internal const val DownloadRoot = "${ReleasesPage}/download"

/** What the last check found. */
enum class UpdateResult { Available, Latest, Failed }

/** The download of [release], from the first byte to a file the system installer can open. */
sealed interface UpdateDownload {
    data class Running(val release: UpdateRelease, val progress: Float?) : UpdateDownload
    data class Verifying(val release: UpdateRelease) : UpdateDownload
    data class Ready(val release: UpdateRelease, val file: File) : UpdateDownload
    /** [mismatch] is true when the file arrived but differed from what was published. */
    data class Failed(val release: UpdateRelease, val mismatch: Boolean = false) : UpdateDownload
}

/** The release found, and how far the download is. */
data class UpdateState(
    val autoCheck: Boolean = true,
    val ignored: String? = null,
    val checking: Boolean = false,
    val result: UpdateResult? = null,
    val release: UpdateRelease? = null,
    val download: UpdateDownload? = null,
)

/**
 * 应用更新: reads the latest stable release of this repository from GitHub, downloads its APK, checks it against the
 * size and SHA-256 GitHub publishes, and hands it to the system installer. Nothing is downloaded or installed unless
 * the listener asks for it; the automatic check only looks once a day.
 */
class UpdateService(context: Context, private val clock: () -> Long = System::currentTimeMillis) {
    private val app = context.applicationContext
    private val store = UpdateStore(app)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutable = MutableStateFlow(UpdateState(autoCheck = store.autoCheck(), ignored = store.ignored()))
    val state: StateFlow<UpdateState> = mutable.asStateFlow()

/** The installed version, shown on 关于 and compared with the published tag. */
    val versionLabel: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: UnknownVersion

    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    /**
     * The automatic check: once a day while 自动检查更新 is on. A check that already ran today, whether it found
     * anything or not, keeps the next one for tomorrow so the unauthenticated GitHub API is not asked on every launch.
     */
    fun checkIfDue() {
        if (!mutable.value.autoCheck) return
        val last = store.lastCheckAt()
        if (last > 0L && clock() - last < CheckIntervalMs) return
        check(manual = false)
    }

    /** Looks for a newer release. A manual check reports its result and keeps ignored versions out of the way. */
    fun check(manual: Boolean) {
        if (mutable.value.checking || downloadJob?.isActive == true) return
        checkJob?.cancel()
        checkJob = scope.launch {
            mutable.value = mutable.value.copy(checking = true, result = null, release = null)
            val release = try {
                fetchRelease()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            val failed = release == null && lastCheckFailed
            store.setLastCheckAt(clock())
            val ignored = mutable.value.ignored
            // The tag already on this device is not newer, however its version compares: a hotfix keeps the version.
            val offered = release?.takeIf { it.tag != store.installedTag() }?.takeIf { manual || it.tag != ignored }
            mutable.value = mutable.value.copy(
                checking = false,
                release = offered,
                result = when {
                    offered != null -> UpdateResult.Available
                    failed -> UpdateResult.Failed
                    // The one release found is already on the device; anything else was set aside on purpose.
                    release != null -> if (release.tag == store.installedTag()) UpdateResult.Latest else null
                    else -> UpdateResult.Latest
                },
            )
        }
    }

    /** Downloads the release on offer, [downloadJob] following [state]. */
    fun download() {
        val release = mutable.value.release ?: return
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            publish(UpdateDownload.Running(release, null))
            val folder = File(app.cacheDir, UpdatesFolder).apply { mkdirs() }
            withContext(Dispatchers.IO) { dropOldFiles(folder) }
            val target = File(folder, release.assetName)
            val part = File(folder, release.assetName + PartSuffix)
            try {
                downloadTo(release, part) { progress -> publish(UpdateDownload.Running(release, progress)) }
                publish(UpdateDownload.Verifying(release))
                // Reading a whole APK back to hash it belongs off the main thread, where this job starts.
                withContext(Dispatchers.IO) {
                    verify(release, part)
                    if (!part.renameTo(target)) throw IOException("rename failed")
                }
                publish(UpdateDownload.Ready(release, target))
            } catch (cancelled: CancellationException) {
                part.delete()
                throw cancelled
            } catch (error: Exception) {
                part.delete()
                publish(UpdateDownload.Failed(release, mismatch = error is MismatchException))
            }
        }
    }

    /** Drops the release on offer: 稍后, or the dialog closed while nothing is running. */
    fun dismiss() {
        if (downloadJob?.isActive == true) return
        mutable.value = mutable.value.copy(result = null, release = null, download = null)
    }

    /** Never offers [UpdateRelease.tag] again until the listener asks for it back. */
    fun ignore() {
        val tag = mutable.value.release?.tag ?: return
        store.setIgnored(tag)
        mutable.value = mutable.value.copy(ignored = tag, result = null, release = null, download = null)
    }

    fun restoreIgnored() {
        store.setIgnored(null)
        mutable.value = mutable.value.copy(ignored = null)
    }

    /**
     * Remembers the release that is being installed. A hotfix keeps the version of the release it fixes, so the tag is
     * the only thing that tells it apart from the one already on the device.
     */
    fun onInstallStarted() {
        val tag = (mutable.value.download as? UpdateDownload.Ready)?.release?.tag ?: mutable.value.release?.tag
        store.setInstalledTag(tag)
    }

    fun setAutoCheck(on: Boolean) {
        store.setAutoCheck(on)
        mutable.value = mutable.value.copy(autoCheck = on)
    }

    /** After a failed download, from the dialog's retry. */
    fun retry() {
        mutable.value = mutable.value.copy(download = null)
        download()
    }

    /** After the listener closed a failed download, or cancelled one in progress. */
    fun closeDownload() {
        downloadJob?.cancel()
        downloadJob = null
        mutable.value = mutable.value.copy(download = null)
    }

    private var lastCheckFailed = false

    private fun publish(download: UpdateDownload) {
        mutable.value = mutable.value.copy(download = download)
    }

    private suspend fun fetchRelease(): UpdateRelease? = withContext(Dispatchers.IO) {
        lastCheckFailed = false
        val request = Request.Builder()
            .url(ApiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "$UserAgent/$versionLabel")
            .build()
        val body = try {
            checkClient.newCall(request).execute().use { response ->
                // No release published yet is not a failure: it means there is nothing newer to install.
                if (response.code == 404) return@withContext null
                if (!response.isSuccessful) throw IOException("check failed")
                response.body.string()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            lastCheckFailed = true
            throw error
        }
        val release = runCatching { parseRelease(body, versionLabel) }.getOrNull()
        // Not a release document at all — a message from a proxy, an error page — means the check did not happen.
        if (release == null && runCatching { Json.parseToJsonElement(body).jsonObject }.isFailure) lastCheckFailed = true
        release
    }

    private suspend fun downloadTo(release: UpdateRelease, part: File, onProgress: (Float?) -> Unit) =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(release.assetUrl)
                .header("User-Agent", "$UserAgent/$versionLabel")
                .build()
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw IOException("download failed")
                val total = response.body.contentLength().takeIf { it > 0L }
                response.body.byteStream().use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(BufferSize)
                        var done = 0L
                        var reportedAt = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            val now = clock()
                            if (now - reportedAt >= ProgressIntervalMs) {
                                reportedAt = now
                                onProgress(total?.let { (done.toFloat() / it).coerceIn(0f, 1f) })
                            }
                        }
                        output.flush()
                    }
                }
            }
        }

    /**
     * A file is installed only when it is the APK GitHub published: same size, the same SHA-256 when GitHub publishes
     * one, and a ZIP head. A release without a digest is checked by the rest; it is not mistaken for a tampered file.
     */
    private fun verify(release: UpdateRelease, file: File) {
        if (release.size > 0L && file.length() != release.size) throw MismatchException()
        val digest = release.digest?.takeIf { it.length == DigestLength }
        if (digest != null && !sha256(file).equals(digest, ignoreCase = true)) throw MismatchException()
        file.inputStream().use { input ->
            val head = ByteArray(4)
            if (input.read(head) != head.size) throw MismatchException()
            if (head[0] != ZipMagic[0] || head[1] != ZipMagic[1] || head[2] != ZipMagic[2] || head[3] != ZipMagic[3]) {
                throw MismatchException()
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BufferSize)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    /** Downloads older than a week are leftovers from releases nobody installed; the cache should not keep them. */
    private fun dropOldFiles(folder: File) {
        val now = clock()
        folder.listFiles()?.forEach { file -> if (now - file.lastModified() > KeepDownloadedMs) file.delete() }
    }

    private companion object {
        const val ApiUrl = "https://api.github.com/repos/$ReleaseOwner/$ReleaseRepository/releases/latest"
        const val UserAgent = "ListenTime"
        const val UnknownVersion = "0.0.0"
        const val UpdatesFolder = "updates"
        const val PartSuffix = ".part"
        const val DigestLength = 64
        const val BufferSize = 64 * 1024
        const val ProgressIntervalMs = 100L
        const val CheckIntervalMs = 24L * 60 * 60 * 1000
        const val KeepDownloadedMs = 7L * 24 * 60 * 60 * 1000
        val ZipMagic = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

        val checkClient: OkHttpClient = OkHttpClient.Builder()
            .followRedirects(true).followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).callTimeout(30, TimeUnit.SECONDS)
            .build()

        val downloadClient: OkHttpClient = OkHttpClient.Builder()
            .followRedirects(true).followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}

/** A download that arrived but does not match the published APK. */
private class MismatchException : Exception()

/**
 * The release body as plain text: the app shows it as it is, so the published notes are written without markup.
 * Anything that is not a stable release of an APK hosted for this repository ends up as "nothing newer".
 */
internal fun parseRelease(body: String, installed: String): UpdateRelease? {
    val release = runCatching { Json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
    if (release["draft"]?.jsonPrimitive?.booleanOrNull != false) return null
    if (release["prerelease"]?.jsonPrimitive?.booleanOrNull != false) return null
    val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
    val version = newerVersion(tag, installed) ?: return null
    val notes = release["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
    val asset = release["assets"]?.jsonArray?.mapNotNull { it as? JsonObject }?.firstOrNull { candidate ->
        val name = candidate["name"]?.jsonPrimitive?.contentOrNull ?: return@firstOrNull false
        val url = candidate["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@firstOrNull false
        name.endsWith(".apk", ignoreCase = true) && url.startsWith("$DownloadRoot/$tag/")
    } ?: return null
    val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return null
    val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return null
    return UpdateRelease(
        tag = tag,
        version = version,
        notes = notes,
        assetName = name.substringAfterLast('/'),
        assetUrl = url,
        size = asset["size"]?.jsonPrimitive?.longOrNull ?: 0L,
        digest = asset["digest"]?.jsonPrimitive?.contentOrNull
            ?.removePrefix("sha256:")?.takeIf { it.length == 64 && it.all { ch -> ch.isDigit() || ch in 'a'..'f' || ch in 'A'..'F' } },
    )
}

/**
 * [tag]'s version when it is newer than [installed], otherwise null. A hotfix keeps the version of the release it fixes
 * and only changes its tag, so it counts as newer than the same version.
 */
internal fun newerVersion(tag: String, installed: String): String? {
    val version = tag.removePrefix("v")
    if (version == tag) return null
    if (version == installed) return null
    if (version.startsWith("$installed-hotfix-")) return version
    val published = parseVersion(version) ?: return null
    val current = parseVersion(installed) ?: return null
    for (index in 0 until 3) {
        if (published[index] != current[index]) return if (published[index] > current[index]) version else null
    }
    return null
}

/** Three numbers of `major.minor.patch`, with any pre-release or build suffix dropped. */
private fun parseVersion(text: String): List<Int>? {
    val core = text.substringBefore('-').substringBefore('+')
    val parts = core.split('.')
    if (parts.size != 3) return null
    val numbers = parts.map { it.toIntOrNull()?.takeIf { number -> number >= 0 } ?: return null }
    return numbers
}
