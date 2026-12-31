package io.github.marckuku.listentime.core.book.engine

import cn.hutool.crypto.symmetric.SymmetricCrypto
import com.script.rhino.rhinoContextOrNull
import io.github.marckuku.listentime.core.book.model.BaseBookSource
import io.github.marckuku.listentime.core.book.model.BookJson
import io.github.marckuku.listentime.core.platform.decodeBase64Standard
import io.github.marckuku.listentime.core.platform.encodeBase64Standard
import io.github.marckuku.listentime.core.platform.encodeBase64Url
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Legado-compatible JS helper interface bound as `java` inside Rhino book-source scripts.
 * Ported rule for rule from the reference implementation; see NOTICE.
 */
@Suppress("unused")
interface JsExtensions {
    fun getSource(): BaseBookSource?
    fun getTag(): String?

    private val scriptCoroutineContext: CoroutineContext
        get() = rhinoContextOrNull?.coroutineContext ?: EmptyCoroutineContext

    // ── Network helpers ────────────────────────────────────────────────────────

    fun ajax(url: Any): String? = ajax(url, null)

    fun ajax(url: Any, callTimeout: Long?): String? {
        val urlStr = if (url is List<*>) url.firstOrNull()?.toString().orEmpty() else url.toString()
        if (urlStr.isBlank()) return ""
        val analyzeUrl = AnalyzeUrl(
            mUrl = urlStr,
            source = getSource(),
            callTimeout = callTimeout,
            coroutineContext = scriptCoroutineContext,
        )
        return runCatching { analyzeUrl.getStrResponse().body }
            .onFailure { rhinoContextOrNull?.ensureActive() }
            .getOrElse { it.message ?: "" }
    }

    fun connect(urlStr: String): StrResponse = connect(urlStr, null, null)

    fun connect(urlStr: String, header: String?): StrResponse = connect(urlStr, header, null)

    fun connect(urlStr: String, header: String?, callTimeout: Long?): StrResponse {
        val headers = parseHeaderJson(header)
        val analyzeUrl = AnalyzeUrl(
            mUrl = urlStr,
            headerMapF = headers,
            source = getSource(),
            callTimeout = callTimeout,
            coroutineContext = scriptCoroutineContext,
        )
        return runCatching { analyzeUrl.getStrResponse() }
            .onFailure { rhinoContextOrNull?.ensureActive() }
            .getOrElse { StrResponse(analyzeUrl.url, it.message, code = 0) }
    }

    fun get(urlStr: String, headers: Map<String, String>): StrResponse {
        val analyzeUrl = AnalyzeUrl(
            mUrl = urlStr,
            headerMapF = headers,
            source = getSource(),
            coroutineContext = scriptCoroutineContext,
        )
        return runCatching { analyzeUrl.getStrResponse() }
            .onFailure { rhinoContextOrNull?.ensureActive() }
            .getOrElse { StrResponse(analyzeUrl.url, it.message, code = 0) }
    }

    fun post(urlStr: String, body: String, headers: Map<String, String>): StrResponse {
        val option = JsonObject(
            buildMap {
                put("method", JsonPrimitive("POST"))
                put("body", JsonPrimitive(body))
                if (headers.isNotEmpty()) {
                    put("headers", JsonObject(headers.mapValues { JsonPrimitive(it.value) }))
                }
            },
        )
        val analyzeUrl = AnalyzeUrl(
            mUrl = "$urlStr,$option",
            source = getSource(),
            coroutineContext = scriptCoroutineContext,
        )
        return runCatching { analyzeUrl.getStrResponse() }
            .onFailure { rhinoContextOrNull?.ensureActive() }
            .getOrElse { StrResponse(analyzeUrl.url, it.message, code = 0) }
    }

    fun head(urlStr: String, headers: Map<String, String>): StrResponse {
        val option = JsonObject(
            buildMap {
                put("method", JsonPrimitive("HEAD"))
                if (headers.isNotEmpty()) {
                    put("headers", JsonObject(headers.mapValues { JsonPrimitive(it.value) }))
                }
            },
        )
        val analyzeUrl = AnalyzeUrl(
            mUrl = "$urlStr,$option",
            source = getSource(),
            coroutineContext = scriptCoroutineContext,
        )
        return runCatching { analyzeUrl.getStrResponse() }
            .onFailure { rhinoContextOrNull?.ensureActive() }
            .getOrElse { StrResponse(analyzeUrl.url, it.message, code = 0) }
    }

    // ── Encoding & hashing ─────────────────────────────────────────────────────

    fun base64Decode(str: String?): String = base64Decode(str, "UTF-8")

    fun base64Decode(str: String?, charset: String): String {
        if (str.isNullOrEmpty()) return ""
        return runCatching {
            String(decodeBase64Flexible(str), Charset.forName(charset))
        }.getOrDefault("")
    }

    fun base64DecodeToByteArray(str: String?): ByteArray? = base64DecodeToByteArray(str, 0)

    fun base64DecodeToByteArray(str: String?, flags: Int): ByteArray? {
        if (str.isNullOrBlank()) return null
        return runCatching { decodeBase64Flexible(str) }.getOrNull()
    }

    fun base64Encode(str: String): String = base64Encode(str, 2)

    fun base64Encode(str: String, flags: Int): String = encodeBase64Flags(str.toByteArray(Charsets.UTF_8), flags)

    fun base64Encode(bytes: ByteArray): String = encodeBase64Standard(bytes)

    private fun decodeBase64Flexible(raw: String): ByteArray {
        val normalized = raw.trim().replace("\r", "").replace("\n", "")
            .replace('-', '+').replace('_', '/')
        return decodeBase64Standard(normalized)
    }

    private fun encodeBase64Flags(bytes: ByteArray, flags: Int): String {
        // Android Base64 flags: NO_PADDING = 1, NO_WRAP = 2, URL_SAFE = 8.
        val urlSafe = (flags and 8) != 0
        val noPadding = (flags and 1) != 0
        val base = if (urlSafe) {
            encodeBase64Url(bytes, pad = !noPadding)
        } else {
            val std = encodeBase64Standard(bytes)
            if (noPadding) std.trimEnd('=') else std
        }
        return base
    }

    fun md5Encode(str: String): String = digestHex(str, "MD5")

    fun md5Encode16(str: String): String = md5Encode(str).let { if (it.length >= 24) it.substring(8, 24) else it }

    fun digestHex(data: String, algorithm: String): String {
        val bytes = MessageDigest.getInstance(algorithm).digest(data.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hexDecodeToByteArray(hex: String): ByteArray {
        val clean = hex.trim()
        val len = clean.length / 2
        return ByteArray(len) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    fun hexDecodeToString(hex: String): String = String(hexDecodeToByteArray(hex), Charsets.UTF_8)

    fun hexEncodeToString(utf8: String): String =
        utf8.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }

    // ── Symmetric crypto (AES / DES via JCA + Hutool) ──────────────────────────

    fun createSymmetricCrypto(transformation: String, key: ByteArray, iv: ByteArray?): SymmetricCrypto {
        return SymmetricCrypto(transformation, key).apply {
            if (iv != null && iv.isNotEmpty()) setIv(iv)
        }
    }

    fun createSymmetricCrypto(transformation: String, key: String, iv: String?): SymmetricCrypto {
        return createSymmetricCrypto(
            transformation,
            key.toByteArray(Charsets.UTF_8),
            iv?.toByteArray(Charsets.UTF_8),
        )
    }

    fun createSymmetricCrypto(transformation: String, key: String): SymmetricCrypto =
        createSymmetricCrypto(transformation, key, null)

    fun aesDecodeToString(str: String, key: String, transformation: String, iv: String): String? {
        return runCatching {
            val cipher = Cipher.getInstance(transformation)
            val keySpec = SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES")
            if (iv.isNotEmpty()) {
                cipher.init(Cipher.DECRYPT_MODE, keySpec, IvParameterSpec(iv.toByteArray(Charsets.UTF_8)))
            } else {
                cipher.init(Cipher.DECRYPT_MODE, keySpec)
            }
            val raw = decodeBase64Flexible(str)
            String(cipher.doFinal(raw), Charsets.UTF_8)
        }.getOrNull()
    }

    fun aesEncodeToString(str: String, key: String, transformation: String, iv: String): String? {
        return runCatching {
            val cipher = Cipher.getInstance(transformation)
            val keySpec = SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES")
            if (iv.isNotEmpty()) {
                cipher.init(Cipher.ENCRYPT_MODE, keySpec, IvParameterSpec(iv.toByteArray(Charsets.UTF_8)))
            } else {
                cipher.init(Cipher.ENCRYPT_MODE, keySpec)
            }
            val enc = cipher.doFinal(str.toByteArray(Charsets.UTF_8))
            encodeBase64Standard(enc)
        }.getOrNull()
    }

    fun aesBase64DecodeToString(str: String, key: String, transformation: String, iv: String): String? =
        aesDecodeToString(str, key, transformation, iv)

    // ── Formatting & utilities ─────────────────────────────────────────────────

    fun encodeURI(str: String): String = encodeURI(str, "UTF-8")

    fun encodeURI(str: String, enc: String): String =
        runCatching { URLEncoder.encode(str, enc) }.getOrDefault(str)

    fun htmlFormat(str: String): String = BookHtmlFormatter.format(str)

    fun timeFormat(time: Long): String =
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(time))

    fun timeFormatUTC(time: Long, format: String, sh: Int): String {
        val sdf = SimpleDateFormat(format, Locale.ROOT)
        sdf.timeZone = SimpleTimeZone(sh * 3600 * 1000, "UTC")
        return sdf.format(Date(time))
    }

    fun toURL(urlStr: String): URL = URL(urlStr)

    fun toURL(url: String, baseUrl: String?): URL =
        if (baseUrl.isNullOrBlank()) URL(url) else URL(URL(baseUrl), url)

    fun randomUUID(): String = UUID.randomUUID().toString()

    fun t2s(text: String): String = text
    fun s2t(text: String): String = text

    fun log(msg: Any?): Any? = msg
    fun toast(msg: Any?) = Unit
    fun longToast(msg: Any?) = Unit
}

internal fun parseHeaderJson(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return emptyMap()
    return runCatching {
        val obj = BookJson.parseToJsonElement(trimmed) as? JsonObject ?: return emptyMap()
        val map = LinkedHashMap<String, String>()
        for ((k, v) in obj) {
            map[k] = if (v is JsonPrimitive) v.content else v.toString()
        }
        map
    }.getOrDefault(emptyMap())
}
