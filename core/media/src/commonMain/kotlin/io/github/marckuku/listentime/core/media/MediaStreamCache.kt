package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformHttpStreamer
import io.github.marckuku.listentime.core.platform.createPlatformHttpStreamer
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.sha256Hex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okio.buffer
import okio.use

/** Metadata for one cached media stream item on Desktop / iOS. */
data class MediaCacheEntry(
    val key: String,
    val filePath: String,
    val bytesWritten: Long,
    val totalBytes: Long?,
    val complete: Boolean,
    val touchedAtMs: Long,
)

/**
 * Cross-platform disk stream cache with dynamic LRU byte limit and HTTP Range resume.
 * Serves Desktop (`AVPlayer`/`libmpv`) and iOS (`AVAssetResourceLoaderDelegate`), while Android continues
 * using Media3 `SimpleCache` in `androidMain` for zero regression on existing caches.
 */
class MediaStreamCache(
    private val cacheDir: String,
    initialMaxBytes: Long = DefaultMaxBytes,
    private val streamer: PlatformHttpStreamer = createPlatformHttpStreamer(),
    private val clock: () -> Long = ::currentTimeMillis,
) {
    private val lock = Mutex()
    private val indexPath = PlatformFiles.join(cacheDir, "index.json")
    private val entries = LinkedHashMap<String, MediaCacheEntry>()
    private var maxBytes: Long = initialMaxBytes.coerceAtLeast(MinLimitBytes)
    private var loaded = false

    suspend fun setLimitBytes(bytes: Long) = lock.withLock {
        ensureLoadedLocked()
        maxBytes = bytes.coerceAtLeast(MinLimitBytes)
        evictLocked()
        saveIndexLocked()
    }

    suspend fun entry(key: String): MediaCacheEntry? = lock.withLock {
        ensureLoadedLocked()
        val found = entries[key] ?: return null
        if (!PlatformFiles.isRegularFile(found.filePath)) {
            entries.remove(key)
            saveIndexLocked()
            return null
        }
        val touched = found.copy(touchedAtMs = clock())
        entries[key] = touched
        touched
    }

    suspend fun isFullyCached(key: String): Boolean = entry(key)?.complete == true

    suspend fun totalBytes(): Long = lock.withLock {
        ensureLoadedLocked()
        entries.values.sumOf { it.bytesWritten }
    }

    /**
     * Streams [url] into the cache entry for [key] with HTTP Range resume when partial data exists.
     * Returns the resulting [MediaCacheEntry] (complete when the full body was transferred).
     */
    suspend fun fetchToCache(
        key: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        followRedirects: Boolean = true,
    ): MediaCacheEntry = withContext(Dispatchers.IO) {
        val filePath = dataPath(key)
        val existing = lock.withLock {
            ensureLoadedLocked()
            val cur = entries[key]
            if (cur != null && cur.complete && PlatformFiles.isRegularFile(cur.filePath)) {
                val touched = cur.copy(touchedAtMs = clock())
                entries[key] = touched
                saveIndexLocked()
                return@withContext touched
            }
            if (PlatformFiles.isRegularFile(filePath)) PlatformFiles.size(filePath) ?: 0L else 0L
        }

        PlatformFiles.mkdirs(cacheDir)
        val reqHeaders = buildList {
            for ((k, v) in headers) add(k to v)
            if (existing > 0L) add("Range" to "bytes=$existing-")
        }
        var written = existing
        var expectedTotal: Long? = null
        var handle: okio.FileHandle? = null
        var sink: okio.BufferedSink? = null
        try {
            streamer.stream(
                request = HttpRequestSpec(
                    method = "GET",
                    url = url,
                    headers = reqHeaders,
                    connectTimeoutMs = 10_000L,
                    readTimeoutMs = 25_000L,
                    callTimeoutMs = 0L,
                    followRedirects = followRedirects,
                ),
                onHead = { head ->
                    if (head.status != 200 && head.status != 206) return@stream false
                    val resumed = head.status == 206
                    val start = if (resumed) existing else 0L
                    expectedTotal = head.contentLength.takeIf { it >= 0L }?.let { it + start }
                    written = start
                    val fh = PlatformFiles.fs.openReadWrite(PlatformFiles.path(filePath))
                    handle = fh
                    if (!resumed) fh.resize(0L)
                    sink = fh.sink(start).buffer()
                    true
                },
                onChunk = { buf, off, count ->
                    sink?.write(buf, off, count)
                    written += count
                },
            )
            sink?.flush()
        } finally {
            runCatching { sink?.close() }
            runCatching { handle?.close() }
        }

        val complete = written > 0L && (expectedTotal == null || written >= expectedTotal!!)
        val updated = MediaCacheEntry(
            key = key,
            filePath = filePath,
            bytesWritten = written,
            totalBytes = expectedTotal ?: if (complete) written else null,
            complete = complete,
            touchedAtMs = clock(),
        )
        lock.withLock {
            ensureLoadedLocked()
            entries[key] = updated
            evictLocked()
            saveIndexLocked()
        }
        updated
    }

    suspend fun remove(key: String) = lock.withLock {
        ensureLoadedLocked()
        entries.remove(key)?.let { PlatformFiles.deleteIfExists(it.filePath) }
        saveIndexLocked()
    }

    suspend fun clear() = lock.withLock {
        ensureLoadedLocked()
        for (entry in entries.values) PlatformFiles.deleteIfExists(entry.filePath)
        entries.clear()
        saveIndexLocked()
    }

    private fun dataPath(key: String): String = PlatformFiles.join(cacheDir, "${sha256Hex(key)}.bin")

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        val raw = PlatformFiles.readTextOrNull(indexPath) ?: return
        val root = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return
        for ((key, value) in root) {
            val obj = value as? JsonObject ?: continue
            val path = (obj["path"] as? JsonPrimitive)?.contentOrNull ?: continue
            if (!PlatformFiles.isRegularFile(path)) continue
            val size = PlatformFiles.size(path) ?: 0L
            val total = (obj["total"] as? JsonPrimitive)?.longOrNull
            val complete = (obj["complete"] as? JsonPrimitive)?.contentOrNull == "true"
            val touched = (obj["touched"] as? JsonPrimitive)?.longOrNull ?: 0L
            entries[key] = MediaCacheEntry(key, path, size, total, complete, touched)
        }
    }

    private fun evictLocked() {
        var total = entries.values.sumOf { it.bytesWritten }
        if (total <= maxBytes) return
        val ordered = entries.values.sortedBy { it.touchedAtMs }
        for (candidate in ordered) {
            if (total <= maxBytes) break
            entries.remove(candidate.key)
            PlatformFiles.deleteIfExists(candidate.filePath)
            total -= candidate.bytesWritten
        }
    }

    private fun saveIndexLocked() {
        val encoded = buildJsonObject {
            for ((key, entry) in entries) {
                put(
                    key,
                    buildJsonObject {
                        put("path", entry.filePath)
                        put("bytes", entry.bytesWritten)
                        entry.totalBytes?.let { put("total", it) }
                        put("complete", entry.complete.toString())
                        put("touched", entry.touchedAtMs)
                    },
                )
            }
        }.toString()
        runCatching { PlatformFiles.writeTextAtomic(indexPath, encoded) }
    }

    companion object {
        const val DefaultMaxBytes: Long = 512L * 1024 * 1024
        const val MinLimitBytes: Long = 16L * 1024 * 1024
    }
}
