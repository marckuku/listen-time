package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.PanamaNative
import io.github.marckuku.listentime.desktop.native.WinMediaNativeKit
import java.awt.AWTEvent
import java.awt.Component
import java.awt.Cursor
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.AWTEventListener
import java.awt.event.MouseEvent
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import javax.swing.SwingUtilities

internal data class IntRectDp(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
)

/**
 * Shared handle to the native Windows 11 Win32 frame subclass (`WM_NCCALCSIZE` + `WM_NCHITTEST`)
 * so Compose's custom title bar can push exact button & drag-strip bounds (in logical dp) to Win32
 * for native Snap Layouts (`HTMAXBUTTON`), double-click maximize (`HTCAPTION`), and Aero Snap.
 */
internal object DesktopWindowFrameController {
    @Volatile
    private var nativeHandle: MemorySegment = MemorySegment.NULL

    val nativeActive: Boolean
        get() = DesktopOs.current == DesktopOs.Windows && nativeHandle != MemorySegment.NULL

    private val fnInstall: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_winframe_install",
                FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                ),
            )
        }
    }

    private val fnUpdateMetrics: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_winframe_update_metrics",
                FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT,
                ),
            )
        }
    }

    private val fnUninstall: MethodHandle? by lazy {
        WinMediaNativeKit.winMediaLookup?.let {
            PanamaNative.downcall(
                it,
                "lt_winframe_uninstall",
                FunctionDescriptor.ofVoid(ValueLayout.ADDRESS),
            )
        }
    }

    fun installWindowsNative(windowTitle: String, minWidthDp: Int, minHeightDp: Int): Boolean {
        if (DesktopOs.current != DesktopOs.Windows) return false
        val install = fnInstall ?: return false
        if (nativeHandle != MemorySegment.NULL) return true
        return runCatching {
            Arena.ofConfined().use { local ->
                val titleSeg = local.allocateFrom(windowTitle)
                val ptr = install.invoke(titleSeg, minWidthDp, minHeightDp) as MemorySegment
                if (ptr != MemorySegment.NULL) {
                    nativeHandle = ptr
                    true
                } else {
                    false
                }
            }
        }.getOrDefault(false)
    }

    fun updateMetrics(
        titleBarHeightDp: Int,
        dragLeftDp: Int,
        dragRightDp: Int,
        minRect: IntRectDp,
        maxRect: IntRectDp,
        closeRect: IntRectDp,
    ) {
        val ptr = nativeHandle
        if (ptr == MemorySegment.NULL) return
        val fn = fnUpdateMetrics ?: return
        runCatching {
            fn.invoke(
                ptr,
                titleBarHeightDp,
                dragLeftDp,
                dragRightDp,
                minRect.left, minRect.top, minRect.right, minRect.bottom,
                maxRect.left, maxRect.top, maxRect.right, maxRect.bottom,
                closeRect.left, closeRect.top, closeRect.right, closeRect.bottom,
            )
        }
    }

    fun uninstall() {
        val ptr = nativeHandle
        nativeHandle = MemorySegment.NULL
        if (ptr != MemorySegment.NULL) {
            runCatching { fnUninstall?.invoke(ptr) }
        }
    }
}

/**
 * Restores native-feeling window ergonomics for undecorated Windows & Linux windows:
 * - Windows: installs native Win32 `SetWindowSubclass` (`WM_NCCALCSIZE` + `WM_NCHITTEST` with `HTMAXBUTTON`
 *   Snap Layouts, `HTCAPTION` drag/double-click maximize/Aero Snap, 8-direction border resize, DWM rounded corners & shadow);
 *   falls back to AWT border resize & double-click if the native DLL is unavailable.
 * - Linux: AWT 8-direction border/corner resize & double-click maximize on the top bar.
 */
internal fun installDesktopWindowFrameEnhancer(
    window: Window,
    windowTitle: String,
    isMaximized: () -> Boolean,
    onToggleMaximize: () -> Unit,
    onBoundsAdjusted: (x: Int, y: Int, width: Int, height: Int) -> Unit,
): () -> Unit {
    if (DesktopOs.current == DesktopOs.Mac) return {}

    var winNativeInstalled = false
    if (DesktopOs.current == DesktopOs.Windows) {
        SwingUtilities.invokeLater {
            winNativeInstalled = DesktopWindowFrameController.installWindowsNative(
                windowTitle = windowTitle,
                minWidthDp = SavedWindowBounds.MinWidth,
                minHeightDp = SavedWindowBounds.MinHeight,
            )
            if (!winNativeInstalled) {
                applyWindowsRoundedCornersFallback(windowTitle)
            }
        }
    }

    var activeEdge = ResizeEdge.None
    var dragStartScreenX = 0
    var dragStartScreenY = 0
    var dragStartBounds: Rectangle? = null
    var appliedResizeCursor = false

    fun setWindowCursor(cursorType: Int) {
        val next = Cursor.getPredefinedCursor(cursorType)
        if (window.cursor.type != cursorType) {
            window.cursor = next
        }
    }

    val listener = AWTEventListener { event ->
        // When Windows native Win32 subclass is active, Windows natively handles borders, drag, double-click & Snap Layouts.
        if (DesktopWindowFrameController.nativeActive) return@AWTEventListener

        val mouse = event as? MouseEvent ?: return@AWTEventListener
        val source = mouse.source as? Component ?: return@AWTEventListener
        val sourceWindow = if (source is Window) source else SwingUtilities.getWindowAncestor(source)
        if (sourceWindow !== window) return@AWTEventListener

        val screenPt = mouse.locationOnScreen
        val bounds = window.bounds
        val localX = screenPt.x - bounds.x
        val localY = screenPt.y - bounds.y

        when (mouse.id) {
            MouseEvent.MOUSE_MOVED -> {
                if (isMaximized() || activeEdge != ResizeEdge.None) {
                    if (appliedResizeCursor && isMaximized()) {
                        setWindowCursor(Cursor.DEFAULT_CURSOR)
                        appliedResizeCursor = false
                    }
                    return@AWTEventListener
                }
                val edge = hitTestEdge(localX, localY, bounds.width, bounds.height)
                if (edge != ResizeEdge.None) {
                    setWindowCursor(edge.cursorType)
                    appliedResizeCursor = true
                } else if (appliedResizeCursor) {
                    setWindowCursor(Cursor.DEFAULT_CURSOR)
                    appliedResizeCursor = false
                }
            }

            MouseEvent.MOUSE_PRESSED -> {
                if (mouse.button != MouseEvent.BUTTON1) return@AWTEventListener
                if (!isMaximized()) {
                    val edge = hitTestEdge(localX, localY, bounds.width, bounds.height)
                    if (edge != ResizeEdge.None) {
                        activeEdge = edge
                        dragStartScreenX = screenPt.x
                        dragStartScreenY = screenPt.y
                        dragStartBounds = Rectangle(bounds)
                        setWindowCursor(edge.cursorType)
                        appliedResizeCursor = true
                        mouse.consume()
                        return@AWTEventListener
                    }
                }
                if (mouse.clickCount == 2 &&
                    localY in 6..38 &&
                    localX in 12..(bounds.width - 144).coerceAtLeast(12)
                ) {
                    onToggleMaximize()
                }
            }

            MouseEvent.MOUSE_DRAGGED -> {
                val edge = activeEdge
                val startBounds = dragStartBounds ?: return@AWTEventListener
                if (edge == ResizeEdge.None || isMaximized()) return@AWTEventListener

                val dx = screenPt.x - dragStartScreenX
                val dy = screenPt.y - dragStartScreenY
                val minW = window.minimumSize.width.coerceAtLeast(SavedWindowBounds.MinWidth)
                val minH = window.minimumSize.height.coerceAtLeast(SavedWindowBounds.MinHeight)

                var nextX = startBounds.x
                var nextY = startBounds.y
                var nextW = startBounds.width
                var nextH = startBounds.height

                if (edge.left) {
                    val w = (startBounds.width - dx).coerceAtLeast(minW)
                    nextX = startBounds.x + (startBounds.width - w)
                    nextW = w
                }
                if (edge.right) {
                    nextW = (startBounds.width + dx).coerceAtLeast(minW)
                }
                if (edge.top) {
                    val h = (startBounds.height - dy).coerceAtLeast(minH)
                    nextY = startBounds.y + (startBounds.height - h)
                    nextH = h
                }
                if (edge.bottom) {
                    nextH = (startBounds.height + dy).coerceAtLeast(minH)
                }

                window.setBounds(nextX, nextY, nextW, nextH)
                onBoundsAdjusted(nextX, nextY, nextW, nextH)
                mouse.consume()
            }

            MouseEvent.MOUSE_RELEASED -> {
                if (activeEdge != ResizeEdge.None) {
                    activeEdge = ResizeEdge.None
                    dragStartBounds = null
                    setWindowCursor(Cursor.DEFAULT_CURSOR)
                    appliedResizeCursor = false
                    mouse.consume()
                }
            }

            MouseEvent.MOUSE_EXITED -> {
                if (activeEdge == ResizeEdge.None && appliedResizeCursor) {
                    setWindowCursor(Cursor.DEFAULT_CURSOR)
                    appliedResizeCursor = false
                }
            }
        }
    }

    runCatching {
        Toolkit.getDefaultToolkit().addAWTEventListener(
            listener,
            AWTEvent.MOUSE_EVENT_MASK or AWTEvent.MOUSE_MOTION_EVENT_MASK,
        )
    }

    return {
        DesktopWindowFrameController.uninstall()
        runCatching {
            Toolkit.getDefaultToolkit().removeAWTEventListener(listener)
        }
        if (appliedResizeCursor) {
            runCatching { setWindowCursor(Cursor.DEFAULT_CURSOR) }
        }
    }
}

private enum class ResizeEdge(
    val left: Boolean = false,
    val right: Boolean = false,
    val top: Boolean = false,
    val bottom: Boolean = false,
    val cursorType: Int = Cursor.DEFAULT_CURSOR,
) {
    None,
    Left(left = true, cursorType = Cursor.W_RESIZE_CURSOR),
    Right(right = true, cursorType = Cursor.E_RESIZE_CURSOR),
    Top(top = true, cursorType = Cursor.N_RESIZE_CURSOR),
    Bottom(bottom = true, cursorType = Cursor.S_RESIZE_CURSOR),
    TopLeft(left = true, top = true, cursorType = Cursor.NW_RESIZE_CURSOR),
    TopRight(right = true, top = true, cursorType = Cursor.NE_RESIZE_CURSOR),
    BottomLeft(left = true, bottom = true, cursorType = Cursor.SW_RESIZE_CURSOR),
    BottomRight(right = true, bottom = true, cursorType = Cursor.SE_RESIZE_CURSOR),
}

private fun hitTestEdge(x: Int, y: Int, width: Int, height: Int): ResizeEdge {
    val border = 6
    val corner = 12
    val nearLeft = x in 0 until border
    val nearRight = x in (width - border) until width
    val nearTop = y in 0 until border
    val nearBottom = y in (height - border) until height
    val inCornerLeft = x in 0 until corner
    val inCornerRight = x in (width - corner) until width
    val inCornerTop = y in 0 until corner
    val inCornerBottom = y in (height - corner) until height

    return when {
        inCornerTop && inCornerLeft && (nearTop || nearLeft) -> ResizeEdge.TopLeft
        inCornerTop && inCornerRight && (nearTop || nearRight) -> ResizeEdge.TopRight
        inCornerBottom && inCornerLeft && (nearBottom || nearLeft) -> ResizeEdge.BottomLeft
        inCornerBottom && inCornerRight && (nearBottom || nearRight) -> ResizeEdge.BottomRight
        nearLeft -> ResizeEdge.Left
        nearRight -> ResizeEdge.Right
        nearTop -> ResizeEdge.Top
        nearBottom -> ResizeEdge.Bottom
        else -> ResizeEdge.None
    }
}

private fun applyWindowsRoundedCornersFallback(windowTitle: String) {
    runCatching {
        Arena.ofConfined().use { local ->
            val user32 = PanamaNative.loadLibrary(local, listOf("User32.dll", "user32")) ?: return@use
            val dwmapi = PanamaNative.loadLibrary(local, listOf("Dwmapi.dll", "dwmapi")) ?: return@use
            val findWindowW = PanamaNative.downcall(
                user32,
                "FindWindowW",
                FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS),
            ) ?: return@use
            val dwmSetWindowAttribute = PanamaNative.downcall(
                dwmapi,
                "DwmSetWindowAttribute",
                FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                ),
            ) ?: return@use

            val titleUtf16 = (windowTitle + "\u0000").toByteArray(Charsets.UTF_16LE)
            val titleSeg = local.allocate(titleUtf16.size.toLong(), 2L)
            titleSeg.copyFrom(MemorySegment.ofArray(titleUtf16))
            val hwnd = findWindowW.invoke(MemorySegment.NULL, titleSeg) as MemorySegment
            if (hwnd == MemorySegment.NULL) return@use

            val pref = local.allocate(ValueLayout.JAVA_INT)
            pref.set(ValueLayout.JAVA_INT, 0L, 2)
            dwmSetWindowAttribute.invoke(hwnd, 33, pref, 4) as Int
        }
    }
}
