package io.github.marckuku.listentime.desktop.native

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
import java.lang.foreign.SegmentAllocator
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
    streamCache: MediaStreamCache,
    mediaBridge: DesktopSystemMediaBridge = createDesktopSystemMediaBridge(),
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
): DesktopAudioEngine = when (DesktopOs.current) {
    DesktopOs.Mac -> MacAvPlayerEngine(streamCache, mediaBridge, scope)
    DesktopOs.Windows, DesktopOs.Linux -> LibmpvAudioEngine(streamCache, mediaBridge, scope)
}

/**
 * macOS native `AVPlayer` audio engine invoked directly through JDK Panama FFM (`libobjc` + `AVFoundation` + `CoreMedia`).
 * Connects to [MediaStreamCache] so cached tracks play from disk with zero duplicate network fetches,
 * and stops its position ticker immediately whenever playback is paused or stopped (0% idle CPU).
 */
internal class MacAvPlayerEngine(
    private val streamCache: MediaStreamCache,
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

    override val isBackendReady: Boolean get() = frameworksReady

    @Volatile
    private var avPlayer: MemorySegment = MemorySegment.NULL

    @Volatile
    private var released = false

    private var desiredSpeed: Float = 1f
    private var desiredVolume: Float = 1f
    private var prepareJob: Job? = null
    private var pollJob: Job? = null

    init {
        if (frameworksReady) {
            avPlayer = createPlayer()
        }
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
            val ok = loadItemIntoPlayer(resolved)
            if (!ok) {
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
                play()
            } else {
                mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
            }
        }
    }

    override fun play() {
        if (released || !frameworksReady || avPlayer == MemorySegment.NULL) return
        runCatching {
            MacObjC.msgSendVoid0?.invokeExact(avPlayer, MacObjC.sel("play"))
            if (desiredSpeed != 1f) {
                MacObjC.msgSendVoidFloat?.invokeExact(avPlayer, MacObjC.sel("setRate:"), desiredSpeed)
            }
        }
        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Playing, playWhenReady = true, lastError = null) }
        startPositionTicker()
    }

    override fun pause() {
        pollJob?.cancel()
        if (released || !frameworksReady || avPlayer == MemorySegment.NULL) {
            mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
            return
        }
        runCatching {
            MacObjC.msgSendVoid0?.invokeExact(avPlayer, MacObjC.sel("pause"))
        }
        mutableSnapshot.update { it.copy(phase = PlaybackPhase.Paused, playWhenReady = false) }
    }

    override fun stop() {
        prepareJob?.cancel()
        pollJob?.cancel()
        if (!released && frameworksReady && avPlayer != MemorySegment.NULL) {
            runCatching {
                MacObjC.msgSendVoid0?.invokeExact(avPlayer, MacObjC.sel("pause"))
                MacObjC.msgSendVoid1?.invokeExact(
                    avPlayer,
                    MacObjC.sel("replaceCurrentItemWithPlayerItem:"),
                    MemorySegment.NULL,
                )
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
                MacObjC.msgSendVoidFloat?.invokeExact(avPlayer, MacObjC.sel("setRate:"), clamped)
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
        if (frameworksReady && avPlayer != MemorySegment.NULL) {
            runCatching {
                MacObjC.msgSendVoid0?.invokeExact(avPlayer, MacObjC.sel("pause"))
                MacObjC.msgSendVoid1?.invokeExact(
                    avPlayer,
                    MacObjC.sel("replaceCurrentItemWithPlayerItem:"),
                    MemorySegment.NULL,
                )
            }
            MacObjC.release(avPlayer)
            avPlayer = MemorySegment.NULL
        }
        mediaBridge.clear()
        scope.cancel()
    }

    private suspend fun resolveCachedOrOriginal(source: AudioSourceSpec): AudioSourceSpec {
        if (source.isLocalFile) return source
        val key = source.cacheKey ?: return source
        val cached = runCatching { streamCache.entry(key) }.getOrNull()
        if (cached != null && cached.complete) {
            return source.copy(uri = cached.filePath, isLocalFile = true)
        }
        // Kick off background Range caching so subsequent plays and transcript extraction read local disk.
        scope.launch {
            runCatching {
                streamCache.fetchToCache(key = key, url = source.uri, headers = source.headers)
            }
        }
        return source
    }

    private fun createPlayer(): MemorySegment {
        val cls = MacObjC.getClass("AVPlayer")
        if (cls == MemorySegment.NULL) return MemorySegment.NULL
        val allocated = runCatching {
            MacObjC.msgSendPtr0?.invokeExact(cls, MacObjC.sel("alloc")) as MemorySegment
        }.getOrNull() ?: return MemorySegment.NULL
        if (allocated == MemorySegment.NULL) return MemorySegment.NULL
        return runCatching {
            MacObjC.msgSendPtr0?.invokeExact(allocated, MacObjC.sel("init")) as MemorySegment
        }.getOrDefault(MemorySegment.NULL)
    }

    private fun loadItemIntoPlayer(source: AudioSourceSpec): Boolean = runCatching {
        val nsUrlCls = MacObjC.getClass("NSURL")
        val uriNs = MacObjC.nsString(source.uri)
        val urlSel = if (source.isLocalFile) MacObjC.sel("fileURLWithPath:") else MacObjC.sel("URLWithString:")
        val nsUrl = MacObjC.msgSendPtr1?.invokeExact(nsUrlCls, urlSel, uriNs) as MemorySegment
        if (nsUrl == MemorySegment.NULL) return@runCatching false

        val avAssetCls = MacObjC.getClass("AVURLAsset")
        val options = buildHttpHeadersOptions(source.headers)
        val asset = if (options != MemorySegment.NULL) {
            MacObjC.msgSendPtr2?.invokeExact(
                avAssetCls,
                MacObjC.sel("URLAssetWithURL:options:"),
                nsUrl,
                options,
            ) as MemorySegment
        } else {
            MacObjC.msgSendPtr2?.invokeExact(
                avAssetCls,
                MacObjC.sel("URLAssetWithURL:options:"),
                nsUrl,
                MemorySegment.NULL,
            ) as MemorySegment
        }
        if (asset == MemorySegment.NULL) return@runCatching false

        val itemCls = MacObjC.getClass("AVPlayerItem")
        val item = MacObjC.msgSendPtr1?.invokeExact(
            itemCls,
            MacObjC.sel("playerItemWithAsset:"),
            asset,
        ) as MemorySegment
        if (item == MemorySegment.NULL) return@runCatching false

        MacObjC.msgSendVoid1?.invokeExact(
            avPlayer,
            MacObjC.sel("replaceCurrentItemWithPlayerItem:"),
            item,
        )
        true
    }.getOrDefault(false)

    private fun buildHttpHeadersOptions(headers: Map<String, String>): MemorySegment {
        if (headers.isEmpty()) return MemorySegment.NULL
        val dictCls = MacObjC.getClass("NSMutableDictionary")
        val headerDict = MacObjC.msgSendPtr0?.invokeExact(dictCls, MacObjC.sel("dictionary")) as MemorySegment
        val optsDict = MacObjC.msgSendPtr0?.invokeExact(dictCls, MacObjC.sel("dictionary")) as MemorySegment
        if (headerDict == MemorySegment.NULL || optsDict == MemorySegment.NULL) return MemorySegment.NULL
        val setObjSel = MacObjC.sel("setObject:forKey:")
        for ((k, v) in headers) {
            MacObjC.msgSendVoid2?.invokeExact(headerDict, setObjSel, MacObjC.nsString(v), MacObjC.nsString(k))
        }
        MacObjC.msgSendVoid2?.invokeExact(
            optsDict,
            setObjSel,
            headerDict,
            MacObjC.nsString("AVURLAssetHTTPHeaderFieldsKey"),
        )
        return optsDict
    }

    private fun applyVolume(volume: Float) {
        if (released || !frameworksReady || avPlayer == MemorySegment.NULL) return
        runCatching {
            MacObjC.msgSendVoidFloat?.invokeExact(avPlayer, MacObjC.sel("setVolume:"), volume)
        }
    }

    private fun seekNative(positionMs: Long) {
        val makeTime = MacObjC.cmTimeMakeWithSeconds ?: return
        val seekHandle = MacObjC.msgSendVoidCmTime ?: return
        runCatching {
            Arena.ofConfined().use { local ->
                val cmTime = makeTime.invokeExact(local as SegmentAllocator, positionMs / 1000.0, 1000) as MemorySegment
                seekHandle.invokeExact(avPlayer, MacObjC.sel("seekToTime:"), cmTime)
            }
        }
    }

    private fun startPositionTicker() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && !released && mutableSnapshot.value.playWhenReady) {
                val posMs = readCurrentTimeMs()
                val durMs = readDurationMs()
                mutableSnapshot.update { cur ->
                    val ended = durMs > 0L && posMs >= durMs - 250L && readNativeRate() == 0f
                    cur.copy(
                        positionMs = posMs.coerceAtLeast(0L),
                        durationMs = if (durMs > 0L) durMs else cur.durationMs,
                        phase = if (ended) PlaybackPhase.Ended else cur.phase,
                        playWhenReady = if (ended) false else cur.playWhenReady,
                    )
                }
                delay(250L)
            }
        }
    }

    private fun readNativeRate(): Float = runCatching {
        MacObjC.msgSendFloat0?.invokeExact(avPlayer, MacObjC.sel("rate")) as Float
    }.getOrDefault(0f)

    private fun readCurrentTimeMs(): Long {
        val getTime = MacObjC.msgSendCmTime0 ?: return mutableSnapshot.value.positionMs
        val toSec = MacObjC.cmTimeGetSeconds ?: return mutableSnapshot.value.positionMs
        return runCatching {
            Arena.ofConfined().use { local ->
                val cmTime = getTime.invokeExact(local as SegmentAllocator, avPlayer, MacObjC.sel("currentTime")) as MemorySegment
                val seconds = toSec.invokeExact(cmTime) as Double
                if (seconds.isFinite() && seconds >= 0.0) (seconds * 1000.0).toLong() else 0L
            }
        }.getOrDefault(mutableSnapshot.value.positionMs)
    }

    private fun readDurationMs(): Long {
        val getTime = MacObjC.msgSendCmTime0 ?: return mutableSnapshot.value.durationMs
        val toSec = MacObjC.cmTimeGetSeconds ?: return mutableSnapshot.value.durationMs
        return runCatching {
            val item = MacObjC.msgSendPtr0?.invokeExact(avPlayer, MacObjC.sel("currentItem")) as MemorySegment
            if (item == MemorySegment.NULL) return@runCatching 0L
            Arena.ofConfined().use { local ->
                val cmTime = getTime.invokeExact(local as SegmentAllocator, item, MacObjC.sel("duration")) as MemorySegment
                val seconds = toSec.invokeExact(cmTime) as Double
                if (seconds.isFinite() && seconds > 0.0) (seconds * 1000.0).toLong() else 0L
            }
        }.getOrDefault(mutableSnapshot.value.durationMs)
    }
}

/**
 * Windows & Linux native `libmpv` audio engine invoked via JDK Panama FFM (`libmpv-2.dll` / `libmpv.so.2`).
 * Enables pitch-preserved playback speed (`audio-pitch-correction=yes`), custom HTTP headers, and
 * [MediaStreamCache] local disk hits while gracefully surfacing `engine_unavailable` if `libmpv` is absent.
 */
internal class LibmpvAudioEngine(
    private val streamCache: MediaStreamCache,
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

    init {
        val createFn = mpvCreate
        val initFn = mpvInit
        if (createFn != null && initFn != null) {
            val ctx = runCatching { createFn.invokeExact() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            if (ctx != MemorySegment.NULL) {
                setOption(ctx, "video", "no")
                setOption(ctx, "audio-pitch-correction", "yes")
                setOption(ctx, "terminal", "no")
                val rc = runCatching { initFn.invokeExact(ctx) as Int }.getOrDefault(-1)
                if (rc == 0) {
                    handle = ctx
                } else {
                    runCatching { mpvTerminateDestroy?.invokeExact(ctx) }
                }
            }
        }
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
        if (handle != MemorySegment.NULL) {
            runCatching { mpvTerminateDestroy?.invokeExact(handle) }
            handle = MemorySegment.NULL
        }
        runCatching { arena.close() }
        mediaBridge.clear()
        scope.cancel()
    }

    private suspend fun resolveCachedOrOriginal(source: AudioSourceSpec): AudioSourceSpec {
        if (source.isLocalFile) return source
        val key = source.cacheKey ?: return source
        val cached = runCatching { streamCache.entry(key) }.getOrNull()
        if (cached != null && cached.complete) {
            return source.copy(uri = cached.filePath, isLocalFile = true)
        }
        scope.launch {
            runCatching {
                streamCache.fetchToCache(key = key, url = source.uri, headers = source.headers)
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
                fn.invokeExact(ctx, local.allocateFrom(name), local.allocateFrom(value)) as Int
            }
        }
    }

    private fun setPropertyString(name: String, value: String) {
        val fn = mpvSetPropertyString ?: return
        if (handle == MemorySegment.NULL) return
        runCatching {
            Arena.ofConfined().use { local ->
                fn.invokeExact(handle, local.allocateFrom(name), local.allocateFrom(value)) as Int
            }
        }
    }

    private fun commandString(cmd: String) {
        val fn = mpvCommandString ?: return
        if (handle == MemorySegment.NULL) return
        runCatching {
            Arena.ofConfined().use { local ->
                fn.invokeExact(handle, local.allocateFrom(cmd)) as Int
            }
        }
    }

    private fun readDoubleProperty(name: String): Double? {
        val fn = mpvGetProperty ?: return null
        if (handle == MemorySegment.NULL) return null
        return runCatching {
            Arena.ofConfined().use { local ->
                val out = local.allocate(ValueLayout.JAVA_DOUBLE)
                val rc = fn.invokeExact(handle, local.allocateFrom(name), MpvFormatDouble, out) as Int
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
                val rc = fn.invokeExact(handle, local.allocateFrom(name), MpvFormatFlag, out) as Int
                if (rc == 0) out.get(ValueLayout.JAVA_INT, 0L) != 0 else null
            }
        }.getOrNull()
    }

    private companion object {
        const val MpvFormatFlag = 3
        const val MpvFormatDouble = 5
    }
}
