package io.github.marckuku.listentime.core.data

import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformLock
import io.github.marckuku.listentime.core.platform.withPlatformLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** Synchronous key-value store matching Android SharedPreferences semantics across all platforms. */
interface KeyValueStore {
    fun getString(key: String, default: String? = null): String?
    fun getInt(key: String, default: Int = 0): Int
    fun getLong(key: String, default: Long = 0L): Long
    fun getFloat(key: String, default: Float = 0f): Float
    fun getBoolean(key: String, default: Boolean = false): Boolean
    fun contains(key: String): Boolean
    fun getAll(): Map<String, Any?>
    fun edit(block: KeyValueEditor.() -> Unit)
}

interface KeyValueEditor {
    fun putString(key: String, value: String?)
    fun putInt(key: String, value: Int)
    fun putLong(key: String, value: Long)
    fun putFloat(key: String, value: Float)
    fun putBoolean(key: String, value: Boolean)
    fun remove(key: String)
    fun clear()
}

fun interface KeyValueStoreFactory {
    fun open(name: String): KeyValueStore
}

/**
 * Atomic JSON-backed synchronous [KeyValueStore] for Desktop JVM and tests.
 * Keeps typed primitives intact across reloads and writes atomically via Okio.
 */
class FileKeyValueStore(private val filePath: String) : KeyValueStore {
    private val lock = PlatformLock()
    private val entries: MutableMap<String, Any> = loadInitial()

    override fun getString(key: String, default: String?): String? =
        withPlatformLock(lock) { entries[key] as? String ?: default }

    override fun getInt(key: String, default: Int): Int =
        withPlatformLock(lock) { (entries[key] as? Number)?.toInt() ?: default }

    override fun getLong(key: String, default: Long): Long =
        withPlatformLock(lock) { (entries[key] as? Number)?.toLong() ?: default }

    override fun getFloat(key: String, default: Float): Float =
        withPlatformLock(lock) { (entries[key] as? Number)?.toFloat() ?: default }

    override fun getBoolean(key: String, default: Boolean): Boolean =
        withPlatformLock(lock) { entries[key] as? Boolean ?: default }

    override fun contains(key: String): Boolean =
        withPlatformLock(lock) { entries.containsKey(key) }

    override fun getAll(): Map<String, Any?> =
        withPlatformLock(lock) { entries.toMap() }

    override fun edit(block: KeyValueEditor.() -> Unit) {
        withPlatformLock(lock) {
            val editor = object : KeyValueEditor {
                override fun putString(key: String, value: String?) {
                    if (value == null) entries.remove(key) else entries[key] = value
                }

                override fun putInt(key: String, value: Int) {
                    entries[key] = value
                }

                override fun putLong(key: String, value: Long) {
                    entries[key] = value
                }

                override fun putFloat(key: String, value: Float) {
                    entries[key] = value
                }

                override fun putBoolean(key: String, value: Boolean) {
                    entries[key] = value
                }

                override fun remove(key: String) {
                    entries.remove(key)
                }

                override fun clear() {
                    entries.clear()
                }
            }
            editor.block()
            persistLocked()
        }
    }

    private fun loadInitial(): MutableMap<String, Any> {
        val raw = PlatformFiles.readTextOrNull(filePath) ?: return LinkedHashMap()
        val obj = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return LinkedHashMap()
        val map = LinkedHashMap<String, Any>(obj.size)
        for ((key, value) in obj) {
            decodeValue(value)?.let { map[key] = it }
        }
        return map
    }

    private fun persistLocked() {
        val encoded = buildJsonObject {
            for ((key, value) in entries) {
                when (value) {
                    is String -> put(key, buildJsonObject { put("t", "s"); put("v", value) })
                    is Boolean -> put(key, buildJsonObject { put("t", "b"); put("v", value) })
                    is Int -> put(key, buildJsonObject { put("t", "i"); put("v", value) })
                    is Long -> put(key, buildJsonObject { put("t", "l"); put("v", value) })
                    is Float -> put(key, buildJsonObject { put("t", "f"); put("v", value.toDouble()) })
                    is Double -> put(key, buildJsonObject { put("t", "d"); put("v", value) })
                }
            }
        }.toString()
        runCatching { PlatformFiles.writeTextAtomic(filePath, encoded) }
    }

    private fun decodeValue(element: JsonElement): Any? {
        if (element is JsonObject) {
            val type = (element["t"] as? JsonPrimitive)?.contentOrNull
            val v = element["v"] as? JsonPrimitive ?: return null
            return when (type) {
                "s" -> v.contentOrNull
                "b" -> v.booleanOrNull
                "i" -> v.intOrNull
                "l" -> v.longOrNull
                "f" -> v.doubleOrNull?.toFloat()
                "d" -> v.doubleOrNull
                else -> null
            }
        }
        if (element is JsonPrimitive && element !is JsonNull) {
            return when {
                element.isString -> element.content
                element.booleanOrNull != null -> element.booleanOrNull
                element.longOrNull != null -> element.longOrNull
                element.doubleOrNull != null -> element.doubleOrNull
                else -> null
            }
        }
        return null
    }
}
