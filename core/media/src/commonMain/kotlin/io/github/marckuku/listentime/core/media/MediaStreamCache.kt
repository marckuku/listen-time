package io.github.marckuku.listentime.core.media

import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.PlatformHttpStreamer
import io.github.marckuku.listentime.core.platform.createPlatformHttpStreamer
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.sha256Hex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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
    private val keyLocksGuard = Mutex()
    private val keyLocks = HashMap<String, Mutex>()
    private val keyLockRefs = HashMap<String, Int>()
    private val indexPath = PlatformFiles.join(cacheDir, "index.json")
    private val entries = LinkedHashMap<String, MediaCacheEntry>()
    private var maxBytes: Long = initialMaxBytes.coerceAtLeast(MinLimitBytes)
    private var loaded = false

    private suspend fun <T> withKeyLock(key: String, block: suspend () -> T): T {
        val keyMutex = keyLocksGuard.withLock {
            keyLockRefs[key] = (keyLockRefs[key] ?: 0) + 1
            keyLocks.getOrPut(key) { Mutex() }
        }
        return try {
            keyMutex.withLock { block() }
        } finally {
            keyLocksGuard.withLock {
                val next = (keyLockRefs[key] ?: 1) - 1
                if (next <= 0) {
                    keyLockRefs.remove(key)
                    keyLocks.remove(key)
                } else {
                    keyLockRefs[key] = next
                }
            }
        }
    }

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
        val healed = healLegacyBinEntry(found)
        val touched = healed.copy(touchedAtMs = clock())
        entries[key] = touched
        if (healed.filePath != found.filePath) saveIndexLocked()
        touched
    }

    /** Returns the playable local file path when [key] is completely cached with a recognized audio extension. */
    suspend fun cachedFilePath(key: String): String? = entry(key)
        ?.takeIf { it.complete && !it.filePath.endsWith(".bin", ignoreCase = true) }
        ?.filePath

    suspend fun isFullyCached(key: String): Boolean = entry(key)?.complete == true

    suspend fun totalBytes(): Long = lock.withLock {
        ensureLoadedLocked()
        entries.values.sumOf { it.bytesWritten }
    }

    /**
     * Streams [url] into the cache entry for [key] with HTTP Range resume when partial data exists.
     * Per-key locking guarantees concurrent playback/prefetch callers never corrupt the same file;
     * if cancelled mid-transfer, committed partial bytes remain indexed for subsequent Range resume.
     */
    suspend fun fetchToCache(
        key: String,
        url: String,
        headers: Map<String, String> = emptyMap(),
        followRedirects: Boolean = true,
    ): MediaCacheEntry = withContext(Dispatchers.IO) {
        withKeyLock(key) {
            val initialExt = inferAudioExtension(url = url, contentType = null)
            var filePath = dataPath(key, initialExt)
            val existing = lock.withLock {
                ensureLoadedLocked()
                val cur = entries[key]
                if (cur != null && cur.complete && PlatformFiles.isRegularFile(cur.filePath)) {
                    val healed = healLegacyBinEntry(cur)
                    val touched = healed.copy(touchedAtMs = clock())
                    entries[key] = touched
                    saveIndexLocked()
                    return@withKeyLock touched
                }
                if (cur != null && PlatformFiles.isRegularFile(cur.filePath)) {
                    filePath = cur.filePath
                    PlatformFiles.size(cur.filePath) ?: 0L
                } else if (PlatformFiles.isRegularFile(filePath)) {
                    PlatformFiles.size(filePath) ?: 0L
                } else {
                    0L
                }
            }

            PlatformFiles.mkdirs(cacheDir)
            val reqHeaders = buildList {
                for ((k, v) in headers) add(k to v)
                if (existing > 0L) add("Range" to "bytes=$existing-")
            }
            var written = existing
            var expectedTotal: Long? = null
            var resolvedExt = initialExt
            var handle: okio.FileHandle? = null
            var sink: okio.BufferedSink? = null
            val callContext = currentCoroutineContext()
            var cancelledError: CancellationException? = null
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
                        callContext.ensureActive()
                        if (head.status != 200 && head.status != 206) return@stream false
                        val resumed = head.status == 206
                        val start = if (resumed) existing else 0L
                        expectedTotal = head.contentLength.takeIf { it >= 0L }?.let { it + start }
                        written = start
                        if (!resumed) {
                            val headExt = inferAudioExtension(
                                url = head.url.ifBlank { url },
                                contentType = head.header("Content-Type"),
                            )
                            if (headExt != null && headExt != resolvedExt) {
                                resolvedExt = headExt
                                val nextPath = dataPath(key, resolvedExt)
                                if (nextPath != filePath) {
                                    PlatformFiles.deleteIfExists(filePath)
                                    filePath = nextPath
                                }
                            }
                        }
                        val fh = PlatformFiles.fs.openReadWrite(PlatformFiles.path(filePath))
                        handle = fh
                        if (!resumed) fh.resize(0L)
                        sink = fh.sink(start).buffer()
                        true
                    },
                    onChunk = { buf, off, count ->
                        callContext.ensureActive()
                        sink?.write(buf, off, count)
                        written += count
                    },
                )
                sink?.flush()
            } catch (ce: CancellationException) {
                cancelledError = ce
                runCatching { sink?.flush() }
            } finally {
                runCatching { sink?.close() }
                runCatching { handle?.close() }
            }

            // Apple AVPlayer / AVURLAsset refuses extensionless or `.bin` local files; detect audio container magic bytes.
            if (filePath.endsWith(".bin", ignoreCase = true) && PlatformFiles.isRegularFile(filePath)) {
                val sniffed = sniffAudioExtension(filePath)
                if (sniffed != null) {
                    val targetPath = dataPath(key, sniffed)
                    if (renameCacheFile(filePath, targetPath)) {
                        filePath = targetPath
                    }
                }
            }

            val actualSize = PlatformFiles.size(filePath) ?: written
            val complete = cancelledError == null && actualSize > 0L && (expectedTotal == null || actualSize >= expectedTotal!!)
            val updated = MediaCacheEntry(
                key = key,
                filePath = filePath,
                bytesWritten = actualSize,
                totalBytes = expectedTotal ?: if (complete) actualSize else null,
                complete = complete,
                touchedAtMs = clock(),
            )
            if (actualSize > 0L && PlatformFiles.isRegularFile(filePath)) {
                lock.withLock {
                    ensureLoadedLocked()
                    entries[key] = updated
                    evictLocked()
                    saveIndexLocked()
                }
            }
            if (cancelledError != null) throw cancelledError
            updated
        }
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

    private fun dataPath(key: String, ext: String?): String {
        val safeExt = ext?.takeIf { it.isNotBlank() } ?: "bin"
        return PlatformFiles.join(cacheDir, "${sha256Hex(key)}.$safeExt")
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        val raw = PlatformFiles.readTextOrNull(indexPath) ?: return
        val root = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return
        var dirty = false
        for ((key, value) in root) {
            val obj = value as? JsonObject ?: continue
            val path = (obj["path"] as? JsonPrimitive)?.contentOrNull ?: continue
            if (!PlatformFiles.isRegularFile(path)) continue
            val size = PlatformFiles.size(path) ?: 0L
            val total = (obj["total"] as? JsonPrimitive)?.longOrNull
            val complete = (obj["complete"] as? JsonPrimitive)?.contentOrNull == "true"
            val touched = (obj["touched"] as? JsonPrimitive)?.longOrNull ?: 0L
            val entry = MediaCacheEntry(key, path, size, total, complete, touched)
            val healed = healLegacyBinEntry(entry)
            if (healed.filePath != entry.filePath) dirty = true
            entries[key] = healed
        }
        if (dirty) saveIndexLocked()
    }

    private fun healLegacyBinEntry(entry: MediaCacheEntry): MediaCacheEntry {
        if (!entry.filePath.endsWith(".bin", ignoreCase = true)) return entry
        val sniffed = sniffAudioExtension(entry.filePath) ?: return entry
        val targetPath = dataPath(entry.key, sniffed)
        return if (renameCacheFile(entry.filePath, targetPath)) {
            entry.copy(filePath = targetPath)
        } else {
            entry
        }
    }

    private fun renameCacheFile(from: String, to: String): Boolean {
        if (from == to) return true
        return runCatching {
            val src = PlatformFiles.path(from)
            val dst = PlatformFiles.path(to)
            if (PlatformFiles.fs.exists(dst)) PlatformFiles.fs.delete(dst)
            PlatformFiles.fs.atomicMove(src, dst)
            true
        }.getOrDefault(false)
    }

    private fun inferAudioExtension(url: String, contentType: String?): String? {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        when (mime) {
            "audio/mp4", "audio/x-m4a", "audio/m4a", "video/mp4" -> return "m4a"
            "audio/mpeg", "audio/mp3" -> return "mp3"
            "audio/flac", "audio/x-flac" -> return "flac"
            "audio/aac", "audio/aacp", "audio/x-aac" -> return "aac"
            "audio/ogg", "application/ogg", "audio/opus" -> return "ogg"
            "audio/wav", "audio/x-wav", "audio/wave" -> return "wav"
            "audio/webm" -> return "webm"
        }
        val cleanPath = url.substringBefore('?').substringBefore('#').lowercase()
        val dot = cleanPath.lastIndexOf('.')
        if (dot > cleanPath.lastIndexOf('/')) {
            val ext = cleanPath.substring(dot + 1)
            if (ext in KnownAudioExtensions) return ext
        }
        return null
    }

    private fun sniffAudioExtension(filePath: String): String? = runCatching {
        val head = ByteArray(16)
        val count = PlatformFiles.fs.openReadOnly(PlatformFiles.path(filePath)).use { fh ->
            fh.read(0L, head, 0, head.size)
        }
        if (count < 4) return@runCatching null
        // ISO Base Media / M4A / MP4: bytes 4..7 == "ftyp"
        if (count >= 8 && head[4] == 'f'.code.toByte() && head[5] == 't'.code.toByte() &&
            head[6] == 'y'.code.toByte() && head[7] == 'p'.code.toByte()
        ) {
            return@runCatching "m4a"
        }
        // FLAC: "fLaC"
        if (head[0] == 'f'.code.toByte() && head[1] == 'L'.code.toByte() &&
            head[2] == 'a'.code.toByte() && head[3] == 'C'.code.toByte()
        ) {
            return@runCatching "flac"
        }
        // Ogg: "OggS"
        if (head[0] == 'O'.code.toByte() && head[1] == 'g'.code.toByte() &&
            head[2] == 'g'.code.toByte() && head[3] == 'S'.code.toByte()
        ) {
            return@runCatching "ogg"
        }
        // WAV: "RIFF" ... "WAVE"
        if (count >= 12 && head[0] == 'R'.code.toByte() && head[1] == 'I'.code.toByte() &&
            head[2] == 'F'.code.toByte() && head[3] == 'F'.code.toByte() &&
            head[8] == 'W'.code.toByte() && head[9] == 'A'.code.toByte()
        ) {
            return@runCatching "wav"
        }
        // MP3 ID3 tag
        if (head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte()) {
            return@runCatching "mp3"
        }
        // Raw MP3 frame sync (0xFF 0xFB / 0xF3 / 0xF2 / 0xE3) vs ADTS AAC (0xFF 0xF1 / 0xF9)
        val b0 = head[0].toInt() and 0xFF
        val b1 = head[1].toInt() and 0xFF
        if (b0 == 0xFF) {
            if ((b1 and 0xF6) == 0xF0) return@runCatching "aac"
            if ((b1 and 0xE0) == 0xE0) return@runCatching "mp3"
        }
        null
    }.getOrNull()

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
        private val KnownAudioExtensions = setOf("m4a", "mp4", "mp3", "flac", "aac", "ogg", "opus", "wav", "webm")
    }
}
