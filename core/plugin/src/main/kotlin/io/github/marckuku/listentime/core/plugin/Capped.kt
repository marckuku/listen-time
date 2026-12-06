package io.github.marckuku.listentime.core.plugin

import java.io.ByteArrayOutputStream
import okio.BufferedSource

/**
 * Reads at most [max] bytes and returns null once the source holds more, so a reply of unknown length cannot exhaust
 * memory. Nothing beyond the limit is read.
 */
internal fun BufferedSource.readCapped(max: Int): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (output.size() <= max) {
        val count = read(buffer, 0, buffer.size)
        if (count < 0) return output.toByteArray()
        output.write(buffer, 0, count)
    }
    return null
}
