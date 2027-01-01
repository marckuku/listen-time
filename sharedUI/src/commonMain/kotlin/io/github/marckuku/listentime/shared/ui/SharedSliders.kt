@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import kotlin.math.roundToInt

/**
 * M3 Expressive playback seek bar synced 1:1 with Android `UnifiedPlayerSeekBar` (`PlayerChrome.kt`):
 * 5dp rounded active/inactive tracks, 3dp thumb gap, and sleek vertical capsule thumb (`4×15dp` resting,
 * `5×20dp` while dragging; slightly trimmer in [compact] dock mode).
 */
@Composable
fun SharedSeekBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    onValueChangeCancelled: (() -> Unit)? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    contentDescriptionText: String = "",
    stateDescriptionText: String? = null,
) {
    val clamped = value.coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    var barWidth by remember { mutableIntStateOf(0) }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestOnCancelled by rememberUpdatedState(onValueChangeCancelled)
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme

    val restingThumbW = if (compact) 3.5.dp else 4.dp
    val activeThumbW = if (compact) 4.5.dp else 5.dp
    val restingThumbH = if (compact) 12.dp else 15.dp
    val activeThumbH = if (compact) 16.dp else 20.dp
    val trackHeightDp: Dp = if (compact) 4.dp else 5.dp
    val hitHeightDp: Dp = if (compact) 22.dp else 34.dp

    val thumbWidth by animateDpAsState(
        targetValue = if (dragging) activeThumbW else restingThumbW,
        animationSpec = if (animated) motion.fastSpatialSpec() else snap(),
        label = "sharedSeekThumbW",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (dragging) activeThumbH else restingThumbH,
        animationSpec = if (animated) motion.fastSpatialSpec() else snap(),
        label = "sharedSeekThumbH",
    )
    val resolvedActiveColor = animateSharedColor(
        if (enabled) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        label = "sharedSeekActive",
    )

    fun fractionAt(x: Float): Float =
        if (barWidth <= 0) 0f else (x / barWidth.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(hitHeightDp)
            .onSizeChanged { barWidth = it.width }
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    latestOnChange(fractionAt(offset.x))
                    latestOnFinished?.invoke()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        latestOnChange(fractionAt(offset.x))
                    },
                    onDragEnd = {
                        dragging = false
                        latestOnFinished?.invoke()
                    },
                    onDragCancel = {
                        dragging = false
                        latestOnCancelled?.invoke()
                    },
                ) { change, _ ->
                    change.consume()
                    latestOnChange(fractionAt(change.position.x))
                }
            }
            .clearAndSetSemantics {
                if (contentDescriptionText.isNotEmpty()) contentDescription = contentDescriptionText
                if (!stateDescriptionText.isNullOrEmpty()) stateDescription = stateDescriptionText
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                if (enabled) {
                    setProgress { target ->
                        latestOnChange(target.coerceIn(0f, 1f))
                        latestOnFinished?.invoke()
                        true
                    }
                } else {
                    disabled()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trackH = trackHeightDp.toPx()
            val thumbW = thumbWidth.toPx()
            val thumbH = thumbHeight.toPx()
            val gap = (if (compact) 2.5.dp else 3.dp).toPx()
            val centerY = size.height / 2f
            val padX = thumbW / 2f
            val usableW = (size.width - padX * 2f).coerceAtLeast(0f)
            val thumbX = padX + usableW * clamped

            val activeEnd = (thumbX - thumbW / 2f - gap).coerceAtLeast(0f)
            if (activeEnd > trackH / 2f) {
                drawLine(
                    color = resolvedActiveColor,
                    start = Offset(trackH / 2f, centerY),
                    end = Offset(activeEnd, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
            }
            val inactiveStart = (thumbX + thumbW / 2f + gap).coerceAtMost(size.width)
            if (size.width - inactiveStart > trackH / 2f) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(inactiveStart, centerY),
                    end = Offset(size.width - trackH / 2f, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
            }
            drawRoundRect(
                color = resolvedActiveColor,
                topLeft = Offset(thumbX - thumbW / 2f, centerY - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
            )
        }
    }
}

/**
 * Slim 5dp-track circular-thumb slider synced with Android `ReaderSlider` (`BookReaderSettingsSheet.kt`):
 * replaces chunky default Material 3 Expressive sliders in reader chapter scrubbers, typography/layout panels,
 * speed/pitch/volume controls, and appearance sliders.
 */
@Composable
fun SharedThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    onValueChangeCancelled: (() -> Unit)? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    inactiveTint: Color = tint.copy(alpha = 0.16f),
    label: String = "",
) {
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val clampedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val fraction = ((clampedValue - valueRange.start) / span).coerceIn(0f, 1f)

    var dragging by remember { mutableStateOf(false) }
    var barWidth by remember { mutableIntStateOf(0) }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestOnFinished by rememberUpdatedState(onValueChangeFinished)
    val latestOnCancelled by rememberUpdatedState(onValueChangeCancelled)
    val latestRange by rememberUpdatedState(valueRange)
    val latestSteps by rememberUpdatedState(steps)
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme

    val thumbDiameter by animateDpAsState(
        targetValue = if (dragging) 20.dp else 17.dp,
        animationSpec = if (animated) motion.fastSpatialSpec() else snap(),
        label = "sharedThinSliderThumb",
    )
    val activeColor = animateSharedColor(
        if (enabled) tint else tint.copy(alpha = 0.35f),
        label = "sharedThinSliderActive",
    )
    val trackBgColor = if (enabled) inactiveTint else inactiveTint.copy(alpha = 0.5f)

    fun mapXToValue(x: Float): Float {
        val pad = 10f
        val usable = (barWidth.toFloat() - pad * 2f).coerceAtLeast(1f)
        val rawFraction = ((x - pad) / usable).coerceIn(0f, 1f)
        val snappedFraction = if (latestSteps > 0) {
            val intervals = latestSteps + 1
            (rawFraction * intervals).roundToInt().toFloat() / intervals.toFloat()
        } else {
            rawFraction
        }
        val range = latestRange
        return (range.start + snappedFraction * (range.endInclusive - range.start))
            .coerceIn(range.start, range.endInclusive)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { barWidth = it.width }
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    latestOnChange(mapXToValue(offset.x))
                    latestOnFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange, steps) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        latestOnChange(mapXToValue(offset.x))
                    },
                    onDragEnd = {
                        dragging = false
                        latestOnFinished?.invoke()
                    },
                    onDragCancel = {
                        dragging = false
                        latestOnCancelled?.invoke()
                    },
                ) { change, _ ->
                    change.consume()
                    latestOnChange(mapXToValue(change.position.x))
                }
            }
            .clearAndSetSemantics {
                if (label.isNotEmpty()) contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(clampedValue, valueRange, steps)
                if (enabled) {
                    setProgress { target ->
                        val next = target.coerceIn(valueRange.start, valueRange.endInclusive)
                        latestOnChange(next)
                        latestOnFinished?.invoke()
                        true
                    }
                } else {
                    disabled()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trackH = 5.dp.toPx()
            val radius = thumbDiameter.toPx() / 2f
            val centerY = size.height / 2f
            val padX = 10.dp.toPx()
            val usableW = (size.width - padX * 2f).coerceAtLeast(0f)
            val thumbX = padX + usableW * fraction

            // Inactive full track
            drawLine(
                color = trackBgColor,
                start = Offset(padX, centerY),
                end = Offset(size.width - padX, centerY),
                strokeWidth = trackH,
                cap = StrokeCap.Round,
            )
            // Active fill track
            if (thumbX > padX + 0.5f) {
                drawLine(
                    color = activeColor,
                    start = Offset(padX, centerY),
                    end = Offset(thumbX, centerY),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round,
                )
            }
            // Soft subtle drop halo behind thumb
            drawCircle(
                color = Color.Black.copy(alpha = if (dragging) 0.16f else 0.10f),
                radius = radius + 1.5.dp.toPx(),
                center = Offset(thumbX, centerY + 1.dp.toPx()),
            )
            // Crisp circular thumb
            drawCircle(
                color = activeColor,
                radius = radius,
                center = Offset(thumbX, centerY),
            )
        }
    }
}
