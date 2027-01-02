package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.AudioCacheBucket
import io.github.marckuku.listentime.core.media.AudioEngineError
import io.github.marckuku.listentime.core.media.AudioEngineSnapshot
import io.github.marckuku.listentime.core.media.AudioSourceSpec
import io.github.marckuku.listentime.core.media.MediaStreamCache
import io.github.marckuku.listentime.core.media.PlatformAudioEngine
import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import io.github.marckuku.listentime.core.media.PlaybackPhase
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.LinkedHashMap
import java.util.concurrent.TimeUnit
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request

enum class DesktopAudioBackendKind {
    MacAvPlayer,
    WinNative,
    Libmpv,
    Unavailable,
}

interface DesktopAudioEngine : PlatformAudioEngine {
    val backendKind: DesktopAudioBackendKind
    val isBackendReady: Boolean
}

/**
 * Selects the OS-native desktop audio engine:
 * - macOS: `AVPlayer` via Panama FFM Objective-C Runtime
 * - Windows: WinRT `MediaPlayer` bridge DLL (`listentime-win-media.dll`), falling back to `libmpv` if present
 * - Linux: `libmpv` via Panama FFM dynamic binding
 */
fun createDesktopAudioEngine(
    episodeCache: MediaStreamCache,
    musicCache: MediaStreamCache = episodeCache,
    mediaBridge: DesktopSystemMediaBridge = createDesktopSystemMediaBridge(),
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    cacheDir: String? = null,
): DesktopAudioEngine = when (DesktopOs.current) {
    DesktopOs.Mac -> MacAvPlayerEngine(episodeCache, musicCache, mediaBridge, scope)
    DesktopOs.Windows -> {
        val winNative = WinNativeAudioEngine(episodeCache, musicCache, mediaBridge, scope, cacheDir)
        if (winNative.isBackendReady) {
            winNative
        } else {
            winNative.release()
            val mpv = LibmpvAudioEngine(episodeCache, musicCache, mediaBridge, scope)
            if (mpv.isBackendReady) {
                mpv
            } else {
                mpv.release()
                WinNativeAudioEngine(episodeCache, musicCache, mediaBridge, CoroutineScope(SupervisorJob() + Dispatchers.IO), cacheDir)
            }
        }
    }
    DesktopOs.Linux -> LibmpvAudioEngine(episodeCache, musicCache, mediaBridge, scope)
}

/**
 * macOS native `AVPlayer` audio engine invoked directly through JDK Panama FFM (`libobjc` + `AVFoundation` + `CoreMedia`).
 * Connects to separate episode & music [MediaStreamCache] buckets with proper container extensions, observes real
 * `AVPlayerItem.status` / `error` / `timeControlStatus`, automatically falls back to disk-cached playback when a remote
 * stream fails `AVURLAsset` opening (e.g. extensionless plugin URLs or strict anti-hotlink headers), and stops its
 * position ticker immediately whenever playback pauses or stops (0% idle CPU).
 */
internal class MacAvPlayerEngine(
    private val episodeCache: MediaStreamCache,
    private val musicCache: MediaStreamCache,
    private val mediaBridge: DesktopSystemMediaBridge,
    private val scope: CoroutineScope,
) : DesktopAudioEngine {
    private val mutableSnapshot = MutableStateFlow(AudioEngineSnapshot())
    override val snapshot: StateFlow<AudioEngineSnapshot> = mutableSnapshot.asStateFlow()

    override val backendKind: DesktopAudioBackendKind = DesktopAudioBackendKind.MacAvPlayer

    private val frameworksReady: Boolean =
        MacObjC.isAvailable &&
            MacObjC.loadFramework("/System/Library/Frameworks/AVFoundation.framework/AVFoundation") &&
            MacObjC.loadFramework("/System/Library/Frameworks/CoreMedia.framework/CoreMedia")

    override val isBackendReady: Boolean get() = frameworksReady && avPlayer != MemorySegment.NULL

    @Volatile
    private var avPlayer: MemorySegment = MemorySegment.NULL

    @Volatile
    private var released = false

    private var activeSource: AudioSourceSpec? = null
    private var attemptedCacheFallback = false
    private var desiredSpeed: Float = 1f
    private var desiredVolume: Float = 1f
    private var prepareJob: Job? = null
    private var pollJob: Job? = null
    private var cacheJob: Job? = null
    private var cacheJobKey: String? = null

    init {
        if (frameworksReady) {
            avPlayer = createPlayer()
        }
    }

    private fun cacheFor(bucket: AudioCacheBucket): MediaStreamCache = when (bucket) {
        AudioCacheBucket.Episode -> episodeCache
        AudioCacheBucket.Music -> musicCache
    }

    override fun prepare(source: AudioSourceSpec, autoPlay: Boolean) {
        if (released) return
        if (!frameworksReady || avPlayer == MemorySegment.NULL) {
            mutableSnapshot.update {
                it.copy(
                    phase = PlaybackPhase.Failed,
                    playWhenReady = false,
                    lastError = AudioEngineError(code = "engine_unavailable"),
                )
            }
            return
        }
        prepareJob?.cancel()
        pollJob?.cancel()
        // Immediately silence any previously playing native item so UI switches never bleed stale audio.
        runCatching {
            MacObjC.sendVoid(avPlayer, "pause")
            MacObjC.sendVoid(avPlayer, "replaceCurrentItemWithPlayerItem:", MemorySegment.NULL)
        }
        activeSource = source
        attemptedCacheFallback = source.isLocalFile
        mutableSnapshot.update {
            it.copy(
                phase = PlaybackPhase.Preparing,
                playWhenReady = autoPlay,
                positionMs = source.startPositionMs,
                lastError = null,
            )
        }
        prepareJob = scope.launch {
            val resolved = resolveCachedOrOriginal(source)
            if (resolved.isLocalFile) attemptedCacheFallback = true
            val ok = loadItemIntoPlayer(resolved)
            if (!ok) {
                if (!attemptedCacheFallback && fallbackViaDiskCache(source, autoPlay)) {
                    return@launch
                }
                mutableSnapshot.update {
                    it.copy(
                        phase = PlaybackPhase.Failed,
                        playWhenReady = false,
                        lastError = AudioEngineError(code = "source_load_failed"),
                    )
                }
                return@launch
            }
            applyVolume(desiredVolume)
            if (source.startPositionMs > 0L) {
                seekNative(source.startPositionMs)
            }
            if (autoPlay) {
                startNativePlayback()
            } else {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false, lastError = null) }
            }
        }
    }

    override fun play() {
        if (released || !frameworksReady || avPlayer == MemorySegment.NULL) return
        startNativePlayback()
    }

    private fun startNativePlayback() {
        runCatching {
            MacObjC.sendVoid(avPlayer, "play")
            if (desiredSpeed != 1f) {
                MacObjC.sendVoidFloat(avPlayer, "setRate:", desiredSpeed)
            }
        }
        mutableSnapshot.update {
            it.copy(
                phase = if (it.phase == PlaybackPhase.Preparing) PlaybackPhase.Buffering else PlaybackPhase.Playing,
                playWhenReady = true,
                lastError = null,
            )
        }
        startPositionTicker()
    }

    override fun pause() {
        pollJob?.cancel()
        if (released || !frameworksReady || avPlayer == MemorySegment.NULL) {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
            return
        }
        runCatching {
            MacObjC.sendVoid(avPlayer, "pause")
        }
        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
    }

    override fun stop() {
        prepareJob?.cancel()
        pollJob?.cancel()
        cacheJob?.cancel()
        cacheJob = null
        cacheJobKey = null
        activeSource = null
        if (!released && frameworksReady && avPlayer != MemorySegment.NULL) {
            runCatching {
                MacObjC.sendVoid(avPlayer, "pause")
                MacObjC.sendVoid(avPlayer, "replaceCurrentItemWithPlayerItem:", MemorySegment.NULL)
            }
        }
        mutableSnapshot.update {
            AudioEngineSnapshot(
                phase = PlaybackPhase.Idle,
                playWhenReady = false,
                speed = desiredSpeed,
                volume = desiredVolume,
            )
        }
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        if (!released && frameworksReady && avPlayer != MemorySegment.NULL) {
            seekNative(clamped)
        }
        mutableSnapshot.update { it.copy(positionMs = clamped) }
    }

    override fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        desiredSpeed = clamped
        if (!released && frameworksReady && avPlayer != MemorySegment.NULL && mutableSnapshot.value.playWhenReady) {
            runCatching {
                MacObjC.sendVoidFloat(avPlayer, "setRate:", clamped)
            }
        }
        mutableSnapshot.update { it.copy(speed = clamped) }
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        desiredVolume = clamped
        applyVolume(clamped)
        mutableSnapshot.update { it.copy(volume = clamped) }
    }

    override fun updateSessionMetadata(metadata: PlatformMediaSessionMetadata?) {
        mediaBridge.updateNowPlaying(metadata)
    }

    override fun release() {
        if (released) return
        released = true
        prepareJob?.cancel()
        pollJob?.cancel()
        cacheJob?.cancel()
        cacheJob = null
        cacheJobKey = null
        if (frameworksReady && avPlayer != MemorySegment.NULL) {
            runCatching {
                MacObjC.sendVoid(avPlayer, "pause")
                MacObjC.sendVoid(avPlayer, "replaceCurrentItemWithPlayerItem:", MemorySegment.NULL)
            }
            MacObjC.release(avPlayer)
            avPlayer = MemorySegment.NULL
        }
        mediaBridge.clear()
        scope.cancel()
    }

    private suspend fun resolveCachedOrOriginal(source: AudioSourceSpec): AudioSourceSpec {
        if (source.isLocalFile) {
            cacheJob?.cancel()
            cacheJob = null
            cacheJobKey = null
            return source
        }
        val key = source.cacheKey ?: return source
        val cache = cacheFor(source.cacheBucket)
        val cachedPath = runCatching { cache.cachedFilePath(key) }.getOrNull()
        if (cachedPath != null) {
            if (cacheJobKey != key) {
                cacheJob?.cancel()
                cacheJob = null
                cacheJobKey = null
            }
            return source.copy(uri = cachedPath, isLocalFile = true)
        }
        // Track one active background Range caching job so rapid skipping cancels stale downloads.
        if (cacheJob?.isActive != true || cacheJobKey != key) {
            cacheJob?.cancel()
            cacheJobKey = key
            cacheJob = scope.launch {
                runCatching {
                    cache.fetchToCache(key = key, url = source.uri, headers = source.headers)
                }
            }
        }
        return source
    }

    private suspend fun fallbackViaDiskCache(source: AudioSourceSpec, autoPlay: Boolean): Boolean {
        attemptedCacheFallback = true
        if (source.isLocalFile) return false
        val cache = cacheFor(source.cacheBucket)
        val cacheKey = source.cacheKey ?: "direct:${source.uri}"
        val fetched = runCatching {
            cache.fetchToCache(key = cacheKey, url = source.uri, headers = source.headers)
        }.getOrNull() ?: return false
        if (!fetched.complete || fetched.bytesWritten <= 0L) return false
        val localSpec = source.copy(uri = fetched.filePath, isLocalFile = true)
        val loaded = loadItemIntoPlayer(localSpec)
        if (!loaded) return false
        applyVolume(desiredVolume)
        if (source.startPositionMs > 0L) {
            seekNative(source.startPositionMs)
        }
        if (autoPlay) {
            startNativePlayback()
        } else {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false, lastError = null) }
        }
        return true
    }

    private fun createPlayer(): MemorySegment {
        val cls = MacObjC.getClass("AVPlayer")
        if (cls == MemorySegment.NULL) return MemorySegment.NULL
        return runCatching {
            val allocated = MacObjC.sendPtr(cls, "alloc")
            if (allocated == MemorySegment.NULL) return@runCatching MemorySegment.NULL
            MacObjC.sendPtr(allocated, "init")
        }.getOrDefault(MemorySegment.NULL)
    }

    private fun loadItemIntoPlayer(source: AudioSourceSpec): Boolean = runCatching {
        val nsUrl = MacObjC.nsUrl(source.uri, source.isLocalFile)
        if (nsUrl == MemorySegment.NULL) return@runCatching false

        val avAssetCls = MacObjC.getClass("AVURLAsset")
        val options = if (source.isLocalFile) MemorySegment.NULL else buildHttpHeadersOptions(source.headers)
        val asset = MacObjC.sendPtr(avAssetCls, "URLAssetWithURL:options:", nsUrl, options)
        if (asset == MemorySegment.NULL) return@runCatching false

        val itemCls = MacObjC.getClass("AVPlayerItem")
        val item = MacObjC.sendPtr(itemCls, "playerItemWithAsset:", asset)
        if (item == MemorySegment.NULL) return@runCatching false

        MacObjC.sendVoid(avPlayer, "replaceCurrentItemWithPlayerItem:", item)
        true
    }.getOrDefault(false)

    private fun buildHttpHeadersOptions(headers: Map<String, String>): MemorySegment {
        if (headers.isEmpty()) return MemorySegment.NULL
        val dictCls = MacObjC.getClass("NSMutableDictionary")
        val headerDict = MacObjC.sendPtr(dictCls, "dictionary")
        val optsDict = MacObjC.sendPtr(dictCls, "dictionary")
        if (headerDict == MemorySegment.NULL || optsDict == MemorySegment.NULL) return MemorySegment.NULL
        for ((k, v) in headers) {
            MacObjC.sendVoid(headerDict, "setObject:forKey:", MacObjC.nsString(v), MacObjC.nsString(k))
        }
        MacObjC.sendVoid(
            optsDict,
            "setObject:forKey:",
            headerDict,
            MacObjC.nsString("AVURLAssetHTTPHeaderFieldsKey"),
        )
        return optsDict
    }

    private fun applyVolume(volume: Float) {
        if (released || !frameworksReady || avPlayer == MemorySegment.NULL) return
        runCatching {
            MacObjC.sendVoidFloat(avPlayer, "setVolume:", volume)
        }
    }

    private fun seekNative(positionMs: Long) {
        runCatching {
            MacObjC.seekCmTimeSeconds(avPlayer, "seekToTime:", positionMs / 1000.0)
        }
    }

    private fun startPositionTicker() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && !released && mutableSnapshot.value.playWhenReady) {
                val itemStatus = readCurrentItemStatus()
                if (itemStatus == AvPlayerItemStatusFailed) {
                    val errDesc = readCurrentItemErrorDescription()
                    val fallbackSource = activeSource
                    if (!attemptedCacheFallback && fallbackSource != null) {
                        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, lastError = null) }
                        if (fallbackViaDiskCache(fallbackSource, autoPlay = true)) {
                            return@launch
                        }
                    }
                    mutableSnapshot.update {
                        it.copy(
                            phase = PlaybackPhase.Failed,
                            playWhenReady = false,
                            lastError = AudioEngineError(code = "playback_failed", message = errDesc),
                        )
                    }
                    return@launch
                }

                val posMs = readCurrentTimeMs()
                val durMs = readDurationMs()
                val timeControl = readTimeControlStatus()
                val rate = readNativeRate()
                val ended = itemStatus == AvPlayerItemStatusReady &&
                    durMs > 0L &&
                    posMs >= durMs - 400L &&
                    rate == 0f &&
                    timeControl == AvPlayerTimeControlPaused

                if (itemStatus == AvPlayerItemStatusReady && rate > 0f && desiredSpeed != 1f && kotlin.math.abs(rate - desiredSpeed) > 0.05f) {
                    runCatching { MacObjC.sendVoidFloat(avPlayer, "setRate:", desiredSpeed) }
                }

                val nextPhase = when {
                    ended -> PlaybackPhase.Ended
                    itemStatus == AvPlayerItemStatusUnknown || timeControl == AvPlayerTimeControlWaiting ->
                        PlaybackPhase.Buffering
                    timeControl == AvPlayerTimeControlPlaying || rate > 0f -> PlaybackPhase.Playing
                    else -> mutableSnapshot.value.phase
                }

                mutableSnapshot.update { cur ->
                    cur.copy(
                        positionMs = posMs.coerceAtLeast(0L),
                        durationMs = if (durMs > 0L) durMs else cur.durationMs,
                        phase = nextPhase,
                        playWhenReady = if (ended) false else cur.playWhenReady,
                        lastError = if (nextPhase == PlaybackPhase.Playing) null else cur.lastError,
                    )
                }
                if (ended) return@launch
                delay(250L)
            }
        }
    }

    private fun readCurrentItem(): MemorySegment = runCatching {
        MacObjC.sendPtr(avPlayer, "currentItem")
    }.getOrDefault(MemorySegment.NULL)

    private fun readCurrentItemStatus(): Long = runCatching {
        val item = readCurrentItem()
        if (item == MemorySegment.NULL) AvPlayerItemStatusUnknown else MacObjC.sendLong(item, "status")
    }.getOrDefault(AvPlayerItemStatusUnknown)

    private fun readCurrentItemErrorDescription(): String? = runCatching {
        val item = readCurrentItem()
        if (item == MemorySegment.NULL) return@runCatching null
        val err = MacObjC.sendPtr(item, "error")
        if (err == MemorySegment.NULL) return@runCatching null
        val desc = MacObjC.sendPtr(err, "localizedDescription")
        MacObjC.nsStringToKotlin(desc)
    }.getOrNull()

    private fun readTimeControlStatus(): Long = runCatching {
        MacObjC.sendLong(avPlayer, "timeControlStatus")
    }.getOrDefault(AvPlayerTimeControlPaused)

    private fun readNativeRate(): Float = runCatching {
        MacObjC.sendFloat(avPlayer, "rate")
    }.getOrDefault(0f)

    private fun readCurrentTimeMs(): Long = runCatching {
        val seconds = MacObjC.sendCmTimeSeconds(avPlayer, "currentTime") ?: return@runCatching mutableSnapshot.value.positionMs
        if (seconds.isFinite() && seconds >= 0.0) (seconds * 1000.0).toLong() else 0L
    }.getOrDefault(mutableSnapshot.value.positionMs)

    private fun readDurationMs(): Long = runCatching {
        val item = readCurrentItem()
        if (item == MemorySegment.NULL) return@runCatching 0L
        val seconds = MacObjC.sendCmTimeSeconds(item, "duration") ?: return@runCatching mutableSnapshot.value.durationMs
        if (seconds.isFinite() && seconds > 0.0) (seconds * 1000.0).toLong() else 0L
    }.getOrDefault(mutableSnapshot.value.durationMs)

    private companion object {
        const val AvPlayerItemStatusUnknown = 0L
        const val AvPlayerItemStatusReady = 1L
        const val AvPlayerItemStatusFailed = 2L
        const val AvPlayerTimeControlPaused = 0L
        const val AvPlayerTimeControlWaiting = 1L
        const val AvPlayerTimeControlPlaying = 2L
    }
}

/**
 * Windows native audio engine backed by `listentime-win-media.dll` (built-in Windows 10/11 WinRT `MediaPlayer`,
 * zero external codec downloads) invoked through JDK Panama FFM. Remote streams with custom HTTP headers are
 * relayed through an on-demand loopback OkHttp Range proxy ([WinLoopbackHeaderProxy]).
 */
internal class WinNativeAudioEngine(
    private val episodeCache: MediaStreamCache,
    private val musicCache: MediaStreamCache,
    private val mediaBridge: DesktopSystemMediaBridge,
    private val scope: CoroutineScope,
    cacheDir: String?,
) : DesktopAudioEngine {
    private val mutableSnapshot = MutableStateFlow(AudioEngineSnapshot())
    override val snapshot: StateFlow<AudioEngineSnapshot> = mutableSnapshot.asStateFlow()

    private val arena: Arena = Arena.ofShared()
    private val dllLookup = run {
        val bundled = NativeBinaryLocator.resolveBundledOrExtractedBinary(
            baseName = "listentime-win-media.dll",
            cacheDir = cacheDir,
            executable = false,
        )
        val candidates = buildList {
            if (bundled != null) add(bundled.absolutePath)
            add("listentime-win-media.dll")
        }
        PanamaNative.loadLibrary(arena, candidates)
    }

    private val fnCreate: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_create", FunctionDescriptor.of(ValueLayout.ADDRESS))
    }
    private val fnDestroy: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
    }
    private val fnLoad: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(
            it,
            "lt_winmedia_load",
            FunctionDescriptor.ofVoid(
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.JAVA_INT,
                ValueLayout.JAVA_LONG,
                ValueLayout.JAVA_INT,
            ),
        )
    }
    private val fnPlay: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_play", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
    }
    private val fnPause: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_pause", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
    }
    private val fnStop: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_stop", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
    }
    private val fnSeekMs: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_seek_ms", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_LONG))
    }
    private val fnSetRate: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_set_rate", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE))
    }
    private val fnSetVolume: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(it, "lt_winmedia_set_volume", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE))
    }
    private val fnGetState: MethodHandle? = dllLookup?.let {
        PanamaNative.downcall(
            it,
            "lt_winmedia_get_state",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
        )
    }

    @Volatile
    private var handle: MemorySegment = MemorySegment.NULL

    @Volatile
    private var released = false

    private var activeSource: AudioSourceSpec? = null
    private var attemptedCacheFallback = false
    private var desiredSpeed = 1f
    private var desiredVolume = 1f
    private var prepareJob: Job? = null
    private var pollJob: Job? = null
    private var cacheJob: Job? = null
    private var cacheJobKey: String? = null
    private val headerProxy = WinLoopbackHeaderProxy(scope)

    init {
        val createFn = fnCreate
        if (createFn != null) {
            handle = runCatching { createFn.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
        }
    }

    private fun cacheFor(bucket: AudioCacheBucket): MediaStreamCache = when (bucket) {
        AudioCacheBucket.Episode -> episodeCache
        AudioCacheBucket.Music -> musicCache
    }

    override val backendKind: DesktopAudioBackendKind
        get() = if (handle != MemorySegment.NULL) DesktopAudioBackendKind.WinNative else DesktopAudioBackendKind.Unavailable

    override val isBackendReady: Boolean
        get() = handle != MemorySegment.NULL

    override fun prepare(source: AudioSourceSpec, autoPlay: Boolean) {
        if (released) return
        if (handle == MemorySegment.NULL) {
            mutableSnapshot.update {
                it.copy(
                    phase = PlaybackPhase.Failed,
                    playWhenReady = false,
                    lastError = AudioEngineError(code = "engine_unavailable"),
                )
            }
            return
        }
        prepareJob?.cancel()
        pollJob?.cancel()
        runCatching { fnStop?.invoke(handle) }
        activeSource = source
        attemptedCacheFallback = source.isLocalFile
        mutableSnapshot.update {
            it.copy(
                phase = PlaybackPhase.Preparing,
                playWhenReady = autoPlay,
                positionMs = source.startPositionMs,
                lastError = null,
            )
        }
        prepareJob = scope.launch {
            val resolved = resolveCachedOrOriginal(source)
            if (resolved.isLocalFile) attemptedCacheFallback = true
            val ok = loadNative(resolved, autoPlay)
            if (!ok) {
                if (!attemptedCacheFallback && fallbackViaDiskCache(source, autoPlay)) {
                    return@launch
                }
                mutableSnapshot.update {
                    it.copy(
                        phase = PlaybackPhase.Failed,
                        playWhenReady = false,
                        lastError = AudioEngineError(code = "source_load_failed"),
                    )
                }
                return@launch
            }
            runCatching { fnSetVolume?.invoke(handle, desiredVolume.toDouble()) }
            runCatching { fnSetRate?.invoke(handle, desiredSpeed.toDouble()) }
            if (autoPlay) {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, playWhenReady = true, lastError = null) }
                startPositionTicker()
            } else {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false, lastError = null) }
            }
        }
    }

    override fun play() {
        if (released || handle == MemorySegment.NULL) return
        runCatching { fnPlay?.invoke(handle) }
        runCatching { fnSetRate?.invoke(handle, desiredSpeed.toDouble()) }
        mutableSnapshot.update {
            it.copy(
                phase = if (it.phase == PlaybackPhase.Preparing) PlaybackPhase.Buffering else PlaybackPhase.Playing,
                playWhenReady = true,
                lastError = null,
            )
        }
        startPositionTicker()
    }

    override fun pause() {
        pollJob?.cancel()
        if (!released && handle != MemorySegment.NULL) {
            runCatching { fnPause?.invoke(handle) }
        }
        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
    }

    override fun stop() {
        prepareJob?.cancel()
        pollJob?.cancel()
        cacheJob?.cancel()
        cacheJob = null
        cacheJobKey = null
        activeSource = null
        if (!released && handle != MemorySegment.NULL) {
            runCatching { fnStop?.invoke(handle) }
        }
        mutableSnapshot.update {
            AudioEngineSnapshot(
                phase = PlaybackPhase.Idle,
                playWhenReady = false,
                speed = desiredSpeed,
                volume = desiredVolume,
            )
        }
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        if (!released && handle != MemorySegment.NULL) {
            runCatching { fnSeekMs?.invoke(handle, clamped) }
        }
        mutableSnapshot.update { it.copy(positionMs = clamped) }
    }

    override fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        desiredSpeed = clamped
        if (!released && handle != MemorySegment.NULL) {
            runCatching { fnSetRate?.invoke(handle, clamped.toDouble()) }
        }
        mutableSnapshot.update { it.copy(speed = clamped) }
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        desiredVolume = clamped
        if (!released && handle != MemorySegment.NULL) {
            runCatching { fnSetVolume?.invoke(handle, clamped.toDouble()) }
        }
        mutableSnapshot.update { it.copy(volume = clamped) }
    }

    override fun updateSessionMetadata(metadata: PlatformMediaSessionMetadata?) {
        mediaBridge.updateNowPlaying(metadata)
    }

    override fun release() {
        if (released) return
        released = true
        prepareJob?.cancel()
        pollJob?.cancel()
        cacheJob?.cancel()
        cacheJob = null
        cacheJobKey = null
        if (handle != MemorySegment.NULL) {
            runCatching { fnDestroy?.invoke(handle) }
            handle = MemorySegment.NULL
        }
        headerProxy.close()
        runCatching { arena.close() }
        mediaBridge.clear()
        scope.cancel()
    }

    private fun loadNative(source: AudioSourceSpec, autoPlay: Boolean): Boolean {
        val loadFn = fnLoad ?: return false
        if (handle == MemorySegment.NULL) return false
        val effectiveUri = if (!source.isLocalFile && source.headers.isNotEmpty()) {
            headerProxy.register(source.uri, source.headers)
        } else {
            source.uri
        }
        return runCatching {
            Arena.ofConfined().use { local ->
                loadFn.invoke(
                    handle,
                    local.allocateFrom(effectiveUri),
                    if (source.isLocalFile) 1 else 0,
                    source.startPositionMs.coerceAtLeast(0L),
                    if (autoPlay) 1 else 0,
                )
            }
            true
        }.getOrDefault(false)
    }

    private suspend fun resolveCachedOrOriginal(source: AudioSourceSpec): AudioSourceSpec {
        if (source.isLocalFile) {
            cacheJob?.cancel()
            cacheJob = null
            cacheJobKey = null
            return source
        }
        val key = source.cacheKey ?: return source
        val cache = cacheFor(source.cacheBucket)
        val cachedPath = runCatching { cache.cachedFilePath(key) }.getOrNull()
        if (cachedPath != null) {
            if (cacheJobKey != key) {
                cacheJob?.cancel()
                cacheJob = null
                cacheJobKey = null
            }
            return source.copy(uri = cachedPath, isLocalFile = true)
        }
        if (cacheJob?.isActive != true || cacheJobKey != key) {
            cacheJob?.cancel()
            cacheJobKey = key
            cacheJob = scope.launch {
                runCatching {
                    cache.fetchToCache(key = key, url = source.uri, headers = source.headers)
                }
            }
        }
        return source
    }

    private suspend fun fallbackViaDiskCache(source: AudioSourceSpec, autoPlay: Boolean): Boolean {
        attemptedCacheFallback = true
        if (source.isLocalFile) return false
        val cache = cacheFor(source.cacheBucket)
        val cacheKey = source.cacheKey ?: "direct:${source.uri}"
        val fetched = runCatching {
            cache.fetchToCache(key = cacheKey, url = source.uri, headers = source.headers)
        }.getOrNull() ?: return false
        if (!fetched.complete || fetched.bytesWritten <= 0L) return false
        val localSpec = source.copy(uri = fetched.filePath, isLocalFile = true)
        if (!loadNative(localSpec, autoPlay)) return false
        runCatching { fnSetVolume?.invoke(handle, desiredVolume.toDouble()) }
        runCatching { fnSetRate?.invoke(handle, desiredSpeed.toDouble()) }
        if (autoPlay) {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, playWhenReady = true, lastError = null) }
            startPositionTicker()
        } else {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false, lastError = null) }
        }
        return true
    }

    private fun startPositionTicker() {
        pollJob?.cancel()
        pollJob = scope.launch {
            val stateFn = fnGetState ?: return@launch
            while (isActive && !released && mutableSnapshot.value.playWhenReady) {
                var nativePhase = PhaseBuffering
                var posMs = 0L
                var durMs = 0L
                runCatching {
                    Arena.ofConfined().use { local ->
                        val outPos = local.allocate(ValueLayout.JAVA_LONG)
                        val outDur = local.allocate(ValueLayout.JAVA_LONG)
                        nativePhase = stateFn.invoke(handle, outPos, outDur) as Int
                        posMs = outPos.get(ValueLayout.JAVA_LONG, 0L)
                        durMs = outDur.get(ValueLayout.JAVA_LONG, 0L)
                    }
                }
                if (nativePhase == PhaseFailed) {
                    val fallbackSource = activeSource
                    if (!attemptedCacheFallback && fallbackSource != null) {
                        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, lastError = null) }
                        if (fallbackViaDiskCache(fallbackSource, autoPlay = true)) {
                            return@launch
                        }
                    }
                    mutableSnapshot.update {
                        it.copy(
                            phase = PlaybackPhase.Failed,
                            playWhenReady = false,
                            lastError = AudioEngineError(code = "playback_failed"),
                        )
                    }
                    return@launch
                }
                val ended = nativePhase == PhaseEnded
                val nextPhase = when (nativePhase) {
                    PhaseEnded -> PlaybackPhase.Ended
                    PhasePlaying -> PlaybackPhase.Playing
                    PhasePreparing -> PlaybackPhase.Preparing
                    PhaseBuffering -> PlaybackPhase.Buffering
                    else -> mutableSnapshot.value.phase
                }
                mutableSnapshot.update { cur ->
                    cur.copy(
                        positionMs = posMs.coerceAtLeast(0L),
                        durationMs = if (durMs > 0L) durMs else cur.durationMs,
                        phase = nextPhase,
                        playWhenReady = if (ended) false else cur.playWhenReady,
                        lastError = if (nextPhase == PlaybackPhase.Playing) null else cur.lastError,
                    )
                }
                if (ended) return@launch
                delay(250L)
            }
        }
    }

    private companion object {
        const val PhasePreparing = 0
        const val PhaseBuffering = 1
        const val PhasePlaying = 2
        const val PhaseEnded = 4
        const val PhaseFailed = 5
    }
}

/**
 * Lazy loopback HTTP Range proxy used solely on Windows when a remote audio source carries custom HTTP headers
 * (e.g. `Referer`, `Cookie`, `User-Agent`). Binds `127.0.0.1:<ephemeral>` only on demand and keeps up to 4 recent
 * random tokens so concurrent Media Foundation probes never collide.
 */
private class WinLoopbackHeaderProxy(
    private val scope: CoroutineScope,
) {
    private data class ProxyEntry(
        val url: String,
        val headers: Map<String, String>,
    )

    private val lock = Any()
    private val entries = LinkedHashMap<String, ProxyEntry>(8, 0.75f, false)
    private val random = SecureRandom()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var httpClient: OkHttpClient? = null

    @Volatile
    private var closed = false

    fun register(url: String, headers: Map<String, String>): String {
        val ss = ensureStarted()
        val tokenBytes = ByteArray(16)
        random.nextBytes(tokenBytes)
        val token = buildString(32) {
            for (b in tokenBytes) {
                append(HexChars[(b.toInt() ushr 4) and 0x0F])
                append(HexChars[b.toInt() and 0x0F])
            }
        }
        val ext = inferAudioExtension(url)
        synchronized(lock) {
            entries[token] = ProxyEntry(url = url, headers = headers.toMap())
            while (entries.size > MaxEntries) {
                val it = entries.entries.iterator()
                if (it.hasNext()) {
                    it.next()
                    it.remove()
                } else {
                    break
                }
            }
        }
        return "http://127.0.0.1:${ss.localPort}/stream/$token$ext"
    }

    fun close() {
        val ss: ServerSocket?
        val client: OkHttpClient?
        synchronized(lock) {
            closed = true
            entries.clear()
            ss = serverSocket
            serverSocket = null
            client = httpClient
            httpClient = null
        }
        runCatching { ss?.close() }
        runCatching { client?.dispatcher?.executorService?.shutdown() }
        runCatching { client?.connectionPool?.evictAll() }
    }

    private fun ensureStarted(): ServerSocket {
        serverSocket?.let { if (!it.isClosed) return it }
        return synchronized(lock) {
            check(!closed) { "WinLoopbackHeaderProxy is closed" }
            serverSocket?.let { if (!it.isClosed) return@synchronized it }
            val ss = ServerSocket(0, 16, InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)))
            if (httpClient == null) {
                httpClient = OkHttpClient.Builder()
                    .followRedirects(true)
                    .followSslRedirects(true)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .build()
            }
            serverSocket = ss
            Thread({ acceptLoop(ss) }, "win-audio-header-proxy").apply {
                isDaemon = true
                start()
            }
            ss
        }
    }

    private fun acceptLoop(ss: ServerSocket) {
        while (!closed && !ss.isClosed) {
            val sock = try {
                ss.accept()
            } catch (_: IOException) {
                break
            }
            scope.launch(Dispatchers.IO) {
                handleClient(sock)
            }
        }
    }

    private fun handleClient(sock: Socket) {
        sock.use { clientSock ->
            try {
                clientSock.soTimeout = 15_000
                val input = clientSock.getInputStream()
                val out = clientSock.getOutputStream()
                val requestLine = readAsciiLine(input) ?: return
                val parts = requestLine.split(' ')
                if (parts.size < 2) return
                val method = parts[0].uppercase()
                val rawPath = parts[1]
                if (method != "GET" && method != "HEAD") {
                    writeSimpleError(out, 405, "Method Not Allowed")
                    return
                }
                var rangeHeader: String? = null
                var ifRangeHeader: String? = null
                var headerCount = 0
                while (headerCount++ < 64) {
                    val line = readAsciiLine(input) ?: break
                    if (line.isEmpty()) break
                    val colon = line.indexOf(':')
                    if (colon <= 0) continue
                    val name = line.substring(0, colon).trim()
                    val value = line.substring(colon + 1).trim()
                    when {
                        name.equals("Range", ignoreCase = true) -> rangeHeader = value
                        name.equals("If-Range", ignoreCase = true) -> ifRangeHeader = value
                    }
                }

                val pathOnly = rawPath.substringBefore('?').substringBefore('#')
                if (!pathOnly.startsWith(StreamPrefix)) {
                    writeSimpleError(out, 404, "Not Found")
                    return
                }
                val token = pathOnly.removePrefix(StreamPrefix).substringBefore('.')
                val entry = synchronized(lock) { entries[token] }
                val client = synchronized(lock) { httpClient }
                if (entry == null || client == null) {
                    writeSimpleError(out, 404, "Not Found")
                    return
                }

                val reqBuilder = Request.Builder().url(entry.url)
                var hasAcceptEncoding = false
                for ((k, v) in entry.headers) {
                    if (k.isBlank()) continue
                    if (k.equals("Accept-Encoding", ignoreCase = true)) hasAcceptEncoding = true
                    reqBuilder.header(k, v)
                }
                if (!hasAcceptEncoding) {
                    reqBuilder.header("Accept-Encoding", "identity")
                }
                if (!rangeHeader.isNullOrBlank()) {
                    reqBuilder.header("Range", rangeHeader)
                }
                if (!ifRangeHeader.isNullOrBlank()) {
                    reqBuilder.header("If-Range", ifRangeHeader)
                }
                if (method == "HEAD") reqBuilder.head() else reqBuilder.get()

                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val rawContentType = resp.header("Content-Type").orEmpty()
                    val contentLength = resp.header("Content-Length")
                    val contentRange = resp.header("Content-Range")
                    val acceptRanges = resp.header("Accept-Ranges") ?: "bytes"
                    val isZeroOrFullRange = rangeHeader.isNullOrBlank() || rangeHeader.trim().startsWith("bytes=0-")
                    val shouldSniff = method == "GET" &&
                        resp.code in 200..299 &&
                        isZeroOrFullRange &&
                        (
                            rawContentType.isBlank() ||
                                rawContentType.contains("octet-stream", ignoreCase = true) ||
                                rawContentType.startsWith("text/", ignoreCase = true)
                            )

                    val bodyStream: InputStream?
                    val resolvedContentType: String
                    if (shouldSniff) {
                        val bis = BufferedInputStream(resp.body.byteStream(), 16)
                        bis.mark(16)
                        val magic = ByteArray(12)
                        var nRead = 0
                        while (nRead < magic.size) {
                            val n = bis.read(magic, nRead, magic.size - nRead)
                            if (n <= 0) break
                            nRead += n
                        }
                        bis.reset()
                        resolvedContentType = sniffAudioMime(magic, nRead)
                            ?: mimeFromExtension(inferAudioExtension(entry.url))
                            ?: rawContentType.ifBlank { "audio/mpeg" }
                        bodyStream = bis
                    } else {
                        resolvedContentType = rawContentType.ifBlank {
                            mimeFromExtension(inferAudioExtension(entry.url)) ?: "audio/mpeg"
                        }
                        bodyStream = if (method == "GET") resp.body.byteStream() else null
                    }

                    val responseHeader = buildString {
                        append("HTTP/1.1 ").append(resp.code).append(' ').append(reasonFor(resp.code)).append("\r\n")
                        append("Content-Type: ").append(resolvedContentType).append("\r\n")
                        if (!contentLength.isNullOrBlank()) {
                            append("Content-Length: ").append(contentLength).append("\r\n")
                        }
                        if (!contentRange.isNullOrBlank()) {
                            append("Content-Range: ").append(contentRange).append("\r\n")
                        }
                        append("Accept-Ranges: ").append(acceptRanges).append("\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    out.write(responseHeader.toByteArray(Charsets.ISO_8859_1))
                    out.flush()

                    if (bodyStream != null) {
                        val buf = ByteArray(32 * 1024)
                        while (!closed) {
                            val n = bodyStream.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                        }
                        out.flush()
                    }
                }
            } catch (_: IOException) {
                // Media Foundation frequently closes initial range probe connections early.
            } catch (_: Throwable) {
                // Best-effort loopback relay.
            }
        }
    }

    private fun readAsciiLine(input: InputStream): String? {
        val sb = StringBuilder(128)
        while (sb.length < MaxLineLength) {
            val b = input.read()
            if (b < 0) {
                return if (sb.isEmpty()) null else sb.toString()
            }
            if (b == '\n'.code) {
                if (sb.isNotEmpty() && sb[sb.length - 1] == '\r') {
                    sb.setLength(sb.length - 1)
                }
                return sb.toString()
            }
            sb.append(b.toChar())
        }
        return sb.toString()
    }

    private fun writeSimpleError(out: java.io.OutputStream, code: Int, reason: String) {
        val msg = "HTTP/1.1 $code $reason\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
        out.write(msg.toByteArray(Charsets.ISO_8859_1))
        out.flush()
    }

    private fun inferAudioExtension(url: String): String {
        val lower = url.substringBefore('?').substringBefore('#').lowercase()
        return SupportedExtensions.firstOrNull { lower.endsWith(it) }.orEmpty()
    }

    private fun mimeFromExtension(ext: String): String? = when (ext) {
        ".m4a", ".mp4", ".m4b" -> "audio/mp4"
        ".aac" -> "audio/aac"
        ".mp3" -> "audio/mpeg"
        ".flac" -> "audio/flac"
        ".ogg", ".opus" -> "audio/ogg"
        ".wav" -> "audio/wav"
        else -> null
    }

    private fun sniffAudioMime(b: ByteArray, len: Int): String? = when {
        len >= 3 && b[0] == 'I'.code.toByte() && b[1] == 'D'.code.toByte() && b[2] == '3'.code.toByte() -> "audio/mpeg"
        len >= 2 && (b[0].toInt() and 0xFF) == 0xFF && (b[1].toInt() and 0xE0) == 0xE0 -> "audio/mpeg"
        len >= 8 && b[4] == 'f'.code.toByte() && b[5] == 't'.code.toByte() && b[6] == 'y'.code.toByte() && b[7] == 'p'.code.toByte() -> "audio/mp4"
        len >= 4 && b[0] == 'f'.code.toByte() && b[1] == 'L'.code.toByte() && b[2] == 'a'.code.toByte() && b[3] == 'C'.code.toByte() -> "audio/flac"
        len >= 4 && b[0] == 'O'.code.toByte() && b[1] == 'g'.code.toByte() && b[2] == 'g'.code.toByte() && b[3] == 'S'.code.toByte() -> "audio/ogg"
        len >= 12 &&
            b[0] == 'R'.code.toByte() && b[1] == 'I'.code.toByte() && b[2] == 'F'.code.toByte() && b[3] == 'F'.code.toByte() &&
            b[8] == 'W'.code.toByte() && b[9] == 'A'.code.toByte() && b[10] == 'V'.code.toByte() && b[11] == 'E'.code.toByte() -> "audio/wav"
        else -> null
    }

    private fun reasonFor(code: Int): String = when (code) {
        200 -> "OK"
        206 -> "Partial Content"
        304 -> "Not Modified"
        400 -> "Bad Request"
        403 -> "Forbidden"
        404 -> "Not Found"
        416 -> "Range Not Satisfiable"
        else -> "Status"
    }

    private companion object {
        const val StreamPrefix = "/stream/"
        const val MaxEntries = 4
        const val MaxLineLength = 16 * 1024
        val HexChars = "0123456789abcdef".toCharArray()
        val SupportedExtensions = listOf(".m4a", ".mp4", ".m4b", ".mp3", ".flac", ".aac", ".ogg", ".opus", ".wav")
    }
}

/**
 * Windows & Linux native `libmpv` audio engine invoked via JDK Panama FFM (`libmpv-2.dll` / `libmpv.so.2`).
 * Uses `keep-open=yes`, safe `mpv_command` arrays, clean per-track header reset via `change-list`,
 * `paused-for-cache` buffering state (so Ximalaya `UsageLedger` never bills buffering), and `mpv_wait_event`
 * error/EOF handling with [MediaStreamCache] disk fallback.
 */
internal class LibmpvAudioEngine(
    private val episodeCache: MediaStreamCache,
    private val musicCache: MediaStreamCache,
    private val mediaBridge: DesktopSystemMediaBridge,
    private val scope: CoroutineScope,
) : DesktopAudioEngine {
    private val mutableSnapshot = MutableStateFlow(AudioEngineSnapshot())
    override val snapshot: StateFlow<AudioEngineSnapshot> = mutableSnapshot.asStateFlow()

    private val arena: Arena = Arena.ofShared()
    private val mpvLookup = PanamaNative.loadLibrary(
        arena,
        buildList {
            val fileNames = when (DesktopOs.current) {
                DesktopOs.Windows -> listOf("libmpv-2.dll", "mpv-2.dll", "libmpv-1.dll")
                else -> listOf("libmpv.so.2", "libmpv.so.1", "libmpv.so")
            }
            for (dir in NativeBinaryLocator.appSearchDirectories()) {
                for (name in fileNames) {
                    val f = File(dir, name)
                    if (f.isFile) add(f.absolutePath)
                }
            }
            addAll(fileNames)
            if (DesktopOs.current == DesktopOs.Linux) {
                add("/usr/lib/x86_64-linux-gnu/libmpv.so.2")
                add("/usr/lib/aarch64-linux-gnu/libmpv.so.2")
                add("/usr/lib/libmpv.so.2")
            }
        },
    )

    private val mpvCreate: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(it, "mpv_create", FunctionDescriptor.of(ValueLayout.ADDRESS))
    }
    private val mpvInit: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(it, "mpv_initialize", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS))
    }
    private val mpvSetOptionString: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(
            it,
            "mpv_set_option_string",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
        )
    }
    private val mpvSetPropertyString: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(
            it,
            "mpv_set_property_string",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
        )
    }
    private val mpvCommand: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(
            it,
            "mpv_command",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
        )
    }
    private val mpvWaitEvent: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(
            it,
            "mpv_wait_event",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_DOUBLE),
        )
    }
    private val mpvGetProperty: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(
            it,
            "mpv_get_property",
            FunctionDescriptor.of(
                ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS,
            ),
        )
    }
    private val mpvTerminateDestroy: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(it, "mpv_terminate_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
    }

    @Volatile
    private var handle: MemorySegment = MemorySegment.NULL

    @Volatile
    private var released = false

    @Volatile
    private var loadGeneration = 0L

    private var activeSource: AudioSourceSpec? = null
    private var attemptedCacheFallback = false
    private var desiredSpeed = 1f
    private var desiredVolume = 1f
    private var prepareJob: Job? = null
    private var pollJob: Job? = null
    private var cacheJob: Job? = null
    private var cacheJobKey: String? = null
    private val headerProxy = WinLoopbackHeaderProxy(scope)

    init {
        val createFn = mpvCreate
        val initFn = mpvInit
        if (createFn != null && initFn != null) {
            val ctx = runCatching { createFn.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            if (ctx != MemorySegment.NULL) {
                setOption(ctx, "video", "no")
                setOption(ctx, "keep-open", "yes")
                setOption(ctx, "audio-pitch-correction", "yes")
                setOption(ctx, "terminal", "no")
                val rc = runCatching { initFn.invoke(ctx) as Int }.getOrDefault(-1)
                if (rc == 0) {
                    handle = ctx
                } else {
                    runCatching { mpvTerminateDestroy?.invoke(ctx) }
                }
            }
        }
    }

    private fun cacheFor(bucket: AudioCacheBucket): MediaStreamCache = when (bucket) {
        AudioCacheBucket.Episode -> episodeCache
        AudioCacheBucket.Music -> musicCache
    }

    override val backendKind: DesktopAudioBackendKind
        get() = if (handle != MemorySegment.NULL) DesktopAudioBackendKind.Libmpv else DesktopAudioBackendKind.Unavailable

    override val isBackendReady: Boolean
        get() = handle != MemorySegment.NULL

    override fun prepare(source: AudioSourceSpec, autoPlay: Boolean) {
        if (released) return
        if (handle == MemorySegment.NULL) {
            mutableSnapshot.update {
                it.copy(
                    phase = PlaybackPhase.Failed,
                    playWhenReady = false,
                    lastError = AudioEngineError(code = "engine_unavailable"),
                )
            }
            return
        }
        prepareJob?.cancel()
        pollJob?.cancel()
        val myGen = ++loadGeneration
        activeSource = source
        attemptedCacheFallback = source.isLocalFile
        // Immediately silence the previous item before async cache lookup begins.
        command("stop")
        drainEvents(ignoreErrors = true)
        mutableSnapshot.update {
            it.copy(
                phase = PlaybackPhase.Preparing,
                playWhenReady = autoPlay,
                positionMs = source.startPositionMs,
                lastError = null,
            )
        }
        prepareJob = scope.launch {
            val resolved = resolveCachedOrOriginal(source)
            if (myGen != loadGeneration || released) return@launch
            if (resolved.isLocalFile) attemptedCacheFallback = true
            val ok = loadMpvSource(resolved, autoPlay)
            if (!ok) {
                if (!attemptedCacheFallback && fallbackViaDiskCache(source, autoPlay, myGen)) {
                    return@launch
                }
                if (myGen == loadGeneration) {
                    mutableSnapshot.update {
                        it.copy(
                            phase = PlaybackPhase.Failed,
                            playWhenReady = false,
                            lastError = AudioEngineError(code = "source_load_failed"),
                        )
                    }
                }
                return@launch
            }
            if (autoPlay) {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, playWhenReady = true, lastError = null) }
                startPositionTicker(myGen)
            } else {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false, lastError = null) }
            }
        }
    }

    private fun loadMpvSource(resolved: AudioSourceSpec, autoPlay: Boolean): Boolean {
        // Always reset per-track headers so User-Agent, Referer, and Cookies never bleed or split on commas.
        command("change-list", "http-header-fields", "clr", "")
        var customUserAgent = ""
        var customReferer = ""
        if (!resolved.isLocalFile && resolved.headers.isNotEmpty()) {
            for ((k, v) in resolved.headers) {
                when {
                    k.equals("User-Agent", ignoreCase = true) -> customUserAgent = v
                    k.equals("Referer", ignoreCase = true) -> customReferer = v
                    else -> command("change-list", "http-header-fields", "append", "$k: $v")
                }
            }
        }
        setPropertyString("user-agent", customUserAgent)
        setPropertyString("referrer", customReferer)
        setPropertyString("start", if (resolved.startPositionMs > 0L) "+${resolved.startPositionMs / 1000.0}" else "none")
        setPropertyString("pause", if (autoPlay) "no" else "yes")
        drainEvents(ignoreErrors = true)
        val rc = command("loadfile", resolved.uri, "replace")
        if (rc != 0) return false
        setPropertyString("speed", desiredSpeed.toString())
        setPropertyString("volume", (desiredVolume * 100f).toString())
        return true
    }

    override fun play() {
        if (released || handle == MemorySegment.NULL) return
        setPropertyString("pause", "no")
        mutableSnapshot.update {
            it.copy(
                phase = if (it.phase == PlaybackPhase.Preparing) PlaybackPhase.Buffering else PlaybackPhase.Playing,
                playWhenReady = true,
                lastError = null,
            )
        }
        startPositionTicker(loadGeneration)
    }

    override fun pause() {
        pollJob?.cancel()
        if (!released && handle != MemorySegment.NULL) {
            setPropertyString("pause", "yes")
        }
        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
    }

    override fun stop() {
        prepareJob?.cancel()
        pollJob?.cancel()
        cacheJob?.cancel()
        cacheJob = null
        cacheJobKey = null
        loadGeneration++
        activeSource = null
        if (!released && handle != MemorySegment.NULL) {
            command("stop")
            drainEvents(ignoreErrors = true)
        }
        mutableSnapshot.update {
            AudioEngineSnapshot(
                phase = PlaybackPhase.Idle,
                playWhenReady = false,
                speed = desiredSpeed,
                volume = desiredVolume,
            )
        }
    }

    override fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        if (!released && handle != MemorySegment.NULL) {
            command("seek", (clamped / 1000.0).toString(), "absolute")
        }
        mutableSnapshot.update { it.copy(positionMs = clamped) }
    }

    override fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 3.0f)
        desiredSpeed = clamped
        if (!released && handle != MemorySegment.NULL) {
            setPropertyString("speed", clamped.toString())
        }
        mutableSnapshot.update { it.copy(speed = clamped) }
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        desiredVolume = clamped
        if (!released && handle != MemorySegment.NULL) {
            setPropertyString("volume", (clamped * 100f).toString())
        }
        mutableSnapshot.update { it.copy(volume = clamped) }
    }

    override fun updateSessionMetadata(metadata: PlatformMediaSessionMetadata?) {
        mediaBridge.updateNowPlaying(metadata)
    }

    override fun release() {
        if (released) return
        released = true
        prepareJob?.cancel()
        pollJob?.cancel()
        cacheJob?.cancel()
        cacheJob = null
        cacheJobKey = null
        if (handle != MemorySegment.NULL) {
            runCatching { mpvTerminateDestroy?.invoke(handle) }
            handle = MemorySegment.NULL
        }
        runCatching { arena.close() }
        mediaBridge.clear()
        scope.cancel()
    }

    private suspend fun resolveCachedOrOriginal(source: AudioSourceSpec): AudioSourceSpec {
        if (source.isLocalFile) {
            cacheJob?.cancel()
            cacheJob = null
            cacheJobKey = null
            return source
        }
        val key = source.cacheKey ?: return source
        val cache = cacheFor(source.cacheBucket)
        val cachedPath = runCatching { cache.cachedFilePath(key) }.getOrNull()
        if (cachedPath != null) {
            if (cacheJobKey != key) {
                cacheJob?.cancel()
                cacheJob = null
                cacheJobKey = null
            }
            return source.copy(uri = cachedPath, isLocalFile = true)
        }
        if (cacheJob?.isActive != true || cacheJobKey != key) {
            cacheJob?.cancel()
            cacheJobKey = key
            cacheJob = scope.launch {
                runCatching {
                    cache.fetchToCache(key = key, url = source.uri, headers = source.headers)
                }
            }
        }
        return source
    }

    private suspend fun fallbackViaDiskCache(source: AudioSourceSpec, autoPlay: Boolean, myGen: Long): Boolean {
        attemptedCacheFallback = true
        if (source.isLocalFile || myGen != loadGeneration) return false
        val cache = cacheFor(source.cacheBucket)
        val cacheKey = source.cacheKey ?: "direct:${source.uri}"
        val fetched = runCatching {
            cache.fetchToCache(key = cacheKey, url = source.uri, headers = source.headers)
        }.getOrNull() ?: return false
        if (!fetched.complete || fetched.bytesWritten <= 0L || myGen != loadGeneration) return false
        val localSpec = source.copy(uri = fetched.filePath, isLocalFile = true)
        if (!loadMpvSource(localSpec, autoPlay)) return false
        if (autoPlay) {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, playWhenReady = true, lastError = null) }
            startPositionTicker(myGen)
        } else {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false, lastError = null) }
        }
        return true
    }

    private fun drainEvents(ignoreErrors: Boolean): Int {
        val waitFn = mpvWaitEvent ?: return 0
        if (handle == MemorySegment.NULL) return 0
        var outcome = 0 // 0=none, 1=eof, 2=error
        while (true) {
            val evPtr = runCatching { waitFn.invoke(handle, 0.0) as MemorySegment }.getOrDefault(MemorySegment.NULL)
            if (evPtr == MemorySegment.NULL) break
            val ev = evPtr.reinterpret(24L)
            val eventId = ev.get(ValueLayout.JAVA_INT, 0L)
            if (eventId == MpvEventNone) break
            if (!ignoreErrors && eventId == MpvEventEndFile) {
                val dataPtr = ev.get(ValueLayout.ADDRESS, 16L)
                if (dataPtr != MemorySegment.NULL) {
                    val reason = dataPtr.reinterpret(8L).get(ValueLayout.JAVA_INT, 0L)
                    when (reason) {
                        MpvEndFileReasonEof -> outcome = 1
                        MpvEndFileReasonError -> outcome = 2
                    }
                }
            }
        }
        return outcome
    }

    private fun startPositionTicker(myGen: Long) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && !released && myGen == loadGeneration && mutableSnapshot.value.playWhenReady) {
                val eventOutcome = drainEvents(ignoreErrors = false)
                if (eventOutcome == 2) {
                    val fallbackSource = activeSource
                    if (!attemptedCacheFallback && fallbackSource != null) {
                        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Buffering, lastError = null) }
                        if (fallbackViaDiskCache(fallbackSource, autoPlay = true, myGen = myGen)) {
                            return@launch
                        }
                    }
                    mutableSnapshot.update {
                        it.copy(
                            phase = PlaybackPhase.Failed,
                            playWhenReady = false,
                            lastError = AudioEngineError(code = "playback_failed"),
                        )
                    }
                    return@launch
                }
                val posSec = readDoubleProperty("time-pos") ?: 0.0
                val durSec = readDoubleProperty("duration") ?: 0.0
                val eof = eventOutcome == 1 || readFlagProperty("eof-reached") == true
                val pausedForCache = readFlagProperty("paused-for-cache") == true
                val idleActive = readFlagProperty("idle-active") == true
                val coreIdle = readFlagProperty("core-idle") == true
                val nextPhase = when {
                    eof -> PlaybackPhase.Ended
                    pausedForCache || idleActive -> PlaybackPhase.Buffering
                    !coreIdle && posSec >= 0.0 && durSec > 0.0 -> PlaybackPhase.Playing
                    mutableSnapshot.value.phase == PlaybackPhase.Preparing -> PlaybackPhase.Buffering
                    else -> PlaybackPhase.Playing
                }
                mutableSnapshot.update { cur ->
                    cur.copy(
                        positionMs = (posSec * 1000.0).toLong().coerceAtLeast(0L),
                        durationMs = if (durSec > 0.0) (durSec * 1000.0).toLong() else cur.durationMs,
                        phase = nextPhase,
                        playWhenReady = if (eof) false else cur.playWhenReady,
                        lastError = if (nextPhase == PlaybackPhase.Playing) null else cur.lastError,
                    )
                }
                if (eof) return@launch
                delay(250L)
            }
        }
    }

    private fun setOption(ctx: MemorySegment, name: String, value: String) {
        val fn = mpvSetOptionString ?: return
        runCatching {
            Arena.ofConfined().use { local ->
                fn.invoke(ctx, local.allocateFrom(name), local.allocateFrom(value)) as Int
            }
        }
    }

    private fun setPropertyString(name: String, value: String) {
        val fn = mpvSetPropertyString ?: return
        if (handle == MemorySegment.NULL) return
        runCatching {
            Arena.ofConfined().use { local ->
                fn.invoke(handle, local.allocateFrom(name), local.allocateFrom(value)) as Int
            }
        }
    }

    private fun command(vararg args: String): Int {
        val fn = mpvCommand ?: return -1
        if (handle == MemorySegment.NULL) return -1
        return runCatching {
            Arena.ofConfined().use { local ->
                val argv = local.allocate(ValueLayout.ADDRESS, (args.size + 1).toLong())
                for (i in args.indices) {
                    argv.setAtIndex(ValueLayout.ADDRESS, i.toLong(), local.allocateFrom(args[i]))
                }
                argv.setAtIndex(ValueLayout.ADDRESS, args.size.toLong(), MemorySegment.NULL)
                fn.invoke(handle, argv) as Int
            }
        }.getOrDefault(-1)
    }

    private fun readDoubleProperty(name: String): Double? {
        val fn = mpvGetProperty ?: return null
        if (handle == MemorySegment.NULL) return null
        return runCatching {
            Arena.ofConfined().use { local ->
                val out = local.allocate(ValueLayout.JAVA_DOUBLE)
                val rc = fn.invoke(handle, local.allocateFrom(name), MpvFormatDouble, out) as Int
                if (rc == 0) out.get(ValueLayout.JAVA_DOUBLE, 0L) else null
            }
        }.getOrNull()
    }

    private fun readFlagProperty(name: String): Boolean? {
        val fn = mpvGetProperty ?: return null
        if (handle == MemorySegment.NULL) return null
        return runCatching {
            Arena.ofConfined().use { local ->
                val out = local.allocate(ValueLayout.JAVA_INT)
                val rc = fn.invoke(handle, local.allocateFrom(name), MpvFormatFlag, out) as Int
                if (rc == 0) out.get(ValueLayout.JAVA_INT, 0L) != 0 else null
            }
        }.getOrNull()
    }

    private companion object {
        const val MpvFormatFlag = 3
        const val MpvFormatDouble = 5
        const val MpvEventNone = 0
        const val MpvEventEndFile = 7
        const val MpvEndFileReasonEof = 0
        const val MpvEndFileReasonError = 4
    }
}
