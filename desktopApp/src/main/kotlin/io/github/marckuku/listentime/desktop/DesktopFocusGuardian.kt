package io.github.marckuku.listentime.desktop

import java.awt.AWTEvent
import java.awt.Component
import java.awt.Container
import java.awt.KeyboardFocusManager
import java.awt.Toolkit
import java.awt.Window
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

/**
 * Self-healing AWT/Compose focus guardian for macOS/Desktop (`ComposeWindow` + `JLayeredPane`).
 *
 * Works around Compose Multiplatform Desktop 1.13.x focus loss where:
 * 1. Closing a `Dialog` / `Popup` (`SwingComposeSceneLayer` / `WindowComposeSceneLayer`) removes the focused
 *    overlay component from `JLayeredPane` without returning AWT focus to the primary `SkiaLayer`.
 * 2. Switching back from an external app (e.g. system browser after Geetest) or `ComposeSceneMediator.resetFocus()`
 *    leaves AWT `focusOwner` on `null` / `JRootPane` / `JLayeredPane` / `InvisibleComponent`, or leaves
 *    `WindowInfo.isWindowFocused` out of sync.
 * 3. `ComposeSceneMediator`'s `mousePressed` does not call `requestFocusInWindow()`, so clicking any text field
 *    highlights Compose focus without a blinking cursor or keyboard/IME routing.
 */
internal fun installDesktopFocusGuardian(window: Window): () -> Unit {
    val rootPane = (window as? RootPaneContainer)?.rootPane
    val layeredPane = rootPane?.layeredPane
    var resyncingWindowFocus = false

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

    fun restoreCanvasFocusIfStranded() {
        SwingUtilities.invokeLater {
            if (!window.isShowing || !window.isActive) return@invokeLater
            // Do not steal focus if a child Swing dialog / popup window is currently active.
            val activeWindow = KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
            if (activeWindow != null && activeWindow !== window) return@invokeLater

            if (window.isFocused) {
                syncComposeWindowFocus()
            }

            val focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner
            if (focusOwner != null && isValidActiveFocusOwner(window, focusOwner)) {
                return@invokeLater
            }

            val target = findActiveComposeCanvas(window) ?: return@invokeLater
            if (!target.isFocusOwner) {
                target.requestFocusInWindow()
            }
        }
    }

    val windowListener = object : WindowAdapter() {
        override fun windowActivated(e: WindowEvent?) {
            restoreCanvasFocusIfStranded()
        }

        override fun windowGainedFocus(e: WindowEvent?) {
            restoreCanvasFocusIfStranded()
        }
    }

    val layerContainerListener = object : ContainerAdapter() {
        override fun componentRemoved(e: ContainerEvent?) {
            restoreCanvasFocusIfStranded()
        }
    }

    val focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager()
    val focusOwnerListener = PropertyChangeListener { evt ->
        if (evt.propertyName != "permanentFocusOwner") return@PropertyChangeListener
        val newOwner = evt.newValue as? Component
        if (window.isShowing && window.isActive && (newOwner == null || !isValidActiveFocusOwner(window, newOwner))) {
            restoreCanvasFocusIfStranded()
        }
    }

    val mousePressListener = AWTEventListener { event ->
        val mouse = event as? MouseEvent ?: return@AWTEventListener
        if (mouse.id != MouseEvent.MOUSE_PRESSED) return@AWTEventListener
        val source = mouse.component ?: return@AWTEventListener
        if (SwingUtilities.getWindowAncestor(source) !== window) return@AWTEventListener

        if (!window.isFocused) {
            runCatching {
                window.toFront()
                window.requestFocus()
            }
        }

        val target = when {
            source.isFocusable && !isNonInputShellComponent(source) -> source
            else -> findActiveComposeCanvas(window)
        }
        if (target != null && !target.isFocusOwner) {
            target.requestFocusInWindow()
        }
        if (window.isFocused) {
            syncComposeWindowFocus()
        } else {
            restoreCanvasFocusIfStranded()
        }
    }

    window.addWindowListener(windowListener)
    window.addWindowFocusListener(windowListener)
    layeredPane?.addContainerListener(layerContainerListener)
    focusManager.addPropertyChangeListener("permanentFocusOwner", focusOwnerListener)
    runCatching {
        Toolkit.getDefaultToolkit().addAWTEventListener(mousePressListener, AWTEvent.MOUSE_EVENT_MASK)
    }

    return {
        window.removeWindowListener(windowListener)
        window.removeWindowFocusListener(windowListener)
        layeredPane?.removeContainerListener(layerContainerListener)
        focusManager.removePropertyChangeListener("permanentFocusOwner", focusOwnerListener)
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
 * Picks the topmost visible focusable Compose canvas (`SkiaLayer` / `Compose` content component) inside [window],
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
