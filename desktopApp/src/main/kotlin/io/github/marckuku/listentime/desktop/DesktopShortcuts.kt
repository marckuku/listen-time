package io.github.marckuku.listentime.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import io.github.marckuku.listentime.shared.book.SharedReaderCommand

/** Window-scoped keyboard shortcuts defined in `docs/MULTIPLATFORM.md` §5.2. */
enum class DesktopShortcutAction {
    TogglePlayPause,
    MediaPreviousItem,
    MediaNextItem,
    PreviousItem,
    NextItem,
    SeekBackward15s,
    SeekForward15s,
    VolumeUp,
    VolumeDown,
    FocusSearch,
    OpenSettings,
    ToggleDesktopLyrics,
    ToggleDesktopLyricsLock,
    DismissOrBack,
}

/**
 * Pure shortcut resolver separated from AWT/Compose window events so text inputs are never hijacked
 * by bare Space/Arrow keys.
 */
fun resolveDesktopShortcut(
    key: Key,
    isPrimaryModifier: Boolean,
    isShiftPressed: Boolean = false,
    isTextInputFocused: Boolean,
): DesktopShortcutAction? {
    if (key == Key.Escape) return DesktopShortcutAction.DismissOrBack
    if (key == Key.MediaPlayPause) return DesktopShortcutAction.TogglePlayPause
    if (key == Key.MediaPrevious) return DesktopShortcutAction.MediaPreviousItem
    if (key == Key.MediaNext) return DesktopShortcutAction.MediaNextItem
    if (isPrimaryModifier && isShiftPressed) {
        return when (key) {
            Key.L -> DesktopShortcutAction.ToggleDesktopLyrics
            Key.U -> DesktopShortcutAction.ToggleDesktopLyricsLock
            else -> null
        }
    }
    if (isPrimaryModifier) {
        return when (key) {
            Key.DirectionLeft -> DesktopShortcutAction.PreviousItem
            Key.DirectionRight -> DesktopShortcutAction.NextItem
            Key.F -> DesktopShortcutAction.FocusSearch
            Key.Comma -> DesktopShortcutAction.OpenSettings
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
    return resolveDesktopShortcut(event.key, primaryMod, event.isShiftPressed, isTextInputFocused)
}

/** Reader-specific desktop keyboard shortcut resolver (never hijacks text input). */
fun resolveReaderShortcutCommand(
    event: KeyEvent,
    isTextInputFocused: Boolean = false,
): SharedReaderCommand? {
    if (event.type != KeyEventType.KeyDown) return null
    if (event.key == Key.Escape) return SharedReaderCommand.Escape
    val primaryMod = event.isMetaPressed || event.isCtrlPressed
    if (primaryMod) {
        return when (event.key) {
            Key.F -> SharedReaderCommand.SearchToc
            Key.Equals, Key.NumPadAdd -> SharedReaderCommand.ZoomInFont
            Key.Minus, Key.NumPadSubtract -> SharedReaderCommand.ZoomOutFont
            Key.Backslash -> SharedReaderCommand.ToggleToc
            else -> null
        }
    }
    if (isTextInputFocused) return null
    return when (event.key) {
        Key.DirectionLeft, Key.PageUp -> SharedReaderCommand.PrevPage
        Key.DirectionRight, Key.PageDown -> SharedReaderCommand.NextPage
        Key.Spacebar -> if (event.isShiftPressed) SharedReaderCommand.PrevPage else SharedReaderCommand.NextPage
        Key.T -> SharedReaderCommand.ToggleToc
        Key.A -> SharedReaderCommand.ToggleSettings
        Key.R -> SharedReaderCommand.ToggleReadAloud
        Key.D -> SharedReaderCommand.ToggleDayNight
        Key.B -> SharedReaderCommand.AddBookmark
        Key.M -> SharedReaderCommand.ToggleChrome
        else -> null
    }
}
