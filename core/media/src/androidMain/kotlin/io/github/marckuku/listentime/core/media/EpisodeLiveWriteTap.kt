package io.github.marckuku.listentime.core.media

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSink
import androidx.media3.datasource.DataSpec
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * Mirrors the single in-flight, not-yet-committed fragment written by ExoPlayer's [CacheDataSink] into a short-lived
 * temporary file (at most one fragment, <= 2 MB) so on-device ASR can read newly buffered audio immediately while
 * [SimpleCache] keeps large, fragmentation-free 2 MB spans on disk.
 *
 * Locking contract:
 * - Never calls any [SimpleCache] method while holding any internal lock.
 * - Readers use positional [FileChannel.read] under a short read lock; the writer appends via positional
 *   [FileChannel.write] and publishes [LiveSegment.writtenBytes] atomically afterwards.
 * - On fragment rollover or stream close, the delegate [CacheDataSink] commits to [SimpleCache] BEFORE the old
 *   [LiveSegment] is removed, so readers never observe a transient gap.
 */
@UnstableApi
internal class EpisodeLiveWriteTap(private val directory: File) {
    constructor(context: Context) : this(File(context.applicationContext.cacheDir, "episode-media-live"))

    private val nextId = AtomicLong(1L)
    private val segments = CopyOnWriteArrayList<LiveSegment>()
    private val listeners = CopyOnWriteArrayList<ListenerEntry>()

    init {
        // Sweep any orphaned temporary mirror files left behind if the process was killed mid-playback.
        runCatching {
            directory.listFiles()?.forEach { file ->
                if (file.isFile && file.name.startsWith(TempPrefix)) file.delete()
            }
        }
    }

    fun wrapSinkFactory(delegate: DataSink.Factory, fragmentSize: Long): DataSink.Factory =
        DataSink.Factory { TapDataSink(delegate.createDataSink(), fragmentSize) }

    fun addListener(cacheKey: String, onProgress: () -> Unit): Any {
        val entry = ListenerEntry(cacheKey, onProgress)
        listeners += entry
        return entry
    }

    fun removeListener(token: Any) {
        listeners.remove(token)
    }

    fun hasBytes(cacheKey: String): Boolean =
        segments.any { it.cacheKey == cacheKey && it.writtenBytes > 0L }

    /** True while ExoPlayer currently holds an open live write mirror for [cacheKey]. */
    fun hasActiveWriter(cacheKey: String): Boolean =
        segments.any { it.cacheKey == cacheKey }

    /** Appends `[startPos, endPos)` byte intervals currently held in live mirror segments for [cacheKey]. */
    fun collectCoveredByteRanges(cacheKey: String, out: MutableList<Pair<Long, Long>>) {
        for (segment in segments) {
            if (segment.cacheKey != cacheKey) continue
            val written = segment.writtenBytes
            if (written > 0L) {
                out += segment.startPos to (segment.startPos + written)
            }
        }
    }

    fun read(cacheKey: String, pos: Long, dest: ByteArray, offset: Int, maxLen: Int): Int {
        if (pos < 0L || maxLen <= 0) return -1
        for (segment in segments) {
            if (segment.cacheKey != cacheKey) continue
            val read = segment.read(pos, dest, offset, maxLen)
            if (read > 0) return read
        }
        return -1
    }

    internal fun clearAll() {
        val snapshot = segments.toList()
        segments.clear()
        snapshot.forEach(LiveSegment::closeAndDelete)
    }

    private fun openSegment(cacheKey: String, startPos: Long): LiveSegment? = runCatching {
        directory.mkdirs()
        val file = File(directory, "$TempPrefix${nextId.getAndIncrement()}.tmp")
        LiveSegment(cacheKey, startPos, file).also { segments += it }
    }.getOrNull()

    private fun removeSegment(segment: LiveSegment?) {
        if (segment == null) return
        segments.remove(segment)
        segment.closeAndDelete()
    }

    private fun notifyProgress(cacheKey: String) {
        for (entry in listeners) {
            if (entry.cacheKey == cacheKey) {
                runCatching { entry.onProgress() }
            }
        }
    }

    private class ListenerEntry(
        val cacheKey: String,
        val onProgress: () -> Unit,
    )

    private class LiveSegment(
        val cacheKey: String,
        val startPos: Long,
        private val file: File,
    ) {
        private val raf = RandomAccessFile(file, "rw")
        private val channel: FileChannel = raf.channel
        private val accessLock = ReentrantReadWriteLock()

        @Volatile
        var writtenBytes: Long = 0L
            private set

        @Volatile
        private var closed = false

        fun append(buffer: ByteArray, offset: Int, length: Int) {
            if (closed || length <= 0) return
            var writePos = writtenBytes
            val slice = ByteBuffer.wrap(buffer, offset, length)
            while (slice.hasRemaining()) {
                val n = channel.write(slice, writePos)
                if (n <= 0) break
                writePos += n
            }
            writtenBytes = writePos
        }

        fun read(pos: Long, dest: ByteArray, offset: Int, maxLen: Int): Int {
            if (closed || pos < startPos) return -1
            val relOffset = pos - startPos
            if (relOffset >= writtenBytes) return -1
            return accessLock.read {
                if (closed) return@read -1
                val available = writtenBytes - relOffset
                if (available <= 0L) return@read -1
                val toRead = minOf(maxLen.toLong(), available).toInt()
                if (toRead <= 0) return@read -1
                try {
                    val bb = ByteBuffer.wrap(dest, offset, toRead)
                    channel.read(bb, relOffset)
                } catch (_: IOException) {
                    -1
                }
            }
        }

        fun closeAndDelete() {
            closed = true
            accessLock.write {
                runCatching { channel.close() }
                runCatching { raf.close() }
                runCatching { file.delete() }
            }
        }
    }

    private inner class TapDataSink(
        private val delegate: DataSink,
        private val fragmentSize: Long,
    ) : DataSink {
        private var activeKey: String? = null
        private var basePos: Long = 0L
        private var dataSpecFragmentSize: Long = Long.MAX_VALUE
        private var fragmentWritten: Long = 0L
        private var totalWritten: Long = 0L
        private var bytesSinceNotify: Long = 0L
        private var currentSegment: LiveSegment? = null

        override fun open(dataSpec: DataSpec) {
            delegate.open(dataSpec)
            resetMirror()
            val key = dataSpec.key
            val ignoredByCache = dataSpec.length == C.LENGTH_UNSET.toLong() &&
                dataSpec.isFlagSet(DataSpec.FLAG_DONT_CACHE_IF_LENGTH_UNKNOWN)
            if (key.isNullOrEmpty() || ignoredByCache) return
            activeKey = key
            basePos = dataSpec.position
            dataSpecFragmentSize = if (dataSpec.isFlagSet(DataSpec.FLAG_ALLOW_CACHE_FRAGMENTATION) && fragmentSize > 0L) {
                fragmentSize
            } else {
                Long.MAX_VALUE
            }
            fragmentWritten = 0L
            totalWritten = 0L
            bytesSinceNotify = 0L
            currentSegment = openSegment(key, basePos)
        }

        override fun write(buffer: ByteArray, offset: Int, length: Int) {
            val key = activeKey
            if (key == null) {
                delegate.write(buffer, offset, length)
                return
            }
            var done = 0
            while (done < length) {
                val rollingOver = fragmentWritten == dataSpecFragmentSize
                val room = if (rollingOver) dataSpecFragmentSize else dataSpecFragmentSize - fragmentWritten
                val chunk = minOf((length - done).toLong(), room).toInt()

                // Write to delegate first: when rollingOver, CacheDataSink commits the finished fragment into
                // SimpleCache before writing the first bytes of the new fragment, keeping handoff gap-free.
                delegate.write(buffer, offset + done, chunk)

                if (rollingOver) {
                    val previous = currentSegment
                    val nextStart = basePos + totalWritten
                    val opened = openSegment(key, nextStart)
                    val active = if (opened != null) {
                        runCatching { opened.append(buffer, offset + done, chunk) }
                            .fold(
                                onSuccess = { opened },
                                onFailure = {
                                    removeSegment(opened)
                                    null
                                },
                            )
                    } else {
                        null
                    }
                    currentSegment = active
                    removeSegment(previous)
                    fragmentWritten = chunk.toLong()
                } else {
                    val seg = currentSegment
                    if (seg != null) {
                        runCatching { seg.append(buffer, offset + done, chunk) }
                            .onFailure {
                                removeSegment(seg)
                                currentSegment = null
                            }
                    }
                    fragmentWritten += chunk
                }
                totalWritten += chunk
                bytesSinceNotify += chunk
                done += chunk
            }

            // Wake readers promptly during initial header probing, then every 16 KB during steady streaming.
            if (totalWritten <= InitialImmediateNotifyBytes || bytesSinceNotify >= NotifyStepBytes) {
                bytesSinceNotify = 0L
                notifyProgress(key)
            }
        }

        override fun close() {
            val key = activeKey
            try {
                // Commit into SimpleCache before tearing down the live mirror so readers seamlessly see the span.
                delegate.close()
            } finally {
                resetMirror()
                if (key != null) notifyProgress(key)
            }
        }

        private fun resetMirror() {
            removeSegment(currentSegment)
            currentSegment = null
            activeKey = null
            fragmentWritten = 0L
            totalWritten = 0L
            bytesSinceNotify = 0L
        }
    }

    private companion object {
        const val TempPrefix = "live-"
        const val InitialImmediateNotifyBytes = 32L * 1024L
        const val NotifyStepBytes = 16L * 1024L
    }
}
