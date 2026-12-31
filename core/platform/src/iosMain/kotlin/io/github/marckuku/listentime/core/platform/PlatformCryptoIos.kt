@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package io.github.marckuku.listentime.core.platform

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.CCCryptorCreateWithMode
import platform.CoreCrypto.CCCryptorRefVar
import platform.CoreCrypto.CCCryptorRelease
import platform.CoreCrypto.CCCryptorUpdate
import platform.CoreCrypto.CC_MD5
import platform.CoreCrypto.CC_MD5_DIGEST_LENGTH
import platform.CoreCrypto.CC_SHA1
import platform.CoreCrypto.CC_SHA1_DIGEST_LENGTH
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreCrypto.ccNoPadding
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCModeCTR
import platform.CoreCrypto.kCCModeOptionCTR_BE
import platform.CoreCrypto.kCCOptionECBMode
import platform.CoreCrypto.kCCOptionPKCS7Padding
import platform.CoreCrypto.kCCSuccess
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFErrorRefVar
import platform.CoreFoundation.CFRelease
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecKeyAlgorithm
import platform.Security.SecKeyCreateEncryptedData
import platform.Security.SecKeyCreateWithData
import platform.Security.SecKeyGetBlockSize
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecAttrKeyClass
import platform.Security.kSecAttrKeyClassPublic
import platform.Security.kSecAttrKeyType
import platform.Security.kSecAttrKeyTypeRSA
import platform.Security.kSecKeyAlgorithmRSAEncryptionPKCS1
import platform.Security.kSecKeyAlgorithmRSAEncryptionRaw
import platform.Security.kSecRandomDefault
import platform.posix.memcpy
import platform.posix.size_tVar
import platform.zlib.Z_DEFAULT_COMPRESSION
import platform.zlib.Z_FINISH
import platform.zlib.Z_NO_FLUSH
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.deflate
import platform.zlib.deflateEnd
import platform.zlib.deflateInit
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit
import platform.zlib.z_stream

actual object PlatformCrypto {
    actual fun md5(data: ByteArray): ByteArray {
        val out = ByteArray(CC_MD5_DIGEST_LENGTH)
        out.usePinned { outPin ->
            if (data.isEmpty()) {
                CC_MD5(null, 0u, outPin.addressOf(0).reinterpret())
            } else {
                data.usePinned { inPin ->
                    CC_MD5(inPin.addressOf(0), data.size.convert(), outPin.addressOf(0).reinterpret())
                }
            }
        }
        return out
    }

    actual fun sha1(data: ByteArray): ByteArray {
        val out = ByteArray(CC_SHA1_DIGEST_LENGTH)
        out.usePinned { outPin ->
            if (data.isEmpty()) {
                CC_SHA1(null, 0u, outPin.addressOf(0).reinterpret())
            } else {
                data.usePinned { inPin ->
                    CC_SHA1(inPin.addressOf(0), data.size.convert(), outPin.addressOf(0).reinterpret())
                }
            }
        }
        return out
    }

    actual fun sha256(data: ByteArray): ByteArray {
        val out = ByteArray(CC_SHA256_DIGEST_LENGTH)
        out.usePinned { outPin ->
            if (data.isEmpty()) {
                CC_SHA256(null, 0u, outPin.addressOf(0).reinterpret())
            } else {
                data.usePinned { inPin ->
                    CC_SHA256(inPin.addressOf(0), data.size.convert(), outPin.addressOf(0).reinterpret())
                }
            }
        }
        return out
    }

    actual fun randomBytes(size: Int): ByteArray {
        if (size <= 0) return ByteArray(0)
        val out = ByteArray(size)
        val status = out.usePinned { pin ->
            SecRandomCopyBytes(kSecRandomDefault, size.convert(), pin.addressOf(0))
        }
        check(status == errSecSuccess) { "SecRandomCopyBytes failed: $status" }
        return out
    }

    actual fun aesEcbEncrypt(data: ByteArray, key: ByteArray): ByteArray =
        ccAes(kCCEncrypt, kCCOptionECBMode or kCCOptionPKCS7Padding, data, key, null)

    actual fun aesEcbDecrypt(data: ByteArray, key: ByteArray): ByteArray =
        ccAes(kCCDecrypt, kCCOptionECBMode or kCCOptionPKCS7Padding, data, key, null)

    actual fun aesCbcEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray =
        ccAes(kCCEncrypt, kCCOptionPKCS7Padding, data, key, iv.padded16())

    actual fun aesCbcDecrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray =
        ccAes(kCCDecrypt, kCCOptionPKCS7Padding, data, key, iv.padded16())

    actual fun aesCtrCrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        if (data.isEmpty()) return ByteArray(0)
        val iv16 = iv.padded16()
        val out = ByteArray(data.size)
        memScoped {
            val cryptorRef = alloc<CCCryptorRefVar>()
            val status = key.usePinned { keyPin ->
                iv16.usePinned { ivPin ->
                    CCCryptorCreateWithMode(
                        op = kCCEncrypt,
                        mode = kCCModeCTR,
                        alg = kCCAlgorithmAES,
                        padding = ccNoPadding.convert(),
                        iv = ivPin.addressOf(0),
                        key = keyPin.addressOf(0),
                        keyLength = key.size.convert(),
                        tweak = null,
                        tweakLength = 0u,
                        numRounds = 0,
                        options = kCCModeOptionCTR_BE,
                        cryptorRef = cryptorRef.ptr,
                    )
                }
            }
            check(status == kCCSuccess) { "CCCryptorCreateWithMode failed: $status" }
            val cryptor = cryptorRef.value ?: error("Null CCCryptorRef")
            try {
                val moved = alloc<size_tVar>()
                val updateStatus = data.usePinned { inPin ->
                    out.usePinned { outPin ->
                        CCCryptorUpdate(
                            cryptorRef = cryptor,
                            dataIn = inPin.addressOf(0),
                            dataInLength = data.size.convert(),
                            dataOut = outPin.addressOf(0),
                            dataOutAvailable = out.size.convert(),
                            dataOutMoved = moved.ptr,
                        )
                    }
                }
                check(updateStatus == kCCSuccess) { "CCCryptorUpdate failed: $updateStatus" }
                return out.copyOf(moved.value.toInt())
            } finally {
                CCCryptorRelease(cryptor)
            }
        }
    }

    private fun ccAes(op: UInt, options: UInt, data: ByteArray, key: ByteArray, iv: ByteArray?): ByteArray {
        val outCap = data.size + 16
        val out = ByteArray(outCap)
        memScoped {
            val moved = alloc<size_tVar>()
            val status = key.usePinned { keyPin ->
                out.usePinned { outPin ->
                    val runCrypt: (kotlinx.cinterop.CValuesRef<*>?) -> Int = { ivPtr ->
                        if (data.isEmpty()) {
                            CCCrypt(
                                op = op,
                                alg = kCCAlgorithmAES,
                                options = options,
                                key = keyPin.addressOf(0),
                                keyLength = key.size.convert(),
                                iv = ivPtr,
                                dataIn = null,
                                dataInLength = 0u,
                                dataOut = outPin.addressOf(0),
                                dataOutAvailable = outCap.convert(),
                                dataOutMoved = moved.ptr,
                            )
                        } else {
                            data.usePinned { inPin ->
                                CCCrypt(
                                    op = op,
                                    alg = kCCAlgorithmAES,
                                    options = options,
                                    key = keyPin.addressOf(0),
                                    keyLength = key.size.convert(),
                                    iv = ivPtr,
                                    dataIn = inPin.addressOf(0),
                                    dataInLength = data.size.convert(),
                                    dataOut = outPin.addressOf(0),
                                    dataOutAvailable = outCap.convert(),
                                    dataOutMoved = moved.ptr,
                                )
                            }
                        }
                    }
                    if (iv != null) iv.usePinned { ivPin -> runCrypt(ivPin.addressOf(0)) } else runCrypt(null)
                }
            }
            check(status == kCCSuccess) { "CCCrypt failed: $status" }
            return out.copyOf(moved.value.toInt())
        }
    }

    actual fun rsaEncryptPkcs1(data: ByteArray, modulusHex: String, exponent: Long): ByteArray {
        val der = buildPkcs1PublicKeyDer(hexToBytes(modulusHex), longToPositiveBytes(exponent))
        return rsaEncryptWithDer(der, data, kSecKeyAlgorithmRSAEncryptionPKCS1, leftPadToBlockSize = false)
    }

    actual fun rsaEncryptNoPaddingPem(data: ByteArray, publicKeyPem: String): ByteArray {
        val cleaned = publicKeyPem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("-----BEGIN RSA PUBLIC KEY-----", "")
            .replace("-----END RSA PUBLIC KEY-----", "")
            .replace(Regex("\\s+"), "")
        val der = decodeBase64Standard(cleaned)
        return rsaEncryptWithDer(der, data, kSecKeyAlgorithmRSAEncryptionRaw, leftPadToBlockSize = true)
    }

    private fun rsaEncryptWithDer(
        derKey: ByteArray,
        plaintext: ByteArray,
        algorithm: SecKeyAlgorithm?,
        leftPadToBlockSize: Boolean,
    ): ByteArray {
        memScoped {
            val keyDataRef: CFDataRef = CFBridgingRetain(derKey.toNSData())!!.reinterpret()
            val attrs: Map<Any?, Any?> = mapOf(
                CFBridgingRelease(kSecAttrKeyType) to CFBridgingRelease(kSecAttrKeyTypeRSA),
                CFBridgingRelease(kSecAttrKeyClass) to CFBridgingRelease(kSecAttrKeyClassPublic),
            )
            val attrsRef: CFDictionaryRef = CFBridgingRetain(attrs)!!.reinterpret()
            val keyError = alloc<CFErrorRefVar>()
            val secKey = SecKeyCreateWithData(keyDataRef, attrsRef, keyError.ptr)
            CFRelease(keyDataRef)
            CFRelease(attrsRef)
            if (secKey == null) {
                keyError.value?.let { CFRelease(it) }
                error("SecKeyCreateWithData failed")
            }
            try {
                val inputBytes = if (leftPadToBlockSize) {
                    val blockSize = SecKeyGetBlockSize(secKey).toInt()
                    if (plaintext.size < blockSize) ByteArray(blockSize - plaintext.size) + plaintext else plaintext
                } else plaintext
                val plainRef: CFDataRef = CFBridgingRetain(inputBytes.toNSData())!!.reinterpret()
                val encError = alloc<CFErrorRefVar>()
                val cipherRef = SecKeyCreateEncryptedData(secKey, algorithm, plainRef, encError.ptr)
                CFRelease(plainRef)
                if (cipherRef == null) {
                    encError.value?.let { CFRelease(it) }
                    error("SecKeyCreateEncryptedData failed")
                }
                val nsCipher = CFBridgingRelease(cipherRef) as NSData
                return nsCipher.toByteArray()
            } finally {
                CFRelease(secKey)
            }
        }
    }

    actual fun inflateZlib(input: ByteArray, maxOutputBytes: Int): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        memScoped {
            val stream = alloc<z_stream>()
            check(inflateInit(stream.ptr) == Z_OK) { "inflateInit failed" }
            try {
                val outBuf = ArrayList<Byte>(minOf(maxOutputBytes, input.size * 2))
                val chunk = ByteArray(4096)
                input.usePinned { inPin ->
                    stream.next_in = inPin.addressOf(0).reinterpret()
                    stream.avail_in = input.size.convert()
                    chunk.usePinned { outPin ->
                        while (true) {
                            stream.next_out = outPin.addressOf(0).reinterpret()
                            stream.avail_out = chunk.size.convert()
                            val ret = inflate(stream.ptr, Z_NO_FLUSH)
                            val produced = chunk.size - stream.avail_out.toInt()
                            if (produced > 0) {
                                if (outBuf.size + produced > maxOutputBytes) {
                                    throw IllegalStateException("inflated data too large")
                                }
                                for (i in 0 until produced) outBuf.add(chunk[i])
                            }
                            if (ret == Z_STREAM_END) break
                            if (ret != Z_OK) {
                                if (stream.avail_in == 0u) break
                                error("zlib inflate failed: $ret")
                            }
                            if (produced == 0 && stream.avail_in == 0u) break
                        }
                    }
                }
                return outBuf.toByteArray()
            } finally {
                inflateEnd(stream.ptr)
            }
        }
    }

    actual fun deflateZlib(input: ByteArray): ByteArray {
        memScoped {
            val stream = alloc<z_stream>()
            check(deflateInit(stream.ptr, Z_DEFAULT_COMPRESSION) == Z_OK) { "deflateInit failed" }
            try {
                val outBuf = ArrayList<Byte>(input.size + 64)
                val chunk = ByteArray(4096)
                chunk.usePinned { outPin ->
                    val runLoop: () -> Unit = {
                        while (true) {
                            stream.next_out = outPin.addressOf(0).reinterpret()
                            stream.avail_out = chunk.size.convert()
                            val ret = deflate(stream.ptr, Z_FINISH)
                            val produced = chunk.size - stream.avail_out.toInt()
                            for (i in 0 until produced) outBuf.add(chunk[i])
                            if (ret == Z_STREAM_END) break
                            check(ret == Z_OK) { "zlib deflate failed: $ret" }
                        }
                    }
                    if (input.isEmpty()) {
                        stream.next_in = null
                        stream.avail_in = 0u
                        runLoop()
                    } else {
                        input.usePinned { inPin ->
                            stream.next_in = inPin.addressOf(0).reinterpret()
                            stream.avail_in = input.size.convert()
                            runLoop()
                        }
                    }
                }
                return outBuf.toByteArray()
            } finally {
                deflateEnd(stream.ptr)
            }
        }
    }

    private fun ByteArray.padded16(): ByteArray = if (size == 16) this else copyOf(16)

    private fun hexToBytes(hex: String): ByteArray {
        val clean = if (hex.length % 2 == 1) "0$hex" else hex
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private fun longToPositiveBytes(value: Long): ByteArray {
        val list = ArrayList<Byte>(8)
        var v = value
        while (v > 0) {
            list.add((v and 0xFF).toByte())
            v = v ushr 8
        }
        if (list.isEmpty()) list.add(0)
        list.reverse()
        return list.toByteArray()
    }

    private fun derLength(len: Int): ByteArray = when {
        len < 0x80 -> byteArrayOf(len.toByte())
        len < 0x100 -> byteArrayOf(0x81.toByte(), len.toByte())
        else -> byteArrayOf(0x82.toByte(), (len ushr 8).toByte(), (len and 0xFF).toByte())
    }

    private fun derInteger(unsignedBytes: ByteArray): ByteArray {
        var start = 0
        while (start < unsignedBytes.size - 1 && unsignedBytes[start] == 0.toByte()) start++
        val trimmed = unsignedBytes.copyOfRange(start, unsignedBytes.size)
        val payload = if ((trimmed[0].toInt() and 0x80) != 0) byteArrayOf(0) + trimmed else trimmed
        return byteArrayOf(0x02) + derLength(payload.size) + payload
    }

    private fun buildPkcs1PublicKeyDer(modulus: ByteArray, exponent: ByteArray): ByteArray {
        val body = derInteger(modulus) + derInteger(exponent)
        return byteArrayOf(0x30) + derLength(body.size) + body
    }
}

internal fun ByteArray.toNSData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pin ->
        NSData.create(bytes = pin.addressOf(0), length = size.convert())
    }
}

internal fun NSData.toByteArray(): ByteArray {
    val len = length.toInt()
    if (len == 0) return ByteArray(0)
    val out = ByteArray(len)
    out.usePinned { pin ->
        memcpy(pin.addressOf(0), bytes, length)
    }
    return out
}
