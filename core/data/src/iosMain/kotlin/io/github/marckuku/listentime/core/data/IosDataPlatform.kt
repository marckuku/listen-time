@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package io.github.marckuku.listentime.core.data

import io.github.marckuku.listentime.core.account.AccountSnapshot
import io.github.marckuku.listentime.core.account.AccountSnapshotCodec
import io.github.marckuku.listentime.core.account.AccountStore
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.PlatformFiles
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithBytes
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.posix.memcpy

/** Resolves Apple sandbox directories and marks [AppDirectories.noBackupDir] excluded from iCloud backup. */
fun iosAppDirectories(): AppDirectories {
    val fm = NSFileManager.defaultManager
    val appSupportUrl = fm.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val cachesUrl = fm.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val docsUrl = fm.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val dataDir = appSupportUrl?.path ?: "/tmp/listentime"
    val noBackupDir = PlatformFiles.join(dataDir, "NoBackup")
    PlatformFiles.mkdirs(noBackupDir)
    NSURL.fileURLWithPath(noBackupDir).setResourceValue(
        value = NSNumber(bool = true),
        forKey = NSURLIsExcludedFromBackupKey,
        error = null,
    )
    val cacheDir = cachesUrl?.path ?: PlatformFiles.join(dataDir, "Caches")
    val docsDir = docsUrl?.path ?: dataDir
    return AppDirectories(
        dataDir = dataDir,
        noBackupDir = noBackupDir,
        cacheDir = cacheDir,
        downloadsDir = PlatformFiles.join(docsDir, "Downloads"),
        databasesDir = PlatformFiles.join(dataDir, "Databases"),
        extensionsDir = PlatformFiles.join(noBackupDir, "Extensions"),
    )
}

/** Synchronous [KeyValueStore] backed by Apple [NSUserDefaults] with per-store namespace prefix. */
class IosUserDefaultsStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
    storeName: String,
) : KeyValueStore {
    private val prefix = "lt.$storeName."

    override fun getString(key: String, default: String?): String? =
        defaults.stringForKey(prefix + key) ?: default

    override fun getInt(key: String, default: Int): Int =
        if (contains(key)) defaults.integerForKey(prefix + key).toInt() else default

    override fun getLong(key: String, default: Long): Long {
        if (!contains(key)) return default
        val obj = defaults.objectForKey(prefix + key) as? NSNumber ?: return default
        return obj.longLongValue
    }

    override fun getFloat(key: String, default: Float): Float =
        if (contains(key)) defaults.floatForKey(prefix + key) else default

    override fun getBoolean(key: String, default: Boolean): Boolean =
        if (contains(key)) defaults.boolForKey(prefix + key) else default

    override fun contains(key: String): Boolean = defaults.objectForKey(prefix + key) != null

    override fun getAll(): Map<String, Any?> {
        val raw = defaults.dictionaryRepresentation()
        val result = LinkedHashMap<String, Any?>()
        for ((k, v) in raw) {
            val keyStr = k as? String ?: continue
            if (keyStr.startsWith(prefix)) {
                result[keyStr.removePrefix(prefix)] = v
            }
        }
        return result
    }

    override fun edit(block: KeyValueEditor.() -> Unit) {
        val editor = object : KeyValueEditor {
            override fun putString(key: String, value: String?) {
                if (value == null) defaults.removeObjectForKey(prefix + key)
                else defaults.setObject(value, forKey = prefix + key)
            }

            override fun putInt(key: String, value: Int) {
                defaults.setInteger(value.toLong(), forKey = prefix + key)
            }

            override fun putLong(key: String, value: Long) {
                defaults.setObject(NSNumber(longLong = value), forKey = prefix + key)
            }

            override fun putFloat(key: String, value: Float) {
                defaults.setFloat(value, forKey = prefix + key)
            }

            override fun putBoolean(key: String, value: Boolean) {
                defaults.setBool(value, forKey = prefix + key)
            }

            override fun remove(key: String) {
                defaults.removeObjectForKey(prefix + key)
            }

            override fun clear() {
                for (k in getAll().keys) {
                    defaults.removeObjectForKey(prefix + k)
                }
            }
        }
        editor.block()
        defaults.synchronize()
    }
}

fun iosKeyValueStoreFactory(): KeyValueStoreFactory =
    KeyValueStoreFactory { name -> IosUserDefaultsStore(storeName = name) }

/** Apple Keychain-backed [AccountStore] (`AfterFirstUnlockThisDeviceOnly`, hardware encrypted). */
class IosKeychainAccountStore(
    private val service: String = ServiceName,
    private val account: String = AccountName,
) : AccountStore {

    override suspend fun read(): AccountSnapshot = withContext(Dispatchers.IO) {
        val raw = readKeychainBytes() ?: return@withContext AccountSnapshot()
        try {
            AccountSnapshotCodec.decode(raw)
        } catch (_: Exception) {
            AccountSnapshot()
        } finally {
            raw.fill(0)
        }
    }

    override suspend fun write(snapshot: AccountSnapshot) = withContext(Dispatchers.IO) {
        val plaintext = AccountSnapshotCodec.encode(snapshot)
        try {
            if (!writeKeychainBytes(plaintext)) {
                throw XmlyException("account_write_failed")
            }
        } finally {
            plaintext.fill(0)
        }
    }

    private fun readKeychainBytes(): ByteArray? = memScoped {
        val query = CFDictionaryCreateMutable(null, 5, null, null) ?: return null
        val svcRef = CFBridgingRetain(service)
        val accRef = CFBridgingRetain(account)
        try {
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, svcRef)
            CFDictionarySetValue(query, kSecAttrAccount, accRef)
            CFDictionarySetValue(query, kSecReturnData, kCFBooleanTrue)
            CFDictionarySetValue(query, kSecMatchLimit, kSecMatchLimitOne)
            val resultRef = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, resultRef.ptr)
            if (status == errSecItemNotFound) return null
            if (status != errSecSuccess) throw XmlyException("account_read_failed")
            val nsData = CFBridgingRelease(resultRef.value) as? NSData ?: return null
            val len = nsData.length.toInt()
            if (len <= 0) return ByteArray(0)
            val out = ByteArray(len)
            out.usePinned { pinned ->
                memcpy(pinned.addressOf(0), nsData.bytes, nsData.length)
            }
            out
        } finally {
            if (svcRef != null) CFRelease(svcRef)
            if (accRef != null) CFRelease(accRef)
            CFRelease(query)
        }
    }

    private fun writeKeychainBytes(bytes: ByteArray): Boolean {
        val nsData = if (bytes.isEmpty()) {
            NSData.create(bytes = null, length = 0u)
        } else {
            bytes.usePinned { pinned ->
                NSData.dataWithBytes(bytes = pinned.addressOf(0), length = bytes.size.toULong())
            }
        }
        val query = CFDictionaryCreateMutable(null, 4, null, null) ?: return false
        val updateAttrs = CFDictionaryCreateMutable(null, 2, null, null)
        val svcRef = CFBridgingRetain(service)
        val accRef = CFBridgingRetain(account)
        val dataRef = CFBridgingRetain(nsData)
        try {
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, svcRef)
            CFDictionarySetValue(query, kSecAttrAccount, accRef)
            if (updateAttrs != null) {
                CFDictionarySetValue(updateAttrs, kSecValueData, dataRef)
                CFDictionarySetValue(updateAttrs, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                val updated = SecItemUpdate(query, updateAttrs)
                if (updated == errSecSuccess) return true
            }
            SecItemDelete(query)
            val addQuery = CFDictionaryCreateMutable(null, 5, null, null) ?: return false
            try {
                CFDictionarySetValue(addQuery, kSecClass, kSecClassGenericPassword)
                CFDictionarySetValue(addQuery, kSecAttrService, svcRef)
                CFDictionarySetValue(addQuery, kSecAttrAccount, accRef)
                CFDictionarySetValue(addQuery, kSecValueData, dataRef)
                CFDictionarySetValue(addQuery, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                return SecItemAdd(addQuery, null) == errSecSuccess
            } finally {
                CFRelease(addQuery)
            }
        } finally {
            if (dataRef != null) CFRelease(dataRef)
            if (svcRef != null) CFRelease(svcRef)
            if (accRef != null) CFRelease(accRef)
            if (updateAttrs != null) CFRelease(updateAttrs)
            CFRelease(query)
        }
    }

    private companion object {
        const val ServiceName = "io.github.marckuku.listentime.accounts.v1"
        const val AccountName = "snapshot"
    }
}

actual fun createSecureAccountStore(directories: AppDirectories): AccountStore =
    IosKeychainAccountStore()
