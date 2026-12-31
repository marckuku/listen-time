package io.github.marckuku.listentime.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

/** Window-scoped keyboard shortcuts defined in `docs/MULTIPLATFORM.md` §5.2. */
enum class DesktopShortcutAction {
    TogglePlayPause,
    PreviousItem,
    NextItem,
    SeekBackward15s,
    SeekForward15s,
    VolumeUp,
    VolumeDown,
    FocusSearch,
    OpenSettings,
    ToggleSidebar,
    DismissOrBack,
}

/**
 * Pure shortcut resolver separated from AWT/Compose window events so text inputs are never hijacked
 * by bare Space/Arrow keys.
 */
fun resolveDesktopShortcut(
    key: Key,
    isPrimaryModifier: Boolean,
    isTextInputFocused: Boolean,
): DesktopShortcutAction? {
    if (key == Key.Escape) return DesktopShortcutAction.DismissOrBack
    if (isPrimaryModifier) {
        return when (key) {
            Key.DirectionLeft -> DesktopShortcutAction.PreviousItem
            Key.DirectionRight -> DesktopShortcutAction.NextItem
            Key.F -> DesktopShortcutAction.FocusSearch
            Key.Comma -> DesktopShortcutAction.OpenSettings
            Key.Backslash -> DesktopShortcutAction.ToggleSidebar
            else -> null
        }
    }
    if (isTextInputFocused) return null
    return when (key) {
        Key.Spacebar -> DesktopShortcutAction.TogglePlayPause
        Key.DirectionLeft -> DesktopShortcutAction.SeekBackward15s
        Key.DirectionRight -> DesktopShortcutAction.SeekForward15s
        Key.DirectionUp -> DesktopShortcutAction.VolumeUp
        Key.DirectionDown -> DesktopShortcutAction.VolumeDown
        else -> null
    }
}

fun resolveDesktopShortcut(
    event: KeyEvent,
    isTextInputFocused: Boolean,
): DesktopShortcutAction? {
    if (event.type != KeyEventType.KeyDown) return null
    val primaryMod = event.isMetaPressed || event.isCtrlPressed
    return resolveDesktopShortcut(event.key, primaryMod, isTextInputFocused)
}

/** Reader-specific keyboard page turning (`-1` previous page, `+1` next page, `0` exit). */
fun resolveReaderShortcutDelta(
    event: KeyEvent,
    isTextInputFocused: Boolean = false,
): Int? {
    if (event.type != KeyEventType.KeyDown) return null
    if (event.isMetaPressed || event.isCtrlPressed) return null
    if (event.key == Key.Escape) return 0
    if (isTextInputFocused) return null
    return when (event.key) {
        Key.DirectionLeft, Key.PageUp -> -1
        Key.DirectionRight, Key.Spacebar, Key.PageDown -> +1
        else -> null
    }
}
