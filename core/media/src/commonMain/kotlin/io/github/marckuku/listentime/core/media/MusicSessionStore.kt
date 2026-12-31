package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** The music queue as it was when the app last ran. Songs are kept as the plugins' objects, links are not kept. */
internal data class MusicSession(
    val songs: List<MusicItem>,
    /** When each song was added, so that leaving 随机 still finds the order songs were added in. */
    val order: List<Long>,
    val currentKey: String?,
    val positionMs: Long,
    val quality: MusicQuality?,
    /** The list the queue was played from, as kept with 最近播放. */
    val playedToken: String? = null,
)

/** Brings the music queue back paused after the app is swiped away, killed or the device restarts. */
internal class MusicSessionStore(
    noBackupDir: String,
    private val preferences: KeyValueStore,
) {
    private val filePath = PlatformFiles.join(noBackupDir, "music-session.json")
    private val access = Mutex()
    private var written = 0L

    /** 播放模式 outlives the queue, as in MusicFree. */
    var mode: MusicPlayMode
        get() = MusicPlayMode.fromKey(preferences.getString(ModeKey, null))
        set(value) = preferences.edit { putString(ModeKey, value.key) }

    suspend fun read(): MusicSession? = access.withLock {
        withContext(Dispatchers.IO) {
            try {
                val rawText = PlatformFiles.readTextOrNull(filePath) ?: return@withContext null
                val root = Json.parseToJsonElement(rawText).jsonObject
                val songs = (root["songs"] as? JsonArray).orEmpty().mapNotNull { element ->
                    val raw = element as? JsonObject ?: return@mapNotNull null
                    val platform = (raw["platform"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                    MusicItem.from(raw, platform)
                }
                if (songs.isEmpty()) return@withContext null
                MusicSession(
                    songs = songs,
                    order = (root["order"] as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.longOrNull ?: 0L },
                    currentKey = (root["current"] as? JsonPrimitive)?.contentOrNull,
                    positionMs = (root["position"] as? JsonPrimitive)?.longOrNull?.coerceAtLeast(0) ?: 0L,
                    quality = MusicQuality.fromKey((root["quality"] as? JsonPrimitive)?.contentOrNull),
                    playedToken = (root["played"] as? JsonPrimitive)?.contentOrNull,
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    /** Writes in the order [version]s were taken; a save that lost the race to a newer one is dropped. */
    suspend fun save(version: Long, session: MusicSession?) = access.withLock {
        if (version < written) return@withLock
        written = version
        withContext(Dispatchers.IO) {
            if (session == null) {
                PlatformFiles.deleteIfExists(filePath)
                return@withContext
            }
            val text = buildJsonObject {
                put("songs", JsonArray(session.songs.map { it.raw }))
                put("order", buildJsonArray { session.order.forEach { add(JsonPrimitive(it)) } })
                session.currentKey?.let { put("current", it) }
                put("position", session.positionMs)
                session.quality?.let { put("quality", it.key) }
                session.playedToken?.let { put("played", it) }
            }.toString()
            try {
                PlatformFiles.writeTextAtomic(filePath, text)
            } catch (_: Exception) {
                PlatformLog.w("MusicSession", "The music queue could not be saved")
            }
        }
    }

    private companion object {
        const val ModeKey = "mode"
    }
}
