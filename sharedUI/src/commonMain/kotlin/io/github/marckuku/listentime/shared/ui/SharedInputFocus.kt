package io.github.marckuku.listentime.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Tracks whether any editable text input currently holds focus so desktop window-level bare-key shortcuts
 * (Space, Arrow keys, PageUp/PageDown) never hijack typing, cursor navigation, or IME input.
 */
@Stable
class SharedTextInputFocusTracker {
    private var activeCount by mutableIntStateOf(0)

    val isTextInputFocused: Boolean
        get() = activeCount > 0

    internal fun acquire() {
        activeCount++
    }

    internal fun release() {
        activeCount = (activeCount - 1).coerceAtLeast(0)
    }
}

/** Provides the window-level text input focus tracker to all shared inputs. */
val LocalSharedTextInputFocusTracker = staticCompositionLocalOf { SharedTextInputFocusTracker() }

/**
 * Signals composables to suspend non-essential frame animations (playing bars, skeleton pulse) when the app window
 * is minimized or hidden to the system tray.
 */
val LocalSharedRenderingPaused = compositionLocalOf { false }

/** Signals whether audio playback is currently running so [SharedPlayingBars] animates only while playing. */
val LocalSharedPlaybackRunning = compositionLocalOf { false }

/**
 * Registers an editable text field with [LocalSharedTextInputFocusTracker], automatically releasing on blur or
 * composition disposal so focus state can never leak.
 */
fun Modifier.trackSharedTextInputFocus(): Modifier = composed {
    val tracker = LocalSharedTextInputFocusTracker.current
    var acquired by remember { mutableStateOf(false) }
    DisposableEffect(tracker) {
        onDispose {
            if (acquired) {
                acquired = false
                tracker.release()
            }
        }
    }
    this.onFocusChanged { state ->
        val focused = state.isFocused
        if (focused && !acquired) {
            acquired = true
            tracker.acquire()
        } else if (!focused && acquired) {
            acquired = false
            tracker.release()
        }
    }
}

/**
 * Intercepts hardware Enter / NumPadEnter on single-line desktop inputs (without modifier keys) to submit cleanly.
 */
fun Modifier.onEnterKeySubmit(
    enabled: Boolean = true,
    onSubmit: () -> Unit,
): Modifier = onPreviewKeyEvent { event ->
    if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
    val noModifiers = !event.isShiftPressed && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
    if (isEnter && noModifiers) {
        onSubmit()
        true
    } else {
        false
    }
}
