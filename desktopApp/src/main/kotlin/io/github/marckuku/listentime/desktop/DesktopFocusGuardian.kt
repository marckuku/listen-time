package io.github.marckuku.listentime.desktop

import java.awt.AWTEvent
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
import javax.swing.JLayeredPane
import javax.swing.JRootPane
import javax.swing.RootPaneContainer
import javax.swing.SwingUtilities
import javax.swing.Timer

/**
 * Self-healing AWT/Compose focus guardian for macOS/Desktop (`ComposeWindow` + `JLayeredPane`).
 *
 * Fixes two Compose Multiplatform Desktop 1.13.x / macOS AWT bugs:
 * 1. App-switch desync: returning from another macOS app can make `NSWindow` visually active (colored
 *    traffic lights) while AWT's `KeyboardFocusManager.focusedWindow` remains `null` (`window.isFocused == false`).
 *    In that state, Compose's `DesktopPlatformContext.requestFocus()` calls `requestFocusInWindow()`, which AWT
 *    silently rejects (`false`), yet Compose discards `false` and draws a focused green outline with no cursor
 *    (`WindowInfo.isWindowFocused == false`) and no key/IME delivery.
 * 2. Overlay close drop: `SwingComposeSceneLayer.close()` / `WindowComposeSceneLayer.close()` removes the
 *    focused dialog/menu layer from `JLayeredPane` without returning AWT focus to the main `SkiaLayer`.
 */
internal fun installDesktopFocusGuardian(window: Window): () -> Unit {
    val rootPane = (window as? RootPaneContainer)?.rootPane
    val layeredPane = rootPane?.layeredPane
    var resyncingWindowFocus = false
    var disposed = false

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
     * Forces AWT to re-bind both `focusedWindow` and `focusOwner` to the active Compose canvas.
     * Critically uses `target.requestFocus()` (not only `requestFocusInWindow()`) whenever `!window.isFocused`
     * or `requestFocusInWindow()` returns `false`, because AWT rejects `requestFocusInWindow()` if
     * `KeyboardFocusManager.focusedWindow != window`.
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
            preferredTarget != null && preferredTarget.isFocusable && !isNonInputShellComponent(preferredTarget) ->
                preferredTarget
            else -> findActiveComposeCanvas(window)
        } ?: return

        if (!window.isFocused) {
            if (forceForeground) {
                requestForegroundSafely()
            }
            runCatching { window.toFront() }
            // Cross-window requestFocus() asks AWT + AppKit to make `window` the focusedWindow AND `target` focusOwner.
            target.requestFocus()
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
        retryDelaysMs: IntArray = intArrayOf(50, 150),
    ) {
        SwingUtilities.invokeLater {
            ensureCanvasFocus(preferredTarget = preferredTarget, forceForeground = forceForeground)
        }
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
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(50, 150))
        }

        override fun windowGainedFocus(e: WindowEvent?) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(40))
        }
    }

    val appForegroundListener = object : AppForegroundListener {
        override fun appRaisedToForeground(e: AppForegroundEvent?) {
            scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(50, 150))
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
            source.isFocusable && !isNonInputShellComponent(source) -> source
            else -> findActiveComposeCanvas(window)
        }
        val owner = focusManager.focusOwner
        val needsHeal = !window.isFocused || owner == null || !isValidActiveFocusOwner(window, owner)
        if (needsHeal) {
            ensureCanvasFocus(preferredTarget = target, forceForeground = !window.isFocused)
            scheduleFocusHeal(preferredTarget = target, forceForeground = false, retryDelaysMs = intArrayOf(50, 150))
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
    scheduleFocusHeal(forceForeground = false, retryDelaysMs = intArrayOf(80, 200))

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
    if (component is Window || component is JRootPane || component is JLayeredPane) return true
    return component.javaClass.name.endsWith("InvisibleComponent")
}

private fun isValidActiveFocusOwner(window: Window, owner: Component): Boolean {
    if (!owner.isShowing || !owner.isDisplayable) return false
    if (SwingUtilities.getWindowAncestor(owner) !== window) return false
    return !isNonInputShellComponent(owner)
}

/**
 * Picks the topmost visible focusable Compose canvas (`SkiaLayer` / `HardwareLayer`) inside [window],
 * preferring any active `SwingComposeSceneLayer` popup/dialog above the main scene so open modals keep focus.
 */
private fun findActiveComposeCanvas(window: Window): Component? {
    val root = (window as? RootPaneContainer)?.rootPane?.layeredPane ?: return null
    val preferred = mutableListOf<Component>()
    val fallback = mutableListOf<Component>()

    fun collect(container: Container) {
        // JLayeredPane children are ordered from highest layer/frontmost (index 0) to lowest (contentPane).
        for (i in 0 until container.componentCount) {
            val child = container.getComponent(i)
            if (!child.isVisible || !child.isDisplayable) continue
            if (child.isFocusable && !isNonInputShellComponent(child)) {
                val cls = child.javaClass.name
                if (cls.contains("Skia", ignoreCase = true) ||
                    cls.contains("Compose", ignoreCase = true) ||
                    cls.startsWith("org.jetbrains.skiko.")
                ) {
                    preferred += child
                } else {
                    fallback += child
                }
            }
            if (child is Container) {
                collect(child)
            }
        }
    }

    collect(root)
    return preferred.firstOrNull() ?: fallback.firstOrNull()
}
