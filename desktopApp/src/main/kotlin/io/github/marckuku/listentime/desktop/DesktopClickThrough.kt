package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.MacObjC
import io.github.marckuku.listentime.desktop.native.PanamaNative
import io.github.marckuku.listentime.desktop.native.WinMediaNativeKit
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

    private val setWindowPos by lazy {
        user32?.let {
            PanamaNative.downcall(
                it,
                "SetWindowPos",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                ),
            )
        }
    }

    private val linuxClickThrough by lazy {
        if (DesktopOs.current != DesktopOs.Linux) null
        else WinMediaNativeKit.linuxBridgeLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_linux_set_x11_click_through",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT),
            )
        }
    }

    fun apply(window: Window, windowTitle: String, locked: Boolean) {
        // Floating lyrics must never steal keyboard/IME focus from the main window or external apps.
        runCatching {
            window.focusableWindowState = false
        }
        when (DesktopOs.current) {
            DesktopOs.Windows -> applyWindowsClickThrough(windowTitle, locked)
            DesktopOs.Mac -> applyMacClickThrough(windowTitle, locked)
            DesktopOs.Linux -> {
                val applied = applyLinuxX11ClickThrough(windowTitle, locked)
                runCatching {
                    // Keep the window enabled when X11 ShapeInput succeeded or unlocked; only fall back to disabling on pure Wayland/headless.
                    window.isEnabled = if (applied) true else !locked
                }
            }
        }
    }

    private fun applyLinuxX11ClickThrough(windowTitle: String, locked: Boolean): Boolean {
        val fn = linuxClickThrough ?: return false
        return runCatching {
            Arena.ofConfined().use { local ->
                (fn.invoke(local.allocateFrom(windowTitle), if (locked) 1 else 0) as Int) != 0
            }
        }.getOrDefault(false)
    }

    private fun applyWindowsClickThrough(windowTitle: String, locked: Boolean) {
        val find = findWindowW ?: return
        val getLong = getWindowLongPtrW ?: return
        val setLong = setWindowLongPtrW ?: return
        val setPos = setWindowPos
        runCatching {
            Arena.ofConfined().use { local ->
                val titleUtf16 = (windowTitle + "\u0000").toByteArray(Charsets.UTF_16LE)
                val seg = local.allocate(titleUtf16.size.toLong(), 2L)
                seg.copyFrom(MemorySegment.ofArray(titleUtf16))
                val hwnd = find.invoke(MemorySegment.NULL, seg) as MemorySegment
                if (hwnd == MemorySegment.NULL) return@use
                val current = getLong.invoke(hwnd, GwlExStyle) as Long
                val updated = if (locked) {
                    current or WsExLayered or WsExTransparent
                } else {
                    (current or WsExLayered) and WsExTransparent.inv()
                }
                setLong.invoke(hwnd, GwlExStyle, updated) as Long
                setPos?.invoke(
                    hwnd,
                    MemorySegment.NULL,
                    0,
                    0,
                    0,
                    0,
                    SwpNoMove or SwpNoSize or SwpNoZOrder or SwpNoActivate or SwpFrameChanged,
                )
            }
        }
    }

    private fun applyMacClickThrough(windowTitle: String, locked: Boolean) {
        if (!MacObjC.isAvailable) return
        MacObjC.loadFramework("/System/Library/Frameworks/AppKit.framework/AppKit")
        runCatching {
            val appCls = MacObjC.getClass("NSApplication")
            val sharedApp = MacObjC.sendPtr(appCls, "sharedApplication")
            if (sharedApp == MemorySegment.NULL) return@runCatching
            val windows = MacObjC.sendPtr(sharedApp, "windows")
            if (windows == MemorySegment.NULL) return@runCatching
            val nsNumberCls = MacObjC.getClass("NSNumber")
            val nsDictCls = MacObjC.getClass("NSDictionary")
            if (nsNumberCls == MemorySegment.NULL || nsDictCls == MemorySegment.NULL) return@runCatching

            val count = MacObjC.sendLong(windows, "count")
            for (i in 0 until count) {
                val nsWin = MacObjC.sendPtrLong(windows, "objectAtIndex:", i)
                if (nsWin == MemorySegment.NULL) continue
                val level = MacObjC.sendLong(nsWin, "level")
                if (level <= 0L) continue
                val title = MacObjC.nsStringToKotlin(MacObjC.sendPtr(nsWin, "title"))
                // Match ONLY the floating desktop lyrics window by title so Compose Popups / SharedMenus are never touched.
                if (title != windowTitle) continue

                val ignoresVal = MacObjC.sendPtrLong(nsNumberCls, "numberWithLong:", if (locked) 1L else 0L)
                val ignoresDict = MacObjC.sendPtr(
                    nsDictCls,
                    "dictionaryWithObject:forKey:",
                    ignoresVal,
                    MacObjC.nsString("ignoresMouseEvents"),
                )
                if (ignoresDict != MemorySegment.NULL) {
                    MacObjC.performOnMainThread(nsWin, "setValuesForKeysWithDictionary:", ignoresDict, waitUntilDone = false)
                }

                // Join all macOS Spaces and stay visible over fullscreen apps.
                val behaviorVal = MacObjC.sendPtrLong(nsNumberCls, "numberWithLong:", MacCollectionBehaviorOverlay)
                val behaviorDict = MacObjC.sendPtr(
                    nsDictCls,
                    "dictionaryWithObject:forKey:",
                    behaviorVal,
                    MacObjC.nsString("collectionBehavior"),
                )
                if (behaviorDict != MemorySegment.NULL) {
                    MacObjC.performOnMainThread(nsWin, "setValuesForKeysWithDictionary:", behaviorDict, waitUntilDone = false)
                }
                break
            }
        }
    }

    private const val GwlExStyle = -20
    private const val WsExTransparent = 0x00000020L
    private const val WsExLayered = 0x00080000L
    private const val SwpNoSize = 0x0001
    private const val SwpNoMove = 0x0002
    private const val SwpNoZOrder = 0x0004
    private const val SwpNoActivate = 0x0010
    private const val SwpFrameChanged = 0x0020
    private const val MacCollectionBehaviorOverlay = (1L shl 0) or (1L shl 8) // CanJoinAllSpaces | FullScreenAuxiliary
}
