package io.github.marckuku.listentime.core.book.engine

import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Response
import org.jsoup.parser.Parser
import java.net.URI
import java.net.URL
import java.nio.charset.Charset
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

const val DEFAULT_BOOK_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

/**
 * HTTP response wrapper exposed to Legado JS rules (`connect`, `get`, `post`, `loginCheckJs`).
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
@Suppress("unused")
data class StrResponse(
    val url: String,
    val body: String?,
    val code: Int = 200,
    val headersMap: Map<String, List<String>> = emptyMap(),
    val isRedirect: Boolean = false,
) {
    fun body(): String? = body
    fun url(): String = url
    fun code(): Int = code
    fun headers(): Map<String, List<String>> = headersMap
    fun header(name: String): String? = headersMap.entries
        .firstOrNull { it.key.equals(name, ignoreCase = true) }
        ?.value?.firstOrNull()
}

/**
 * In-memory cookie store & OkHttp [CookieJar] exposed to Rhino scripts as `cookie`.
 */
@Suppress("unused")
object BookCookieStore : CookieJar {
    private val domainCookies = ConcurrentHashMap<String, String>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val domain = BookNetworkUtils.getSubDomain(url.toString())
        val map = cookieToMap(domainCookies[domain].orEmpty()).toMutableMap()
        for (c in cookies) {
            if (c.value.isEmpty() || c.expiresAt < System.currentTimeMillis()) {
                map.remove(c.name)
            } else {
                map[c.name] = c.value
            }
        }
        domainCookies[domain] = mapToCookie(map)
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val raw = getCookie(url.toString())
        if (raw.isBlank()) return emptyList()
        return cookieToMap(raw).mapNotNull { (k, v) ->
            runCatching {
                Cookie.Builder().name(k).value(v).domain(url.host).build()
            }.getOrNull()
        }
    }

    fun getCookie(url: String): String {
        val domain = BookNetworkUtils.getSubDomain(url)
        return domainCookies[domain].orEmpty()
    }

    fun getKey(url: String, key: String): String {
        return cookieToMap(getCookie(url))[key].orEmpty()
    }

    fun setCookie(url: String, cookie: String?) {
        val domain = BookNetworkUtils.getSubDomain(url)
        if (cookie.isNullOrBlank()) {
            domainCookies.remove(domain)
        } else {
            domainCookies[domain] = cookie
        }
    }

    fun replaceCookie(url: String, cookie: String) {
        if (cookie.isBlank()) return
        val domain = BookNetworkUtils.getSubDomain(url)
        val merged = mergeCookies(domainCookies[domain].orEmpty(), cookie)
        domainCookies[domain] = merged
    }

    fun removeCookie(url: String) {
        domainCookies.remove(BookNetworkUtils.getSubDomain(url))
    }

    fun clear() = domainCookies.clear()

    fun mergeCookies(vararg cookies: String?): String {
        val map = LinkedHashMap<String, String>()
        for (raw in cookies) {
            if (!raw.isNullOrBlank()) {
                map.putAll(cookieToMap(raw))
            }
        }
        return mapToCookie(map)
    }

    fun cookieToMap(cookie: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        if (cookie.isBlank()) return map
        for (pair in cookie.split(';')) {
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = pair.substring(0, idx).trim()
                val v = pair.substring(idx + 1).trim()
                if (k.isNotEmpty()) map[k] = v
            }
        }
        return map
    }

    fun mapToCookie(map: Map<String, String>): String =
        map.entries.joinToString("; ") { "${it.key}=${it.value}" }
}

/**
 * Lightweight TTL key-value cache exposed to Rhino scripts as `cache`.
 */
@Suppress("unused")
object BookMemoryCache {
    private data class Entry(val value: Any?, val deadlineMs: Long)

    private val store = ConcurrentHashMap<String, Entry>()
    private val persistLock = Any()
    @Volatile
    private var cacheFile: java.io.File? = null
    @Volatile
    var version: Long = 0L
        private set

    fun init(dir: java.io.File) {
        synchronized(persistLock) {
            val target = java.io.File(dir, "js_cache.json")
            cacheFile = target
            if (target.exists()) {
                runCatching {
                    val obj = io.github.marckuku.listentime.core.book.model.BookJson.parseToJsonElement(target.readText())
                        as? kotlinx.serialization.json.JsonObject ?: return@runCatching
                    for ((k, v) in obj) {
                        val str = (v as? kotlinx.serialization.json.JsonPrimitive)?.content ?: v.toString()
                        store[k] = Entry(str, Long.MAX_VALUE)
                    }
                }
            }
        }
    }

    @JvmOverloads
    fun put(key: String, value: Any?, saveTime: Int = 0) {
        val deadline = if (saveTime <= 0) Long.MAX_VALUE else System.currentTimeMillis() + saveTime * 1000L
        store[key] = Entry(value, deadline)
        version++
        if (saveTime <= 0 && value is String) {
            persistStrings()
        }
    }

    fun putMemory(key: String, value: Any?) {
        store[key] = Entry(value, Long.MAX_VALUE)
        version++
    }

    fun get(key: String): String? = getRaw(key)?.toString()

    fun getFromMemory(key: String): Any? = getRaw(key)

    fun getInt(key: String): Int? = get(key)?.toIntOrNull()

    fun getLong(key: String): Long? = get(key)?.toLongOrNull()

    fun getDouble(key: String): Double? = get(key)?.toDoubleOrNull()

    fun delete(key: String) {
        if (store.remove(key) != null) {
            version++
            persistStrings()
        }
    }

    fun deleteMemory(key: String) {
        store.remove(key)
        version++
    }

    private fun persistStrings() {
        val target = cacheFile ?: return
        synchronized(persistLock) {
            runCatching {
                val map = LinkedHashMap<String, kotlinx.serialization.json.JsonPrimitive>()
                store.forEach { (k, entry) ->
                    if (entry.deadlineMs == Long.MAX_VALUE && entry.value is String) {
                        map[k] = kotlinx.serialization.json.JsonPrimitive(entry.value)
                    }
                }
                target.parentFile?.mkdirs()
                val tmp = java.io.File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(kotlinx.serialization.json.JsonObject(map).toString())
                if (!tmp.renameTo(target)) {
                    target.writeText(tmp.readText())
                    tmp.delete()
                }
            }
        }
    }

    private fun getRaw(key: String): Any? {
        val entry = store[key] ?: return null
        if (System.currentTimeMillis() > entry.deadlineMs) {
            store.remove(key)
            return null
        }
        return entry.value
    }
}

object BookHttpClient {
    val defaultClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
            .retryOnConnectionFailure(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    val cookieClient: OkHttpClient by lazy {
        defaultClient.newBuilder()
            .cookieJar(BookCookieStore)
            .build()
    }

    fun clientFor(enabledCookieJar: Boolean, callTimeoutMs: Long? = null): OkHttpClient {
        val base = if (enabledCookieJar) cookieClient else defaultClient
        if (callTimeoutMs == null || callTimeoutMs <= 0L) return base
        return base.newBuilder()
            .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
            .build()
    }
}

object BookNetworkUtils {
    private val metaCharsetRegex = Regex(
        """charset\s*=\s*["']?([a-zA-Z0-9_\-]+)""",
        RegexOption.IGNORE_CASE,
    )

    fun isAbsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.startsWith("http://", true) || url.startsWith("https://", true)
    }

    fun isDataUrl(url: String?): Boolean = url?.startsWith("data:", true) == true

    fun getBaseUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val u = URL(url)
            val portPart = if (u.port != -1 && u.port != u.defaultPort) ":${u.port}" else ""
            "${u.protocol}://${u.host}$portPart"
        }.getOrNull()
    }

    fun getSubDomain(url: String): String {
        return runCatching {
            val host = URI(url).host?.lowercase() ?: return url
            val parts = host.split('.')
            if (parts.size >= 2) parts.takeLast(2).joinToString(".") else host
        }.getOrElse { url }
    }

    fun getAbsoluteURL(baseURL: String?, relativePath: String): String {
        val rel = relativePath.trim()
        if (rel.isEmpty()) return ""
        if (isDataUrl(rel)) return rel
        if (rel.startsWith("http://", true) || rel.startsWith("https://", true)) return rel
        if (baseURL.isNullOrBlank()) return rel
        val base = runCatching { URL(baseURL.substringBefore(",")) }.getOrNull() ?: return rel
        return getAbsoluteURL(base, rel)
    }

    fun getAbsoluteURL(baseURL: URL?, relativePath: String): String {
        val rel = relativePath.trim()
        if (rel.isEmpty()) return ""
        if (isDataUrl(rel)) return rel
        if (rel.startsWith("http://", true) || rel.startsWith("https://", true)) return rel
        if (baseURL == null) return rel
        // Preserve Legado `,{"method":...}` option suffix if present on relative links.
        val optionIdx = rel.indexOf(",{")
        val pathPart = if (optionIdx > 0) rel.substring(0, optionIdx) else rel
        val suffix = if (optionIdx > 0) rel.substring(optionIdx) else ""
        val resolved = runCatching {
            when {
                pathPart.startsWith("//") -> "${baseURL.protocol}:$pathPart"
                else -> URL(baseURL, pathPart).toString()
            }
        }.getOrElse { pathPart }
        return resolved + suffix
    }

    fun decodeResponse(response: Response, explicitCharset: String?): String {
        val bytes = response.body.bytes()
        if (bytes.isEmpty()) return ""
        val chosen = resolveCharset(bytes, response.body.contentType()?.charset(), explicitCharset)
        return String(bytes, chosen)
    }

    private fun resolveCharset(
        bytes: ByteArray,
        headerCharset: Charset?,
        explicitCharset: String?,
    ): Charset {
        if (!explicitCharset.isNullOrBlank()) {
            runCatching { return Charset.forName(explicitCharset.trim()) }
        }
        if (headerCharset != null) return headerCharset
        // Sniff the head of HTML documents for <meta charset="...">
        val head = String(bytes, 0, minOf(bytes.size, 2048), Charsets.ISO_8859_1)
        metaCharsetRegex.find(head)?.groupValues?.getOrNull(1)?.let { found ->
            val normalized = if (found.equals("gb2312", true) || found.equals("gbk", true)) "GB18030" else found
            runCatching { return Charset.forName(normalized) }
        }
        // Heuristic UTF-8 validation; if invalid UTF-8 sequences exist, fall back to GB18030 (very common on Chinese novel sites).
        return if (looksLikeUtf8(bytes)) Charsets.UTF_8 else runCatching { Charset.forName("GB18030") }.getOrDefault(Charsets.UTF_8)
    }

    private fun looksLikeUtf8(bytes: ByteArray): Boolean {
        var i = 0
        val limit = minOf(bytes.size, 8192)
        while (i < limit) {
            val b = bytes[i].toInt() and 0xFF
            when {
                b < 0x80 -> i++
                b in 0xC2..0xDF -> {
                    if (i + 1 >= limit) return true
                    if ((bytes[i + 1].toInt() and 0xC0) != 0x80) return false
                    i += 2
                }
                b in 0xE0..0xEF -> {
                    if (i + 2 >= limit) return true
                    if ((bytes[i + 1].toInt() and 0xC0) != 0x80 || (bytes[i + 2].toInt() and 0xC0) != 0x80) return false
                    i += 3
                }
                b in 0xF0..0xF4 -> {
                    if (i + 3 >= limit) return true
                    if ((bytes[i + 1].toInt() and 0xC0) != 0x80 || (bytes[i + 2].toInt() and 0xC0) != 0x80 || (bytes[i + 3].toInt() and 0xC0) != 0x80) return false
                    i += 4
                }
                else -> return false
            }
        }
        return true
    }
}

/**
 * Formats HTML chapter bodies into clean, indented novel paragraphs.
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
object BookHtmlFormatter {
    private val nbspRegex = Regex("(&nbsp;)+", RegexOption.IGNORE_CASE)
    private val espRegex = Regex("(&ensp;|&emsp;)", RegexOption.IGNORE_CASE)
    private val scriptStyleRegex = Regex("<(script|style)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE)
    private val commentRegex = Regex("<!--[\\s\\S]*?-->")
    private val noPrintRegex = Regex("(&zwnj;|&zwj;|&shy;)", RegexOption.IGNORE_CASE)
    private val wrapHtmlRegex = Regex("</?(?:div|p|br|hr|h\\d|article|dd|dl|li)[^>]*>", RegexOption.IGNORE_CASE)
    private val otherHtmlRegex = Regex("</?[a-zA-Z]+(?=[ >])[^<>]*>")
    private val indentRegex = Regex("\\s*\\n+\\s*")

    fun format(html: String?): String {
        if (html.isNullOrBlank()) return ""
        var text = html
            .replace(scriptStyleRegex, "")
            .replace(commentRegex, "")
            .replace(nbspRegex, " ")
            .replace(espRegex, " ")
            .replace(noPrintRegex, "")
            .replace(wrapHtmlRegex, "\n")
            .replace(otherHtmlRegex, "")
        if (text.contains('&')) {
            text = Parser.unescapeEntities(text, false)
        }
        val lines = text
            .replace('\r', '\n')
            .split(indentRegex)
            .map { it.trim { ch -> ch <= ' ' || ch == '\u3000' } }
            .filter { it.isNotEmpty() }
        return lines.joinToString("\n") { "\u3000\u3000$it" }
    }

    fun formatPlain(html: String?): String {
        if (html.isNullOrBlank()) return ""
        var text = html
            .replace(scriptStyleRegex, "")
            .replace(commentRegex, "")
            .replace(nbspRegex, " ")
            .replace(espRegex, " ")
            .replace(noPrintRegex, "")
            .replace(wrapHtmlRegex, "\n")
            .replace(otherHtmlRegex, "")
        if (text.contains('&')) {
            text = Parser.unescapeEntities(text, false)
        }
        return text.trim()
    }
}
