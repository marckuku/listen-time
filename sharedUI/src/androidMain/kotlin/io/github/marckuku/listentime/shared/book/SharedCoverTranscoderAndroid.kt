package io.github.marckuku.listentime.shared.book

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

internal actual fun transcodeCoverToJpeg(rawBytes: ByteArray): ByteArray {
    val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
        ?: error("Unsupported cover image format")
    val maxW = 1200
    val maxH = 1600
    val scale = min(1.0, min(maxW.toDouble() / decoded.width, maxH.toDouble() / decoded.height))
    val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
    val scaled = if (targetW == decoded.width && targetH == decoded.height) {
        decoded
    } else {
        Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
    }
    return try {
        val out = ByteArrayOutputStream()
        check(scaled.compress(Bitmap.CompressFormat.JPEG, 88, out))
        out.toByteArray()
    } finally {
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
    }
}
