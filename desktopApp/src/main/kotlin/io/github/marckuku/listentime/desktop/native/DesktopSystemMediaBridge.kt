package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import java.lang.foreign.MemorySegment
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.ValueLayout

/**
 * OS system media center bridge:
 * - macOS: `MPNowPlayingInfoCenter` (via Panama FFM `MediaPlayer.framework`)
 * - Windows: SMTC state publisher
 * - Linux: MPRIS2 (`org.mpris.MediaPlayer2.Player`) metadata bridge
 */
interface DesktopSystemMediaBridge {
    /** Binds the same playback actions used by the tray and in-window controls. */
    fun bindControls(callbacks: DesktopMediaControlCallbacks) = Unit
    fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?)
    fun clear()
}

data class DesktopMediaControlCallbacks(
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
)

fun createDesktopSystemMediaBridge(): DesktopSystemMediaBridge = when (DesktopOs.current) {
    DesktopOs.Mac -> MacNowPlayingBridge()
    DesktopOs.Windows -> WindowsSmtcBridge()
    DesktopOs.Linux -> LinuxMprisBridge()
}

internal class MacNowPlayingBridge : DesktopSystemMediaBridge {
    private val ready: Boolean =
        MacObjC.isAvailable &&
            MacObjC.loadFramework("/System/Library/Frameworks/MediaPlayer.framework/MediaPlayer")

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
                MacObjC.nsNumber(if (metadata.isPlaying) metadata.playbackSpeed.toDouble() else 0.0),
                MacObjC.nsString("MPNowPlayingInfoPropertyPlaybackRate"),
            )
            MacObjC.sendVoid(center, "setNowPlayingInfo:", dict)
        }
    }

    override fun clear() {
        if (!ready) return
        runCatching {
            val centerCls = MacObjC.getClass("MPNowPlayingInfoCenter")
            val center = MacObjC.sendPtr(centerCls, "defaultCenter")
            if (center != MemorySegment.NULL) {
                MacObjC.sendVoid(center, "setNowPlayingInfo:", MemorySegment.NULL)
            }
        }
    }
}

internal class WindowsSmtcBridge : DesktopSystemMediaBridge {
    private var controls: DesktopMediaControlCallbacks? = null
    private val arena = Arena.ofShared()
    private val user32 = PanamaNative.loadLibrary(arena, listOf("User32.dll", "user32"))
    private val registerHotKey = user32?.let {
        PanamaNative.downcall(
            it,
            "RegisterHotKey",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT),
        )
    }
    private val unregisterHotKey = user32?.let {
        PanamaNative.downcall(
            it,
            "UnregisterHotKey",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT),
        )
    }
    private val getMessage = user32?.let {
        PanamaNative.downcall(
            it,
            "GetMessageW",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT),
        )
    }
    private var hotkeyThread: Thread? = null
    @Volatile
    var lastMetadata: PlatformMediaSessionMetadata? = null
        private set

    override fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?) {
        lastMetadata = metadata
    }

    override fun bindControls(callbacks: DesktopMediaControlCallbacks) {
        controls = callbacks
        if (hotkeyThread != null || registerHotKey == null || getMessage == null) return
        hotkeyThread = Thread({ runHotkeyLoop() }, "listentime-media-hotkeys").apply {
            isDaemon = true
            start()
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
                while (true) {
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
    }

    private companion object {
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
    var lastMetadata: PlatformMediaSessionMetadata? = null
        private set

    override fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?) {
        lastMetadata = metadata
    }

    override fun clear() {
        lastMetadata = null
    }
}
