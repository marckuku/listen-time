package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.MacObjC
import io.github.marckuku.listentime.desktop.native.PanamaNative
import java.awt.Window
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout

/**
 * Configures OS-level mouse click-through for the floating desktop lyrics window when locked.
 * - Windows: toggles `WS_EX_LAYERED | WS_EX_TRANSPARENT` via Panama FFM `User32.dll`
 * - macOS: toggles `NSWindow.setIgnoresMouseEvents:` for the matching floating window via Panama FFM
 * - Fallback: updates AWT `isFocusableWindow` cleanly without crashing
 */
internal object DesktopClickThrough {
    private val arena: Arena = Arena.ofShared()
    private val user32 by lazy {
        if (DesktopOs.current != DesktopOs.Windows) null
        else PanamaNative.loadLibrary(arena, listOf("User32.dll", "user32"))
    }
    private val findWindowW by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "FindWindowW",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            )
        }
    }
    private val getWindowLongPtrW by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "GetWindowLongPtrW",
                FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT),
            )
        }
    }
    private val setWindowLongPtrW by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "SetWindowLongPtrW",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_LONG,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG,
                ),
            )
        }
    }

    fun apply(window: Window, windowTitle: String, locked: Boolean) {
        runCatching {
            window.focusableWindowState = !locked
        }
        when (DesktopOs.current) {
            DesktopOs.Windows -> applyWindowsClickThrough(windowTitle, locked)
            DesktopOs.Mac -> applyMacClickThrough(locked)
            DesktopOs.Linux -> Unit
        }
    }

    private fun applyWindowsClickThrough(windowTitle: String, locked: Boolean) {
        val find = findWindowW ?: return
        val getLong = getWindowLongPtrW ?: return
        val setLong = setWindowLongPtrW ?: return
        runCatching {
            Arena.ofConfined().use { local ->
                val titleUtf16 = (windowTitle + "\u0000").toByteArray(Charsets.UTF_16LE)
                val seg = local.allocate(titleUtf16.size.toLong(), 2L)
                seg.copyFrom(MemorySegment.ofArray(titleUtf16))
                val hwnd = find.invokeExact(MemorySegment.NULL, seg) as MemorySegment
                if (hwnd == MemorySegment.NULL) return@use
                val current = getLong.invokeExact(hwnd, GwlExStyle) as Long
                val updated = if (locked) {
                    current or WsExLayered or WsExTransparent
                } else {
                    (current or WsExLayered) and WsExTransparent.inv()
                }
                setLong.invokeExact(hwnd, GwlExStyle, updated) as Long
            }
        }
    }

    private fun applyMacClickThrough(locked: Boolean) {
        if (!MacObjC.isAvailable) return
        MacObjC.loadFramework("/System/Library/Frameworks/AppKit.framework/AppKit")
        runCatching {
            val appCls = MacObjC.getClass("NSApplication")
            val sharedApp = MacObjC.msgSendPtr0?.invokeExact(appCls, MacObjC.sel("sharedApplication")) as MemorySegment
            if (sharedApp == MemorySegment.NULL) return@runCatching
            val windows = MacObjC.msgSendPtr0?.invokeExact(sharedApp, MacObjC.sel("windows")) as MemorySegment
            if (windows == MemorySegment.NULL) return@runCatching
            val count = MacObjC.msgSendLong0?.invokeExact(windows, MacObjC.sel("count")) as Long
            val objAtIndexSel = MacObjC.sel("objectAtIndex:")
            val levelSel = MacObjC.sel("level")
            val ignoresSel = MacObjC.sel("setIgnoresMouseEvents:")
            val msgSendPtrLong = PanamaNative.downcall(
                PanamaNative.loadLibrary(arena, listOf("/usr/lib/libobjc.A.dylib")) ?: return@runCatching,
                "objc_msgSend",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG),
            ) ?: return@runCatching
            for (i in 0 until count) {
                val nsWin = msgSendPtrLong.invokeExact(windows, objAtIndexSel, i) as MemorySegment
                if (nsWin == MemorySegment.NULL) continue
                val level = MacObjC.msgSendLong0?.invokeExact(nsWin, levelSel) as Long
                // Only modify floating always-on-top overlay windows (level > NSNormalWindowLevel = 0).
                if (level > 0L) {
                    val flag: Byte = if (locked) 1 else 0
                    MacObjC.msgSendVoidBool?.invokeExact(nsWin, ignoresSel, flag)
                }
            }
        }
    }

    private const val GwlExStyle = -20
    private const val WsExTransparent = 0x00000020L
    private const val WsExLayered = 0x00080000L
}
