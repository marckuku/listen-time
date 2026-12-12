package io.github.marckuku.listentime.core.media

import android.content.Context
import android.media.MediaDataSource
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.SimpleCache
import java.io.File
import java.io.IOException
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

    /**
     * Opens a random-access [MediaDataSource] backed by this disk cache (and optionally [url] for uncached ranges).
     * Reads cached bytes directly and writes any newly fetched range back to disk so playback reuses it too.
     */
    fun openMediaDataSource(cacheKey: String, url: String?): MediaDataSource {
        val factory = if (url != null) {
            cacheSourceFactory(context, audioDataSource(), this)
        } else {
            CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(null)
                .setFlags(CacheDataSource.FLAG_BLOCK_ON_CACHE)
        }
        return CacheMediaDataSource(cache, factory, cacheKey, url)
    }

    private class CacheMediaDataSource(
        private val cache: SimpleCache,
        private val factory: CacheDataSource.Factory,
        private val cacheKey: String,
        private val url: String?,
    ) : MediaDataSource() {
        private val lock = Any()
        private var source: CacheDataSource? = null
        private var position: Long = -1L
        private var knownSize: Long = ContentMetadata.getContentLength(cache.getContentMetadata(cacheKey))
        private var closed = false

        override fun getSize(): Long = synchronized(lock) {
            if (closed) return -1L
            if (knownSize == C.LENGTH_UNSET.toLong() || knownSize < 0L) {
                knownSize = ContentMetadata.getContentLength(cache.getContentMetadata(cacheKey))
            }
            if ((knownSize == C.LENGTH_UNSET.toLong() || knownSize < 0L) && url != null) {
                runCatching { openAt(0L) }
                val metaLen = ContentMetadata.getContentLength(cache.getContentMetadata(cacheKey))
                if (metaLen > 0L) knownSize = metaLen
            }
            if (knownSize > 0L) knownSize else -1L
        }

        override fun readAt(pos: Long, buffer: ByteArray, offset: Int, size: Int): Int = synchronized(lock) {
            if (closed) return -1
            if (size == 0) return 0
            val total = knownSize
            if (total > 0L && pos >= total) return -1
            if (source == null || position != pos) {
                openAt(pos)
            }
            val active = source ?: return -1
            var totalRead = 0
            while (totalRead < size) {
                val read = active.read(buffer, offset + totalRead, size - totalRead)
                if (read == C.RESULT_END_OF_INPUT) break
                if (read < 0) break
                totalRead += read
                position += read
            }
            if (totalRead == 0) -1 else totalRead
        }

        override fun close() = synchronized(lock) {
            closed = true
            closeCurrent()
        }

        private fun openAt(pos: Long) {
            closeCurrent()
            val uri = Uri.parse(url ?: "cache://$cacheKey")
            val dataSource = factory.createDataSource()
            val spec = DataSpec.Builder()
                .setUri(uri)
                .setPosition(pos)
                .setKey(cacheKey)
                .build()
            val length = dataSource.open(spec)
            if (length != C.LENGTH_UNSET.toLong() && length >= 0L) {
                knownSize = pos + length
            }
            source = dataSource
            position = pos
        }

        private fun closeCurrent() {
            val active = source
            source = null
            position = -1L
            if (active != null) {
                runCatching { active.close() }
            }
        }
    }

    companion object {
        /** The limits offered, the same as the songs' cache. */
        val Limits = listOf(256_000_000L, 512_000_000L, 1_000_000_000L, 2_000_000_000L, 4_000_000_000L)
        const val DefaultLimit = 512_000_000L
        private const val LimitKey = "limit"
    }
}
