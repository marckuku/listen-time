package io.github.marckuku.listentime.shared.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo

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
 * Registers an editable text field with [LocalSharedTextInputFocusTracker] using a zero-allocation
 * [ModifierNodeElement]. Uses `focusState.hasFocus` so both direct `BasicTextField` and composite
 * `OutlinedTextField` wrappers reliably report inner text focus without recomposition churn.
 */
fun Modifier.trackSharedTextInputFocus(): Modifier = this then TrackSharedTextInputFocusElement

private data object TrackSharedTextInputFocusElement : ModifierNodeElement<TrackSharedTextInputFocusNode>() {
    override fun create(): TrackSharedTextInputFocusNode = TrackSharedTextInputFocusNode()
    override fun update(node: TrackSharedTextInputFocusNode) = Unit
    override fun InspectorInfo.inspectableProperties() {
        name = "trackSharedTextInputFocus"
    }
}

private class TrackSharedTextInputFocusNode :
    Modifier.Node(),
    FocusEventModifierNode,
    CompositionLocalConsumerModifierNode {

    private var acquired = false
    private var trackedTracker: SharedTextInputFocusTracker? = null

    override fun onFocusEvent(focusState: FocusState) {
        val focused = focusState.hasFocus
        if (focused && !acquired) {
            val tracker = currentValueOf(LocalSharedTextInputFocusTracker)
            tracker.acquire()
            trackedTracker = tracker
            acquired = true
        } else if (!focused && acquired) {
            acquired = false
            trackedTracker?.release()
            trackedTracker = null
        }
    }

    override fun onDetach() {
        if (acquired) {
            acquired = false
            trackedTracker?.release()
            trackedTracker = null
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
