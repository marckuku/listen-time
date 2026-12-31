package io.github.marckuku.listentime.core.book.store

import io.github.marckuku.listentime.core.book.model.BookJson
import io.github.marckuku.listentime.core.platform.ConcurrentMap
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformLock
import io.github.marckuku.listentime.core.platform.withPlatformLock
import kotlin.concurrent.Volatile
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/**
 * Persistent per-source runtime state (`books/source_state.json`) backing Legado's
 * `source.getLoginInfo/putLoginInfo`, `source.getLoginHeader/putLoginHeader`,
 * `source.getVariable/setVariable`, and `source.put/get`.
 */
object SourceStateStore {

    @Serializable
    private data class SourceRecord(
        val loginInfo: String? = null,
        val loginHeader: String? = null,
        val variable: String? = null,
        val selectedToneId: String? = null,
        val selectedEmotionTag: String? = null,
        val kv: Map<String, String> = emptyMap(),
    )

    private val lock = PlatformLock()
    @Volatile
    private var filePath: String? = null
    private val records = ConcurrentMap<String, SourceRecord>()
    private val mapSerializer = MapSerializer(String.serializer(), SourceRecord.serializer())

    fun initPath(dirPath: String) {
        withPlatformLock(lock) {
            val target = PlatformFiles.join(dirPath, "source_state.json")
            filePath = target
            records.clear()
            PlatformFiles.readTextOrNull(target)?.let { raw ->
                runCatching {
                    val loaded = BookJson.decodeFromString(mapSerializer, raw)
                    for ((k, v) in loaded) records[k] = v
                }
            }
        }
    }

    fun getLoginInfo(sourceKey: String): String? = records[sourceKey]?.loginInfo

    fun putLoginInfo(sourceKey: String, info: String?) {
        update(sourceKey) { it.copy(loginInfo = info?.takeIf { s -> s.isNotEmpty() }) }
    }

    fun getLoginHeader(sourceKey: String): String? = records[sourceKey]?.loginHeader

    fun putLoginHeader(sourceKey: String, header: String?) {
        update(sourceKey) { it.copy(loginHeader = header?.takeIf { s -> s.isNotEmpty() }) }
    }

    fun getVariable(sourceKey: String): String = records[sourceKey]?.variable.orEmpty()

    fun setVariable(sourceKey: String, variable: String?) {
        update(sourceKey) { it.copy(variable = variable?.takeIf { s -> s.isNotEmpty() }) }
    }

    fun getKv(sourceKey: String, key: String): String = records[sourceKey]?.kv?.get(key).orEmpty()

    fun putKv(sourceKey: String, key: String, value: String) {
        update(sourceKey) { rec ->
            val nextKv = LinkedHashMap(rec.kv)
            if (value.isEmpty()) nextKv.remove(key) else nextKv[key] = value
            rec.copy(kv = nextKv)
        }
    }

    fun getSelectedToneId(sourceKey: String): String? = records[sourceKey]?.selectedToneId

    fun setSelectedToneId(sourceKey: String, toneId: String?) {
        update(sourceKey) { it.copy(selectedToneId = toneId?.takeIf { s -> s.isNotBlank() }) }
    }

    fun getSelectedEmotionTag(sourceKey: String): String? = records[sourceKey]?.selectedEmotionTag

    fun setSelectedEmotionTag(sourceKey: String, tag: String?) {
        update(sourceKey) { it.copy(selectedEmotionTag = tag?.takeIf { s -> s.isNotBlank() }) }
    }

    fun removeAll(sourceKey: String) {
        withPlatformLock(lock) {
            if (records.remove(sourceKey) != null) {
                persistLocked()
            }
        }
    }

    /** Compact fingerprint of persisted source state for TTS audio cache invalidation. */
    fun stateSignature(sourceKey: String): String {
        val rec = records[sourceKey] ?: return ""
        return buildString {
            append(rec.loginInfo.orEmpty())
            append('|')
            append(rec.variable.orEmpty())
            append('|')
            append(rec.selectedToneId.orEmpty())
            append('|')
            append(rec.selectedEmotionTag.orEmpty())
            append('|')
            if (rec.kv.isNotEmpty()) {
                rec.kv.entries.sortedBy { it.key }.forEach { (k, v) ->
                    append(k).append('=').append(v).append(';')
                }
            }
        }
    }

    private fun update(sourceKey: String, transform: (SourceRecord) -> SourceRecord) {
        if (sourceKey.isBlank()) return
        withPlatformLock(lock) {
            val current = records[sourceKey] ?: SourceRecord()
            val updated = transform(current)
            if (updated == current) return
            if (updated.loginInfo == null &&
                updated.loginHeader == null &&
                updated.variable == null &&
                updated.selectedToneId == null &&
                updated.selectedEmotionTag == null &&
                updated.kv.isEmpty()
            ) {
                records.remove(sourceKey)
            } else {
                records[sourceKey] = updated
            }
            persistLocked()
        }
    }

    private fun persistLocked() {
        val target = filePath ?: return
        runCatching {
            PlatformFiles.writeTextAtomic(target, BookJson.encodeToString(mapSerializer, records.snapshot()))
        }
    }
}
