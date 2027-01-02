package io.github.marckuku.listentime.desktop

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

/**
 * Loads Listen Time's bundled brand icons (`#DDF985` rounded square + `#153D30` `lt` monogram)
 * once for the main window taskbar/dock icon, title bar, and system tray.
 */
internal object DesktopAppIcon {
    private val image256: BufferedImage by lazy { loadResourcePng("/icons/app-icon-256.png") ?: drawFallbackIcon(256) }
    private val image64: BufferedImage by lazy { loadResourcePng("/icons/app-icon-64.png") ?: drawFallbackIcon(64) }
    private val image32: BufferedImage by lazy { loadResourcePng("/icons/app-icon-32.png") ?: drawFallbackIcon(32) }

    val awtWindowIcons: List<BufferedImage> by lazy {
        listOf(image32, image64, image256)
    }

    val trayImage: BufferedImage
        get() = image64

    val composePainter: Painter by lazy {
        BitmapPainter(image256.toComposeImageBitmap())
    }

    private fun loadResourcePng(path: String): BufferedImage? = runCatching {
        DesktopAppIcon::class.java.getResourceAsStream(path)?.use { ImageIO.read(it) }
    }.getOrNull()

    private fun drawFallbackIcon(size: Int): BufferedImage {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics() as Graphics2D
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        val pad = size * 0.04f
        val tile = size - pad * 2f
        val arc = (tile * 0.48f).toInt()
        g.color = Color(0xDD, 0xF9, 0x85)
        g.fillRoundRect(pad.toInt(), pad.toInt(), tile.toInt(), tile.toInt(), arc, arc)

        g.translate(pad.toDouble(), pad.toDouble())
        val scale = tile / 100.0
        g.scale(scale, scale)
        g.color = Color(0x15, 0x3D, 0x30)

        val p1 = Path2D.Double().apply {
            moveTo(15.0, 64.0)
            curveTo(34.0, 57.0, 53.0, 26.0, 41.0, 22.0)
            curveTo(31.0, 19.0, 20.0, 71.0, 34.0, 74.0)
            quadTo(47.0, 78.0, 61.0, 45.0)
            lineTo(67.0, 29.0)
            curveTo(62.0, 43.0, 47.0, 76.0, 62.0, 76.0)
            quadTo(70.0, 76.0, 82.0, 58.0)
        }
        g.stroke = BasicStroke(8.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(p1)

        val p2 = Path2D.Double().apply {
            moveTo(51.0, 43.0)
            lineTo(80.0, 40.0)
        }
        g.stroke = BasicStroke(7.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(p2)
        g.dispose()
        return image
    }
}
