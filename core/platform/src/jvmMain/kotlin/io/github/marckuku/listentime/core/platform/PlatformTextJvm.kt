package io.github.marckuku.listentime.core.platform

import java.nio.charset.Charset
import java.text.Normalizer

actual fun decodeCharset(bytes: ByteArray, charsetName: String?): String {
    val charset = charsetName?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
        runCatching { Charset.forName(name) }.getOrNull()
    } ?: Charsets.UTF_8
    return String(bytes, charset)
}

actual fun normalizeNfkc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)
