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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.settings.MaxTextScale
import io.github.marckuku.listentime.settings.MinTextScale
import io.github.marckuku.listentime.ui.components.ApplyWhenSettled
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.HoldStepPill
import io.github.marckuku.listentime.ui.components.SheetPillAction
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.animateUiDp
import io.github.marckuku.listentime.ui.components.quietSelectable
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.components.sheetRaisedSurfaceColor
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlin.math.roundToInt

/** 字号 is stored as a factor; the stepper and its cells speak in percent, the way 倍速 does. */
internal val TextSizeMin = (MinTextScale * 100).roundToInt()
internal val TextSizeMax = (MaxTextScale * 100).roundToInt()
private const val TextSizeStep = 5
private const val TextSizeDefault = 100
private val TextSizePresets = listOf(85, 90, 100, 110, 125, 150)
private val TextSizeScaleTicks = listOf(80, 100, 125, 150)

/** The scale the settings keep, as the percentage the sheet shows. */
internal fun textSizePercent(scale: Float): Int = (scale * 100).roundToInt().coerceIn(TextSizeMin, TextSizeMax)

private fun snapTextSize(raw: Float): Int {
    val steps = ((raw - TextSizeMin) / TextSizeStep).roundToInt()
    return (TextSizeMin + steps * TextSizeStep).coerceIn(TextSizeMin, TextSizeMax)
}

/**
 * The text size in 5% steps from 80% to 150%, presented in the shared v4.0 floating tuner sheet
 * (matching speed/sleep controls) with −5%/+5% step pills, snap slider, preset grid, and live preview.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AppearanceTextSizeSheet(scale: Float, onScale: (Float) -> Unit, onDismiss: () -> Unit) {
    var shown by remember(scale) { mutableIntStateOf(textSizePercent(scale)) }
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    fun commit(value: Int) {
        if (value != textSizePercent(scale)) onScale(value / 100f)
    }
    ApplyWhenSettled(shown, ::commit)

    val motion = MaterialTheme.motionScheme
    val animations = rememberAnimationsEnabled()
    val scheme = MaterialTheme.colorScheme
    val raisedColor = sheetRaisedSurfaceColor()
    val name = stringResource(R.string.appearance_text_size)
    val valueText = stringResource(R.string.appearance_text_size_value, shown)
    val stepLabel = stringResource(R.string.appearance_text_size_value, TextSizeStep)
    val fontScale = LocalDensity.current.fontScale

    FloatingSheet(
        onDismiss = onDismiss,
        sheetState = sheet,
        scrollable = true,
    ) { dismiss ->
        FloatingSheetHeader(
            title = name,
            action = {
                AnimatedVisibility(
                    visible = shown != TextSizeDefault,
                    enter = fadeIn(if (animations) motion.fastEffectsSpec() else snap()),
                    exit = fadeOut(if (animations) motion.fastEffectsSpec() else snap()),
                ) {
                    SheetPillAction(
                        label = stringResource(R.string.appearance_text_size_reset),
                        onClick = {
                            shown = TextSizeDefault
                            commit(TextSizeDefault)
                        },
                        icon = XmIcons.Outlined.RestartAlt,
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                    )
                }
            },
            onDismiss = dismiss,
        )

        // Tactile tuner card: −5% / big tabular percentage / +5% + 5% snap slider + tick labels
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
                        enabled = shown > TextSizeMin,
                        onStep = { shown = (shown - TextSizeStep).coerceAtLeast(TextSizeMin) },
                        description = stringResource(R.string.stepper_decrease, name),
                        containerColor = raisedColor,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.defaultMinSize(minWidth = 58.dp, minHeight = 38.dp),
                    ) {
                        Text(
                            stringResource(R.string.player_speed_step_down, stepLabel),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        valueText,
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
                        enabled = shown < TextSizeMax,
                        onStep = { shown = (shown + TextSizeStep).coerceAtMost(TextSizeMax) },
                        description = stringResource(R.string.stepper_increase, name),
                        containerColor = raisedColor,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.defaultMinSize(minWidth = 58.dp, minHeight = 38.dp),
                    ) {
                        Text(
                            stringResource(R.string.player_speed_step_up, stepLabel),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                val sliderRange = TextSizeMin.toFloat()..TextSizeMax.toFloat()
                val sliderTicks = ((TextSizeMax - TextSizeMin) / TextSizeStep - 1).coerceAtLeast(0)
                val clamped = shown.coerceIn(TextSizeMin, TextSizeMax).toFloat()
                val sliderState = remember(sliderRange, sliderTicks) { SliderState(clamped, sliderTicks, sliderRange) }
                sliderState.value = clamped
                Slider(
                    state = sliderState,
                    onValueChange = { raw -> shown = snapTextSize(raw) },
                    onValueChangeFinished = { commit(shown) },
                    thumb = {
                        Box(Modifier.size(20.dp).xmShadow(XmShadowLevel.Subtle, CircleShape).background(scheme.primary, CircleShape))
                    },
                    track = { state ->
                        val span = (sliderRange.endInclusive - sliderRange.start).takeIf { it > 0f } ?: 1f
                        val fraction = ((state.value - sliderRange.start) / span).coerceIn(0f, 1f)
                        Box(
                            Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                                .background(scheme.onSurface.copy(alpha = 0.14f)),
                        ) {
                            Box(Modifier.fillMaxWidth(fraction).height(6.dp).clip(CircleShape).background(scheme.primary))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().semantics {
                        contentDescription = name
                        stateDescription = valueText
                    },
                )

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextSizeScaleTicks.forEach { tick ->
                        Text(
                            stringResource(R.string.appearance_text_size_value, tick),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 2×3 preset grid (drops cleanly to 2 columns on ultra-narrow / high font-scale screens)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth < 290.dp || fontScale >= 1.6f) 2 else 3
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextSizePresets.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { preset ->
                            val active = preset == shown
                            val tileBg = animateUiColor(if (active) scheme.primary else scheme.surfaceContainerHigh, "textSizeBg")
                            val tileFg = animateUiColor(if (active) scheme.onPrimary else scheme.onSurface, "textSizeFg")
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .quietSelectable(
                                        selected = active,
                                        role = Role.RadioButton,
                                        onClick = {
                                            shown = preset
                                            commit(preset)
                                        },
                                    ),
                                shape = RoundedCornerShape(15.dp),
                                color = tileBg,
                                contentColor = tileFg,
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(R.string.appearance_text_size_value, preset),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Live preview card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = scheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.appearance_text_preview),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.appearance_text_size_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
