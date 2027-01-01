package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.AudioCacheBucket
import io.github.marckuku.listentime.core.media.AudioEngineError
import io.github.marckuku.listentime.core.media.AudioEngineSnapshot
import io.github.marckuku.listentime.core.media.AudioSourceSpec
import io.github.marckuku.listentime.core.media.MediaStreamCache
import io.github.marckuku.listentime.core.media.PlatformAudioEngine
import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import io.github.marckuku.listentime.core.media.PlaybackPhase
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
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

enum class DesktopAudioBackendKind {
    MacAvPlayer,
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
 * - Windows / Linux: `libmpv` via Panama FFM dynamic binding
 */
fun createDesktopAudioEngine(
    episodeCache: MediaStreamCache,
    musicCache: MediaStreamCache = episodeCache,
    mediaBridge: DesktopSystemMediaBridge = createDesktopSystemMediaBridge(),
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
): DesktopAudioEngine = when (DesktopOs.current) {
    DesktopOs.Mac -> MacAvPlayerEngine(episodeCache, musicCache, mediaBridge, scope)
    DesktopOs.Windows, DesktopOs.Linux -> LibmpvAudioEngine(episodeCache, musicCache, mediaBridge, scope)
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
 * Windows & Linux native `libmpv` audio engine invoked via JDK Panama FFM (`libmpv-2.dll` / `libmpv.so.2`).
 * Enables pitch-preserved playback speed (`audio-pitch-correction=yes`), custom HTTP headers, and
 * [MediaStreamCache] local disk hits while gracefully surfacing `engine_unavailable` if `libmpv` is absent.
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
        when (DesktopOs.current) {
            DesktopOs.Windows -> listOf("libmpv-2.dll", "mpv-2.dll", "libmpv-1.dll")
            else -> listOf("libmpv.so.2", "libmpv.so.1", "libmpv.so", "/usr/lib/libmpv.so.2")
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
    private val mpvCommandString: MethodHandle? = mpvLookup?.let {
        PanamaNative.downcall(
            it,
            "mpv_command_string",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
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

    private var desiredSpeed = 1f
    private var desiredVolume = 1f
    private var prepareJob: Job? = null
    private var pollJob: Job? = null
    private var cacheJob: Job? = null
    private var cacheJobKey: String? = null

    init {
        val createFn = mpvCreate
        val initFn = mpvInit
        if (createFn != null && initFn != null) {
            val ctx = runCatching { createFn.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            if (ctx != MemorySegment.NULL) {
                setOption(ctx, "video", "no")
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
        // Immediately silence the previous item before async cache lookup begins.
        commandString("stop")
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
            if (resolved.headers.isNotEmpty()) {
                val joined = resolved.headers.entries.joinToString(",") { (k, v) -> "$k: $v" }
                setPropertyString("http-header-fields", joined)
            }
            setPropertyString("pause", if (autoPlay) "no" else "yes")
            val escaped = resolved.uri.replace("\\", "\\\\").replace("\"", "\\\"")
            commandString("loadfile \"$escaped\" replace")
            if (resolved.startPositionMs > 0L) {
                seekTo(resolved.startPositionMs)
            }
            setSpeed(desiredSpeed)
            setVolume(desiredVolume)
            if (autoPlay) {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Playing, playWhenReady = true) }
                startPositionTicker()
            } else {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
            }
        }
    }

    override fun play() {
        if (released || handle == MemorySegment.NULL) return
        setPropertyString("pause", "no")
        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Playing, playWhenReady = true, lastError = null) }
        startPositionTicker()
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
        if (!released && handle != MemorySegment.NULL) {
            commandString("stop")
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
            commandString("seek ${clamped / 1000.0} absolute")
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
        val cached = runCatching { cache.entry(key) }.getOrNull()
        if (cached != null && cached.complete) {
            if (cacheJobKey != key) {
                cacheJob?.cancel()
                cacheJob = null
                cacheJobKey = null
            }
            return source.copy(uri = cached.filePath, isLocalFile = true)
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

    private fun startPositionTicker() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && !released && mutableSnapshot.value.playWhenReady) {
                val posSec = readDoubleProperty("time-pos") ?: 0.0
                val durSec = readDoubleProperty("duration") ?: 0.0
                val eof = readFlagProperty("eof-reached") == true
                mutableSnapshot.update { cur ->
                    cur.copy(
                        positionMs = (posSec * 1000.0).toLong().coerceAtLeast(0L),
                        durationMs = if (durSec > 0.0) (durSec * 1000.0).toLong() else cur.durationMs,
                        phase = if (eof) PlaybackPhase.Ended else cur.phase,
                        playWhenReady = if (eof) false else cur.playWhenReady,
                    )
                }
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

    private fun commandString(cmd: String) {
        val fn = mpvCommandString ?: return
        if (handle == MemorySegment.NULL) return
        runCatching {
            Arena.ofConfined().use { local ->
                fn.invoke(handle, local.allocateFrom(cmd)) as Int
            }
        }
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
    }
}
