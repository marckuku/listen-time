package io.github.marckuku.listentime.desktop

import io.github.marckuku.listentime.core.data.KeyValueStore
import java.awt.GraphicsEnvironment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Simple platform-independent screen rectangle for multi-monitor bounds clamping. */
data class ScreenRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
) {
    val right: Int get() = x + width
    val bottom: Int get() = y + height
}

/** Persisted main window geometry and placement. */
data class SavedWindowBounds(
    val x: Int? = null,
    val y: Int? = null,
    val width: Int = DefaultWidth,
    val height: Int = DefaultHeight,
    val maximized: Boolean = false,
) {
    companion object {
        const val DefaultWidth = 1180
        const val DefaultHeight = 760
        const val MinWidth = 760
        const val MinHeight = 560
    }
}

enum class CloseBehavior(val id: String) {
    MinimizeToTray("tray"),
    QuitImmediately("quit"),
    ;

    companion object {
        fun fromId(id: String?): CloseBehavior =
            entries.firstOrNull { it.id == id } ?: MinimizeToTray
    }
}

enum class DesktopThemeMode(val id: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
    ;

    companion object {
        fun fromId(id: String?): DesktopThemeMode =
            entries.firstOrNull { it.id == id } ?: System
    }
}

data class DesktopLyricsState(
    val visible: Boolean = false,
    val locked: Boolean = false,
    val fontSizeSp: Int = 20,
    val showTranslation: Boolean = true,
    val x: Int? = null,
    val y: Int? = null,
)

/** Clamps saved floating lyrics coordinates against connected monitors so unplugging an external display never hides it. */
fun clampLyricsPosition(
    x: Int?,
    y: Int?,
    width: Int = 660,
    height: Int = 140,
    screens: List<ScreenRect> = queryConnectedScreens(),
): Pair<Int?, Int?> {
    if (x == null || y == null) return null to null
    if (screens.isEmpty()) return x to y
    val visibleOnAny = screens.any { screen ->
        val overlapW = minOf(x + width, screen.right) - maxOf(x, screen.x)
        val overlapH = minOf(y + height, screen.bottom) - maxOf(y, screen.y)
        overlapW >= 80 && overlapH >= 40
    }
    return if (visibleOnAny) x to y else null to null
}

/**
 * Clamps saved window coordinates so disconnecting an external monitor never leaves the window off-screen.
 */
fun clampWindowBounds(
    saved: SavedWindowBounds,
    screens: List<ScreenRect>,
): SavedWindowBounds {
    val primary = screens.firstOrNull() ?: ScreenRect(0, 0, 1440, 900)
    val clampedWidth = saved.width.coerceIn(
        SavedWindowBounds.MinWidth.coerceAtMost(primary.width),
        screens.maxOfOrNull { it.width }?.coerceAtLeast(SavedWindowBounds.MinWidth) ?: saved.width,
    )
    val clampedHeight = saved.height.coerceIn(
        SavedWindowBounds.MinHeight.coerceAtMost(primary.height),
        screens.maxOfOrNull { it.height }?.coerceAtLeast(SavedWindowBounds.MinHeight) ?: saved.height,
    )
    val sx = saved.x
    val sy = saved.y
    if (sx == null || sy == null) {
        return saved.copy(
            x = primary.x + ((primary.width - clampedWidth) / 2).coerceAtLeast(0),
            y = primary.y + ((primary.height - clampedHeight) / 2).coerceAtLeast(0),
            width = clampedWidth,
            height = clampedHeight,
        )
    }
    // Check whether at least an 80x40 visible grab area intersects any connected screen.
    val visibleOnAny = screens.any { screen ->
        val overlapW = minOf(sx + clampedWidth, screen.right) - maxOf(sx, screen.x)
        val overlapH = minOf(sy + clampedHeight, screen.bottom) - maxOf(sy, screen.y)
        overlapW >= 80 && overlapH >= 40
    }
    return if (visibleOnAny) {
        saved.copy(width = clampedWidth, height = clampedHeight)
    } else {
        saved.copy(
            x = primary.x + ((primary.width - clampedWidth) / 2).coerceAtLeast(0),
            y = primary.y + ((primary.height - clampedHeight) / 2).coerceAtLeast(0),
            width = clampedWidth,
            height = clampedHeight,
        )
    }
}

fun queryConnectedScreens(): List<ScreenRect> = runCatching {
    val env = GraphicsEnvironment.getLocalGraphicsEnvironment()
    if (env.isHeadlessInstance) return emptyList()
    env.screenDevices.map { dev ->
        val b = dev.defaultConfiguration.bounds
        ScreenRect(b.x, b.y, b.width, b.height)
    }
}.getOrDefault(emptyList())

/** Persists desktop window bounds, close-to-tray behavior, theme mode, and lyrics overlay settings. */
class DesktopWindowStore(private val store: KeyValueStore) {
    private val mutableCloseBehavior = MutableStateFlow(CloseBehavior.fromId(store.getString(KeyCloseBehavior, null)))
    val closeBehavior: StateFlow<CloseBehavior> = mutableCloseBehavior.asStateFlow()

    private val mutableThemeMode = MutableStateFlow(DesktopThemeMode.fromId(store.getString(KeyThemeMode, null)))
    val themeMode: StateFlow<DesktopThemeMode> = mutableThemeMode.asStateFlow()

    private val mutableSeedColor = MutableStateFlow(
        if (store.contains(KeySeedColor)) store.getLong(KeySeedColor, -1L).takeIf { it >= 0L } else null,
    )
    val seedColor: StateFlow<Long?> = mutableSeedColor.asStateFlow()

    private val mutableOledBlack = MutableStateFlow(store.getBoolean(KeyOledBlack, false))
    val oledBlack: StateFlow<Boolean> = mutableOledBlack.asStateFlow()

    private val mutableTextScale = MutableStateFlow(
        store.getString(KeyTextScale, null)?.toFloatOrNull()?.coerceIn(0.8f, 1.5f) ?: 1f,
    )
    val textScale: StateFlow<Float> = mutableTextScale.asStateFlow()

    private val mutableLyrics = MutableStateFlow(loadLyricsState())
    val lyrics: StateFlow<DesktopLyricsState> = mutableLyrics.asStateFlow()

    fun loadBounds(screens: List<ScreenRect> = queryConnectedScreens()): SavedWindowBounds {
        val raw = SavedWindowBounds(
            x = if (store.contains(KeyWinX)) store.getInt(KeyWinX, 0) else null,
            y = if (store.contains(KeyWinY)) store.getInt(KeyWinY, 0) else null,
            width = store.getInt(KeyWinW, SavedWindowBounds.DefaultWidth),
            height = store.getInt(KeyWinH, SavedWindowBounds.DefaultHeight),
            maximized = store.getBoolean(KeyWinMax, false),
        )
        return clampWindowBounds(raw, screens)
    }

    fun saveBounds(bounds: SavedWindowBounds) {
        store.edit {
            bounds.x?.let { putInt(KeyWinX, it) }
            bounds.y?.let { putInt(KeyWinY, it) }
            putInt(KeyWinW, bounds.width.coerceAtLeast(SavedWindowBounds.MinWidth))
            putInt(KeyWinH, bounds.height.coerceAtLeast(SavedWindowBounds.MinHeight))
            putBoolean(KeyWinMax, bounds.maximized)
        }
    }

    fun setCloseBehavior(behavior: CloseBehavior) {
        mutableCloseBehavior.value = behavior
        store.edit { putString(KeyCloseBehavior, behavior.id) }
    }

    fun setThemeMode(mode: DesktopThemeMode) {
        mutableThemeMode.value = mode
        store.edit { putString(KeyThemeMode, mode.id) }
    }

    fun setSeedColor(argb: Long?) {
        mutableSeedColor.value = argb
        store.edit {
            if (argb == null) remove(KeySeedColor) else putLong(KeySeedColor, argb)
        }
    }

    fun setOledBlack(enabled: Boolean) {
        mutableOledBlack.value = enabled
        store.edit { putBoolean(KeyOledBlack, enabled) }
    }

    fun setTextScale(scale: Float) {
        val safe = scale.coerceIn(0.8f, 1.5f)
        mutableTextScale.value = safe
        store.edit { putString(KeyTextScale, safe.toString()) }
    }

    /** Re-reads appearance values after a backup restore without requiring an application restart. */
    fun reloadAppearance() {
        mutableThemeMode.value = DesktopThemeMode.fromId(store.getString(KeyThemeMode, null))
        mutableSeedColor.value = if (store.contains(KeySeedColor)) {
            store.getLong(KeySeedColor, -1L).takeIf { it >= 0L }
        } else null
        mutableOledBlack.value = store.getBoolean(KeyOledBlack, false)
        mutableTextScale.value = store.getString(KeyTextScale, null)?.toFloatOrNull()?.coerceIn(0.8f, 1.5f) ?: 1f
        mutableLyrics.value = loadLyricsState()
    }

    fun updateLyrics(transform: (DesktopLyricsState) -> DesktopLyricsState) {
        val next = transform(mutableLyrics.value).let {
            it.copy(fontSizeSp = it.fontSizeSp.coerceIn(14, 34))
        }
        mutableLyrics.value = next
        store.edit {
            putBoolean(KeyLyricsVisible, next.visible)
            putBoolean(KeyLyricsLocked, next.locked)
            putInt(KeyLyricsFontSize, next.fontSizeSp)
            putBoolean(KeyLyricsShowTranslation, next.showTranslation)
            if (next.x == null) remove(KeyLyricsX) else putInt(KeyLyricsX, next.x)
            if (next.y == null) remove(KeyLyricsY) else putInt(KeyLyricsY, next.y)
        }
    }

    private fun loadLyricsState(): DesktopLyricsState {
        val rawX = if (store.contains(KeyLyricsX)) store.getInt(KeyLyricsX, 0) else null
        val rawY = if (store.contains(KeyLyricsY)) store.getInt(KeyLyricsY, 0) else null
        val (clampedX, clampedY) = clampLyricsPosition(rawX, rawY)
        return DesktopLyricsState(
            visible = store.getBoolean(KeyLyricsVisible, false),
            locked = store.getBoolean(KeyLyricsLocked, false),
            fontSizeSp = store.getInt(KeyLyricsFontSize, 20).coerceIn(14, 34),
            showTranslation = store.getBoolean(KeyLyricsShowTranslation, true),
            x = clampedX,
            y = clampedY,
        )
    }

    private companion object {
        const val KeyWinX = "win_x"
        const val KeyWinY = "win_y"
        const val KeyWinW = "win_w"
        const val KeyWinH = "win_h"
        const val KeyWinMax = "win_max"
        const val KeyCloseBehavior = "close_behavior"
        const val KeyThemeMode = "theme_mode"
        const val KeySeedColor = "seed_color"
        const val KeyOledBlack = "oled_black"
        const val KeyTextScale = "text_scale"
        const val KeyLyricsVisible = "lyrics_visible"
        const val KeyLyricsLocked = "lyrics_locked"
        const val KeyLyricsFontSize = "lyrics_font_sp"
        const val KeyLyricsShowTranslation = "lyrics_show_translation"
        const val KeyLyricsX = "lyrics_x"
        const val KeyLyricsY = "lyrics_y"
    }
}
