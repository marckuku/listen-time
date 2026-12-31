package io.github.marckuku.listentime.core.plugin

import io.github.marckuku.listentime.core.platform.PlatformCrypto
import io.github.marckuku.listentime.core.platform.decodeBase64Standard
import io.github.marckuku.listentime.core.platform.encodeBase64Standard
import io.github.marckuku.listentime.core.platform.toLowerHex
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/**
 * Native crypto and zlib bridge for LX Music (`globalThis.lx.utils`) and Ceru (`@ceru/crypto`, `@ceru/compression`)
 * scripts inside QuickJS, keeping binary operations fast and free of heavy JS polyfills.
 */
internal object PluginCrypto {
    fun execute(requestJson: String): String {
        val req = try {
            Json.parseToJsonElement(requestJson).jsonObject
        } catch (_: Exception) {
            return err("bad_request")
        }
        return try {
            when (req.text("op")) {
                "md5" -> ok(PlatformCrypto.md5(req.bytes("dataBase64", "text")).toLowerHex())
                "sha256" -> ok(PlatformCrypto.sha256(req.bytes("dataBase64", "text")).toLowerHex())
                "sha1" -> ok(PlatformCrypto.sha1(req.bytes("dataBase64", "text")).toLowerHex())
                "randomBytes" -> {
                    val size = (req["size"] as? JsonPrimitive)?.intOrNull?.coerceIn(0, 65_536) ?: 0
                    okBase64(PlatformCrypto.randomBytes(size))
                }
                "aesEncrypt" -> {
                    val data = req.bytes("dataBase64", "text")
                    val key = req.bytes("keyBase64", "key")
                    val iv = req.bytes("ivBase64", "iv")
                    val mode = req.text("mode").orEmpty().lowercase()
                    okBase64(aes(encrypt = true, data = data, mode = mode, key = key, iv = iv))
                }
                "aesDecrypt" -> {
                    val data = req.bytes("dataBase64", "text")
                    val key = req.bytes("keyBase64", "key")
                    val iv = req.bytes("ivBase64", "iv")
                    val mode = req.text("mode").orEmpty().lowercase()
                    okBase64(aes(encrypt = false, data = data, mode = mode, key = key, iv = iv))
                }
                "rsaEncrypt" -> {
                    val data = req.bytes("dataBase64", "text")
                    val keyPem = req.text("key").orEmpty()
                    okBase64(PlatformCrypto.rsaEncryptNoPaddingPem(data, keyPem))
                }
                "inflate" -> okBase64(PlatformCrypto.inflateZlib(req.bytes("dataBase64", "text"), MaxInflatedBytes))
                "deflate" -> okBase64(PlatformCrypto.deflateZlib(req.bytes("dataBase64", "text")))
                else -> err("unsupported_op")
            }
        } catch (failure: Exception) {
            err(failure.message ?: "crypto_error")
        }
    }

    private fun aes(encrypt: Boolean, data: ByteArray, mode: String, key: ByteArray, iv: ByteArray): ByteArray = when {
        "ecb" in mode -> if (encrypt) PlatformCrypto.aesEcbEncrypt(data, key) else PlatformCrypto.aesEcbDecrypt(data, key)
        "ctr" in mode -> PlatformCrypto.aesCtrCrypt(data, key, iv)
        else -> if (encrypt) PlatformCrypto.aesCbcEncrypt(data, key, iv) else PlatformCrypto.aesCbcDecrypt(data, key, iv)
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.bytes(base64Key: String, textKey: String): ByteArray {
        val b64 = text(base64Key)
        if (b64 != null) return decodeBase64Standard(b64)
        return text(textKey).orEmpty().encodeToByteArray()
    }

    private fun ok(value: String): String = buildJsonObject { put("value", value) }.toString()
    private fun okBase64(bytes: ByteArray): String = ok(encodeBase64Standard(bytes))
    private fun err(message: String): String = buildJsonObject { put("error", message) }.toString()

    private const val MaxInflatedBytes = 32 * 1024 * 1024
}
