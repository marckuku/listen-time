package io.github.marckuku.listentime.core.platform

import java.nio.charset.Charset
import java.text.BreakIterator
import java.text.Normalizer
import java.util.Locale

actual fun decodeCharset(bytes: ByteArray, charsetName: String?): String {
    val charset = charsetName?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
        runCatching { Charset.forName(name) }.getOrNull()
    } ?: Charsets.UTF_8
    return String(bytes, charset)
}

actual fun normalizeNfkc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)

actual fun countGraphemeClustersBounded(text: String, maxCount: Int): Int {
    if (text.length <= maxCount) return text.length
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(text) }
    var count = 0
    while (count <= maxCount && iterator.next() != BreakIterator.DONE) {
        count++
    }
    return count
}
