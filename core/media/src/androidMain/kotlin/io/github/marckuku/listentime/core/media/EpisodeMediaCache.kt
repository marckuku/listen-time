package io.github.marckuku.listentime.core.media

import android.content.Context
import android.media.MediaDataSource
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Episodes heard lately, kept on disk so hearing them again and seeking in them do not ask the network. The oldest go
 * first once the cache passes its limit. 听书 only: songs have a cache of their own, since they come from plugins.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class EpisodeMediaCache(context: Context) {
    private val context = context.applicationContext
    private val preferences = this.context.getSharedPreferences("episode-cache", Context.MODE_PRIVATE)
    private val evictor = LimitEvictor(preferences.getLong(LimitKey, DefaultLimit))

    internal val cache: SimpleCache by lazy {
        SimpleCache(File(this.context.cacheDir, "episode-media"), evictor, StandaloneDatabaseProvider(this.context))
    }

    internal val liveTap: EpisodeLiveWriteTap by lazy { EpisodeLiveWriteTap(this.context) }

    /** How large the cache may grow, in bytes. */
    val limit: Long get() = evictor.limit

    suspend fun setLimit(bytes: Long) {
        evictor.limit = bytes
        preferences.edit().putLong(LimitKey, bytes).apply()
        withContext(Dispatchers.IO) {
            val cache = cache
            synchronized(cache) { evictor.trim(cache) }
        }
    }

    suspend fun usedBytes(): Long = withContext(Dispatchers.IO) { cache.cacheSpace }

    suspend fun clear() = withContext(Dispatchers.IO) {
        val cache = cache
        cache.keys.toList().forEach(cache::removeResource)
    }

    /** True when the episode already has a complete copy in the local disk cache. */
    fun isFullyCached(cacheKey: String): Boolean {
        val length = ContentMetadata.getContentLength(cache.getContentMetadata(cacheKey))
        if (length == C.LENGTH_UNSET.toLong() || length <= 0L) return false
        return cache.isCached(cacheKey, 0L, length)
    }

    /** True when at least one committed or in-flight cached span of [cacheKey] is currently on disk. */
    fun hasCachedData(cacheKey: String): Boolean =
        cache.getCachedSpans(cacheKey).isNotEmpty() || liveTap.hasBytes(cacheKey)

    /** True while ExoPlayer currently holds an open cache write stream for [cacheKey]. */
    fun hasActiveWriter(cacheKey: String): Boolean = liveTap.hasActiveWriter(cacheKey)

    /**
     * Non-blocking check for whether every byte in `[startPos, endPos)` is already readable locally from committed
     * [SimpleCache] spans and/or the active [liveTap] mirror (zero network traffic, zero waiting).
     */
    fun isByteRangeCached(cacheKey: String, startPos: Long, endPos: Long): Boolean {
        if (startPos < 0L || endPos <= startPos) return startPos >= 0L
        val intervals = ArrayList<Pair<Long, Long>>()
        runCatching { cache.getCachedSpans(cacheKey) }.getOrNull()?.forEach { span ->
            if (span.isCached && span.file != null && span.length > 0L) {
                intervals += span.position to (span.position + span.length)
            }
        }
        liveTap.collectCoveredByteRanges(cacheKey, intervals)
        if (intervals.isEmpty()) return false
        intervals.sortBy { it.first }
        var coveredUntil = startPos
        for ((segStart, segEnd) in intervals) {
            if (segEnd <= coveredUntil) continue
            if (segStart > coveredUntil) return false
            coveredUntil = maxOf(coveredUntil, segEnd)
            if (coveredUntil >= endPos) return true
        }
        return coveredUntil >= endPos
    }

    /**
     * Opens a strictly local [MediaDataSource] backed only by this disk cache and the active player's in-flight write
     * mirror (zero upstream network requests and zero lock contention with ExoPlayer's writer).
     *
     * When [followBuffer] is true and the reader reaches an uncached frontier, it waits quietly with 0% CPU until
     * playback writes more bytes or commits spans, [shouldAbort] becomes true (e.g. seek-jump or cancellation),
     * or [MediaDataSource.close] is called.
     */
    fun openCacheOnlyDataSource(
        cacheKey: String,
        followBuffer: Boolean,
        shouldAbort: () -> Boolean = { false },
        onWaitingChanged: (Boolean) -> Unit = {},
        isStreamEnded: () -> Boolean = { false },
    ): MediaDataSource = CacheOnlyMediaDataSource(
        cache = cache,
        liveTap = liveTap,
        cacheKey = cacheKey,
        followBuffer = followBuffer,
        shouldAbort = shouldAbort,
        onWaitingChanged = onWaitingChanged,
        isStreamEnded = isStreamEnded,
    )

    private class CacheOnlyMediaDataSource(
        private val cache: SimpleCache,
        private val liveTap: EpisodeLiveWriteTap,
        private val cacheKey: String,
        private val followBuffer: Boolean,
        private val shouldAbort: () -> Boolean,
        private val onWaitingChanged: (Boolean) -> Unit,
        private val isStreamEnded: () -> Boolean,
    ) : MediaDataSource() {
        // Strict leaf lock: NEVER call SimpleCache methods, file I/O, or external callbacks while holding signalLock,
        // because SimpleCache invokes spanListener.onSpanAdded while holding its own monitor lock.
        private val signalLock = ReentrantLock()
        private val spanAvailable = signalLock.newCondition()
        private var spanVersion: Long = 0L

        private val ioLock = Any()
        private var openSpan: CacheSpan? = null
        private var openFile: RandomAccessFile? = null

        @Volatile
        private var knownSize: Long = C.LENGTH_UNSET.toLong()

        @Volatile
        private var closed = false
        private val waiting = AtomicBoolean(false)
        private val listenerRemoved = AtomicBoolean(false)
        private var liveListenerToken: Any? = null

        private fun signalNewData() {
            signalLock.withLock {
                spanVersion++
                spanAvailable.signalAll()
            }
        }

        private val spanListener = object : Cache.Listener {
            override fun onSpanAdded(cache: Cache, span: CacheSpan) = signalNewData()

            override fun onSpanRemoved(cache: Cache, span: CacheSpan) = Unit

            override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) = Unit
        }

        init {
            if (followBuffer) {
                runCatching { cache.addListener(cacheKey, spanListener) }
                liveListenerToken = liveTap.addListener(cacheKey, ::signalNewData)
            }
        }

        override fun getSize(): Long {
            while (!closed && !shouldAbort()) {
                val version = currentVersion()
                val metaLen = readContentLength()
                if (metaLen > 0L) {
                    knownSize = metaLen
                    setWaiting(false)
                    return metaLen
                }
                // If spans or live mirror bytes already exist without a Content-Length header, allow streaming parse.
                if (hasAnyCommittedSpan() || liveTap.hasBytes(cacheKey)) {
                    setWaiting(false)
                    return -1L
                }
                if (!followBuffer) return -1L
                setWaiting(true)
                if (!awaitNextSpan(version)) {
                    setWaiting(false)
                    return -1L
                }
            }
            setWaiting(false)
            return -1L
        }

        override fun readAt(pos: Long, buffer: ByteArray, offset: Int, size: Int): Int {
            if (closed || pos < 0L) return -1
            if (size == 0) return 0
            refreshKnownSize()
            val total = knownSize
            if (total > 0L && pos >= total) return -1

            while (!closed) {
                if (shouldAbort()) {
                    closeCurrentFile()
                    setWaiting(false)
                    return -1
                }
                val version = currentVersion()
                refreshKnownSize()
                val curTotal = knownSize
                if (curTotal > 0L && pos >= curTotal) {
                    setWaiting(false)
                    return -1
                }

                val span = findSpan(pos)
                if (span != null) {
                    val read = readFromSpan(span, pos, buffer, offset, size, curTotal)
                    if (read > 0) {
                        setWaiting(false)
                        return read
                    }
                    // Span file vanished (e.g. evicted mid-read); re-check cache on next pass.
                    closeCurrentFile()
                    if (!followBuffer) return -1
                    continue
                }

                val maxLiveRead = if (curTotal > 0L) minOf(size.toLong(), curTotal - pos).toInt() else size
                if (maxLiveRead > 0) {
                    val liveRead = liveTap.read(cacheKey, pos, buffer, offset, maxLiveRead)
                    if (liveRead > 0) {
                        setWaiting(false)
                        return liveRead
                    }
                }

                if (!followBuffer || (isStreamEnded() && !liveTap.hasActiveWriter(cacheKey))) {
                    closeCurrentFile()
                    setWaiting(false)
                    return -1
                }
                closeCurrentFile()
                setWaiting(true)
                if (!awaitNextSpan(version)) {
                    setWaiting(false)
                    return -1
                }
            }
            setWaiting(false)
            return -1
        }

        override fun close() {
            if (!closed) {
                closed = true
                signalLock.withLock { spanAvailable.signalAll() }
            }
            setWaiting(false)
            closeCurrentFile()
            if (followBuffer && listenerRemoved.compareAndSet(false, true)) {
                liveListenerToken?.let(liveTap::removeListener)
                liveListenerToken = null
                runCatching { cache.removeListener(cacheKey, spanListener) }
            }
        }

        private fun currentVersion(): Long = signalLock.withLock { spanVersion }

        private fun awaitNextSpan(observedVersion: Long): Boolean {
            if (closed || shouldAbort()) return false
            return signalLock.withLock {
                if (closed) return@withLock false
                if (spanVersion != observedVersion) return@withLock true
                try {
                    spanAvailable.await(WaitSliceMs, TimeUnit.MILLISECONDS)
                    true
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    false
                }
            }
        }

        private fun readContentLength(): Long =
            runCatching { ContentMetadata.getContentLength(cache.getContentMetadata(cacheKey)) }
                .getOrDefault(C.LENGTH_UNSET.toLong())

        private fun hasAnyCommittedSpan(): Boolean =
            runCatching { cache.getCachedSpans(cacheKey).any { it.isCached && it.file != null && it.length > 0L } }
                .getOrDefault(false)

        private fun refreshKnownSize() {
            if (knownSize <= 0L) {
                val metaLen = readContentLength()
                if (metaLen > 0L) knownSize = metaLen
            }
        }

        private fun setWaiting(next: Boolean) {
            if (waiting.compareAndSet(!next, next)) {
                onWaitingChanged(next)
            }
        }

        private fun findSpan(pos: Long): CacheSpan? {
            synchronized(ioLock) {
                val current = openSpan
                if (current != null &&
                    current.isCached &&
                    pos >= current.position &&
                    pos < current.position + current.length
                ) {
                    return current
                }
            }
            val spans = runCatching { cache.getCachedSpans(cacheKey) }.getOrNull() ?: return null
            for (span in spans) {
                if (!span.isCached || span.file == null || span.length <= 0L) continue
                if (pos < span.position) break
                if (pos < span.position + span.length) return span
            }
            return null
        }

        private fun readFromSpan(
            span: CacheSpan,
            pos: Long,
            buffer: ByteArray,
            offset: Int,
            size: Int,
            totalSize: Long,
        ): Int {
            val file = span.file ?: return -1
            val offsetInSpan = pos - span.position
            val availableInSpan = span.length - offsetInSpan
            if (availableInSpan <= 0L) return -1
            val boundedByTotal = if (totalSize > 0L) minOf(size.toLong(), totalSize - pos) else size.toLong()
            val toRead = minOf(boundedByTotal, availableInSpan).toInt()
            if (toRead <= 0) return -1

            return synchronized(ioLock) {
                if (closed) return@synchronized -1
                try {
                    val raf = if (openSpan === span && openFile != null) {
                        openFile!!
                    } else {
                        closeCurrentFileLocked()
                        RandomAccessFile(file, "r").also {
                            openSpan = span
                            openFile = it
                        }
                    }
                    raf.seek(offsetInSpan)
                    raf.read(buffer, offset, toRead)
                } catch (_: IOException) {
                    -1
                }
            }
        }

        private fun closeCurrentFile() {
            synchronized(ioLock) { closeCurrentFileLocked() }
        }

        private fun closeCurrentFileLocked() {
            val raf = openFile
            openFile = null
            openSpan = null
            if (raf != null) {
                runCatching { raf.close() }
            }
        }

        private companion object {
            const val WaitSliceMs = 100L
        }
    }

    companion object {
        /** The limits offered, the same as the songs' cache. */
        val Limits = listOf(256_000_000L, 512_000_000L, 1_000_000_000L, 2_000_000_000L, 4_000_000_000L)
        const val DefaultLimit = 512_000_000L
        private const val LimitKey = "limit"
    }
}
