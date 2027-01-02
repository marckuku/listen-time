package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.desktop.native.DesktopOs
import java.net.HttpURLConnection
import java.net.URL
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

enum class DesktopUpdateResult { Available, Latest, Failed }

data class DesktopUpdateState(
    val autoCheck: Boolean = true,
    val ignored: String? = null,
    val checking: Boolean = false,
    val result: DesktopUpdateResult? = null,
    val releaseTag: String? = null,
    val releaseVersion: String? = null,
)

/** Checks the latest stable desktop release without downloading or replacing the running app. */
class DesktopUpdateService(
    private val store: KeyValueStore,
    private val scope: CoroutineScope,
    private val versionName: String,
) {
    private val mutableState = MutableStateFlow(
        DesktopUpdateState(
            autoCheck = store.getBoolean(KeyAutoCheck, true),
            ignored = store.getString(KeyIgnored, null),
        ),
    )
    val state: StateFlow<DesktopUpdateState> = mutableState.asStateFlow()
    private var job: Job? = null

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
            val offered = release?.takeIf { manual || it.first != ignored }
            mutableState.value = mutableState.value.copy(
                checking = false,
                result = when {
                    offered != null -> DesktopUpdateResult.Available
                    release == null -> DesktopUpdateResult.Failed
                    else -> DesktopUpdateResult.Latest
                },
                releaseTag = offered?.first,
                releaseVersion = offered?.second,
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
        mutableState.value = mutableState.value.copy(ignored = tag, releaseTag = null, releaseVersion = null, result = null)
    }

    fun restoreIgnored() {
        store.edit { remove(KeyIgnored) }
        mutableState.value = mutableState.value.copy(ignored = null)
    }

    private suspend fun fetchLatest(): Pair<String, String>? = withContext(Dispatchers.IO) {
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
            val suffix = when (DesktopOs.current) {
                DesktopOs.Mac -> ".dmg"
                DesktopOs.Windows -> ".msi"
                DesktopOs.Linux -> ".deb"
            }
            if (assets.none { (it as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull?.endsWith(suffix, true) == true }) {
                return@withContext null
            }
            tag to version
        } finally {
            connection.disconnect()
        }
    }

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

