package io.github.marckuku.listentime.desktop

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.MenuItem
import java.awt.PopupMenu
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage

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
)

/**
 * Native OS system tray controller (`SystemTray` / `TrayIcon`) with clean playback & lyrics actions
 * and graceful `AppGraph.shutdown()` quit handling.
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

    val isSupported: Boolean
        get() = runCatching { SystemTray.isSupported() }.getOrDefault(false)

    fun installOrUpdate(labels: DesktopTrayLabels) {
        if (!isSupported) return
        runCatching {
            val popup = PopupMenu().apply {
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
            val existing = trayIcon
            if (existing == null) {
                val created = TrayIcon(createTrayGlyph(), labels.appTitle, popup).apply {
                    isImageAutoSize = true
                    addActionListener { onShowWindow() }
                }
                SystemTray.getSystemTray().add(created)
                trayIcon = created
            } else {
                existing.popupMenu = popup
                existing.toolTip = "${labels.appTitle} — ${labels.nowPlaying}"
            }
        }
    }

    fun remove() {
        val current = trayIcon ?: return
        trayIcon = null
        runCatching { SystemTray.getSystemTray().remove(current) }
    }

    private fun createTrayGlyph(): BufferedImage {
        val size = 32
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics() as Graphics2D
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color(0x2F, 0x7A, 0x67)
        g.fillRoundRect(2, 2, size - 4, size - 4, 10, 10)
        g.color = Color.WHITE
        g.stroke = BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        // Minimal headphone arch glyph.
        g.drawArc(8, 8, 16, 15, 0, 180)
        g.fillRoundRect(7, 15, 4, 9, 3, 3)
        g.fillRoundRect(21, 15, 4, 9, 3, 3)
        g.dispose()
        return image
    }
}
