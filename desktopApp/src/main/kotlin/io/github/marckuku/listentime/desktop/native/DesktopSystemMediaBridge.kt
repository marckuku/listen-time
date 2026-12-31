package io.github.marckuku.listentime.desktop.native

import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import java.lang.foreign.MemorySegment

/**
 * OS system media center bridge:
 * - macOS: `MPNowPlayingInfoCenter` (via Panama FFM `MediaPlayer.framework`)
 * - Windows: SMTC state publisher
 * - Linux: MPRIS2 (`org.mpris.MediaPlayer2.Player`) metadata bridge
 */
interface DesktopSystemMediaBridge {
    fun updateNowPlaying(metadata: PlatformMediaSessionMetadata?)
    fun clear()
}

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
            val center = MacObjC.msgSendPtr0?.invokeExact(centerCls, MacObjC.sel("defaultCenter")) as MemorySegment
            if (center == MemorySegment.NULL) return@runCatching

            val dictCls = MacObjC.getClass("NSMutableDictionary")
            val dict = MacObjC.msgSendPtr0?.invokeExact(dictCls, MacObjC.sel("dictionary")) as MemorySegment
            if (dict == MemorySegment.NULL) return@runCatching

            val setObjSel = MacObjC.sel("setObject:forKey:")
            MacObjC.msgSendVoid2?.invokeExact(dict, setObjSel, MacObjC.nsString(metadata.title), MacObjC.nsString("title"))
            if (metadata.artist.isNotBlank()) {
                MacObjC.msgSendVoid2?.invokeExact(dict, setObjSel, MacObjC.nsString(metadata.artist), MacObjC.nsString("artist"))
            }
            if (metadata.album.isNotBlank()) {
                MacObjC.msgSendVoid2?.invokeExact(dict, setObjSel, MacObjC.nsString(metadata.album), MacObjC.nsString("albumTitle"))
            }
            if (metadata.durationMs > 0L) {
                MacObjC.msgSendVoid2?.invokeExact(
                    dict,
                    setObjSel,
                    MacObjC.nsNumber(metadata.durationMs / 1000.0),
                    MacObjC.nsString("playbackDuration"),
                )
            }
            MacObjC.msgSendVoid2?.invokeExact(
                dict,
                setObjSel,
                MacObjC.nsNumber(metadata.positionMs / 1000.0),
                MacObjC.nsString("MPNowPlayingInfoPropertyElapsedPlaybackTime"),
            )
            MacObjC.msgSendVoid2?.invokeExact(
                dict,
                setObjSel,
                MacObjC.nsNumber(if (metadata.isPlaying) metadata.playbackSpeed.toDouble() else 0.0),
                MacObjC.nsString("MPNowPlayingInfoPropertyPlaybackRate"),
            )
            MacObjC.msgSendVoid1?.invokeExact(center, MacObjC.sel("setNowPlayingInfo:"), dict)
        }
    }

    override fun clear() {
        if (!ready) return
        runCatching {
            val centerCls = MacObjC.getClass("MPNowPlayingInfoCenter")
            val center = MacObjC.msgSendPtr0?.invokeExact(centerCls, MacObjC.sel("defaultCenter")) as MemorySegment
            if (center != MemorySegment.NULL) {
                MacObjC.msgSendVoid1?.invokeExact(center, MacObjC.sel("setNowPlayingInfo:"), MemorySegment.NULL)
            }
        }
    }
}

internal class WindowsSmtcBridge : DesktopSystemMediaBridge {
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
