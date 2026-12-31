package io.github.marckuku.listentime.core.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import io.github.marckuku.listentime.core.account.AccountSnapshot
import io.github.marckuku.listentime.core.account.AccountSnapshotCodec
import io.github.marckuku.listentime.core.account.AccountStore
import io.github.marckuku.listentime.core.model.XmlyException
import java.io.File
import java.io.FileOutputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** AES-GCM authenticated, all-or-nothing private snapshot. No plaintext file or fallback key. */
class KeystoreAccountStore(noBackupDir: File, private val keyAlias: String = KeyAlias) : AccountStore {
    constructor(context: Context, keyAlias: String = KeyAlias) : this(context.noBackupFilesDir, keyAlias)

    private val base = File(noBackupDir, "accounts.enc")
    private val file = AtomicFile(base)
    private fun exists() = base.exists() || File(base.path + ".bak").exists()

    override suspend fun read(): AccountSnapshot = withContext(Dispatchers.IO) {
        if (!exists()) return@withContext AccountSnapshot()
        val encoded = try {
            readEncoded()
        } catch (_: IOException) {
            // A file that cannot be read at all is not corrupt; leave it for the next attempt.
            throw XmlyException("account_read_failed")
        }
        if (encoded.size !in 30..MaxFileBytes || encoded[0] != FormatVersion) {
            return@withContext unreadable()
        }
        val plaintext = decrypt(encoded) ?: return@withContext unreadable()
        try {
            AccountSnapshotCodec.decode(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    override suspend fun write(snapshot: AccountSnapshot) = withContext(Dispatchers.IO) {
        var output: FileOutputStream? = null
        try {
            val plaintext = AccountSnapshotCodec.encode(snapshot)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key(create = !exists()))
            cipher.updateAAD(Aad)
            val ciphertext = try { cipher.doFinal(plaintext) } finally { plaintext.fill(0) }
            require(cipher.iv.size == 12 && ciphertext.size + 13 <= MaxFileBytes)
            output = file.startWrite()
            output.write(byteArrayOf(FormatVersion))
            output.write(cipher.iv)
            output.write(ciphertext)
            file.finishWrite(output)
            output = null
            val expected = byteArrayOf(FormatVersion) + cipher.iv + ciphertext
            check(file.openRead().use { input ->
                val actual = ByteArray(expected.size)
                var offset = 0
                while (offset < actual.size) {
                    val count = input.read(actual, offset, actual.size - offset)
                    check(count > 0)
                    offset += count
                }
                actual.contentEquals(expected) && input.read() == -1
            })
        } catch (_: Exception) {
            output?.let(file::failWrite)
            throw XmlyException("account_write_failed")
        }
    }

    /** Reads at most [MaxFileBytes] + 1 bytes: a longer file is not one this store wrote. */
    private fun readEncoded(): ByteArray = file.openRead().use { input ->
        val buffer = ByteArray(8192)
        ByteArrayOutputStream().use { output ->
            while (output.size() <= MaxFileBytes) {
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }

    /** Null when the ciphertext cannot be opened, whether the key is gone or the file no longer authenticates. */
    private fun decrypt(encoded: ByteArray): ByteArray? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(create = false), GCMParameterSpec(128, encoded, 1, 12))
        cipher.updateAAD(Aad)
        cipher.doFinal(encoded, 13, encoded.size - 13)
    } catch (_: Exception) {
        null
    }

    /**
     * A file no build can open is set aside and the accounts start empty, instead of leaving this module unusable until
     * the user clears app data. The keystore key can be lost while the ciphertext stays behind, and ciphertext that no
     * longer authenticates cannot be recovered at all; the bytes are kept under a name of their own so that a later
     * bad file never overwrites them.
     */
    private fun unreadable(): AccountSnapshot {
        setAside(base, base.path + ".corrupt")
        setAside(File(base.path + ".bak"), base.path + ".bak.corrupt")
        return AccountSnapshot()
    }

    private fun setAside(file: File, path: String) {
        if (!file.exists()) return
        var target = File(path)
        var index = 2
        while (target.exists()) {
            target = File("$path.$index")
            index++
        }
        check(file.renameTo(target)) { "cannot set aside $file" }
    }

    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing
        check(create) // Existing ciphertext must never trigger key replacement.
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    private companion object {
        const val KeyAlias = "listentime.accounts.v1"
        const val FormatVersion: Byte = 1
        const val MaxFileBytes = 16 * 1024 * 1024
        val Aad = "io.github.marckuku.listentime/accounts/v1".toByteArray(Charsets.UTF_8)
    }
}
