package io.github.marckuku.listentime.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import io.github.marckuku.listentime.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the app follows the system's light or dark theme, or stays on one. */
enum class ThemeMode { System, Light, Dark }

/** How the app looks: its theme, its accent and how large its text is. */
data class AppearanceState(
    val themeMode: ThemeMode = ThemeMode.System,
    /** The accent this device picked, or null for the app's own colors. */
    val seedColor: Long? = null,
    val oledBlack: Boolean = false,
    /** A multiplier on the system's font scale, so accessibility sizing still applies. */
    val textScale: Float = 1f,
    /** Take the colors from the wallpaper, where the system offers them. */
    val dynamicColor: Boolean = false,
) {
    fun isDark(systemDark: Boolean): Boolean = when (themeMode) {
        ThemeMode.System -> systemDark
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
}

/** One accent on the appearance page; a null [color] is the app's own colors. */
data class ThemeColor(@StringRes val label: Int, val color: Long?)

/**
 * The accents offered next to the app's own colors. The last one opens the editor instead of choosing a color, so it
 * carries no color of its own.
 */
object ThemeColors {
    val Default = ThemeColor(R.string.appearance_color_default, null)
    val Presets = listOf(
        ThemeColor(R.string.appearance_color_pine, 0xFF245C56),
        ThemeColor(R.string.appearance_color_red, 0xFFE57373),
        ThemeColor(R.string.appearance_color_teal, 0xFF006A67),
        ThemeColor(R.string.appearance_color_blue, 0xFF295EA6),
        ThemeColor(R.string.appearance_color_purple, 0xFF7054A2),
        ThemeColor(R.string.appearance_color_orange, 0xFF9C4324),
        ThemeColor(R.string.appearance_color_pink, 0xFF994568),
        ThemeColor(R.string.appearance_color_yellow, 0xFFB58900),
    )
    val Custom = ThemeColor(R.string.appearance_color_custom, null)
}

/** The smallest and largest text scale the appearance page offers. */
const val MinTextScale = 0.8f
const val MaxTextScale = 1.5f

/**
 * The appearance the listener picked, kept on this device. A value that cannot be read falls back to the app's own
 * look rather than failing: a broken setting should not keep the app from opening.
 */
class AppearanceSettings(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(preferences.read())

    val state: StateFlow<AppearanceState> = mutable.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        mutable.value = mutable.value.copy(themeMode = mode)
        preferences.edit().putString(ThemeModeKey, mode.name).apply()
    }

    /** A null accent goes back to the app's own colors. */
    fun setSeedColor(color: Long?) {
        mutable.value = mutable.value.copy(seedColor = color)
        preferences.edit().apply { if (color == null) remove(SeedColorKey) else putLong(SeedColorKey, color) }.apply()
    }

    fun setOledBlack(on: Boolean) {
        mutable.value = mutable.value.copy(oledBlack = on)
        preferences.edit().putBoolean(OledKey, on).apply()
    }

    fun setTextScale(scale: Float) {
        val safe = scale.takeIf { it in MinTextScale..MaxTextScale } ?: 1f
        mutable.value = mutable.value.copy(textScale = safe)
        preferences.edit().putFloat(TextScaleKey, safe).apply()
    }

    fun setDynamicColor(on: Boolean) {
        mutable.value = mutable.value.copy(dynamicColor = on)
        preferences.edit().putBoolean(DynamicColorKey, on).apply()
    }

    private fun SharedPreferences.read(): AppearanceState {
        val mode = getString(ThemeModeKey, null)?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
        val seed = if (contains(SeedColorKey)) getLong(SeedColorKey, 0L).takeIf { it in 0L..0xFFFFFFFFL } else null
        val scale = getFloat(TextScaleKey, 1f).takeIf { it in MinTextScale..MaxTextScale } ?: 1f
        return AppearanceState(
            themeMode = mode ?: ThemeMode.System,
            seedColor = seed,
            oledBlack = getBoolean(OledKey, false),
            textScale = scale,
            dynamicColor = getBoolean(DynamicColorKey, false),
        )
    }

    private companion object {
        const val ThemeModeKey = "theme-mode"
        const val SeedColorKey = "seed-color"
        const val OledKey = "oled-black"
        const val TextScaleKey = "text-scale"
        const val DynamicColorKey = "wallpaper-color"
    }
}
