package io.github.marckuku.listentime.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Which of the two kinds of content the app puts first. */
enum class ContentPreference { Listen, Music }

/**
 * Whether 听书 or 音乐 comes first: the leftmost tab, the tab the app lands on, and the order of the two cards on 听过.
 * Kept on this device; an unreadable value falls back to 听书 rather than failing.
 */
class ContentPreferenceSettings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("content", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(preferences.read())

    val state: StateFlow<ContentPreference> = mutable.asStateFlow()

    fun set(preference: ContentPreference) {
        mutable.value = preference
        preferences.edit().putString(ContentPreferenceKey, preference.name).apply()
    }

    /** The tab the app was last on, so the next launch returns there; null until there is one. */
    fun lastTab(): String? = preferences.getString(LastTabKey, null)

    fun setLastTab(destination: String) {
        preferences.edit().putString(LastTabKey, destination).apply()
    }

    private fun android.content.SharedPreferences.read(): ContentPreference =
        getString(ContentPreferenceKey, null)?.let { name -> ContentPreference.entries.firstOrNull { it.name == name } }
            ?: ContentPreference.Listen

    private companion object {
        const val ContentPreferenceKey = "content-preference"
        const val LastTabKey = "last-tab"
    }
}
