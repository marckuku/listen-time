package io.github.marckuku.listentime.core.platform

import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.RSAPublicKey
import java.security.spec.RSAPublicKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

actual object PlatformCrypto {
    private val secureRandom = SecureRandom()

    actual fun md5(data: ByteArray): ByteArray = MessageDigest.getInstance("MD5").digest(data)
    actual fun sha1(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-1").digest(data)
    actual fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

    actual fun randomBytes(size: Int): ByteArray = ByteArray(size).also(secureRandom::nextBytes)

    actual fun aesEcbEncrypt(data: ByteArray, key: ByteArray): ByteArray =
        aesCipher(Cipher.ENCRYPT_MODE, "AES/ECB/PKCS5Padding", key, null).doFinal(data)

    actual fun aesEcbDecrypt(data: ByteArray, key: ByteArray): ByteArray =
        aesCipher(Cipher.DECRYPT_MODE, "AES/ECB/PKCS5Padding", key, null).doFinal(data)

    actual fun aesCbcEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray =
        aesCipher(Cipher.ENCRYPT_MODE, "AES/CBC/PKCS5Padding", key, iv).doFinal(data)

    actual fun aesCbcDecrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray =
        aesCipher(Cipher.DECRYPT_MODE, "AES/CBC/PKCS5Padding", key, iv).doFinal(data)

    actual fun aesCtrCrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray =
        aesCipher(Cipher.ENCRYPT_MODE, "AES/CTR/NoPadding", key, iv).doFinal(data)

    private fun aesCipher(mode: Int, transformation: String, key: ByteArray, iv: ByteArray?): Cipher {
        val cipher = Cipher.getInstance(transformation)
        val keySpec = SecretKeySpec(key, "AES")
        if (iv == null) {
            cipher.init(mode, keySpec)
        } else {
            val ivBytes = if (iv.size == 16) iv else iv.copyOf(16)
            cipher.init(mode, keySpec, IvParameterSpec(ivBytes))
        }
        return cipher
    }

    actual fun rsaEncryptPkcs1(data: ByteArray, modulusHex: String, exponent: Long): ByteArray {
        val publicKey = KeyFactory.getInstance("RSA")
            .generatePublic(RSAPublicKeySpec(BigInteger(modulusHex, 16), BigInteger.valueOf(exponent)))
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey, secureRandom)
        return cipher.doFinal(data)
    }

    actual fun rsaEncryptNoPaddingPem(data: ByteArray, publicKeyPem: String): ByteArray {
        val cleaned = publicKeyPem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN RSA PUBLIC KEY-----", "")
            .replace("-----END RSA PUBLIC KEY-----", "")
            .replace(Regex("\\s+"), "")
        val encoded = Base64.getDecoder().decode(cleaned)
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(encoded))
        val cipher = Cipher.getInstance("RSA/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        val blockSize = (publicKey as? RSAPublicKey)?.modulus?.bitLength()?.plus(7)?.div(8) ?: 128
        val padded = if (data.size < blockSize) ByteArray(blockSize - data.size) + data else data
        return cipher.doFinal(padded)
    }

    actual fun inflateZlib(input: ByteArray, maxOutputBytes: Int): ByteArray {
        val inflater = Inflater()
        return try {
            inflater.setInput(input)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            while (!inflater.finished()) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buf, 0, count)
                    if (out.size() > maxOutputBytes) throw IllegalStateException("inflated data too large")
                }
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }

    actual fun deflateZlib(input: ByteArray): ByteArray {
        val deflater = Deflater()
        return try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                if (count == 0) break
                out.write(buf, 0, count)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }
}
