package io.github.marckuku.listentime.core.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Environment
import io.github.marckuku.listentime.core.account.AccountStore
import java.io.File

/** Builds [AppDirectories] matching existing Android app storage paths with zero data migration. */
fun androidAppDirectories(context: Context): AppDirectories {
    val app = context.applicationContext
    val downloads = app.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        ?.let { File(it, "ListenTime") }
        ?: File(app.filesDir, "ListenTime-downloads")
    return AppDirectories(
        dataDir = app.filesDir.absolutePath,
        noBackupDir = app.noBackupFilesDir.absolutePath,
        cacheDir = app.cacheDir.absolutePath,
        downloadsDir = downloads.absolutePath,
        databasesDir = app.noBackupFilesDir.absolutePath,
        extensionsDir = File(app.filesDir, "extensions").absolutePath,
    )
}

/** Wraps Android [SharedPreferences] directly so existing XML preference files work in place with zero migration. */
class AndroidSharedPreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun getString(key: String, default: String?): String? = prefs.getString(key, default)
    override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    override fun getLong(key: String, default: Long): Long = prefs.getLong(key, default)
    override fun getFloat(key: String, default: Float): Float = prefs.getFloat(key, default)
    override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    override fun contains(key: String): Boolean = prefs.contains(key)
    override fun getAll(): Map<String, Any?> = prefs.all

    override fun edit(block: KeyValueEditor.() -> Unit) {
        val spEditor = prefs.edit()
        val wrapped = object : KeyValueEditor {
            override fun putString(key: String, value: String?) {
                if (value == null) spEditor.remove(key) else spEditor.putString(key, value)
            }

            override fun putInt(key: String, value: Int) {
                spEditor.putInt(key, value)
            }

            override fun putLong(key: String, value: Long) {
                spEditor.putLong(key, value)
            }

            override fun putFloat(key: String, value: Float) {
                spEditor.putFloat(key, value)
            }

            override fun putBoolean(key: String, value: Boolean) {
                spEditor.putBoolean(key, value)
            }

            override fun remove(key: String) {
                spEditor.remove(key)
            }

            override fun clear() {
                spEditor.clear()
            }
        }
        wrapped.block()
        spEditor.apply()
    }
}

fun androidKeyValueStoreFactory(context: Context): KeyValueStoreFactory {
    val app = context.applicationContext
    return KeyValueStoreFactory { name ->
        AndroidSharedPreferencesStore(app.getSharedPreferences(name, Context.MODE_PRIVATE))
    }
}

actual fun createSecureAccountStore(directories: AppDirectories): AccountStore =
    KeystoreAccountStore(File(directories.noBackupDir))
