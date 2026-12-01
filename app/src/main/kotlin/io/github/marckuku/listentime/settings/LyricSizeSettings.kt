package io.github.marckuku.listentime.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The lyric size in percent of the default; 100 is the plain lyric. */
const val MinLyricScale = 80
const val MaxLyricScale = 160
const val DefaultLyricScale = 100

/**
 * How large 歌词 is drawn, in percent, on top of the text size picked in 设置. Kept on this device; a value that cannot
 * be read falls back to the plain size rather than failing.
 */
class LyricSizeSettings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("lyrics", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(preferences.read())

    val scale: StateFlow<Int> = mutable.asStateFlow()

    fun setScale(percent: Int) {
        val safe = percent.coerceIn(MinLyricScale, MaxLyricScale)
        mutable.value = safe
        preferences.edit().putInt(ScaleKey, safe).apply()
    }

    private fun SharedPreferences.read(): Int = getInt(ScaleKey, DefaultLyricScale).coerceIn(MinLyricScale, MaxLyricScale)

    private companion object {
        const val ScaleKey = "scale"
    }
}
