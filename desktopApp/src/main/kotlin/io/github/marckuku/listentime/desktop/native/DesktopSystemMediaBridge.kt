package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * OS system media center bridge:
 * - macOS: `MPNowPlayingInfoCenter` + `MPRemoteCommandCenter` (via Panama FFM `MediaPlayer.framework`)
 * - Windows: WinRT `SystemMediaTransportControls` (`listentime-win-media.dll`), falling back to `RegisterHotKey`
 * - Linux: GDBus MPRIS2 (`org.mpris.MediaPlayer2.listentime` via `liblistentime-linux-bridge.so`)
 */
interface DesktopSystemMediaBridge {
    /** Binds the same playback actions used by the tray and in-window controls. */
    fun bindControls(callbacks: DesktopMediaControlCallbacks) = Unit
    fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?)
    fun clear()
    fun release() = clear()
}

data class DesktopMediaControlCallbacks(
    val onPlay: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onSeekToMs: (Long) -> Unit = {},
    val onSeekByMs: (Long) -> Unit = {},
    val onRaise: () -> Unit = {},
)

fun createDesktopSystemMediaBridge(cacheDir: String? = null): DesktopSystemMediaBridge {
    if (!cacheDir.isNullOrBlank()) {
        WinMediaNativeKit.init(cacheDir)
    }
    return when (DesktopOs.current) {
        DesktopOs.Mac -> MacNowPlayingBridge()
        DesktopOs.Windows -> WindowsSmtcBridge()
        DesktopOs.Linux -> LinuxMprisBridge()
    }
}

private object MacRemoteCommandRegistrar {
    private val registered = AtomicBoolean(false)
    private val arena = Arena.ofShared()
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "mac-remote-cmd").apply { isDaemon = true }
    }

    @Volatile
    private var activeCallbacks: DesktopMediaControlCallbacks? = null

    @Volatile
    private var targetInstance: MemorySegment = MemorySegment.NULL

    @JvmStatic
    fun onPlay(self: MemorySegment, cmd: MemorySegment, event: MemorySegment): Long {
        val cb = activeCallbacks ?: return 0L
        executor.execute { runCatching { cb.onPlay() } }
        return 0L
    }

    @JvmStatic
    fun onPause(self: MemorySegment, cmd: MemorySegment, event: MemorySegment): Long {
        val cb = activeCallbacks ?: return 0L
        executor.execute { runCatching { cb.onPause() } }
        return 0L
    }

    @JvmStatic
    fun onToggle(self: MemorySegment, cmd: MemorySegment, event: MemorySegment): Long {
        val cb = activeCallbacks ?: return 0L
        executor.execute { runCatching { cb.onPlayPause() } }
        return 0L
    }

    @JvmStatic
    fun onNext(self: MemorySegment, cmd: MemorySegment, event: MemorySegment): Long {
        val cb = activeCallbacks ?: return 0L
        executor.execute { runCatching { cb.onNext() } }
        return 0L
    }

    @JvmStatic
    fun onPrevious(self: MemorySegment, cmd: MemorySegment, event: MemorySegment): Long {
        val cb = activeCallbacks ?: return 0L
        executor.execute { runCatching { cb.onPrevious() } }
        return 0L
    }

    @JvmStatic
    fun onSeek(self: MemorySegment, cmd: MemorySegment, event: MemorySegment): Long {
        val cb = activeCallbacks ?: return 0L
        val seconds = runCatching { MacObjC.sendDouble(event, "positionTime") }.getOrDefault(-1.0)
        if (seconds.isFinite() && seconds >= 0.0) {
            val posMs = (seconds * 1000.0).toLong()
            executor.execute { runCatching { cb.onSeekToMs(posMs) } }
        }
        return 0L
    }

    fun bind(callbacks: DesktopMediaControlCallbacks) {
        activeCallbacks = callbacks
        if (!registered.compareAndSet(false, true)) return
        runCatching {
            val nsObject = MacObjC.getClass("NSObject")
            val cls = MacObjC.allocateClassPair(nsObject, "LTRemoteCommandTarget")
            if (cls == MemorySegment.NULL) return@runCatching

            val lookup = MethodHandles.lookup()
            val sig = MethodType.methodType(
                Long::class.javaPrimitiveType,
                MemorySegment::class.java,
                MemorySegment::class.java,
                MemorySegment::class.java,
            )
            val desc = FunctionDescriptor.of(
                ValueLayout.JAVA_LONG,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
                ValueLayout.ADDRESS,
            )

            fun registerSelector(selName: String, methodName: String) {
                val mh = lookup.findStatic(MacRemoteCommandRegistrar::class.java, methodName, sig)
                val stub = PanamaNative.linker.upcallStub(mh, desc, arena)
                MacObjC.addMethod(cls, MacObjC.sel(selName), stub, "q@:@")
            }

            registerSelector("handlePlay:", "onPlay")
            registerSelector("handlePause:", "onPause")
            registerSelector("handleToggle:", "onToggle")
            registerSelector("handleNext:", "onNext")
            registerSelector("handlePrevious:", "onPrevious")
            registerSelector("handleSeek:", "onSeek")
            MacObjC.registerClassPair(cls)

            val instance = MacObjC.sendPtr(MacObjC.sendPtr(cls, "alloc"), "init")
            if (instance == MemorySegment.NULL) return@runCatching
            targetInstance = instance

            val centerCls = MacObjC.getClass("MPRemoteCommandCenter")
            val center = MacObjC.sendPtr(centerCls, "sharedCommandCenter")
            if (center == MemorySegment.NULL) return@runCatching

            fun attach(commandGetter: String, selectorName: String) {
                val command = MacObjC.sendPtr(center, commandGetter)
                if (command == MemorySegment.NULL) return
                MacObjC.sendVoidBool(command, "setEnabled:", true)
                MacObjC.sendVoid(command, "addTarget:action:", instance, MacObjC.sel(selectorName))
            }

            attach("playCommand", "handlePlay:")
            attach("pauseCommand", "handlePause:")
            attach("togglePlayPauseCommand", "handleToggle:")
            attach("nextTrackCommand", "handleNext:")
            attach("previousTrackCommand", "handlePrevious:")
            attach("changePlaybackPositionCommand", "handleSeek:")
        }
    }

    fun unbind() {
        activeCallbacks = null
        val instance = targetInstance
        if (instance == MemorySegment.NULL) return
        runCatching {
            val centerCls = MacObjC.getClass("MPRemoteCommandCenter")
            val center = MacObjC.sendPtr(centerCls, "sharedCommandCenter")
            if (center == MemorySegment.NULL) return@runCatching
            listOf(
                "playCommand",
                "pauseCommand",
                "togglePlayPauseCommand",
                "nextTrackCommand",
                "previousTrackCommand",
                "changePlaybackPositionCommand",
            ).forEach { getter ->
                val cmd = MacObjC.sendPtr(center, getter)
                if (cmd != MemorySegment.NULL) {
                    MacObjC.sendVoidBool(cmd, "setEnabled:", false)
                }
            }
        }
    }
}

internal class MacNowPlayingBridge : DesktopSystemMediaBridge {
    private val ready: Boolean =
        MacObjC.isAvailable &&
            MacObjC.loadFramework("/System/Library/Frameworks/MediaPlayer.framework/MediaPlayer")

    override fun bindControls(callbacks: DesktopMediaControlCallbacks) {
        if (!ready) return
        MacRemoteCommandRegistrar.bind(callbacks)
    }

    override fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?) {
        if (!ready) return
        if (metadata == null) {
            clear()
            return
        }
        runCatching {
            val centerCls = MacObjC.getClass("MPNowPlayingInfoCenter")
            val center = MacObjC.sendPtr(centerCls, "defaultCenter")
            if (center == MemorySegment.NULL) return@runCatching

            val dictCls = MacObjC.getClass("NSMutableDictionary")
            val dict = MacObjC.sendPtr(dictCls, "dictionary")
            if (dict == MemorySegment.NULL) return@runCatching

            MacObjC.sendVoid(dict, "setObject:forKey:", MacObjC.nsString(metadata.title), MacObjC.nsString("title"))
            if (metadata.artist.isNotBlank()) {
                MacObjC.sendVoid(dict, "setObject:forKey:", MacObjC.nsString(metadata.artist), MacObjC.nsString("artist"))
            }
            if (metadata.album.isNotBlank()) {
                MacObjC.sendVoid(dict, "setObject:forKey:", MacObjC.nsString(metadata.album), MacObjC.nsString("albumTitle"))
            }
            if (metadata.durationMs > 0L) {
                MacObjC.sendVoid(
                    dict,
                    "setObject:forKey:",
                    MacObjC.nsNumber(metadata.durationMs / 1000.0),
                    MacObjC.nsString("playbackDuration"),
                )
            }
            MacObjC.sendVoid(
                dict,
                "setObject:forKey:",
                MacObjC.nsNumber(metadata.positionMs / 1000.0),
                MacObjC.nsString("MPNowPlayingInfoPropertyElapsedPlaybackTime"),
            )
            MacObjC.sendVoid(
                dict,
                "setObject:forKey:",
                MacObjC.nsNumber(1.0),
                MacObjC.nsString("MPNowPlayingInfoPropertyDefaultPlaybackRate"),
            )
            MacObjC.sendVoid(
                dict,
                "setObject:forKey:",
                MacObjC.nsNumber(if (metadata.isPlaying) metadata.playbackSpeed.toDouble() else 0.0),
                MacObjC.nsString("MPNowPlayingInfoPropertyPlaybackRate"),
            )
            MacObjC.sendVoid(center, "setNowPlayingInfo:", dict)
            MacObjC.sendVoidLong(center, "setPlaybackState:", if (metadata.isPlaying) PlaybackStatePlaying else PlaybackStatePaused)
        }
    }

    override fun clear() {
        if (!ready) return
        runCatching {
            val centerCls = MacObjC.getClass("MPNowPlayingInfoCenter")
            val center = MacObjC.sendPtr(centerCls, "defaultCenter")
            if (center != MemorySegment.NULL) {
                MacObjC.sendVoid(center, "setNowPlayingInfo:", MemorySegment.NULL)
                MacObjC.sendVoidLong(center, "setPlaybackState:", PlaybackStateStopped)
            }
        }
    }

    override fun release() {
        clear()
        if (ready) {
            MacRemoteCommandRegistrar.unbind()
        }
    }

    private companion object {
        const val PlaybackStatePlaying = 1L
        const val PlaybackStatePaused = 2L
        const val PlaybackStateStopped = 3L
    }
}

internal class WindowsSmtcBridge : DesktopSystemMediaBridge {
    @Volatile
    private var controls: DesktopMediaControlCallbacks? = null

    private val smtcCreate: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winsmtc_create", FunctionDescriptor.of(ValueLayout.ADDRESS))
        }
    }
    private val smtcDestroy: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winsmtc_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }
    private val smtcUpdate: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_winsmtc_update",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                ),
            )
        }
    }
    private val smtcClear: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winsmtc_clear", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }
    private val smtcWaitCmd: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(it, "lt_winsmtc_wait_command", FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS))
        }
    }

    // Legacy RegisterHotKey fallback when listentime-win-media.dll is unavailable.
    private val arena = Arena.ofShared()
    private val user32 by lazy { PanamaNative.loadLibrary(arena, listOf("User32.dll", "user32")) }
    private val registerHotKey by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "RegisterHotKey",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT),
            )
        }
    }
    private val unregisterHotKey by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "UnregisterHotKey",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT),
            )
        }
    }
    private val getMessage by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "GetMessageW",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT),
            )
        }
    }

    @Volatile
    private var smtcHandle: MemorySegment = MemorySegment.NULL
    private var listenerThread: Thread? = null
    private val started = AtomicBoolean(false)
    private val destroyed = AtomicBoolean(false)

    @Volatile
    var lastMetadata: PlatformMediaSessionMetadata? = null
        private set

    override fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?) {
        lastMetadata = metadata
        if (metadata == null) {
            clear()
            return
        }
        val handle = ensureSmtcHandle()
        val updateFn = smtcUpdate
        if (handle != MemorySegment.NULL && updateFn != null) {
            runCatching {
                Arena.ofConfined().use { local ->
                    updateFn.invoke(
                        handle,
                        local.allocateFrom(metadata.title),
                        local.allocateFrom(metadata.artist),
                        local.allocateFrom(metadata.album),
                        local.allocateFrom(metadata.artworkUrl.orEmpty()),
                        if (metadata.isPlaying) 1 else 0,
                    )
                }
            }
        }
    }

    override fun bindControls(callbacks: DesktopMediaControlCallbacks) {
        controls = callbacks
        if (!started.compareAndSet(false, true)) return
        val handle = ensureSmtcHandle()
        if (handle != MemorySegment.NULL && smtcWaitCmd != null) {
            listenerThread = Thread({ runSmtcLoop(handle) }, "listentime-win-smtc").apply {
                isDaemon = true
                start()
            }
            return
        }
        if (registerHotKey != null && getMessage != null) {
            listenerThread = Thread({ runHotkeyLoop() }, "listentime-media-hotkeys").apply {
                isDaemon = true
                start()
            }
        }
    }

    private fun ensureSmtcHandle(): MemorySegment {
        if (destroyed.get()) return MemorySegment.NULL
        val existing = smtcHandle
        if (existing != MemorySegment.NULL) return existing
        val createFn = smtcCreate ?: return MemorySegment.NULL
        return synchronized(this) {
            if (destroyed.get()) return@synchronized MemorySegment.NULL
            if (smtcHandle != MemorySegment.NULL) return@synchronized smtcHandle
            val created = runCatching { createFn.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            smtcHandle = created
            created
        }
    }

    private fun runSmtcLoop(handle: MemorySegment) {
        val waitFn = smtcWaitCmd ?: return
        while (!destroyed.get()) {
            val cmd = runCatching { waitFn.invoke(handle) as Int }.getOrDefault(SmtcCmdNone)
            if (cmd == SmtcCmdNone) break
            val cb = controls ?: continue
            runCatching {
                when (cmd) {
                    SmtcCmdPlay -> cb.onPlay()
                    SmtcCmdPause -> cb.onPause()
                    SmtcCmdNext -> cb.onNext()
                    SmtcCmdPrevious -> cb.onPrevious()
                }
            }
        }
    }

    private fun runHotkeyLoop() {
        val register = registerHotKey ?: return
        val get = getMessage ?: return
        val unregister = unregisterHotKey
        val ids = intArrayOf(HotkeyPlayPause, HotkeyPrevious, HotkeyNext)
        runCatching {
            for ((id, vk) in ids.zip(intArrayOf(VkMediaPlayPause, VkMediaPrevious, VkMediaNext))) {
                register.invoke(MemorySegment.NULL, id, ModNoRepeat, vk)
            }
            Arena.ofConfined().use { local ->
                val message = local.allocate(48L, 8L)
                while (!destroyed.get()) {
                    val result = (get.invoke(message, MemorySegment.NULL, 0, 0) as Int)
                    if (result <= 0) break
                    when (message.get(ValueLayout.JAVA_LONG, 16L).toInt()) {
                        HotkeyPlayPause -> controls?.onPlayPause?.invoke()
                        HotkeyPrevious -> controls?.onPrevious?.invoke()
                        HotkeyNext -> controls?.onNext?.invoke()
                    }
                }
            }
        }
        ids.forEach { runCatching { unregister?.invoke(MemorySegment.NULL, it) } }
    }

    override fun clear() {
        lastMetadata = null
        val handle = smtcHandle
        if (handle != MemorySegment.NULL) {
            runCatching { smtcClear?.invoke(handle) }
        }
    }

    override fun release() {
        if (!destroyed.compareAndSet(false, true)) return
        clear()
        val oldHandle: MemorySegment
        synchronized(this) {
            oldHandle = smtcHandle
            smtcHandle = MemorySegment.NULL
        }
        if (oldHandle != MemorySegment.NULL) {
            runCatching { smtcDestroy?.invoke(oldHandle) }
        }
        runCatching { listenerThread?.join(500L) }
    }

    private companion object {
        const val SmtcCmdNone = 0
        const val SmtcCmdPlay = 1
        const val SmtcCmdPause = 2
        const val SmtcCmdNext = 3
        const val SmtcCmdPrevious = 4
        const val ModNoRepeat = 0x4000
        const val VkMediaPlayPause = 0xB3
        const val VkMediaPrevious = 0xB1
        const val VkMediaNext = 0xB0
        const val HotkeyPlayPause = 0x4A1
        const val HotkeyPrevious = 0x4A2
        const val HotkeyNext = 0x4A3
    }
}

internal class LinuxMprisBridge : DesktopSystemMediaBridge {
    @Volatile
    private var controls: DesktopMediaControlCallbacks? = null

    private val mprisCreate: MethodHandle? by lazy {
        WinMediaNativeKit.linuxBridgeLookup?.let {
            PanamaNative.downcall(it, "lt_mpris_create", FunctionDescriptor.of(ValueLayout.ADDRESS))
        }
    }
    private val mprisDestroy: MethodHandle? by lazy {
        WinMediaNativeKit.linuxBridgeLookup?.let {
            PanamaNative.downcall(it, "lt_mpris_destroy", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }
    private val mprisUpdate: MethodHandle? by lazy {
        WinMediaNativeKit.linuxBridgeLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_mpris_update",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_DOUBLE,
                ),
            )
        }
    }
    private val mprisClear: MethodHandle? by lazy {
        WinMediaNativeKit.linuxBridgeLookup?.let {
            PanamaNative.downcall(it, "lt_mpris_clear", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS))
        }
    }
    private val mprisWaitCmd: MethodHandle? by lazy {
        WinMediaNativeKit.linuxBridgeLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_mpris_wait_command",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }

    @Volatile
    private var mprisHandle: MemorySegment = MemorySegment.NULL
    private var listenerThread: Thread? = null
    private val started = AtomicBoolean(false)
    private val destroyed = AtomicBoolean(false)

    @Volatile
    var lastMetadata: PlatformMediaSessionMetadata? = null
        private set

    override fun bindControls(callbacks: DesktopMediaControlCallbacks) {
        controls = callbacks
        if (!started.compareAndSet(false, true)) return
        val handle = ensureHandle()
        if (handle != MemorySegment.NULL && mprisWaitCmd != null) {
            listenerThread = Thread({ runMprisLoop(handle) }, "listentime-linux-mpris").apply {
                isDaemon = true
                start()
            }
        }
    }

    override fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?) {
        lastMetadata = metadata
        if (metadata == null) {
            clear()
            return
        }
        val handle = ensureHandle()
        val updateFn = mprisUpdate ?: return
        if (handle == MemorySegment.NULL) return
        runCatching {
            Arena.ofConfined().use { local ->
                updateFn.invoke(
                    handle,
                    local.allocateFrom(metadata.title),
                    local.allocateFrom(metadata.artist),
                    local.allocateFrom(metadata.album),
                    local.allocateFrom(metadata.artworkUrl.orEmpty()),
                    metadata.durationMs,
                    metadata.positionMs,
                    if (metadata.isPlaying) 1 else 0,
                    metadata.playbackSpeed.toDouble(),
                )
            }
        }
    }

    private fun ensureHandle(): MemorySegment {
        if (destroyed.get()) return MemorySegment.NULL
        val existing = mprisHandle
        if (existing != MemorySegment.NULL) return existing
        val createFn = mprisCreate ?: return MemorySegment.NULL
        return synchronized(this) {
            if (destroyed.get()) return@synchronized MemorySegment.NULL
            if (mprisHandle != MemorySegment.NULL) return@synchronized mprisHandle
            val created = runCatching { createFn.invoke() as MemorySegment }.getOrDefault(MemorySegment.NULL)
            mprisHandle = created
            created
        }
    }

    private fun runMprisLoop(handle: MemorySegment) {
        val waitFn = mprisWaitCmd ?: return
        while (!destroyed.get()) {
            var cmd = MprisCmdNone
            var argUs = 0L
            runCatching {
                Arena.ofConfined().use { local ->
                    val argOut = local.allocate(ValueLayout.JAVA_LONG)
                    cmd = waitFn.invoke(handle, argOut) as Int
                    argUs = argOut.get(ValueLayout.JAVA_LONG, 0L)
                }
            }
            if (cmd == MprisCmdNone) break
            val cb = controls ?: continue
            runCatching {
                when (cmd) {
                    MprisCmdPlay -> cb.onPlay()
                    MprisCmdPause -> cb.onPause()
                    MprisCmdNext -> cb.onNext()
                    MprisCmdPrevious -> cb.onPrevious()
                    MprisCmdPlayPause -> cb.onPlayPause()
                    MprisCmdRaise -> cb.onRaise()
                    MprisCmdSeek -> cb.onSeekByMs(argUs / 1000L)
                    MprisCmdSetPosition -> cb.onSeekToMs((argUs / 1000L).coerceAtLeast(0L))
                }
            }
        }
    }

    override fun clear() {
        lastMetadata = null
        val handle = mprisHandle
        if (handle != MemorySegment.NULL) {
            runCatching { mprisClear?.invoke(handle) }
        }
    }

    override fun release() {
        if (!destroyed.compareAndSet(false, true)) return
        clear()
        val oldHandle: MemorySegment
        synchronized(this) {
            oldHandle = mprisHandle
            mprisHandle = MemorySegment.NULL
        }
        if (oldHandle != MemorySegment.NULL) {
            runCatching { mprisDestroy?.invoke(oldHandle) }
        }
        runCatching { listenerThread?.join(500L) }
    }

    private companion object {
        const val MprisCmdNone = 0
        const val MprisCmdPlay = 1
        const val MprisCmdPause = 2
        const val MprisCmdNext = 3
        const val MprisCmdPrevious = 4
        const val MprisCmdPlayPause = 5
        const val MprisCmdRaise = 6
        const val MprisCmdSeek = 7
        const val MprisCmdSetPosition = 8
    }
}
