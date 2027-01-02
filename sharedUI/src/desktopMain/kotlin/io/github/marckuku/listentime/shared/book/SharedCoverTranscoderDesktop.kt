package io.github.marckuku.listentime.shared.book

import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.min
import kotlin.math.roundToInt

internal actual fun transcodeCoverToJpeg(rawBytes: ByteArray): ByteArray {
    val decoded = ImageIO.read(ByteArrayInputStream(rawBytes))
    if (decoded == null) {
        if (rawBytes.size >= 3 && rawBytes[0] == 0xFF.toByte() && rawBytes[1] == 0xD8.toByte()) {
            return rawBytes
        }
        error("Unsupported cover image format")
    }
    val maxW = 1200
    val maxH = 1600
    val scale = min(1.0, min(maxW.toDouble() / decoded.width, maxH.toDouble() / decoded.height))
    val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
    val rgb = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
    val g = rgb.createGraphics()
    try {
        g.color = Color.WHITE
        g.fillRect(0, 0, targetW, targetH)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.drawImage(decoded, 0, 0, targetW, targetH, null)
    } finally {
        g.dispose()
    }
    val out = ByteArrayOutputStream()
    val writer = ImageIO.getImageWritersByFormatName("jpeg").takeIf { it.hasNext() }?.next()
    if (writer != null) {
        try {
            val ios = ImageIO.createImageOutputStream(out)
            writer.output = ios
            val param = writer.defaultWriteParam.apply {
                if (canWriteCompressed()) {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = 0.88f
                }
            }
            writer.write(null, IIOImage(rgb, null, null), param)
            ios.close()
        } finally {
            writer.dispose()
        }
    } else {
        ImageIO.write(rgb, "jpg", out)
    }
    return out.toByteArray()
}
