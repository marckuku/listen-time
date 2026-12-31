package io.github.marckuku.listentime.core.platform

/**
 * Cross-platform cryptographic and zlib primitives for Ximalaya protocol, LX Music, CeruMusic, and book sources.
 * Uses JCA / java.util.zip on JVM and Apple CommonCrypto / Security.framework / libz on iOS.
 */
expect object PlatformCrypto {
    fun md5(data: ByteArray): ByteArray
    fun sha1(data: ByteArray): ByteArray
    fun sha256(data: ByteArray): ByteArray
    fun randomBytes(size: Int): ByteArray

    fun aesEcbEncrypt(data: ByteArray, key: ByteArray): ByteArray
    fun aesEcbDecrypt(data: ByteArray, key: ByteArray): ByteArray
    fun aesCbcEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray
    fun aesCbcDecrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray
    fun aesCtrCrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray

    /** RSA/ECB/PKCS1Padding encryption using an unsigned hex modulus and public exponent (e.g. 65537). */
    fun rsaEncryptPkcs1(data: ByteArray, modulusHex: String, exponent: Long = 65537L): ByteArray

    /** LX Music's `rsaEncrypt`: RSA/ECB/NoPadding with input zero-left-padded to the key modulus byte length. */
    fun rsaEncryptNoPaddingPem(data: ByteArray, publicKeyPem: String): ByteArray

    fun inflateZlib(input: ByteArray, maxOutputBytes: Int): ByteArray
    fun deflateZlib(input: ByteArray): ByteArray
}

private const val LowerHexDigits = "0123456789abcdef"

fun ByteArray.toLowerHex(): String = buildString(size * 2) {
    for (byte in this@toLowerHex) {
        val v = byte.toInt() and 0xFF
        append(LowerHexDigits[v ushr 4])
        append(LowerHexDigits[v and 0x0F])
    }
}

fun md5Hex(data: ByteArray): String = PlatformCrypto.md5(data).toLowerHex()
fun md5Hex(text: String): String = md5Hex(text.encodeToByteArray())

fun sha1Hex(data: ByteArray): String = PlatformCrypto.sha1(data).toLowerHex()
fun sha1Hex(text: String): String = sha1Hex(text.encodeToByteArray())

fun sha256Hex(data: ByteArray): String = PlatformCrypto.sha256(data).toLowerHex()
fun sha256Hex(text: String): String = sha256Hex(text.encodeToByteArray())
