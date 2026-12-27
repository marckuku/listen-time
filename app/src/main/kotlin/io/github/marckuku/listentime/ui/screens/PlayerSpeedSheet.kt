package io.github.marckuku.listentime.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.media.PlaybackMaxSpeed
import io.github.marckuku.listentime.core.media.PlaybackMinSpeed
import io.github.marckuku.listentime.ui.components.ApplyWhenSettled
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.HoldStepPill
import io.github.marckuku.listentime.ui.components.SheetPillAction
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.animateUiDp
import io.github.marckuku.listentime.ui.components.pressable
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.components.sheetRaisedSurfaceColor
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlin.math.roundToInt

/** The common speeds, in hundredths, as a symmetrical 2×3 preset grid below the tuner card. */
private val SpeedPresets = listOf(80, 100, 120, 125, 150, 200)
private const val NormalHundredths = 100
private const val SpeedStep = 5
private const val SliderMinHundredths = 50
private const val SliderMaxHundredths = 200
private val NarrationPresets = listOf(80, 100, 120, 150, 180, 200)
private val SliderScaleTicks = listOf("0.5", "1.0", "1.5", "2.0")

private fun hundredths(speed: Float) = (speed * 100).roundToInt()

private fun hundredthsLabel(hundredths: Int): String {
    val whole = hundredths / 100
    val frac = hundredths % 100
    return when {
        frac == 0 -> whole.toString()
        frac % 10 == 0 -> "$whole.${frac / 10}"
        else -> "$whole.${frac.toString().padStart(2, '0')}"
    }
}

/** 1.0 reads as 1, 1.2 as 1.2, 1.25 as 1.25. */
internal fun speedLabel(value: Float) = hundredthsLabel(hundredths(value))

/** Snaps arbitrary speed values to the nearest [SpeedStep] boundary inside [[min]..[max]]. */
internal fun snapSpeedHundredths(raw: Float, min: Int, max: Int, step: Int = SpeedStep): Int =
    ((raw / step).roundToInt() * step).coerceIn(min, max)

/** Steps down or up by [SpeedStep] from any intermediate value, clamping within [range]. */
internal fun stepSpeedHundredths(current: Int, deltaSign: Int, range: IntRange, step: Int = SpeedStep): Int {
    val next = when {
        deltaSign < 0 -> if (current % step == 0) current - step else (current / step) * step
        else -> (current / step) * step + step
    }
    return next.coerceIn(range)
}

/**
 * The speed in 0.05× steps from 0.5× to 3× via a tactile tuner card (−0.05/+0.05 steppers + 0.05× snap slider)
 * and a 2×3 preset grid one tap away. Holding −0.05 or +0.05 runs through steps and commits smoothly after settling;
 * preset taps and slider release commit immediately while leaving the sheet open for live auditioning.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerSpeedSheet(
    speed: Float,
    onSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
    /** What the speed applies to; null hides the album scope tag. */
    @androidx.annotation.StringRes scope: Int? = R.string.player_speed_scope,
    narration: Boolean = false,
) {
    val step = if (narration) 10 else SpeedStep
    val presets = if (narration) NarrationPresets else SpeedPresets
    val sliderTicks = (SliderMaxHundredths - SliderMinHundredths) / step - 1
    val minHundredths = hundredths(PlaybackMinSpeed)
    val maxHundredths = hundredths(PlaybackMaxSpeed)
    val speedRange = minHundredths..maxHundredths

    var shown by remember(speed) { mutableIntStateOf(hundredths(speed).coerceIn(speedRange)) }
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    fun commit(value: Int) {
        if (value != hundredths(speed)) onSpeed(value / 100f)
    }
    ApplyWhenSettled(shown, ::commit)

    val motion = MaterialTheme.motionScheme
    val animations = rememberAnimationsEnabled()
    val scheme = MaterialTheme.colorScheme
    val raisedColor = sheetRaisedSurfaceColor()
    val speedName = stringResource(if (narration) R.string.book_tts_speed else R.string.player_speed)
    val speedText = stringResource(R.string.player_speed_value, hundredthsLabel(shown))
    val fontScale = LocalDensity.current.fontScale

    FloatingSheet(
        onDismiss = onDismiss,
        sheetState = sheet,
        scrollable = true,
    ) { dismiss ->
        FloatingSheetHeader(
            title = speedName,
            titleBadge = scope?.let { scopeRes ->
                {
                    val scopeFull = stringResource(scopeRes)
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHighest,
                        modifier = Modifier.semantics { contentDescription = scopeFull },
                    ) {
                        Text(
                            stringResource(R.string.player_speed_scope_tag),
                            Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            action = {
                AnimatedVisibility(
                    visible = shown != NormalHundredths,
                    enter = fadeIn(if (animations) motion.fastEffectsSpec() else snap()),
                    exit = fadeOut(if (animations) motion.fastEffectsSpec() else snap()),
                ) {
                    SheetPillAction(
                        label = stringResource(R.string.player_speed_reset),
                        onClick = {
                            shown = NormalHundredths
                            commit(NormalHundredths)
                        },
                        icon = XmIcons.Outlined.RestartAlt,
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                    )
                }
            },
            onDismiss = dismiss,
        )

            // Inner tactile tuner card: −0.05 / big tabular readout / +0.05 + 0.05× snap slider + tick labels
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        HoldStepPill(
                            enabled = shown > minHundredths,
                            onStep = { shown = stepSpeedHundredths(shown, -1, speedRange, step) },
                            description = stringResource(R.string.stepper_decrease, speedName),
                            containerColor = raisedColor,
                            contentColor = scheme.onSurface,
                            modifier = Modifier.defaultMinSize(minWidth = 58.dp, minHeight = 38.dp),
                        ) {
                            Text(
                                stringResource(R.string.player_speed_step_down, hundredthsLabel(step)),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            speedText,
                            Modifier.padding(horizontal = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 34.sp,
                                lineHeight = 38.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            maxLines = 1,
                        )
                        HoldStepPill(
                            enabled = shown < maxHundredths,
                            onStep = { shown = stepSpeedHundredths(shown, 1, speedRange, step) },
                            description = stringResource(R.string.stepper_increase, speedName),
                            containerColor = raisedColor,
                            contentColor = scheme.onSurface,
                            modifier = Modifier.defaultMinSize(minWidth = 58.dp, minHeight = 38.dp),
                        ) {
                            Text(
                                stringResource(R.string.player_speed_step_up, hundredthsLabel(step)),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    val sliderRangeF = SliderMinHundredths.toFloat()..SliderMaxHundredths.toFloat()
                    val clampedForSlider = shown.coerceIn(SliderMinHundredths, SliderMaxHundredths).toFloat()
                    val sliderState = remember(sliderRangeF, sliderTicks) { SliderState(clampedForSlider, sliderTicks, sliderRangeF) }
                    sliderState.value = clampedForSlider
                    Slider(
                        state = sliderState,
                        onValueChange = { raw -> shown = snapSpeedHundredths(raw, SliderMinHundredths, SliderMaxHundredths, step) },
                        onValueChangeFinished = { commit(shown) },
                        thumb = {
                            Box(Modifier.size(20.dp).xmShadow(XmShadowLevel.Subtle, CircleShape).background(scheme.primary, CircleShape))
                        },
                        track = { state ->
                            val span = (sliderRangeF.endInclusive - sliderRangeF.start).takeIf { it > 0f } ?: 1f
                            val fraction = ((state.value - sliderRangeF.start) / span).coerceIn(0f, 1f)
                            Box(
                                Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                    .background(scheme.onSurface.copy(alpha = 0.14f)),
                            ) {
                                Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(CircleShape).background(scheme.primary))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = speedName
                            stateDescription = speedText
                        },
                    )

                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SliderScaleTicks.forEach { tick ->
                            Text(
                                stringResource(R.string.player_speed_value, tick),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 2×3 preset grid (drops cleanly to 2 columns on ultra-narrow / 200% font screens)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = if (maxWidth < 290.dp || fontScale >= 1.6f) 2 else 3
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(columns).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { preset ->
                                val active = preset == shown
                                val tileBg = animateUiColor(if (active) scheme.primary else scheme.surfaceContainerHigh, "speedTileBg")
                                val tileFg = animateUiColor(if (active) scheme.onPrimary else scheme.onSurface, "speedTileFg")
                                val shape = RoundedCornerShape(15.dp)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(shape)
                                        .background(tileBg)
                                        .pressable(
                                            onClick = {
                                                shown = preset
                                                commit(preset)
                                            },
                                            role = Role.Button,
                                        )
                                        .semantics { selected = active }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.player_speed_value, hundredthsLabel(preset)),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = tileFg,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
    }
}