package io.github.marckuku.listentime.core.data

import io.github.marckuku.listentime.core.account.AccountSnapshot
import io.github.marckuku.listentime.core.account.AccountSnapshotCodec
import io.github.marckuku.listentime.core.account.AccountStore
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.PlatformCrypto
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.decodeBase64Standard
import io.github.marckuku.listentime.core.platform.encodeBase64Standard
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resolves OS-standard application directories for macOS, Windows, and Linux. */
fun desktopAppDirectories(appName: String = "ListenTime"): AppDirectories {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val home = System.getProperty("user.home").orEmpty()
    val dataDir: File
    val cacheDir: File
    val downloadsDir: File
    when {
        os.contains("mac") -> {
            dataDir = File(home, "Library/Application Support/$appName")
            cacheDir = File(home, "Library/Caches/$appName")
            downloadsDir = File(home, "Music/$appName")
        }
        os.contains("win") -> {
            val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() } ?: "$home\\AppData\\Roaming"
            val localAppData = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() } ?: "$home\\AppData\\Local"
            dataDir = File(appData, appName)
            cacheDir = File(localAppData, "$appName\\Cache")
            downloadsDir = File(home, "Music\\$appName")
        }
        else -> {
            val xdgData = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() } ?: "$home/.local/share"
            val xdgCache = System.getenv("XDG_CACHE_HOME")?.takeIf { it.isNotBlank() } ?: "$home/.cache"
            dataDir = File(xdgData, appName.lowercase())
            cacheDir = File(xdgCache, appName.lowercase())
            downloadsDir = File(home, "Music/$appName")
        }
    }
    return AppDirectories(
        dataDir = dataDir.absolutePath,
        noBackupDir = File(dataDir, "private").absolutePath,
        cacheDir = cacheDir.absolutePath,
        downloadsDir = downloadsDir.absolutePath,
        databasesDir = File(dataDir, "databases").absolutePath,
        extensionsDir = File(dataDir, "extensions").absolutePath,
    )
}

fun desktopKeyValueStoreFactory(directories: AppDirectories): KeyValueStoreFactory =
    KeyValueStoreFactory { name ->
        val safe = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        FileKeyValueStore(PlatformFiles.join(directories.dataDir, "prefs", "$safe.json"))
    }

/**
 * Desktop AES-256-GCM encrypted account snapshot store.
 * Protects the 256-bit wrapping key with OS-native credential vaults:
 * - macOS: Keychain Services
 * - Windows: DPAPI (`ProtectedData` CurrentUser scope)
 * - Linux: Secret Service (`libsecret` / `secret-tool`)
 * Falls back to an owner-only (`0600`) key file under [AppDirectories.noBackupDir] on headless hosts.
 */
class DesktopAccountStore(private val noBackupDir: File) : AccountStore {
    private val dataFile = File(noBackupDir, "accounts.enc")
    private val keyFile = File(noBackupDir, "accounts.key")
    private val dpapiKeyFile = File(noBackupDir, "accounts.key.dpapi")

    override suspend fun read(): AccountSnapshot = withContext(Dispatchers.IO) {
        val encoded = PlatformFiles.readBytesOrNull(dataFile.absolutePath) ?: return@withContext AccountSnapshot()
        if (encoded.size !in 30..MaxFileBytes || encoded[0] != FormatVersion) {
            setAsideCorrupt()
            return@withContext AccountSnapshot()
        }
        val keyBytes = loadKey(create = false) ?: run {
            setAsideCorrupt()
            return@withContext AccountSnapshot()
        }
        val plaintext = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, encoded, 1, 12))
            cipher.updateAAD(Aad)
            cipher.doFinal(encoded, 13, encoded.size - 13)
        } catch (_: Exception) {
            null
        } finally {
            keyBytes.fill(0)
        }
        if (plaintext == null) {
            setAsideCorrupt()
            return@withContext AccountSnapshot()
        }
        try {
            AccountSnapshotCodec.decode(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    override suspend fun write(snapshot: AccountSnapshot) = withContext(Dispatchers.IO) {
        val keyBytes = loadKey(create = !dataFile.exists()) ?: throw XmlyException("account_write_failed")
        val plaintext = AccountSnapshotCodec.encode(snapshot)
        try {
            val iv = PlatformCrypto.randomBytes(12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
            cipher.updateAAD(Aad)
            val ciphertext = cipher.doFinal(plaintext)
            require(ciphertext.size + 13 <= MaxFileBytes)
            val payload = ByteArray(1 + 12 + ciphertext.size)
            payload[0] = FormatVersion
            iv.copyInto(payload, 1)
            ciphertext.copyInto(payload, 13)
            PlatformFiles.writeBytesAtomic(dataFile.absolutePath, payload)
            restrictOwnerOnly(dataFile)
        } catch (_: Exception) {
            throw XmlyException("account_write_failed")
        } finally {
            plaintext.fill(0)
            keyBytes.fill(0)
        }
    }

    private fun loadKey(create: Boolean): ByteArray? {
        when {
            isMacOs() -> readMacKeychain()?.let { return it }
            isWindows() -> readWindowsDpapi()?.let { return it }
            isLinux() -> readLinuxSecretService()?.let { return it }
        }
        PlatformFiles.readTextOrNull(keyFile.absolutePath)?.trim()?.let { b64 ->
            val decoded = runCatching { decodeBase64Standard(b64) }.getOrNull()
            if (decoded != null && decoded.size == 32) return decoded
        }
        if (!create) return null
        val fresh = PlatformCrypto.randomBytes(32)
        val storedInVault = when {
            isMacOs() -> writeMacKeychain(fresh)
            isWindows() -> writeWindowsDpapi(fresh)
            isLinux() -> writeLinuxSecretService(fresh)
            else -> false
        }
        if (storedInVault) {
            return fresh
        }
        PlatformFiles.writeTextAtomic(keyFile.absolutePath, encodeBase64Standard(fresh))
        restrictOwnerOnly(keyFile)
        return fresh
    }

    private fun isMacOs(): Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("mac")

    private fun isWindows(): Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("win")

    private fun isLinux(): Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("linux")

    private fun readMacKeychain(): ByteArray? = runCatching {
        val proc = ProcessBuilder(
            "/usr/bin/security", "find-generic-password",
            "-s", KeychainService,
            "-a", KeychainAccount,
            "-w",
        ).redirectErrorStream(false).start()
        val output = proc.inputStream.bufferedReader().readText().trim()
        if (proc.waitFor() == 0 && output.isNotEmpty()) {
            decodeBase64Standard(output).takeIf { it.size == 32 }
        } else null
    }.getOrNull()

    private fun writeMacKeychain(key: ByteArray): Boolean = runCatching {
        val encoded = encodeBase64Standard(key)
        val proc = ProcessBuilder(
            "/usr/bin/security", "add-generic-password",
            "-U",
            "-s", KeychainService,
            "-a", KeychainAccount,
            "-w", encoded,
        ).redirectErrorStream(true).start()
        proc.waitFor() == 0
    }.getOrDefault(false)

    private fun readWindowsDpapi(): ByteArray? = runCatching {
        val blobB64 = PlatformFiles.readTextOrNull(dpapiKeyFile.absolutePath)?.trim() ?: return null
        if (blobB64.isEmpty()) return null
        val script = """
            Add-Type -AssemblyName System.Security
            ${'$'}raw = [Convert]::FromBase64String('${blobB64.replace("'", "")}')
            ${'$'}plain = [Security.Cryptography.ProtectedData]::Unprotect(${'$'}raw, ${'$'}null, [Security.Cryptography.DataProtectionScope]::CurrentUser)
            [Console]::Out.Write([Convert]::ToBase64String(${'$'}plain))
        """.trimIndent()
        val proc = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script)
            .redirectErrorStream(false)
            .start()
        val output = proc.inputStream.bufferedReader().readText().trim()
        if (proc.waitFor() == 0 && output.isNotEmpty()) {
            decodeBase64Standard(output).takeIf { it.size == 32 }
        } else null
    }.getOrNull()

    private fun writeWindowsDpapi(key: ByteArray): Boolean = runCatching {
        val plainB64 = encodeBase64Standard(key)
        val script = """
            Add-Type -AssemblyName System.Security
            ${'$'}plain = [Convert]::FromBase64String('$plainB64')
            ${'$'}protected = [Security.Cryptography.ProtectedData]::Protect(${'$'}plain, ${'$'}null, [Security.Cryptography.DataProtectionScope]::CurrentUser)
            [Console]::Out.Write([Convert]::ToBase64String(${'$'}protected))
        """.trimIndent()
        val proc = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script)
            .redirectErrorStream(false)
            .start()
        val output = proc.inputStream.bufferedReader().readText().trim()
        if (proc.waitFor() == 0 && output.isNotEmpty()) {
            PlatformFiles.writeTextAtomic(dpapiKeyFile.absolutePath, output)
            true
        } else false
    }.getOrDefault(false)

    private fun readLinuxSecretService(): ByteArray? = runCatching {
        val proc = ProcessBuilder(
            "secret-tool", "lookup",
            "service", KeychainService,
            "account", KeychainAccount,
        ).redirectErrorStream(false).start()
        val output = proc.inputStream.bufferedReader().readText().trim()
        if (proc.waitFor() == 0 && output.isNotEmpty()) {
            decodeBase64Standard(output).takeIf { it.size == 32 }
        } else null
    }.getOrNull()

    private fun writeLinuxSecretService(key: ByteArray): Boolean = runCatching {
        val encoded = encodeBase64Standard(key)
        val proc = ProcessBuilder(
            "secret-tool", "store",
            "--label=Listen Time Account Vault",
            "service", KeychainService,
            "account", KeychainAccount,
        ).redirectErrorStream(true).start()
        proc.outputStream.bufferedWriter().use { it.write(encoded) }
        proc.waitFor() == 0
    }.getOrDefault(false)

    private fun restrictOwnerOnly(file: File) {
        runCatching {
            Files.setPosixFilePermissions(
                file.toPath(),
                setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
            )
        }
    }

    private fun setAsideCorrupt() {
        if (!dataFile.exists()) return
        var target = File(dataFile.path + ".corrupt")
        var idx = 2
        while (target.exists()) {
            target = File("${dataFile.path}.corrupt.$idx")
            idx++
        }
        runCatching { dataFile.renameTo(target) }
    }

    private companion object {
        const val FormatVersion: Byte = 1
        const val MaxFileBytes = 16 * 1024 * 1024
        const val KeychainService = "io.github.marckuku.listentime.accounts.v1"
        const val KeychainAccount = "wrapping-key"
        val Aad = "io.github.marckuku.listentime/accounts/v1".encodeToByteArray()
    }
}

actual fun createSecureAccountStore(directories: AppDirectories): AccountStore =
    DesktopAccountStore(File(directories.noBackupDir))
