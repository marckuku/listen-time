package io.github.marckuku.listentime.desktop

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.PanamaNative
import io.github.marckuku.listentime.desktop.native.WinMediaNativeKit
import java.awt.Frame
import java.awt.Insets
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.HierarchyEvent
import java.awt.event.HierarchyListener
import java.beans.PropertyChangeListener
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemoryLayout
import java.lang.foreign.MemorySegment
import java.lang.foreign.SymbolLookup
import java.lang.foreign.ValueLayout.ADDRESS
import java.lang.foreign.ValueLayout.JAVA_INT
import java.lang.foreign.ValueLayout.JAVA_LONG
import java.lang.foreign.ValueLayout.JAVA_SHORT
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.function.Function
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Window control button identities for Windows & Linux custom title bars.
 */
internal enum class DesktopWindowControl {
    Minimize,
    Maximize,
    Close,
}

/**
 * Which window controls sit on each side of the title bar (respects GNOME/GTK `button-layout` on Linux).
 */
internal data class DesktopControlsLayout(
    val leading: List<DesktopWindowControl> = emptyList(),
    val trailing: List<DesktopWindowControl> = listOf(
        DesktopWindowControl.Minimize,
        DesktopWindowControl.Maximize,
        DesktopWindowControl.Close,
    ),
)

internal val linuxDesktopControlsLayout: DesktopControlsLayout by lazy {
    if (DesktopOs.current != DesktopOs.Linux) {
        DesktopControlsLayout()
    } else {
        detectGtkButtonLayout() ?: DesktopControlsLayout()
    }
}

private fun detectGtkButtonLayout(): DesktopControlsLayout? = runCatching {
    val proc = ProcessBuilder("gsettings", "get", "org.gnome.desktop.wm.preferences", "button-layout")
        .redirectErrorStream(true)
        .start()
    if (!proc.waitFor(1, TimeUnit.SECONDS)) {
        proc.destroy()
        return@runCatching null
    }
    if (proc.exitValue() != 0) return@runCatching null
    val raw = proc.inputStream.bufferedReader().readText().trim().trim('\'', '"')
    if (':' !in raw) return@runCatching null
    val (leadRaw, trailRaw) = raw.split(':', limit = 2)
    fun String.parseControls(): List<DesktopWindowControl> =
        split(',').mapNotNull { token ->
            when (token.trim().lowercase()) {
                "minimize" -> DesktopWindowControl.Minimize
                "maximize" -> DesktopWindowControl.Maximize
                "close" -> DesktopWindowControl.Close
                else -> null
            }
        }
    val leading = leadRaw.parseControls()
    val trailing = trailRaw.parseControls()
    if (leading.isEmpty() && trailing.isEmpty()) null else DesktopControlsLayout(leading = leading, trailing = trailing)
}.getOrNull()

/**
 * Native Windows 10/11 frame integration for an undecorated ComposeWindow (following the proven
 * `youndie/appframe` architecture verified on Windows 11 25H2 + JDK 25):
 *
 * - Adds ONLY `WS_THICKFRAME` (never `WS_CAPTION`) and answers `WM_NCCALCSIZE` with `0` so no
 *   native white titlebar/border strip appears while Aero Snap & Win+Arrow work natively.
 * - Subclasses BOTH the top-level `ComposeWindow` (`frame`) AND Compose's child Skia canvas
 *   (`GetWindow(frame, GW_CHILD)`):
 *   - Over [maximizeButton] (excluding top [resizeStrip]), the child canvas returns `HTTRANSPARENT`
 *     and the frame returns `HTMAXBUTTON`, enabling Windows 11 Snap Layouts flyout on hover.
 *   - Non-client mouse messages over `HTMAXBUTTON` are synchronously forwarded to `canvas` so
 *     Compose hover fill and click handling keep working cleanly.
 * - Hands titlebar drags past 4px (`SM_CXDRAG`) to Windows' native move loop (`SC_MOVE | HTCAPTION`),
 *   restoring maximized/snapped windows under the cursor and supporting full Aero Snap.
 * - Answers `WM_GETMINMAXINFO` with the monitor's physical `rcWork` so maximizing never covers the taskbar.
 * - Applies Windows 11 DWM rounded corners (`DWMWCP_ROUND`) and light/dark frame border polarity.
 * - Restores HiDPI bounds cleanly after exiting fullscreen on Direct3D JDKs.
 */
internal class DesktopWindowSystemFrame private constructor(
    private val user32: WinUser32,
    private val window: ComposeWindow,
) {
    /** Maximize button bounds inside the window, in physical pixels. Written on Compose thread, read on AWT thread. */
    @Volatile
    var maximizeButton: Rectangle? = null

    /** Top resize strip thickness in physical pixels when floating (0 when maximized). */
    @Volatile
    var resizeStrip: Int = 0

    @Volatile
    private var darkMode: Boolean = false

    @Volatile
    private var frame: Long = 0L

    @Volatile
    private var canvas: Long = 0L

    @Volatile
    private var active: Boolean = false

    /** Accessed on the Win32 AWT thread only. */
    private var overButton: Boolean = false

    @Volatile
    private var pressedAt: Long = 0L

    private var wasFullscreen: Boolean = false

    private val onDisplayable = HierarchyListener { event ->
        if (event.changeFlags and HierarchyEvent.DISPLAYABILITY_CHANGED.toLong() != 0L) {
            attach()
        }
    }

    private val onResizable = PropertyChangeListener { applyStyle() }

    private val onBounds = object : ComponentAdapter() {
        override fun componentMoved(event: ComponentEvent) = placeAfterFullscreen()
        override fun componentResized(event: ComponentEvent) = placeAfterFullscreen()
    }

    private fun install() {
        attach()
        window.addHierarchyListener(onDisplayable)
        window.addPropertyChangeListener("resizable", onResizable)
        window.addComponentListener(onBounds)
    }

    fun uninstall() {
        window.removeHierarchyListener(onDisplayable)
        window.removePropertyChangeListener("resizable", onResizable)
        window.removeComponentListener(onBounds)
        maximizeButton = null
    }

    fun updateDarkTheme(dark: Boolean) {
        darkMode = dark
        val handle = frame
        if (handle != 0L) {
            user32.applyWindows11FrameAttributes(handle, dark)
        }
    }

    private fun attach() {
        val handle = if (window.isDisplayable) window.windowHandle else 0L
        if (handle == frame) return
        frame = handle
        active = false
        if (handle == 0L) return

        canvas = user32.firstChild(handle)
        user32.subclass(handle, ::onFrameMessage)
        if (canvas != 0L) {
            user32.subclass(canvas, ::onCanvasMessage)
        }
        applyStyle()
        user32.applyWindows11FrameAttributes(handle, darkMode)
    }

    private fun applyStyle() {
        val handle = frame
        if (handle == 0L) return
        val style = user32.getWindowLong(handle, GWL_STYLE)
        val wanted = if (window.isResizable) {
            style or WS_THICKFRAME
        } else {
            style and WS_THICKFRAME.inv()
        }
        active = window.isResizable
        if (wanted != style) {
            user32.setWindowLong(handle, GWL_STYLE, wanted)
            user32.refreshFrame(handle)
        }
    }

    private fun placeAfterFullscreen() {
        val screen = window.graphicsConfiguration ?: return
        val isFullscreen = screen.device.fullScreenWindow === window
        val left = wasFullscreen && !isFullscreen
        wasFullscreen = isFullscreen
        if (!left || frame == 0L || window.extendedState and Frame.MAXIMIZED_BOTH != 0) return
        val scale = screen.defaultTransform
        user32.placeWindow(frame, physicalBoundsOf(window.bounds, screen.bounds, scale.scaleX, scale.scaleY))
    }

    fun startMove(): Boolean =
        active && canvas != 0L && user32.postMessage(frame, WM_NCLBUTTONDOWN, HTCAPTION, pressedAt)

    private fun onFrameMessage(
        message: Int,
        wParam: Long,
        lParam: Long,
        original: () -> Long,
    ): Long {
        if (message == WM_GETMINMAXINFO) {
            return original().also { user32.maximizeToWorkArea(frame, lParam) }
        }
        if (!active) return original()
        return when {
            message == WM_NCCALCSIZE && wParam != 0L -> 0L

            message == WM_NCHITTEST -> {
                if (canvas != 0L && isOverButton(lParam)) HTMAXBUTTON else HTCLIENT
            }

            message == WM_NCMOUSELEAVE && overButton -> {
                overButton = false
                if (!user32.isPrimaryButtonDown()) {
                    user32.postMessage(canvas, WM_MOUSEMOVE, 0L, OFF_SCREEN)
                }
                original()
            }

            message == WM_NCLBUTTONDOWN && wParam == HTCAPTION -> {
                moveWithPointer(pressed = lParam)
                0L
            }

            wParam == HTMAXBUTTON -> {
                forwardFromButton(message, lParam) ?: original()
            }

            else -> original()
        }
    }

    private fun onCanvasMessage(
        message: Int,
        @Suppress("UNUSED_PARAMETER") wParam: Long,
        lParam: Long,
        original: () -> Long,
    ): Long {
        if (message == WM_LBUTTONDOWN || message == WM_LBUTTONDBLCLK) {
            pressedAt = user32.messagePosition()
        }
        return if (active && message == WM_NCHITTEST && isOverButton(lParam)) {
            HTTRANSPARENT
        } else {
            original()
        }
    }

    private fun isOverButton(screen: Long): Boolean {
        val btn = maximizeButton ?: return false
        val point = user32.screenToClient(frame, screen)
        val x = packedX(point)
        val y = packedY(point)
        return y >= resizeStrip && btn.contains(x, y)
    }

    private fun forwardFromButton(message: Int, screen: Long): Long? {
        val client = when (message) {
            WM_NCMOUSEMOVE -> WM_MOUSEMOVE
            WM_NCLBUTTONDOWN -> WM_LBUTTONDOWN
            WM_NCLBUTTONUP -> WM_LBUTTONUP
            WM_NCLBUTTONDBLCLK -> WM_LBUTTONDBLCLK
            else -> return null
        }
        if (message == WM_NCMOUSEMOVE && !overButton) {
            overButton = user32.trackNonClientLeave(frame)
        }
        val pressed = client == WM_LBUTTONDOWN || client == WM_LBUTTONDBLCLK
        user32.sendMessage(
            canvas,
            client,
            if (pressed) MK_LBUTTON else 0L,
            user32.screenToClient(canvas, screen),
        )
        return 0L
    }

    private fun moveWithPointer(pressed: Long) {
        if (!user32.isPrimaryButtonDown()) return
        user32.releaseCapture()
        catchUpWith(pressed)
        user32.sendMessage(frame, WM_SYSCOMMAND, SC_MOVE_BY_CAPTION, pressed)
        user32.sendMessage(
            canvas,
            WM_LBUTTONUP,
            0L,
            user32.screenToClient(canvas, user32.messagePosition()),
        )
    }

    private fun catchUpWith(pressed: Long) {
        val maximized = user32.getWindowLong(frame, GWL_STYLE) and WS_MAXIMIZE != 0L
        if (maximized || user32.isArranged(frame)) return
        val pointer = user32.cursorPosition()
        val origin = user32.screenToClient(frame, 0L)
        user32.moveWindow(
            frame,
            x = packedX(pointer) - packedX(pressed) - packedX(origin),
            y = packedY(pointer) - packedY(pressed) - packedY(origin),
        )
    }

    companion object {
        fun of(window: Window): DesktopWindowSystemFrame? {
            if (DesktopOs.current != DesktopOs.Windows) return null
            val composeWindow = window as? ComposeWindow ?: return null
            if (!composeWindow.isUndecorated) return null
            val u32 = WinUser32.instance ?: return null
            return DesktopWindowSystemFrame(u32, composeWindow).apply { install() }
        }
    }
}

internal val LocalDesktopSystemFrame: ProvidableCompositionLocal<DesktopWindowSystemFrame?> =
    staticCompositionLocalOf { null }

/**
 * Keeps `Frame.maximizedBounds` on the active monitor's work area on Windows as a fallback when
 * [DesktopWindowSystemFrame] is unavailable.
 */
internal fun Frame.keepMaximizedBoundsOnWorkArea(): () -> Unit {
    if (DesktopOs.current != DesktopOs.Windows || !isUndecorated) return {}

    fun update() {
        val config = graphicsConfiguration ?: return
        val screen = config.bounds
        val insets: Insets = Toolkit.getDefaultToolkit().getScreenInsets(config)
        maximizedBounds = Rectangle(
            screen.x + insets.left,
            screen.y + insets.top,
            screen.width - insets.left - insets.right,
            screen.height - insets.top - insets.bottom,
        )
    }

    val listener = object : ComponentAdapter() {
        override fun componentMoved(e: ComponentEvent) = update()
        override fun componentShown(e: ComponentEvent) = update()
    }
    update()
    addComponentListener(listener)
    return { removeComponentListener(listener) }
}

/**
 * Linux X11/XWayland `_NET_WM_MOVERESIZE` helper so dragging hands off cleanly to GNOME Mutter / KDE KWin.
 */
private object LinuxX11WindowMove {
    private val fnStartMove: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Linux) return@lazy null
        WinMediaNativeKit.linuxBridgeLookup?.let { lookup ->
            PanamaNative.downcall(
                lookup,
                "lt_linux_x11_start_move",
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT),
            )
        }
    }

    fun startMove(windowTitle: String, rootX: Int, rootY: Int): Boolean {
        val fn = fnStartMove ?: return false
        if (windowTitle.isBlank()) return false
        return runCatching {
            Arena.ofConfined().use { local ->
                (fn.invoke(local.allocateFrom(windowTitle), rootX, rootY) as Int) != 0
            }
        }.getOrDefault(false)
    }
}

private const val DRAG_THRESHOLD_PX = 4

/**
 * Draggable titlebar / drag strip wrapper for Windows & Linux:
 * - Waits for a 4px pointer threshold (`SM_CXDRAG`) so micro-jitter during clicks never drags the window.
 * - Windows: hands off to Windows' native move loop ([DesktopWindowSystemFrame.startMove]) for full Aero Snap
 *   and proportional maximized-window restore.
 * - Linux: attempts X11/XWayland `_NET_WM_MOVERESIZE` WM handoff, falling back to restoring a maximized window
 *   under the cursor before moving via `window.setLocation`.
 * - macOS: delegates to Compose's [WindowDraggableArea].
 */
@Composable
internal fun WindowScope.DesktopTitleBarDragArea(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (DesktopOs.current == DesktopOs.Mac) {
        WindowDraggableArea(modifier = modifier, content = content)
        return
    }

    val hostWindow = window
    val systemFrame = LocalDesktopSystemFrame.current
    Box(
        modifier = modifier.pointerInput(hostWindow, systemFrame) {
            awaitEachGesture {
                awaitFirstDown()
                dragDesktopWindow(hostWindow, systemFrame)
            }
        },
        propagateMinConstraints = true,
    ) {
        content()
    }
}

private suspend fun AwaitPointerEventScope.dragDesktopWindow(
    window: Window,
    systemFrame: DesktopWindowSystemFrame?,
) {
    val start = MouseInfo.getPointerInfo()?.location ?: return
    val bounds = window.bounds
    val across = if (bounds.width > 0) (start.x - bounds.x).toDouble() / bounds.width else 0.0
    val down = start.y - bounds.y
    var moving = false
    var handedOver = false

    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.none { it.pressed }) return
        if (handedOver) continue
        val pointer = MouseInfo.getPointerInfo()?.location ?: continue

        if (!moving) {
            if (abs(pointer.x - start.x) <= DRAG_THRESHOLD_PX && abs(pointer.y - start.y) <= DRAG_THRESHOLD_PX) {
                continue
            }
            moving = true
            handedOver = when (DesktopOs.current) {
                DesktopOs.Windows -> systemFrame?.startMove() == true
                DesktopOs.Linux -> {
                    val title = (window as? Frame)?.title.orEmpty()
                    LinuxX11WindowMove.startMove(title, pointer.x, pointer.y)
                }
                else -> false
            }
            if (handedOver) continue
            if (window is Frame && window.extendedState and Frame.MAXIMIZED_BOTH != 0) {
                window.extendedState = window.extendedState and Frame.MAXIMIZED_BOTH.inv()
            }
        }

        val nextX = pointer.x - (across * window.width).roundToInt()
        val nextY = pointer.y - down
        window.setLocation(nextX, nextY)
    }
}

/**
 * Toggles maximize/restore on double-click **release** (so Windows resize mouse-move events never
 * fight with a still-held pointer in [DesktopTitleBarDragArea]).
 */
internal fun Modifier.doubleClickToToggleMaximized(
    windowState: WindowState,
    onToggleMaximize: () -> Unit,
): Modifier = pointerInput(windowState) {
    awaitEachGesture {
        awaitFirstDown()
        val firstUp = waitForUpOrCancellation() ?: return@awaitEachGesture
        awaitSecondDown(firstUp) ?: return@awaitEachGesture
        waitForUpOrCancellation() ?: return@awaitEachGesture
        onToggleMaximize()
    }
}

private suspend fun AwaitPointerEventScope.awaitSecondDown(firstUp: PointerInputChange): PointerInputChange? =
    withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
        val minUptime = firstUp.uptimeMillis + viewConfiguration.doubleTapMinTimeMillis
        var change: PointerInputChange
        do {
            change = awaitFirstDown()
        } while (change.uptimeMillis < minUptime)
        change
    }

// ---------------------------------------------------------------------------
// Win32 User32 / Dwmapi FFM bindings (JDK 22+ Panama Foreign Function API)
// ---------------------------------------------------------------------------

private fun interface WinWindowProc {
    fun handle(message: Int, wParam: Long, lParam: Long, original: () -> Long): Long
}

private class WinUser32 private constructor(
    private val linker: Linker,
    private val user32: SymbolLookup,
    private val dwmapi: SymbolLookup?,
) {
    private val getWindowLong = bind(user32, "GetWindowLongPtrW", JAVA_LONG, JAVA_LONG, JAVA_INT)
    private val setWindowLong = bind(user32, "SetWindowLongPtrW", JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_LONG)
    private val callWindowProc = bind(user32, "CallWindowProcW", JAVA_LONG, JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_LONG, JAVA_LONG)
    private val defWindowProc = bind(user32, "DefWindowProcW", JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_LONG, JAVA_LONG)
    private val sendMessage = bind(user32, "SendMessageW", JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_LONG, JAVA_LONG)
    private val postMessage = bind(user32, "PostMessageW", JAVA_INT, JAVA_LONG, JAVA_INT, JAVA_LONG, JAVA_LONG)
    private val getWindow = bind(user32, "GetWindow", JAVA_LONG, JAVA_LONG, JAVA_INT)
    private val setWindowPos = bind(user32, "SetWindowPos", JAVA_INT, JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT, JAVA_INT)
    private val screenToClient = bind(user32, "ScreenToClient", JAVA_INT, JAVA_LONG, ADDRESS)
    private val getMessagePos = bind(user32, "GetMessagePos", JAVA_INT)
    private val getCursorPos = bind(user32, "GetCursorPos", JAVA_INT, ADDRESS)
    private val trackMouseEvent = bind(user32, "TrackMouseEvent", JAVA_INT, ADDRESS)
    private val releaseCapture = bind(user32, "ReleaseCapture", JAVA_INT)
    private val getAsyncKeyState = bind(user32, "GetAsyncKeyState", JAVA_SHORT, JAVA_INT)
    private val monitorFromWindow = bind(user32, "MonitorFromWindow", JAVA_LONG, JAVA_LONG, JAVA_INT)
    private val getMonitorInfo = bind(user32, "GetMonitorInfoW", JAVA_INT, JAVA_LONG, ADDRESS)
    private val getSystemMetrics = bind(user32, "GetSystemMetrics", JAVA_INT, JAVA_INT)

    private val isWindowArranged: MethodHandle? =
        user32.find("IsWindowArranged").orElse(null)?.let {
            linker.downcallHandle(it, FunctionDescriptor.of(JAVA_INT, JAVA_LONG))
        }

    private val dwmSetWindowAttribute: MethodHandle? =
        dwmapi?.find("DwmSetWindowAttribute")?.orElse(null)?.let {
            linker.downcallHandle(it, FunctionDescriptor.of(JAVA_INT, JAVA_LONG, JAVA_INT, ADDRESS, JAVA_INT))
        }

    private val dispatcher: Long = linker.upcallStub(
        MethodHandles.publicLookup()
            .findVirtual(
                Function::class.java,
                "apply",
                MethodType.methodType(Any::class.java, Any::class.java),
            )
            .bindTo(
                Function<Array<Any>, Any> { (window, message, wParam, lParam) ->
                    dispatch(window as Long, message as Int, wParam as Long, lParam as Long)
                },
            )
            .asCollector(Array<Any>::class.java, 4)
            .asType(
                MethodType.methodType(
                    Long::class.java,
                    Long::class.java,
                    Int::class.java,
                    Long::class.java,
                    Long::class.java,
                ),
            ),
        FunctionDescriptor.of(JAVA_LONG, JAVA_LONG, JAVA_INT, JAVA_LONG, JAVA_LONG),
        Arena.global(),
    ).address()

    private class Subclass(val original: Long, val proc: WinWindowProc)

    private val subclasses = ConcurrentHashMap<Long, Subclass>()

    private fun bind(lookup: SymbolLookup, name: String, result: MemoryLayout, vararg args: MemoryLayout): MethodHandle =
        linker.downcallHandle(lookup.find(name).get(), FunctionDescriptor.of(result, *args))

    fun subclass(window: Long, proc: WinWindowProc) {
        val existing = subclasses[window]
        if (existing != null) {
            subclasses[window] = Subclass(existing.original, proc)
            return
        }
        subclasses[window] = Subclass(getWindowLong(window, GWLP_WNDPROC), proc)
        setWindowLong(window, GWLP_WNDPROC, dispatcher)
    }

    private fun dispatch(window: Long, message: Int, wParam: Long, lParam: Long): Long {
        val subclass = subclasses[window]
            ?: return defWindowProc.invokeWithArguments(window, message, wParam, lParam) as Long
        if (message == WM_NCDESTROY) {
            subclasses.remove(window)
        }
        var answered: Long? = null
        val original = {
            answered ?: (callWindowProc.invokeWithArguments(subclass.original, window, message, wParam, lParam) as Long)
                .also { answered = it }
        }
        return try {
            subclass.proc.handle(message, wParam, lParam, original)
        } catch (_: Throwable) {
            original()
        }
    }

    fun applyWindows11FrameAttributes(window: Long, dark: Boolean) {
        val fn = dwmSetWindowAttribute ?: return
        runCatching {
            Arena.ofConfined().use { arena ->
                val roundPref = arena.allocate(JAVA_INT)
                roundPref.set(JAVA_INT, 0L, 2) // DWMWCP_ROUND
                fn.invokeWithArguments(window, DWMWA_WINDOW_CORNER_PREFERENCE, roundPref, 4)

                val darkVal = arena.allocate(JAVA_INT)
                darkVal.set(JAVA_INT, 0L, if (dark) 1 else 0)
                fn.invokeWithArguments(window, DWMWA_USE_IMMERSIVE_DARK_MODE, darkVal, 4)
            }
        }
    }

    fun getWindowLong(window: Long, index: Int): Long =
        getWindowLong.invokeWithArguments(window, index) as Long

    fun setWindowLong(window: Long, index: Int, value: Long): Long =
        setWindowLong.invokeWithArguments(window, index, value) as Long

    fun sendMessage(window: Long, message: Int, wParam: Long, lParam: Long): Long =
        sendMessage.invokeWithArguments(window, message, wParam, lParam) as Long

    fun postMessage(window: Long, message: Int, wParam: Long, lParam: Long): Boolean =
        postMessage.invokeWithArguments(window, message, wParam, lParam) as Int != 0

    fun firstChild(window: Long): Long =
        getWindow.invokeWithArguments(window, GW_CHILD) as Long

    fun refreshFrame(window: Long): Boolean =
        setWindowPos.invokeWithArguments(window, 0L, 0, 0, 0, 0, SWP_FRAME_CHANGED_ONLY) as Int != 0

    fun moveWindow(window: Long, x: Int, y: Int): Boolean =
        setWindowPos.invokeWithArguments(window, 0L, x, y, 0, 0, SWP_MOVE_ONLY) as Int != 0

    fun placeWindow(window: Long, bounds: Rectangle): Boolean =
        setWindowPos.invokeWithArguments(
            window, 0L, bounds.x, bounds.y, bounds.width, bounds.height, SWP_PLACE_ONLY,
        ) as Int != 0

    fun isArranged(window: Long): Boolean =
        isWindowArranged?.let { it.invokeWithArguments(window) as Int != 0 } ?: false

    fun screenToClient(window: Long, packed: Long): Long = withPoint { pt ->
        pt.set(JAVA_INT, 0L, packedX(packed))
        pt.set(JAVA_INT, INT_SIZE, packedY(packed))
        screenToClient.invokeWithArguments(window, pt) as Int
    }

    private inline fun withPoint(call: (MemorySegment) -> Int): Long = Arena.ofConfined().use { arena ->
        val pt = arena.allocate(2 * INT_SIZE, INT_SIZE)
        check(call(pt) != 0)
        packPoint(pt.get(JAVA_INT, 0L), pt.get(JAVA_INT, INT_SIZE))
    }

    fun cursorPosition(): Long = withPoint { pt -> getCursorPos.invokeWithArguments(pt) as Int }

    fun messagePosition(): Long = (getMessagePos.invokeWithArguments() as Int).toLong()

    fun trackNonClientLeave(window: Long): Boolean = Arena.ofConfined().use { arena ->
        val req = arena.allocate(TRACK_MOUSE_EVENT_SIZE, Long.SIZE_BYTES.toLong())
        req.set(JAVA_INT, 0L, TRACK_MOUSE_EVENT_SIZE.toInt())
        req.set(JAVA_INT, INT_SIZE, TME_LEAVE or TME_NONCLIENT)
        req.set(JAVA_LONG, 2 * INT_SIZE, window)
        trackMouseEvent.invokeWithArguments(req) as Int != 0
    }

    fun releaseCapture(): Boolean = releaseCapture.invokeWithArguments() as Int != 0

    fun maximizeToWorkArea(window: Long, minMaxInfoAddress: Long) {
        Arena.ofConfined().use { arena ->
            val monitor = arena.allocate(MONITOR_INFO_SIZE, INT_SIZE)
            monitor.set(JAVA_INT, 0L, MONITOR_INFO_SIZE.toInt())
            val handle = monitorFromWindow.invokeWithArguments(window, MONITOR_DEFAULTTONEAREST) as Long
            if (handle == 0L || (getMonitorInfo.invokeWithArguments(handle, monitor) as Int) == 0) return

            fun field(index: Int) = monitor.get(JAVA_INT, index * INT_SIZE)
            val monLeft = field(MONITOR_LEFT)
            val monTop = field(MONITOR_LEFT + 1)
            val workLeft = field(WORK_LEFT)
            val workTop = field(WORK_LEFT + 1)
            val workRight = field(WORK_LEFT + 2)
            val workBottom = field(WORK_LEFT + 3)

            val answer = MemorySegment.ofAddress(minMaxInfoAddress).reinterpret(MIN_MAX_INFO_SIZE)
            answer.set(JAVA_INT, 2 * INT_SIZE, workRight - workLeft)
            answer.set(JAVA_INT, 3 * INT_SIZE, workBottom - workTop)
            answer.set(JAVA_INT, 4 * INT_SIZE, workLeft - monLeft)
            answer.set(JAVA_INT, 5 * INT_SIZE, workTop - monTop)
        }
    }

    fun isPrimaryButtonDown(): Boolean {
        val swapped = getSystemMetrics.invokeWithArguments(SM_SWAPBUTTON) as Int != 0
        val state = getAsyncKeyState.invokeWithArguments(if (swapped) VK_RBUTTON else VK_LBUTTON) as Short
        return state < 0
    }

    companion object {
        val instance: WinUser32? by lazy {
            if (DesktopOs.current != DesktopOs.Windows) return@lazy null
            runCatching {
                val linker = Linker.nativeLinker()
                val user32 = SymbolLookup.libraryLookup("user32", Arena.global())
                val dwmapi = runCatching { SymbolLookup.libraryLookup("dwmapi", Arena.global()) }.getOrNull()
                WinUser32(linker, user32, dwmapi)
            }.getOrNull()
        }

        private const val INT_SIZE = Int.SIZE_BYTES.toLong()
        private const val GWLP_WNDPROC = -4
        private const val WM_NCDESTROY = 0x0082
        private const val GW_CHILD = 5
        private const val SM_SWAPBUTTON = 23
        private const val VK_LBUTTON = 1
        private const val VK_RBUTTON = 2
        private const val TME_LEAVE = 0x02
        private const val TME_NONCLIENT = 0x10
        private const val TRACK_MOUSE_EVENT_SIZE = 24L
        private const val MONITOR_DEFAULTTONEAREST = 2
        private const val MONITOR_INFO_SIZE = 40L
        private const val MONITOR_LEFT = 1
        private const val WORK_LEFT = 5
        private const val MIN_MAX_INFO_SIZE = 40L
        private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
        private const val DWMWA_WINDOW_CORNER_PREFERENCE = 33
        private const val SWP_FRAME_CHANGED_ONLY = 0x0037
        private const val SWP_MOVE_ONLY = 0x0015
        private const val SWP_PLACE_ONLY = 0x0014
    }
}

private fun physicalBoundsOf(window: Rectangle, screen: Rectangle, scaleX: Double, scaleY: Double): Rectangle {
    fun scaled(length: Int, scale: Double) = ceil(length * scale - 0.5).toInt()
    return Rectangle(
        screen.x + scaled(window.x - screen.x, scaleX),
        screen.y + scaled(window.y - screen.y, scaleY),
        scaled(window.width, scaleX),
        scaled(window.height, scaleY),
    )
}

private fun packPoint(x: Int, y: Int): Long = ((y and 0xFFFF shl 16) or (x and 0xFFFF)).toLong()
private fun packedX(point: Long): Int = point.toShort().toInt()
private fun packedY(point: Long): Int = (point shr 16).toShort().toInt()

private const val GWL_STYLE = -16
private const val WS_THICKFRAME = 0x00040000L
private const val WS_MAXIMIZE = 0x01000000L
private const val WM_GETMINMAXINFO = 0x0024
private const val WM_NCCALCSIZE = 0x0083
private const val WM_NCHITTEST = 0x0084
private const val HTTRANSPARENT = -1L
private const val HTCLIENT = 1L
private const val HTCAPTION = 2L
private const val HTMAXBUTTON = 9L
private const val WM_NCMOUSEMOVE = 0x00A0
private const val WM_NCLBUTTONDOWN = 0x00A1
private const val WM_NCLBUTTONUP = 0x00A2
private const val WM_NCLBUTTONDBLCLK = 0x00A3
private const val WM_NCMOUSELEAVE = 0x02A2
private const val WM_SYSCOMMAND = 0x0112
private const val WM_MOUSEMOVE = 0x0200
private const val WM_LBUTTONDOWN = 0x0201
private const val WM_LBUTTONUP = 0x0202
private const val WM_LBUTTONDBLCLK = 0x0203
private const val MK_LBUTTON = 1L
private val OFF_SCREEN = packPoint(Short.MIN_VALUE.toInt(), Short.MIN_VALUE.toInt())
private const val SC_MOVE_BY_CAPTION = 0xF010L or HTCAPTION
