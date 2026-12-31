package io.github.marckuku.listentime.core.plugin

import io.github.marckuku.listentime.core.platform.HttpRequestSpec
import io.github.marckuku.listentime.core.platform.HttpResponseData
import io.github.marckuku.listentime.core.platform.PlatformHttpClient
import io.github.marckuku.listentime.core.platform.PlatformHttpException
import io.github.marckuku.listentime.core.platform.PlatformLock
import io.github.marckuku.listentime.core.platform.PlatformLog
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.platform.decodeBase64Standard
import io.github.marckuku.listentime.core.platform.decodeCharset
import io.github.marckuku.listentime.core.platform.encodeBase64Standard
import io.github.marckuku.listentime.core.platform.parseHttpDateMillis
import io.github.marckuku.listentime.core.platform.parseHttpUrl
import io.github.marckuku.listentime.core.platform.withPlatformLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * The network behind plugins' axios and fetch. A request arrives as JSON from the JS side and the reply goes back as
 * JSON, so the bridge stays one string each way. Headers are sent exactly as given (no CORS, Referer and Cookie
 * included). Cookies a server sets are kept for later requests, as React Native's shared cookie store does, except
 * when the plugin sends its own Cookie header, which then wins unchanged.
 */
class PluginHttp(private val client: PlatformHttpClient = createPlatformHttpClient()) {
    private val cookies = MemoryCookieStore()

    suspend fun execute(requestJson: String): String {
        val request = Json.parseToJsonElement(requestJson).jsonObject
        val spec = try {
            buildSpec(request)
        } catch (e: IllegalArgumentException) {
            PlatformLog.w(LogTag, "Invalid plugin request URL: ${e.message}")
            return error("network")
        }
        return try {
            val response = client.execute(spec, MaxBodyBytes)
            cookies.saveFromHeaders(response.url, response.headers)
            reply(response, request.flag("binary") == true)
        } catch (e: PlatformHttpException) {
            PlatformLog.w(LogTag, "${if (e.isTimeout) "Timeout" else "Network error"} ${spec.method} ${spec.url}: ${e.message}")
            error(if (e.isTimeout) "timeout" else "network")
        } catch (e: Exception) {
            PlatformLog.w(LogTag, "Error ${spec.method} ${spec.url}: ${e.message}")
            error("network")
        }
    }

    private fun buildSpec(request: JsonObject): HttpRequestSpec {
        val url = request.text("url").orEmpty()
        if (parseHttpUrl(url) == null) throw IllegalArgumentException("Malformed URL")
        val method = request.text("method")?.uppercase() ?: "GET"
        val headersObj = request["headers"] as? JsonObject ?: JsonObject(emptyMap())
        val contentType = headersObj.entries
            .firstOrNull { it.key.equals("content-type", true) }
            ?.value?.let { (it as? JsonPrimitive)?.contentOrNull }
        val body = request.text("bodyBase64")?.let { decodeBase64Standard(it) }
            ?: request.text("body")?.encodeToByteArray()

        val ownCookie = headersObj.keys.any { it.equals("cookie", true) }
        val headerList = buildList {
            headersObj.forEach { (name, value) ->
                (value as? JsonPrimitive)?.contentOrNull?.let { add(name to it) }
            }
            if (!ownCookie) {
                val stored = cookies.cookieHeaderFor(url)
                if (stored.isNotEmpty()) add("Cookie" to stored)
            }
            if (contentType == null && body != null && method !in BodylessMethods) {
                add("Content-Type" to "text/plain;charset=UTF-8")
            }
        }
        val effectiveContentType = contentType ?: if (body != null && method !in BodylessMethods) {
            "text/plain;charset=UTF-8"
        } else null

        // MusicFree's bundled axios defaults to 2000ms, which kills whole HTTP calls (DNS + TLS + read) on mobile/VPN.
        val requestedTimeout = request.long("timeout")?.takeIf { it > 0 }
        val timeout = requestedTimeout?.coerceAtLeast(MinTimeoutMs) ?: DefaultTimeoutMs
        val redirects = (request.int("maxRedirects") ?: 5) > 0
        return HttpRequestSpec(
            method = method,
            url = url,
            headers = headerList,
            body = if (method in BodylessMethods) null else body ?: ByteArray(0),
            contentType = effectiveContentType,
            connectTimeoutMs = minOf(timeout, 15_000L),
            readTimeoutMs = timeout,
            writeTimeoutMs = timeout,
            callTimeoutMs = timeout,
            followRedirects = redirects,
        )
    }

    private fun reply(response: HttpResponseData, binary: Boolean): String {
        val bytes = response.body ?: throw PlatformHttpException(message = "response is too large")
        return buildJsonObject {
            put("status", response.status)
            put("statusText", response.statusText)
            put("url", response.url)
            put("headers", buildJsonArray {
                response.headers.forEach { (name, value) ->
                    add(buildJsonArray { add(JsonPrimitive(name)); add(JsonPrimitive(value)) })
                }
            })
            if (binary) {
                put("bodyBase64", encodeBase64Standard(bytes))
            } else {
                val charset = extractCharset(response.header("Content-Type"))
                put("body", decodeCharset(bytes, charset))
            }
        }.toString()
    }

    private fun extractCharset(contentType: String?): String? {
        if (contentType.isNullOrBlank()) return null
        val match = CharsetParamRegex.find(contentType) ?: return null
        return match.groupValues[1].trim().trim('"', '\'')
    }

    private fun error(code: String) = buildJsonObject { put("error", code) }.toString()

    private fun JsonObject.text(name: String) = (this[name] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.long(name: String) = (this[name] as? JsonPrimitive)?.longOrNull
    private fun JsonObject.int(name: String) = (this[name] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.flag(name: String) = (this[name] as? JsonPrimitive)?.booleanOrNull

    private companion object {
        const val LogTag = "PluginHttp"
        val BodylessMethods = setOf("GET", "HEAD")
        val CharsetParamRegex = Regex("""charset\s*=\s*([^;\s]+)""", RegexOption.IGNORE_CASE)

        /** Floor timeout so plugins inheriting MusicFree's 2s default do not falsely fail on mobile networks. */
        const val MinTimeoutMs = 8_000L
        /** Used when a plugin asks for no timeout; a request must not stay open forever. */
        const val DefaultTimeoutMs = 60_000L
        const val MaxBodyBytes = 32 * 1024 * 1024
    }
}

/** Cookies set by servers, kept for this app run, shared by all plugins as in MusicFree. */
private class MemoryCookieStore {
    private data class StoredCookie(
        val name: String,
        val value: String,
        val domain: String,
        val hostOnly: Boolean,
        val path: String,
        val expiresAtMs: Long,
        val secure: Boolean,
    )

    private val lock = PlatformLock()
    private val cookies = mutableListOf<StoredCookie>()

    fun saveFromHeaders(url: String, headers: List<Pair<String, String>>) {
        val parsed = parseHttpUrl(url) ?: return
        val setCookies = headers.filter { it.first.equals("set-cookie", ignoreCase = true) }.map { it.second }
        if (setCookies.isEmpty()) return
        val now = currentTimeMillis()
        withPlatformLock(lock) {
            for (raw in setCookies) {
                val cookie = parseSetCookie(raw, parsed.host, parsed.rawPath, now) ?: continue
                cookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
                if (cookie.expiresAtMs > now) {
                    cookies += cookie
                }
            }
        }
    }

    fun cookieHeaderFor(url: String): String {
        val parsed = parseHttpUrl(url) ?: return ""
        val now = currentTimeMillis()
        val isHttps = parsed.scheme == "https"
        return withPlatformLock(lock) {
            cookies.removeAll { it.expiresAtMs <= now }
            cookies.filter { c ->
                (!c.secure || isHttps) &&
                    domainMatches(parsed.host, c.domain, c.hostOnly) &&
                    pathMatches(parsed.rawPath, c.path)
            }.joinToString("; ") { "${it.name}=${it.value}" }
        }
    }

    private fun parseSetCookie(raw: String, requestHost: String, requestPath: String, now: Long): StoredCookie? {
        val parts = raw.split(';')
        val nameValue = parts.firstOrNull()?.trim() ?: return null
        val eq = nameValue.indexOf('=')
        if (eq <= 0) return null
        val name = nameValue.substring(0, eq).trim()
        val value = nameValue.substring(eq + 1).trim()
        if (name.isEmpty()) return null

        var domain = requestHost
        var hostOnly = true
        var path = defaultPath(requestPath)
        var expiresAt = Long.MAX_VALUE
        var secure = false

        for (i in 1 until parts.size) {
            val attr = parts[i].trim()
            if (attr.isEmpty()) continue
            val aEq = attr.indexOf('=')
            val attrName = (if (aEq >= 0) attr.substring(0, aEq) else attr).trim().lowercase()
            val attrVal = if (aEq >= 0) attr.substring(aEq + 1).trim() else ""
            when (attrName) {
                "domain" -> {
                    val d = attrVal.trimStart('.').lowercase()
                    if (d.isNotEmpty() && (requestHost == d || requestHost.endsWith(".$d"))) {
                        domain = d
                        hostOnly = false
                    }
                }
                "path" -> if (attrVal.startsWith("/")) path = attrVal
                "max-age" -> {
                    val secs = attrVal.toLongOrNull()
                    if (secs != null) expiresAt = if (secs <= 0) 0L else now + secs * 1000L
                }
                "expires" -> {
                    if (expiresAt == Long.MAX_VALUE) {
                        parseHttpDateMillis(attrVal)?.let { expiresAt = it }
                    }
                }
                "secure" -> secure = true
            }
        }
        return StoredCookie(name, value, domain, hostOnly, path, expiresAt, secure)
    }

    private fun defaultPath(rawPath: String): String {
        val idx = rawPath.lastIndexOf('/')
        return if (idx <= 0) "/" else rawPath.substring(0, idx)
    }

    private fun domainMatches(host: String, domain: String, hostOnly: Boolean): Boolean =
        if (hostOnly) host == domain else host == domain || host.endsWith(".$domain")

    private fun pathMatches(requestPath: String, cookiePath: String): Boolean =
        requestPath == cookiePath ||
            (requestPath.startsWith(cookiePath) && (cookiePath.endsWith("/") || requestPath[cookiePath.length] == '/'))
}
