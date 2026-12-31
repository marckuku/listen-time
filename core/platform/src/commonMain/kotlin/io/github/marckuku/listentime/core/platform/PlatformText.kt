package io.github.marckuku.listentime.core.platform

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Strict UTF-8 decoding with Dart's habit of dropping one leading BOM; throws on malformed sequences. */
fun decodeUtf8Strict(bytes: ByteArray): String {
    val text = bytes.decodeToString(throwOnInvalidSequence = true)
    return if (text.startsWith('\uFEFF')) text.substring(1) else text
}

/**
 * Encodes [text] to UTF-8 replacing lone UTF-16 surrogates with U+FFFD (`EF BF BD`), matching Dart's `utf8.encode`.
 */
fun encodeUtf8ReplacingInvalid(text: String): ByteArray {
    // Kotlin's String.encodeToByteArray() already replaces unpaired surrogates with U+FFFD (EF BF BD).
    return text.encodeToByteArray()
}

@OptIn(ExperimentalEncodingApi::class)
fun decodeBase64Standard(text: String): ByteArray = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(text)

@OptIn(ExperimentalEncodingApi::class)
fun encodeBase64Standard(bytes: ByteArray): String = Base64.encode(bytes)

@OptIn(ExperimentalEncodingApi::class)
fun encodeBase64Url(bytes: ByteArray, pad: Boolean = true): String =
    (if (pad) Base64.UrlSafe else Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)).encode(bytes)

/**
 * Decodes [bytes] using [charsetName] (supports UTF-8, ISO-8859-1, US-ASCII, UTF-16*, GBK, GB2312, GB18030).
 * Falls back to UTF-8 if an unrecognized charset name is given.
 */
expect fun decodeCharset(bytes: ByteArray, charsetName: String?): String

/** Unicode NFKC compatibility normalization used for cross-source music track matching. */
expect fun normalizeNfkc(text: String): String

/** Counts user-perceived grapheme clusters up to [maxCount] + 1 for fast length-limit validation. */
expect fun countGraphemeClustersBounded(text: String, maxCount: Int): Int

/** Percent-decodes a URI component (`%XX` UTF-8 bytes) without turning `+` into space. */
fun urlDecodePercent(text: String): String {
    if ('%' !in text) return text
    val out = ArrayList<Byte>(text.length)
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c == '%' && i + 2 < text.length) {
            val hi = hexDigit(text[i + 1])
            val lo = hexDigit(text[i + 2])
            if (hi >= 0 && lo >= 0) {
                out.add(((hi shl 4) or lo).toByte())
                i += 3
                continue
            }
        }
        for (b in c.toString().encodeToByteArray()) out.add(b)
        i++
    }
    return out.toByteArray().decodeToString()
}

private fun hexDigit(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> -1
}

/**
 * Parsed HTTP(S) URL components (RFC 3986 subset) usable identically on JVM and Kotlin/Native.
 */
data class ParsedUrl(
    val scheme: String,
    val userInfo: String?,
    val host: String,
    val port: Int?,
    val rawPath: String,
    val rawQuery: String?,
    val rawFragment: String?,
)

fun parseHttpUrl(url: String): ParsedUrl? {
    val trimmed = url.trim()
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) return null
    val scheme = trimmed.substring(0, schemeEnd).lowercase()
    if (scheme != "http" && scheme != "https") return null
    var idx = schemeEnd + 3
    if (idx >= trimmed.length) return null

    var authEnd = trimmed.length
    for (i in idx until trimmed.length) {
        val c = trimmed[i]
        if (c == '/' || c == '?' || c == '#') {
            authEnd = i
            break
        }
    }
    val authority = trimmed.substring(idx, authEnd)
    if (authority.isEmpty()) return null

    val at = authority.lastIndexOf('@')
    val userInfo = if (at >= 0) authority.substring(0, at) else null
    val hostPort = if (at >= 0) authority.substring(at + 1) else authority
    if (hostPort.isEmpty()) return null

    val host: String
    val portStr: String?
    if (hostPort.startsWith('[')) {
        val close = hostPort.indexOf(']')
        if (close <= 1) return null
        host = hostPort.substring(0, close + 1).lowercase()
        val after = hostPort.substring(close + 1)
        if (after.isNotEmpty() && !after.startsWith(':')) return null
        portStr = if (after.isEmpty()) null else after.substring(1)
    } else {
        val colon = hostPort.lastIndexOf(':')
        val rawHost = if (colon >= 0) hostPort.substring(0, colon) else hostPort
        if (rawHost.isEmpty() || rawHost.contains(':')) return null
        host = rawHost.lowercase()
        portStr = if (colon >= 0) hostPort.substring(colon + 1) else null
    }

    val port = if (portStr == null) {
        null
    } else {
        if (portStr.isEmpty() || !portStr.all { it in '0'..'9' }) return null
        portStr.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
    }

    val rest = trimmed.substring(authEnd)
    val hashIdx = rest.indexOf('#')
    val rawFragment = if (hashIdx >= 0) rest.substring(hashIdx + 1) else null
    val beforeHash = if (hashIdx >= 0) rest.substring(0, hashIdx) else rest
    val queryIdx = beforeHash.indexOf('?')
    val rawQuery = if (queryIdx >= 0) beforeHash.substring(queryIdx + 1) else null
    val rawPath = (if (queryIdx >= 0) beforeHash.substring(0, queryIdx) else beforeHash).ifEmpty { "/" }

    return ParsedUrl(scheme, userInfo, host, port, rawPath, rawQuery, rawFragment)
}

/** Resolves a redirect or relative [location] against an absolute HTTP(S) [baseUrl]. */
fun resolveRelativeUrl(baseUrl: String, location: String): String? {
    val trimmed = location.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    val base = parseHttpUrl(baseUrl) ?: return null
    val portPart = base.port?.let { ":$it" }.orEmpty()
    val origin = "${base.scheme}://${base.host}$portPart"
    return when {
        trimmed.startsWith("//") -> "${base.scheme}:$trimmed"
        trimmed.startsWith("/") -> "$origin$trimmed"
        trimmed.startsWith("?") -> "$origin${base.rawPath}$trimmed"
        trimmed.startsWith("#") -> "$origin${base.rawPath}${base.rawQuery?.let { "?$it" }.orEmpty()}$trimmed"
        else -> {
            val baseDir = base.rawPath.substringBeforeLast('/', "")
            val rawJoined = if (baseDir.isEmpty()) "/$trimmed" else "$baseDir/$trimmed"
            val queryIdx = rawJoined.indexOf('?')
            val pathPart = if (queryIdx >= 0) rawJoined.substring(0, queryIdx) else rawJoined
            val tailPart = if (queryIdx >= 0) rawJoined.substring(queryIdx) else ""
            val segments = ArrayDeque<String>()
            for (seg in pathPart.split('/')) {
                when (seg) {
                    "", "." -> Unit
                    ".." -> if (segments.isNotEmpty()) segments.removeLast()
                    else -> segments.addLast(seg)
                }
            }
            val trailingSlash = if (pathPart.endsWith("/") && segments.isNotEmpty()) "/" else ""
            "$origin/${segments.joinToString("/")}$trailingSlash$tailPart"
        }
    }
}

/**
 * Extracts lowercase host from a URL string (handles IPv6 brackets and userinfo), or null when malformed.
 */
fun parseUriHost(url: String): String? {
    val trimmed = url.trim()
    val schemeEnd = trimmed.indexOf("://")
    if (schemeEnd <= 0) return null
    val authorityStart = schemeEnd + 3
    var authorityEnd = trimmed.length
    for (idx in authorityStart until trimmed.length) {
        val ch = trimmed[idx]
        if (ch == '/' || ch == '?' || ch == '#') {
            authorityEnd = idx
            break
        }
    }
    val authority = trimmed.substring(authorityStart, authorityEnd)
    if (authority.isEmpty()) return null
    val hostPort = authority.substringAfterLast('@')
    if (hostPort.isEmpty()) return null
    val host = if (hostPort.startsWith('[')) {
        val close = hostPort.indexOf(']')
        if (close <= 1) return null
        hostPort.substring(1, close)
    } else {
        hostPort.substringBefore(':')
    }
    return host.takeIf { it.isNotEmpty() }?.lowercase()
}

/**
 * Parses an exact signed 64-bit integer from decimal or `0x`-prefixed hexadecimal digits (matching Dart's `int.tryParse`
 * semantics without BigInteger). Returns null on overflow or invalid characters.
 */
fun parseSignedLongExact(raw: String): Long? {
    if (raw.isEmpty()) return null
    val negative = raw[0] == '-'
    val unsigned = if (raw[0] == '+' || raw[0] == '-') raw.substring(1) else raw
    if (unsigned.isEmpty()) return null
    val hex = unsigned.startsWith("0x", ignoreCase = true)
    val digits = if (hex) unsigned.substring(2) else unsigned
    if (digits.isEmpty()) return null
    val radix = if (hex) 16 else 10
    val limit = if (negative) Long.MIN_VALUE else -Long.MAX_VALUE
    val multMin = limit / radix
    var result = 0L
    for (ch in digits) {
        val d = when {
            ch in '0'..'9' -> ch - '0'
            hex && ch in 'a'..'f' -> ch - 'a' + 10
            hex && ch in 'A'..'F' -> ch - 'A' + 10
            else -> return null
        }
        if (result < multMin) return null
        result *= radix
        if (result < limit + d) return null
        result -= d
    }
    return if (negative) result else -result
}

/**
 * Converts an arbitrary-length unsigned decimal seconds string to milliseconds, saturating at [maxMs] without overflow.
 */
fun parseUnsignedSecondsSaturatedMs(digits: String, maxMs: Long): Long {
    if (maxMs <= 0L) return 0L
    val maxSeconds = maxMs / 1000L
    var acc = 0L
    for (ch in digits) {
        val d = ch - '0'
        if (acc > (maxSeconds - d) / 10L) return maxMs
        acc = acc * 10L + d
    }
    val ms = acc * 1000L
    return if (ms > maxMs) maxMs else ms
}

private val MonthNames = mapOf(
    "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
    "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
)

private val Rfc1123Regex = Regex(
    """^[A-Za-z]{3},\s+(\d{1,2})\s+([A-Za-z]{3})\s+(\d{4})\s+(\d{2}):(\d{2}):(\d{2})\s+GMT$""",
)
private val Rfc850Regex = Regex(
    """^[A-Za-z]+,\s+(\d{1,2})-([A-Za-z]{3})-(\d{2,4})\s+(\d{2}):(\d{2}):(\d{2})\s+GMT$""",
)
private val AsctimeRegex = Regex(
    """^[A-Za-z]{3}\s+([A-Za-z]{3})\s+(\d{1,2})\s+(\d{2}):(\d{2}):(\d{2})\s+(\d{4})$""",
)

/**
 * Pure Kotlin HTTP-date parser supporting RFC 1123, RFC 850, and ANSI C asctime() in GMT.
 * Locale-independent and identical on JVM and Native.
 */
fun parseHttpDateMillis(value: String): Long? {
    val trimmed = value.trim()
    val r1123 = Rfc1123Regex.matchEntire(trimmed)
    if (r1123 != null) {
        val day = r1123.groupValues[1].toIntOrNull() ?: return null
        val month = MonthNames[r1123.groupValues[2].lowercase()] ?: return null
        val year = r1123.groupValues[3].toIntOrNull() ?: return null
        val hour = r1123.groupValues[4].toIntOrNull() ?: return null
        val min = r1123.groupValues[5].toIntOrNull() ?: return null
        val sec = r1123.groupValues[6].toIntOrNull() ?: return null
        return utcMillis(year, month, day, hour, min, sec)
    }
    val r850 = Rfc850Regex.matchEntire(trimmed)
    if (r850 != null) {
        val day = r850.groupValues[1].toIntOrNull() ?: return null
        val month = MonthNames[r850.groupValues[2].lowercase()] ?: return null
        val rawYear = r850.groupValues[3].toIntOrNull() ?: return null
        val year = when {
            rawYear >= 100 -> rawYear
            rawYear >= 70 -> 1900 + rawYear
            else -> 2000 + rawYear
        }
        val hour = r850.groupValues[4].toIntOrNull() ?: return null
        val min = r850.groupValues[5].toIntOrNull() ?: return null
        val sec = r850.groupValues[6].toIntOrNull() ?: return null
        return utcMillis(year, month, day, hour, min, sec)
    }
    val asc = AsctimeRegex.matchEntire(trimmed)
    if (asc != null) {
        val month = MonthNames[asc.groupValues[1].lowercase()] ?: return null
        val day = asc.groupValues[2].toIntOrNull() ?: return null
        val hour = asc.groupValues[3].toIntOrNull() ?: return null
        val min = asc.groupValues[4].toIntOrNull() ?: return null
        val sec = asc.groupValues[5].toIntOrNull() ?: return null
        val year = asc.groupValues[6].toIntOrNull() ?: return null
        return utcMillis(year, month, day, hour, min, sec)
    }
    return null
}

private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int): Long? {
    if (month !in 1..12 || hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
    val leap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    val maxDay = when (month) {
        2 -> if (leap) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    if (day !in 1..maxDay) return null
    // Howard Hinnant's civil-from-days inverse algorithm (proleptic Gregorian calendar, epoch 1970-01-01).
    val y = if (month <= 2) year - 1L else year.toLong()
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153L * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    val daysSinceEpoch = era * 146097 + doe - 719468
    return (((daysSinceEpoch * 24 + hour) * 60 + minute) * 60 + second) * 1000L
}
