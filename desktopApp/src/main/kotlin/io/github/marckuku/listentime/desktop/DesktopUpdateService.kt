package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.desktop.native.DesktopOs
import java.net.HttpURLConnection
import java.net.URL
import java.awt.Desktop
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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

enum class DesktopUpdateResult { Available, Latest, Failed }

data class DesktopUpdateState(
    val autoCheck: Boolean = true,
    val ignored: String? = null,
    val checking: Boolean = false,
    val result: DesktopUpdateResult? = null,
    val releaseTag: String? = null,
    val releaseVersion: String? = null,
    val assetUrl: String? = null,
    val assetName: String? = null,
    val assetSize: Long = 0L,
    val assetDigest: String? = null,
    val downloading: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadFailed: Boolean = false,
)

private data class DesktopRelease(
    val tag: String,
    val version: String,
    val assetName: String,
    val assetUrl: String,
    val size: Long,
    val digest: String?,
)

/** Checks and downloads the latest stable desktop release, then delegates installation to the system. */
class DesktopUpdateService(
    private val store: KeyValueStore,
    private val scope: CoroutineScope,
    private val versionName: String,
    private val cacheDir: String,
) {
    private val mutableState = MutableStateFlow(
        DesktopUpdateState(
            autoCheck = store.getBoolean(KeyAutoCheck, true),
            ignored = store.getString(KeyIgnored, null),
        ),
    )
    val state: StateFlow<DesktopUpdateState> = mutableState.asStateFlow()
    private var job: Job? = null
    private var downloadJob: Job? = null

    fun checkIfDue() {
        if (!mutableState.value.autoCheck) return
        val last = store.getLong(KeyLastCheck, 0L)
        if (System.currentTimeMillis() - last < CheckIntervalMs) return
        check(manual = false)
    }

    fun check(manual: Boolean) {
        if (mutableState.value.checking) return
        job?.cancel()
        job = scope.launch(Dispatchers.IO) {
            mutableState.value = mutableState.value.copy(checking = true, result = null, releaseTag = null, releaseVersion = null)
            val release = runCatching { fetchLatest() }.getOrNull()
            store.edit { putLong(KeyLastCheck, System.currentTimeMillis()) }
            val ignored = mutableState.value.ignored
            val offered = release?.takeIf { manual || it.tag != ignored }
            mutableState.value = mutableState.value.copy(
                checking = false,
                result = when {
                    offered != null -> DesktopUpdateResult.Available
                    release == null -> DesktopUpdateResult.Failed
                    else -> DesktopUpdateResult.Latest
                },
                releaseTag = offered?.tag,
                releaseVersion = offered?.version,
                assetUrl = offered?.assetUrl,
                assetName = offered?.assetName,
                assetSize = offered?.size ?: 0L,
                assetDigest = offered?.digest,
                downloadFailed = false,
            )
        }
    }

    fun downloadAndOpen() {
        val current = mutableState.value
        val tag = current.releaseTag ?: return
        val url = current.assetUrl ?: return
        if (current.downloading || downloadJob?.isActive == true) return
        val name = current.assetName?.takeIf { it.isNotBlank() } ?: "ListenTime-$tag"
        downloadJob = scope.launch(Dispatchers.IO) {
            mutableState.value = mutableState.value.copy(downloading = true, downloadProgress = null, downloadFailed = false)
            val targetDir = File(cacheDir, "updates").apply { mkdirs() }
            val target = File(targetDir, name)
            val part = File(targetDir, "$name.part")
            val success = runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    setRequestProperty("User-Agent", "ListenTime/$versionName")
                }
                try {
                    if (connection.responseCode !in 200..299) throw IOException("download failed: ${connection.responseCode}")
                    val expectedSize = currentAssetSize(current, connection.contentLengthLong)
                    val digest = MessageDigest.getInstance("SHA-256")
                    connection.inputStream.use { input ->
                        part.outputStream().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                digest.update(buffer, 0, count)
                                total += count
                                val progress = if (expectedSize > 0L) (total.toFloat() / expectedSize).coerceIn(0f, 1f) else null
                                mutableState.value = mutableState.value.copy(downloadProgress = progress)
                            }
                            output.flush()
                            if (expectedSize > 0L && total != expectedSize) throw IOException("size mismatch")
                        }
                    }
                    val expectedDigest = current.assetDigest
                    if (expectedDigest != null && !expectedDigest.equals(digest.digest().toHex(), ignoreCase = true)) {
                        throw IOException("checksum mismatch")
                    }
                    if (target.exists()) target.delete()
                    if (!part.renameTo(target)) throw IOException("rename failed")
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                        Desktop.getDesktop().open(target)
                    } else {
                        throw IOException("installer unavailable")
                    }
                } finally {
                    connection.disconnect()
                }
            }.isSuccess
            part.delete()
            mutableState.value = mutableState.value.copy(
                downloading = false,
                downloadProgress = if (success) 1f else null,
                downloadFailed = !success,
            )
        }
    }

    fun setAutoCheck(enabled: Boolean) {
        store.edit { putBoolean(KeyAutoCheck, enabled) }
        mutableState.value = mutableState.value.copy(autoCheck = enabled)
    }

    fun ignoreCurrent() {
        val tag = mutableState.value.releaseTag ?: return
        store.edit { putString(KeyIgnored, tag) }
        mutableState.value = mutableState.value.copy(
            ignored = tag,
            releaseTag = null,
            releaseVersion = null,
            assetUrl = null,
            assetName = null,
            assetSize = 0L,
            assetDigest = null,
            result = null,
        )
    }

    fun restoreIgnored() {
        store.edit { remove(KeyIgnored) }
        mutableState.value = mutableState.value.copy(ignored = null)
    }

    private suspend fun fetchLatest(): DesktopRelease? = withContext(Dispatchers.IO) {
        val connection = (URL(ApiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ListenTime/$versionName")
        }
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return@withContext null
            if (connection.responseCode !in 200..299) return@withContext null
            val root = Json.parseToJsonElement(connection.inputStream.bufferedReader().use { it.readText() }).jsonObject
            if (root["draft"]?.jsonPrimitive?.booleanOrNull != false || root["prerelease"]?.jsonPrimitive?.booleanOrNull != false) {
                return@withContext null
            }
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@withContext null
            val version = tag.removePrefix("v")
            if (!isNewer(version, versionName)) return@withContext null
            val assets = root["assets"]?.jsonArray.orEmpty()
            val suffixes = when (DesktopOs.current) {
                DesktopOs.Mac -> listOf(".dmg")
                DesktopOs.Windows -> listOf("-setup.exe", ".exe", ".msi")
                DesktopOs.Linux -> listOf(".deb")
            }
            val architecture = System.getProperty("os.arch").orEmpty().lowercase()
            val architectureTokens = when {
                architecture.contains("aarch64") || architecture.contains("arm64") -> setOf("arm64", "aarch64")
                architecture.contains("86") || architecture.contains("amd64") -> setOf("x64", "amd64", "x86_64")
                else -> emptySet()
            }
            val asset = assets.mapNotNull { it as? JsonObject }
                .filter { obj ->
                    val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    suffixes.any { suf -> name.endsWith(suf, true) }
                }
                .sortedWith(
                    compareBy<JsonObject> { obj ->
                        val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        suffixes.indexOfFirst { suf -> name.endsWith(suf, true) }.let { if (it < 0) Int.MAX_VALUE else it }
                    }.thenByDescending { assetObject ->
                        val name = assetObject["name"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                        architectureTokens.count { token -> Regex("(^|[-_.])${Regex.escape(token)}([-. _]|$)").containsMatchIn(name) }
                    },
                )
                .firstOrNull()
                ?: return@withContext null
            val assetName = asset["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@withContext null
            val assetUrl = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@withContext null
            DesktopRelease(
                tag = tag,
                version = version,
                assetName = assetName,
                assetUrl = assetUrl,
                size = asset["size"]?.jsonPrimitive?.longOrNull ?: 0L,
                digest = asset["digest"]?.jsonPrimitive?.contentOrNull?.removePrefix("sha256:")?.takeIf { it.isNotBlank() },
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun currentAssetSize(state: DesktopUpdateState, responseSize: Long): Long =
        state.assetSize.takeIf { it > 0L } ?: responseSize

    private fun isNewer(candidate: String, current: String): Boolean {
        if (candidate.startsWith("$current-hotfix-")) return true
        val a = candidate.substringBefore('-').substringBefore('+').split('.').mapNotNull { it.toIntOrNull() }
        val b = current.substringBefore('-').substringBefore('+').split('.').mapNotNull { it.toIntOrNull() }
        if (a.size != 3 || b.size != 3) return false
        return (0..2).firstOrNull { a[it] != b[it] }?.let { a[it] > b[it] } == true
    }

    private companion object {
        const val ApiUrl = "https://api.github.com/repos/marckuku/listen-time/releases/latest"
        const val CheckIntervalMs = 24L * 60L * 60L * 1000L
        const val KeyAutoCheck = "auto-check"
        const val KeyIgnored = "ignored"
        const val KeyLastCheck = "last-check"
    }
}

