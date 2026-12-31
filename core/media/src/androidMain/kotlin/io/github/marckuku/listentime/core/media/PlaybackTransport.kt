package io.github.marckuku.listentime.core.media

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy.LoadErrorInfo
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.validatePlaybackUrl
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response

/**
 * No account headers, no general redirects, and a separate connection pool from the API. [cache] keeps the episodes
 * heard lately on disk: what is there plays while the rest is fetched and written, so hearing one again is offline.
 */
@UnstableApi
internal fun createPlayer(context: Context, cache: EpisodeMediaCache? = null): ExoPlayer {
    val (dataSource, _) = audioDataSource()
    val sources = mediaSources(context, dataSource, cache)
    val media = ProgressiveMediaSource.Factory(sources).setLoadErrorHandlingPolicy(
        object : DefaultLoadErrorHandlingPolicy() {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorInfo): Long =
                if (loadErrorInfo.exception.hasExpiredAuthorization()) C.TIME_UNSET
                else super.getRetryDelayMsFor(loadErrorInfo)
        },
    )
    return ExoPlayer.Builder(context, media)
        .setAudioAttributes(SpeechAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setSeekBackIncrementMs(PlaybackSkipMillis)
        .setSeekForwardIncrementMs(PlaybackSkipMillis)
        .build()
}

/**
 * The audio requests themselves: no account headers, no general redirects, and a pool of their own. Playback and the
 * caching of the next episode go through the same rules.
 */
@UnstableApi
internal fun audioDataSource(
    connectTimeoutSec: Long = 10L,
    readTimeoutSec: Long = 25L,
): Pair<OkHttpDataSource.Factory, OkHttpClient> {
    val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .cookieJar(CookieJar.NO_COOKIES)
        .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
        .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
        .addInterceptor(PlaybackRedirects)
        .build()
    val factory = OkHttpDataSource.Factory(client).setUserAgent("listen-time/1.0")
        .setDefaultRequestProperties(mapOf("Accept" to "audio/*, application/octet-stream"))
    return factory to client
}

/** Dedicated cache writer for prefetching the next episode, with its own OkHttp dispatcher so cancelling aborts sockets immediately. */
@UnstableApi
internal class PrefetchTransport(
    val cacheFactory: CacheDataSource.Factory,
    private val client: OkHttpClient,
) {
    fun cancelInFlight() {
        runCatching { client.dispatcher.cancelAll() }
    }
}

@UnstableApi
internal fun prefetchTransport(context: Context, cache: EpisodeMediaCache): PrefetchTransport {
    val (factory, client) = audioDataSource(connectTimeoutSec = 8L, readTimeoutSec = 10L)
    return PrefetchTransport(cacheSourceFactory(context, factory, cache, enableLiveTap = false), client)
}

/** Bridges the gap between ExoPlayer's own locks while an episode or song is being replaced. */
internal class TransitionWakeLock(context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { release() }

    private val wakeLock: PowerManager.WakeLock? = runCatching {
        context.applicationContext
            .getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "listentime:chapter-transition")
            ?.apply { setReferenceCounted(false) }
    }.getOrNull()

    private val wifiLock: WifiManager.WifiLock? = runCatching {
        // Match ExoPlayer. LOW_LATENCY only applies with the screen on and the app in the foreground.
        @Suppress("DEPRECATION")
        val mode = WifiManager.WIFI_MODE_FULL_HIGH_PERF
        context.applicationContext
            .getSystemService(WifiManager::class.java)
            ?.createWifiLock(mode, "listentime:chapter-transition-wifi")
            ?.apply { setReferenceCounted(false) }
    }.getOrNull()

    fun acquire(timeoutMs: Long = DefaultTimeoutMs) {
        runCatching { wakeLock?.acquire(timeoutMs) }
        runCatching { if (wifiLock?.isHeld == false) wifiLock.acquire() }
        // Unlike a partial wake lock, a Wi-Fi lock has no native timeout.
        handler.removeCallbacks(expire)
        handler.postDelayed(expire, timeoutMs)
    }

    fun release() {
        handler.removeCallbacks(expire)
        runCatching { if (wifiLock?.isHeld == true) wifiLock.release() }
        runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
    }

    companion object {
        private const val DefaultTimeoutMs = 30_000L
    }
}

// Media3's recommended 2 MB fragment keeps disk cache fragmentation-free while EpisodeLiveWriteTap exposes
// newly buffered bytes to ASR in real time before a fragment commits.
private const val EpisodeCacheFragmentBytes = 2L * 1024L * 1024L

/**
 * What episodes are read through: the disk first, then the network, with what is read written back. Without a cache it
 * is the network alone. Exposed so a prefetched episode is written with the same redirects and headers as a played one.
 */
@UnstableApi
internal fun cacheSourceFactory(
    context: Context,
    dataSource: OkHttpDataSource.Factory,
    cache: EpisodeMediaCache,
    enableLiveTap: Boolean = false,
): CacheDataSource.Factory {
    val baseSink = CacheDataSink.Factory()
        .setCache(cache.cache)
        .setFragmentSize(EpisodeCacheFragmentBytes)
    val writeSink = if (enableLiveTap) {
        cache.liveTap.wrapSinkFactory(baseSink, EpisodeCacheFragmentBytes)
    } else {
        baseSink
    }
    return CacheDataSource.Factory()
        .setCache(cache.cache)
        .setUpstreamDataSourceFactory(DefaultDataSource.Factory(context, dataSource))
        .setCacheWriteDataSinkFactory(writeSink)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
}

@UnstableApi
private fun mediaSources(
    context: Context,
    dataSource: OkHttpDataSource.Factory,
    cache: EpisodeMediaCache?,
): DataSource.Factory = cache?.let { cacheSourceFactory(context, dataSource, it, enableLiveTap = true) }
    ?: DefaultDataSource.Factory(context, dataSource)

/** Spoken audio: another app's short sound pauses the story instead of talking over it. */
internal val SpeechAttributes: AudioAttributes =
    AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build()

/** Music: another app's short sound lowers the song for a moment instead of pausing it. */
internal val MusicAttributes: AudioAttributes =
    AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build()

private object PlaybackRedirects : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        repeat(6) { hop ->
            val url = try {
                validatePlaybackUrl(request.url.toString())
            } catch (failure: XmlyException) {
                throw IOException("Invalid audio source", failure)
            }
            request = request.newBuilder().url(url)
                .removeHeader("Cookie").removeHeader("Authorization").removeHeader("x-tk").build()
            val response = chain.proceed(request)
            if (response.code !in RedirectCodes) return response
            val next = response.use { reply ->
                reply.header("Location")?.takeIf(String::isNotBlank)?.let(url::resolve)
            }
            if (next == null || hop == 5) throw IOException("Invalid audio redirect")
            request = request.newBuilder().url(next).build()
        }
        error("Unreachable redirect limit")
    }

    private val RedirectCodes = setOf(301, 302, 303, 307, 308)
}

@UnstableApi
internal fun Throwable.hasExpiredAuthorization(): Boolean =
    generateSequence(this) { it.cause }.any {
        it is HttpDataSource.InvalidResponseCodeException && (it.responseCode == 401 || it.responseCode == 403)
    }
