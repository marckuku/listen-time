package io.github.marckuku.listentime.update

import android.content.Context

/** What 关于 keeps about updates on this device: the automatic check, the ignored release and when it last looked. */
internal class UpdateStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("updates", Context.MODE_PRIVATE)

    fun autoCheck(): Boolean = preferences.getBoolean(AutoCheckKey, true)

    fun setAutoCheck(on: Boolean) {
        preferences.edit().putBoolean(AutoCheckKey, on).apply()
    }

    fun ignored(): String? = preferences.getString(IgnoredKey, null)

    fun setIgnored(tag: String?) {
        preferences.edit().apply { if (tag == null) remove(IgnoredKey) else putString(IgnoredKey, tag) }.apply()
    }

    fun lastCheckAt(): Long = preferences.getLong(LastCheckKey, 0L)

    fun setLastCheckAt(at: Long) {
        preferences.edit().putLong(LastCheckKey, at).apply()
    }

    /** The tag this device installed last, which a hotfix shares its version with. */
    fun installedTag(): String? = preferences.getString(InstalledTagKey, null)

    fun setInstalledTag(tag: String?) {
        preferences.edit().apply { if (tag == null) remove(InstalledTagKey) else putString(InstalledTagKey, tag) }.apply()
    }

    private companion object {
        const val AutoCheckKey = "auto-check"
        const val IgnoredKey = "ignored"
        const val LastCheckKey = "last-check"
        const val InstalledTagKey = "installed-tag"
    }
}
