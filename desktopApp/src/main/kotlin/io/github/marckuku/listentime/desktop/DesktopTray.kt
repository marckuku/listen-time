package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.PanamaNative
import io.github.marckuku.listentime.desktop.native.WinMediaNativeKit
import java.awt.Color
import java.awt.Font
import java.awt.GraphicsEnvironment
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.lang.foreign.Arena
import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import javax.swing.BorderFactory
import javax.swing.JDialog
import javax.swing.JMenuItem
import javax.swing.JPopupMenu
import javax.swing.SwingUtilities
import javax.swing.UIManager
import javax.swing.event.PopupMenuEvent
import javax.swing.event.PopupMenuListener

data class DesktopTrayLabels(
    val appTitle: String,
    val nowPlaying: String,
    val playPause: String,
    val previous: String,
    val next: String,
    val toggleLyrics: String,
    val toggleLyricsLock: String,
    val showWindow: String,
    val quit: String,
    val darkTheme: Boolean = false,
)

/**
 * Cross-platform system tray controller using Listen Time's real brand icon:
 * - Windows: bypasses AWT `PopupMenu` (which renders CJK text as tofu boxes) and displays a native
 *   Win32 Unicode `TrackPopupMenuEx` context menu (with Windows 11 light/dark theme support), falling
 *   back to a Unicode-safe Swing `JPopupMenu` if the native DLL is unavailable.
 * - Linux: uses a Unicode-safe Swing `JPopupMenu` clamped to the active screen work area.
 * - macOS: uses native AWT `PopupMenu` (backed by Cocoa `NSMenu` with full UTF-8 rendering).
 */
class DesktopTrayController(
    private val onShowWindow: () -> Unit,
    private val onPlayPause: () -> Unit,
    private val onPrevious: () -> Unit,
    private val onNext: () -> Unit,
    private val onToggleLyrics: () -> Unit,
    private val onToggleLyricsLock: () -> Unit,
    private val onQuit: () -> Unit,
) {
    private var trayIcon: TrayIcon? = null

    @Volatile
    private var currentLabels: DesktopTrayLabels? = null

    private val winMenuOpen = AtomicBoolean(false)
    private val winMenuExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "listentime-win-tray-menu").apply { isDaemon = true }
    }

    private var swingPopupHost: JDialog? = null

    private val fnWinTrayShowMenu: MethodHandle? by lazy {
        if (DesktopOs.current != DesktopOs.Windows) return@lazy null
        WinMediaNativeKit.winMediaLookup?.let { lookup ->
            PanamaNative.downcall(
                lookup,
                "lt_wintray_show_menu",
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT),
            )
        }
    }

    val isSupported: Boolean
        get() = runCatching { SystemTray.isSupported() }.getOrDefault(false)

    fun installOrUpdate(labels: DesktopTrayLabels) {
        currentLabels = labels
        if (!isSupported) return
        runCatching {
            val os = DesktopOs.current
            val tooltip = "${labels.appTitle} — ${labels.nowPlaying}"
            val existing = trayIcon

            if (os == DesktopOs.Mac) {
                val popup = buildMacAwtPopup(labels)
                if (existing == null) {
                    val created = TrayIcon(DesktopAppIcon.trayImage, tooltip, popup).apply {
                        isImageAutoSize = true
                        addActionListener { onShowWindow() }
                    }
                    SystemTray.getSystemTray().add(created)
                    trayIcon = created
                } else {
                    existing.popupMenu = popup
                    existing.toolTip = tooltip
                }
                return
            }

            if (existing == null) {
                val created = TrayIcon(DesktopAppIcon.trayImage, tooltip).apply {
                    isImageAutoSize = true
                    addMouseListener(
                        object : MouseAdapter() {
                            override fun mouseClicked(e: MouseEvent) {
                                if (e.button == MouseEvent.BUTTON1 && !e.isPopupTrigger) {
                                    onShowWindow()
                                }
                            }

                            override fun mousePressed(e: MouseEvent) {
                                if (e.isPopupTrigger) {
                                    showCustomTrayMenu(e.xOnScreen, e.yOnScreen)
                                }
                            }

                            override fun mouseReleased(e: MouseEvent) {
                                if (e.isPopupTrigger || e.button == MouseEvent.BUTTON3) {
                                    showCustomTrayMenu(e.xOnScreen, e.yOnScreen)
                                }
                            }
                        },
                    )
                }
                SystemTray.getSystemTray().add(created)
                trayIcon = created
            } else {
                existing.toolTip = tooltip
            }
        }
    }

    fun remove() {
        val current = trayIcon ?: return
        trayIcon = null
        runCatching { SystemTray.getSystemTray().remove(current) }
        SwingUtilities.invokeLater {
            runCatching { swingPopupHost?.dispose() }
            swingPopupHost = null
        }
        runCatching { winMenuExecutor.shutdownNow() }
    }

    private fun buildMacAwtPopup(labels: DesktopTrayLabels): PopupMenu =
        PopupMenu().apply {
            add(MenuItem(labels.nowPlaying).apply { isEnabled = false })
            addSeparator()
            add(MenuItem(labels.playPause).apply { addActionListener { onPlayPause() } })
            add(MenuItem(labels.previous).apply { addActionListener { onPrevious() } })
            add(MenuItem(labels.next).apply { addActionListener { onNext() } })
            addSeparator()
            add(MenuItem(labels.toggleLyrics).apply { addActionListener { onToggleLyrics() } })
            add(MenuItem(labels.toggleLyricsLock).apply { addActionListener { onToggleLyricsLock() } })
            addSeparator()
            add(MenuItem(labels.showWindow).apply { addActionListener { onShowWindow() } })
            add(MenuItem(labels.quit).apply { addActionListener { onQuit() } })
        }

    private fun showCustomTrayMenu(screenX: Int, screenY: Int) {
        val labels = currentLabels ?: return
        if (DesktopOs.current == DesktopOs.Windows) {
            val nativeFn = fnWinTrayShowMenu
            if (nativeFn != null) {
                if (!winMenuOpen.compareAndSet(false, true)) return
                val spec = buildWinTraySpec(labels)
                val preferDark = if (labels.darkTheme) 1 else 0
                winMenuExecutor.execute {
                    val cmd = try {
                        Arena.ofConfined().use { local ->
                            val specSeg = local.allocateFrom(spec)
                            nativeFn.invoke(specSeg, preferDark) as Int
                        }
                    } catch (_: Throwable) {
                        -1
                    } finally {
                        winMenuOpen.set(false)
                    }
                    when {
                        cmd > 0 -> SwingUtilities.invokeLater { dispatchMenuCommand(cmd) }
                        cmd < 0 -> SwingUtilities.invokeLater { showSwingPopupMenu(labels, screenX, screenY) }
                    }
                }
                return
            }
        }
        SwingUtilities.invokeLater { showSwingPopupMenu(labels, screenX, screenY) }
    }

    private fun buildWinTraySpec(labels: DesktopTrayLabels): String {
        fun clean(raw: String): String = raw.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
        return buildString {
            appendLine("D\t${clean(labels.nowPlaying)}")
            appendLine("-")
            appendLine("I\t$CMD_PLAY_PAUSE\t${clean(labels.playPause)}")
            appendLine("I\t$CMD_PREVIOUS\t${clean(labels.previous)}")
            appendLine("I\t$CMD_NEXT\t${clean(labels.next)}")
            appendLine("-")
            appendLine("I\t$CMD_TOGGLE_LYRICS\t${clean(labels.toggleLyrics)}")
            appendLine("I\t$CMD_TOGGLE_LYRICS_LOCK\t${clean(labels.toggleLyricsLock)}")
            appendLine("-")
            appendLine("I\t$CMD_SHOW_WINDOW\t${clean(labels.showWindow)}")
            appendLine("I\t$CMD_QUIT\t${clean(labels.quit)}")
        }
    }

    private fun dispatchMenuCommand(cmd: Int) {
        when (cmd) {
            CMD_PLAY_PAUSE -> onPlayPause()
            CMD_PREVIOUS -> onPrevious()
            CMD_NEXT -> onNext()
            CMD_TOGGLE_LYRICS -> onToggleLyrics()
            CMD_TOGGLE_LYRICS_LOCK -> onToggleLyricsLock()
            CMD_SHOW_WINDOW -> onShowWindow()
            CMD_QUIT -> onQuit()
        }
    }

    private fun showSwingPopupMenu(labels: DesktopTrayLabels, screenX: Int, screenY: Int) {
        runCatching {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
        }
        swingPopupHost?.dispose()
        val dark = labels.darkTheme
        val bg = if (dark) Color(0x2B, 0x2B, 0x2B) else Color(0xFC, 0xFC, 0xFC)
        val fg = if (dark) Color(0xF3, 0xF3, 0xF3) else Color(0x1F, 0x1F, 0x1F)
        val mutedFg = if (dark) Color(0x9E, 0x9E, 0x9E) else Color(0x6E, 0x6E, 0x6E)
        val borderColor = if (dark) Color(0x45, 0x45, 0x45) else Color(0xDD, 0xDD, 0xDD)
        val menuFont = resolveUnicodeMenuFont()

        val host = JDialog().apply {
            isUndecorated = true
            isAlwaysOnTop = true
            setSize(1, 1)
            setLocation(screenX, screenY)
        }
        swingPopupHost = host

        val popup = JPopupMenu().apply {
            background = bg
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 1),
                BorderFactory.createEmptyBorder(4, 2, 4, 2),
            )
        }

        fun makeItem(text: String, enabled: Boolean = true, action: (() -> Unit)? = null): JMenuItem =
            JMenuItem(text).apply {
                font = menuFont
                isEnabled = enabled
                background = bg
                foreground = if (enabled) fg else mutedFg
                border = BorderFactory.createEmptyBorder(6, 14, 6, 18)
                if (action != null) {
                    addActionListener {
                        host.dispose()
                        action()
                    }
                }
            }

        popup.add(makeItem(labels.nowPlaying, enabled = false))
        popup.addSeparator()
        popup.add(makeItem(labels.playPause) { onPlayPause() })
        popup.add(makeItem(labels.previous) { onPrevious() })
        popup.add(makeItem(labels.next) { onNext() })
        popup.addSeparator()
        popup.add(makeItem(labels.toggleLyrics) { onToggleLyrics() })
        popup.add(makeItem(labels.toggleLyricsLock) { onToggleLyricsLock() })
        popup.addSeparator()
        popup.add(makeItem(labels.showWindow) { onShowWindow() })
        popup.add(makeItem(labels.quit) { onQuit() })

        popup.addPopupMenuListener(
            object : PopupMenuListener {
                override fun popupMenuWillBecomeVisible(e: PopupMenuEvent?) = Unit
                override fun popupMenuWillBecomeInvisible(e: PopupMenuEvent?) {
                    SwingUtilities.invokeLater { host.dispose() }
                }
                override fun popupMenuCanceled(e: PopupMenuEvent?) {
                    SwingUtilities.invokeLater { host.dispose() }
                }
            },
        )
        host.addWindowFocusListener(
            object : WindowAdapter() {
                override fun windowLostFocus(e: WindowEvent?) {
                    popup.isVisible = false
                    host.dispose()
                }
            },
        )

        val pref = popup.preferredSize
        val screenBounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
            .screenDevices
            .map { it.defaultConfiguration.bounds }
            .firstOrNull { it.contains(screenX, screenY) }
            ?: GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds

        val clampedX = screenX.coerceIn(screenBounds.x, (screenBounds.x + screenBounds.width - pref.width).coerceAtLeast(screenBounds.x))
        val desiredY = if (screenY - pref.height >= screenBounds.y) screenY - pref.height else screenY
        val clampedY = desiredY.coerceIn(screenBounds.y, (screenBounds.y + screenBounds.height - pref.height).coerceAtLeast(screenBounds.y))

        host.setLocation(clampedX, clampedY)
        host.isVisible = true
        host.toFront()
        popup.show(host, 0, 0)
    }

    private fun resolveUnicodeMenuFont(): Font {
        val preferred = when (DesktopOs.current) {
            DesktopOs.Windows -> listOf("Microsoft YaHei UI", "Segoe UI", Font.SANS_SERIF)
            DesktopOs.Linux -> listOf("Noto Sans CJK SC", "WenQuanYi Micro Hei", "Ubuntu", Font.SANS_SERIF)
            else -> listOf(Font.SANS_SERIF)
        }
        val available = runCatching {
            GraphicsEnvironment.getLocalGraphicsEnvironment().availableFontFamilyNames.toSet()
        }.getOrDefault(emptySet())
        val family = preferred.firstOrNull { it in available } ?: Font.SANS_SERIF
        return Font(family, Font.PLAIN, 13)
    }

    private companion object {
        const val CMD_PLAY_PAUSE = 1
        const val CMD_PREVIOUS = 2
        const val CMD_NEXT = 3
        const val CMD_TOGGLE_LYRICS = 4
        const val CMD_TOGGLE_LYRICS_LOCK = 5
        const val CMD_SHOW_WINDOW = 6
        const val CMD_QUIT = 7
    }
}
