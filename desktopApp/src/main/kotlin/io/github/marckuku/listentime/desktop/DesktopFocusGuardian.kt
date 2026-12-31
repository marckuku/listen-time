package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.MacObjC
import java.awt.AWTEvent
import java.awt.Canvas
import java.awt.Component
import java.awt.Container
import java.awt.Desktop
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.awt.Toolkit
import java.awt.Window
import java.awt.desktop.AppForegroundEvent
import java.awt.desktop.AppForegroundListener
import java.awt.event.AWTEventListener
import java.awt.event.ContainerAdapter
import java.awt.event.ContainerEvent
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.beans.PropertyChangeListener
import java.lang.foreign.MemorySegment
import javax.swing.JLayeredPane
import javax.swing.JPanel
import javax.swing.JRootPane
import javax.swing.RootPaneContainer
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Self-healing AWT/Compose focus guardian for macOS/Desktop (`ComposeWindow` + `JLayeredPane`).
 *
 * Fixes two macOS + Compose Multiplatform Desktop 1.13.x / OpenJDK 25 bugs:
 * 1. App-switch activation race (JDK-8311544): returning from another macOS app can deliver `windowDidBecomeKey:`
 *    before `NSRunningApplication.active` flips to `YES`, so OpenJDK's `CPlatformWindow.deliverWindowFocusEvent`
 *    drops `WINDOW_GAINED_FOCUS`. Because `NSWindow` is already key/main, subsequent `toFront()` / `requestFocus()`
 *    calls are AppKit no-ops, leaving AWT `window.isFocused == false` and Compose `WindowInfo.isWindowFocused == false`
 *    (focused green outline on click, but no blinking cursor `|` and no keyboard/IME input).
 *    Recovery dispatches `windowDidBecomeKey:` on the AppKit main thread to `keyWindow.delegate` (`AWTWindow`)
 *    once `NSApplication.isActive == true`, cleanly re-delivering `WINDOW_GAINED_FOCUS` without flicker.
 * 2. Overlay close / container focus drop: ensures AWT focus always lands on the active Skiko `HardwareLayer` /
 *    `SkiaLayer` canvas (never on wrapper `ComposeWindowPanel` / `JPanel` / `InvisibleComponent`).
 */
internal fun installDesktopFocusGuardian(window: Window): () -> Unit {
    val rootPane = (window as? RootPaneContainer)?.rootPane
    val layeredPane = rootPane?.layeredPane
    var resyncingWindowFocus = false
    var disposed = false
    var lastMacResyncAtMs = 0L

    fun isMainWindowVisibleAndNormal(): Boolean {
        if (disposed || !window.isShowing || !window.isDisplayable) return false
        val frame = window as? Frame
        if (frame != null && (frame.extendedState and Frame.ICONIFIED) != 0) return false
        return true
    }

    fun hasOtherActiveAppWindow(): Boolean {
        val activeWindow = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
        return activeWindow != null && activeWindow !== window
    }

    fun syncComposeWindowFocus() {
        if (resyncingWindowFocus || !window.isShowing || !window.isFocused) return
        resyncingWindowFocus = true
        try {
            val event = WindowEvent(window, WindowEvent.WINDOW_GAINED_FOCUS)
            for (listener in window.windowFocusListeners) {
                if (listener.javaClass.name.startsWith("androidx.compose.ui.")) {
                    runCatching { listener.windowGainedFocus(event) }
                }
            }
        } finally {
            resyncingWindowFocus = false
        }
    }

    fun requestForegroundSafely() {
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_REQUEST_FOREGROUND)) {
                Desktop.getDesktop().requestForeground(true)
            }
        }
    }

    /**
     * Breaks the macOS AppKit-vs-AWT `isKeyWindow == YES && window.isFocused == false` deadlock by re-dispatching
     * `windowDidBecomeKey:` on the AppKit main thread to `AWTWindow`'s delegate once `NSApplication.isActive == true`.
     */
    fun resyncMacKeyWindowIfDesynced(forceMakeKey: Boolean = false): Boolean {
        if (DesktopOs.current != DesktopOs.Mac || !MacObjC.isAvailable) return false
        if (!isMainWindowVisibleAndNormal() || window.isFocused) return false
        val now = System.currentTimeMillis()
        if (now - lastMacResyncAtMs < 40L) return false
        lastMacResyncAtMs = now

        MacObjC.loadFramework("/System/Library/Frameworks/AppKit.framework/AppKit")
        return runCatching {
            val appCls = MacObjC.getClass("NSApplication")
            val sharedApp = MacObjC.sendPtr(appCls, "sharedApplication")
            if (sharedApp == MemorySegment.NULL) return@runCatching false

            val appActive = MacObjC.sendBool(sharedApp, "isActive")
            if (!appActive) {
                if (forceMakeKey) {
                    requestForegroundSafely()
                }
                return@runCatching false
            }

            var targetNsWin = MacObjC.sendPtr(sharedApp, "keyWindow")
            var alreadyKey = targetNsWin != MemorySegment.NULL
            if (!alreadyKey) {
                val mainWin = MacObjC.sendPtr(sharedApp, "mainWindow")
                if (mainWin != MemorySegment.NULL && MacObjC.sendBool(mainWin, "isVisible")) {
                    targetNsWin = mainWin
                }
            }
            if (targetNsWin == MemorySegment.NULL) {
                val windows = MacObjC.sendPtr(sharedApp, "windows")
                if (windows != MemorySegment.NULL) {
                    val count = MacObjC.sendLong(windows, "count")
                    for (i in 0 until count) {
                        val candidate = MacObjC.sendPtrLong(windows, "objectAtIndex:", i)
                        if (candidate == MemorySegment.NULL) continue
                        val level = MacObjC.sendLong(candidate, "level")
                        if (level == 0L && MacObjC.sendBool(candidate, "isVisible")) {
                            targetNsWin = candidate
                            alreadyKey = MacObjC.sendBool(candidate, "isKeyWindow")
                            break
                        }
                    }
                }
            }
            if (targetNsWin == MemorySegment.NULL) return@runCatching false

            // Ignore floating overlay windows (level > 0, e.g. desktop lyrics window).
            if (MacObjC.sendLong(targetNsWin, "level") > 0L) return@runCatching false

            if (alreadyKey) {
                val delegate = MacObjC.sendPtr(targetNsWin, "delegate")
                val becomeKeySel = MacObjC.sel("windowDidBecomeKey:")
                if (delegate != MemorySegment.NULL &&
                    becomeKeySel != MemorySegment.NULL &&
                    MacObjC.sendBool(delegate, "respondsToSelector:", becomeKeySel)
                ) {
                    MacObjC.performOnMainThread(delegate, "windowDidBecomeKey:")
                    return@runCatching true
                }
            }

            if (forceMakeKey || !alreadyKey) {
                MacObjC.performOnMainThread(targetNsWin, "makeKeyAndOrderFront:")
                return@runCatching true
            }
            false
        }.getOrDefault(false)
    }

    /**
     * Re-binds AWT `focusedWindow` and `focusOwner` to the active Skiko canvas (`HardwareLayer` / `SkiaLayer`),
     * never to wrapper panels (`ComposeWindowPanel` / `JPanel`).
     */
    fun ensureCanvasFocus(preferredTarget: Component? = null, forceForeground: Boolean = false) {
        if (!isMainWindowVisibleAndNormal() || hasOtherActiveAppWindow()) return

        val focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner
        val validOwner = focusOwner != null && isValidActiveFocusOwner(window, focusOwner)
        if (window.isFocused && validOwner) {
            syncComposeWindowFocus()
            return
        }

        val target = when {
            preferredTarget != null && isValidActiveFocusOwner(window, preferredTarget) && preferredTarget.isFocusable ->
                preferredTarget
            else -> findActiveComposeCanvas(window)
        } ?: return

        if (!window.isFocused) {
            val macResynced = resyncMacKeyWindowIfDesynced(forceMakeKey = forceForeground)
            if (!macResynced) {
                if (forceForeground) {
                    requestForegroundSafely()
                }
                runCatching { window.toFront() }
                target.requestFocus()
            }
        } else if (!target.isFocusOwner) {
            if (!target.requestFocusInWindow()) {
                target.requestFocus()
            }
        }
        if (window.isFocused) {
            syncComposeWindowFocus()
        }
    }

    fun scheduleFocusHeal(
        preferredTarget: Component? = null,
        forceForeground: Boolean = false,
        retryDelaysMs: IntArray = intArrayOf(60, 180, 350),
    ) {
        for (delayMs in retryDelaysMs) {
            Timer(delayMs) {
                if (!isMainWindowVisibleAndNormal() || hasOtherActiveAppWindow()) return@Timer
                val owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner
                val healthy = window.isFocused && owner != null && isValidActiveFocusOwner(window, owner)
                if (!healthy) {
                    ensureCanvasFocus(preferredTarget = preferredTarget, forceForeground = forceForeground)
                } else {
                    syncComposeWindowFocus()
                }
            }.apply {
                isRepeats = false
                start()
            }
        }
    }

    val windowListener = object : WindowAdapter() {
        override fun windowOpened(e: WindowEvent?) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(80))
        }

        override fun windowActivated(e: WindowEvent?) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(60, 180))
        }

        override fun windowGainedFocus(e: WindowEvent?) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(50))
        }
    }

    val appForegroundListener = object : AppForegroundListener {
        override fun appRaisedToForeground(e: AppForegroundEvent?) {
            // Delay slightly so normal AWT activation settles first; if JDK-8311544 dropped WINDOW_GAINED_FOCUS,
            // resyncMacKeyWindowIfDesynced() will re-fire windowDidBecomeKey: on the AppKit main thread.
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(60, 180, 350))
        }

        override fun appMovedToBackground(e: AppForegroundEvent?) = Unit
    }

    val layerContainerListener = object : ContainerAdapter() {
        override fun componentRemoved(e: ContainerEvent?) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(40))
        }
    }

    val focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager()
    val focusOwnerListener = PropertyChangeListener { evt ->
        if (evt.propertyName != "permanentFocusOwner") return@PropertyChangeListener
        val newOwner = evt.newValue as? Component
        if (window.isShowing && window.isActive && (newOwner == null || !isValidActiveFocusOwner(window, newOwner))) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(40))
        }
    }

    val mousePressListener = AWTEventListener { event ->
        val mouse = event as? MouseEvent ?: return@AWTEventListener
        if (mouse.id != MouseEvent.MOUSE_PRESSED) return@AWTEventListener
        val source = mouse.component ?: return@AWTEventListener
        if (SwingUtilities.getWindowAncestor(source) !== window) return@AWTEventListener

        val target = when {
            isValidActiveFocusOwner(window, source) && source.isFocusable -> source
            else -> findActiveComposeCanvas(window)
        }
        val owner = focusManager.focusOwner
        val needsHeal = !window.isFocused || owner == null || !isValidActiveFocusOwner(window, owner)
        if (needsHeal) {
            ensureCanvasFocus(preferredTarget = target, forceForeground = !window.isFocused)
            scheduleFocusHeal(preferredTarget = target, forceForeground = false, retryDelaysMs = intArrayOf(60, 180))
        } else {
            syncComposeWindowFocus()
        }
    }

    window.addWindowListener(windowListener)
    window.addWindowFocusListener(windowListener)
    layeredPane?.addContainerListener(layerContainerListener)
    focusManager.addPropertyChangeListener("permanentFocusOwner", focusOwnerListener)
    val desktop = if (Desktop.isDesktopSupported()) runCatching { Desktop.getDesktop() }.getOrNull() else null
    if (desktop != null) {
        runCatching { desktop.addAppEventListener(appForegroundListener) }
    }
    runCatching {
        Toolkit.getDefaultToolkit().addAWTEventListener(mousePressListener, AWTEvent.MOUSE_EVENT_MASK)
    }

    // Re-sync initial focus once macOS finishes applying `apple.awt.fullWindowContent` styleMask.
    scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(80, 220))

    return {
        disposed = true
        window.removeWindowListener(windowListener)
        window.removeWindowFocusListener(windowListener)
        layeredPane?.removeContainerListener(layerContainerListener)
        focusManager.removePropertyChangeListener("permanentFocusOwner", focusOwnerListener)
        if (desktop != null) {
            runCatching { desktop.removeAppEventListener(appForegroundListener) }
        }
        runCatching {
            Toolkit.getDefaultToolkit().removeAWTEventListener(mousePressListener)
        }
    }
}

private fun isNonInputShellComponent(component: Component): Boolean {
    if (component is Window || component is JRootPane || component is JLayeredPane || component is JPanel) return true
    val cls = component.javaClass.name
    return cls.endsWith("InvisibleComponent") || cls.endsWith("ComposeWindowPanel")
}

private fun isValidActiveFocusOwner(window: Window, owner: Component): Boolean {
    if (!owner.isShowing || !owner.isDisplayable) return false
    if (SwingUtilities.getWindowAncestor(owner) !== window) return false
    return !isNonInputShellComponent(owner)
}

/**
 * Picks the topmost visible focusable Skiko canvas (`HardwareLayer` / `SkiaLayer`) inside [window],
 * preferring any active `SwingComposeSceneLayer` popup/dialog above the main scene so open modals keep focus.
 * Strictly skips wrapper panels (`ComposeWindowPanel` / `JPanel`) that do not receive Compose key/IME events.
 */
private fun findActiveComposeCanvas(window: Window): Component? {
    val root = (window as? RootPaneContainer)?.rootPane?.layeredPane ?: return null
    val hardwareLayers = mutableListOf<Component>()
    val skiaLayers = mutableListOf<Component>()
    val fallback = mutableListOf<Component>()

    fun collect(container: Container) {
        // JLayeredPane children are ordered from highest layer/frontmost (index 0) to lowest (contentPane).
        for (i in 0 until container.componentCount) {
            val child = container.getComponent(i)
            if (!child.isVisible || !child.isDisplayable) continue
            if (child.isFocusable && !isNonInputShellComponent(child)) {
                val cls = child.javaClass.name
                when {
                    child is Canvas || cls.startsWith("org.jetbrains.skiko.HardwareLayer") || cls.startsWith("org.jetbrains.skiko.SkiaLayer$") ->
                        hardwareLayers += child
                    cls.contains("SkiaLayer", ignoreCase = true) ->
                        skiaLayers += child
                    else ->
                        fallback += child
                }
            }
            if (child is Container) {
                collect(child)
            }
        }
    }

    collect(root)
    return hardwareLayers.firstOrNull() ?: skiaLayers.firstOrNull() ?: fallback.firstOrNull()
}
