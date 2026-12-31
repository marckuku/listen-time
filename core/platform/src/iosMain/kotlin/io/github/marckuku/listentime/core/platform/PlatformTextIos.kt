@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package io.github.marckuku.listentime.core.platform

import kotlinx.cinterop.convert
import kotlinx.cinterop.pointed
import kotlinx.cinterop.value
import platform.CoreFoundation.CFStringConvertEncodingToNSStringEncoding
import platform.CoreFoundation.kCFStringEncodingGB_18030_2000
import platform.Foundation.NSASCIIStringEncoding
import platform.Foundation.NSISOLatin1StringEncoding
import platform.Foundation.NSMakeRange
import platform.Foundation.NSString
import platform.Foundation.NSStringEnumerationByComposedCharacterSequences
import platform.Foundation.NSStringEnumerationSubstringNotRequired
import platform.Foundation.NSUTF16BigEndianStringEncoding
import platform.Foundation.NSUTF16LittleEndianStringEncoding
import platform.Foundation.NSUTF16StringEncoding
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.enumerateSubstringsInRange
import platform.Foundation.precomposedStringWithCompatibilityMapping

actual fun decodeCharset(bytes: ByteArray, charsetName: String?): String {
    if (bytes.isEmpty()) return ""
    val name = charsetName?.trim()?.lowercase()?.replace("_", "-")
    if (name == null || name == "utf-8" || name == "utf8") {
        return bytes.decodeToString()
    }
    val encoding = when (name) {
        "gbk", "gb2312", "gb18030", "gb-18030" ->
            CFStringConvertEncodingToNSStringEncoding(kCFStringEncodingGB_18030_2000.convert())
        "iso-8859-1", "latin1", "latin-1" -> NSISOLatin1StringEncoding
        "us-ascii", "ascii" -> NSASCIIStringEncoding
        "utf-16", "utf16" -> NSUTF16StringEncoding
        "utf-16be", "utf16be" -> NSUTF16BigEndianStringEncoding
        "utf-16le", "utf16le" -> NSUTF16LittleEndianStringEncoding
        else -> NSUTF8StringEncoding
    }
    val decoded = NSString.create(data = bytes.toNSData(), encoding = encoding)
    return decoded?.toString() ?: bytes.decodeToString()
}

actual fun normalizeNfkc(text: String): String =
    NSString.create(string = text).precomposedStringWithCompatibilityMapping

actual fun countGraphemeClustersBounded(text: String, maxCount: Int): Int {
    if (text.length <= maxCount) return text.length
    val ns = NSString.create(string = text)
    var count = 0
    ns.enumerateSubstringsInRange(
        range = NSMakeRange(0u, ns.length),
        options = NSStringEnumerationByComposedCharacterSequences or NSStringEnumerationSubstringNotRequired,
    ) { _, _, _, stop ->
        count++
        if (count > maxCount && stop != null) {
            stop.pointed.value = true
        }
    }
    return count
}
