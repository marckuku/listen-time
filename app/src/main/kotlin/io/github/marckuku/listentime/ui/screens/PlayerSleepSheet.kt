package io.github.marckuku.listentime.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.media.SleepTimerState
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.HoldStepPill
import io.github.marckuku.listentime.ui.components.SheetPillAction
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.animateUiDp
import io.github.marckuku.listentime.ui.components.formatDuration
import io.github.marckuku.listentime.ui.components.pressable
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.components.sheetRaisedSurfaceColor
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.launch

internal const val MinSleepMinutes = 1
internal const val MaxSleepMinutes = 120

/** One tap on the sheet's grid: a length in minutes, or the end of the episode/song. */
private sealed interface SleepChoice {
    data class Minutes(val minutes: Int) : SleepChoice
    data object EpisodeEnd : SleepChoice
}

private val SleepChoices = listOf(15, 30, 45, 60, 90).map(SleepChoice::Minutes) + SleepChoice.EpisodeEnd

/**
 * Shared sleep timer sheet with active countdown banner (+5 min / Off), 2×3 tactile preset cards
 * (15–90 min + Episode/Song end), and custom duration capsule bar (1–120 min). Adjusting custom minutes never
 * overwrites a running timer until Start is tapped, and dismissing leaves an active timer running.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PlayerSleepSheet(
    timer: SleepTimerState,
    initialMinutes: Int,
    onMinutes: (Int) -> Unit,
    onEpisodeEnd: () -> Unit,
    onOff: () -> Unit,
    onDismiss: () -> Unit,
    /** Extends an active minute countdown by the given minutes without changing saved custom defaults. */
    onAddMinutes: ((Int) -> Unit)? = null,
    /** The preset and status for pausing at the end of what is playing: the episode, or the song. */
    @androidx.annotation.StringRes endPreset: Int = R.string.player_sleep_preset_episode_end,
    @androidx.annotation.StringRes endStatus: Int = R.string.player_sleep_status_episode_end,
) {
    var minutes by remember { mutableIntStateOf(initialMinutes.coerceIn(MinSleepMinutes, MaxSleepMinutes)) }
    val sheet = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    fun runAndDismiss(action: () -> Unit) {
        if (sheet.targetValue == SheetValue.Hidden) return
        scope.launch {
            sheet.hide()
            if (!sheet.isVisible) {
                onDismiss()
                action()
            }
        }
    }

    val motion = MaterialTheme.motionScheme
    val animations = rememberAnimationsEnabled()
    val scheme = MaterialTheme.colorScheme
    val raisedColor = sheetRaisedSurfaceColor()
    val fontScale = LocalDensity.current.fontScale
    val remaining = timer.remainingMs
    val statusText = when {
        remaining != null -> stringResource(R.string.player_sleep_remaining, formatDuration(remaining / 1000.0))
        timer.atEpisodeEnd -> stringResource(endStatus)
        else -> null
    }

    FloatingSheet(
        onDismiss = onDismiss,
        sheetState = sheet,
        scrollable = true,
    ) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.player_sleep),
            onDismiss = dismiss,
        )

            AnimatedVisibility(
                visible = statusText != null,
                enter = fadeIn(if (animations) motion.fastEffectsSpec() else snap()) +
                    expandVertically(if (animations) motion.fastSpatialSpec() else snap()),
                exit = fadeOut(if (animations) motion.fastEffectsSpec() else snap()) +
                    shrinkVertically(if (animations) motion.fastSpatialSpec() else snap()),
            ) {
                if (statusText != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FlowRow(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                Modifier.weight(1f, fill = true).widthIn(min = 140.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(XmIcons.Filled.Timer, null, Modifier.size(20.dp), tint = scheme.primary)
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        statusText,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        stringResource(R.string.player_sleep_auto_pause),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onPrimaryContainer.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (remaining != null && onAddMinutes != null) {
                                    SheetPillAction(
                                        label = stringResource(R.string.player_sleep_add_five),
                                        onClick = { onAddMinutes(5) },
                                        containerColor = raisedColor,
                                        contentColor = scheme.primary,
                                    )
                                }
                                SheetPillAction(
                                    label = stringResource(R.string.player_sleep_off_short),
                                    onClick = { runAndDismiss(onOff) },
                                    containerColor = scheme.errorContainer,
                                    contentColor = scheme.onErrorContainer,
                                    contentDescription = stringResource(R.string.player_sleep_off),
                                )
                            }
                        }
                    }
                }
            }

            // 2×3 preset grid (gracefully switches to 2 columns at very large font sizes / narrow widths)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = if (maxWidth < 290.dp || fontScale >= 1.6f) 2 else 3
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SleepChoices.chunked(columns).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { choice ->
                                val active = choice == SleepChoice.EpisodeEnd && timer.atEpisodeEnd
                                val presetDescription = when (choice) {
                                    is SleepChoice.Minutes -> stringResource(R.string.player_sleep_minutes, choice.minutes)
                                    SleepChoice.EpisodeEnd -> stringResource(endPreset)
                                }
                                val tileBg = animateUiColor(if (active) scheme.primary else scheme.surfaceContainerHigh, "sleepTileBg")
                                val tileFg = animateUiColor(if (active) scheme.onPrimary else scheme.onSurface, "sleepTileFg")
                                val unitFg = animateUiColor(
                                    if (active) scheme.onPrimary.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
                                    "sleepUnitFg",
                                )
                                val endFg = animateUiColor(if (active) scheme.onPrimary else scheme.onSurfaceVariant, "sleepEndFg")
                                val shape = RoundedCornerShape(16.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .clip(shape)
                                        .background(tileBg)
                                        .pressable(
                                            onClick = {
                                                when (choice) {
                                                    is SleepChoice.Minutes -> runAndDismiss { onMinutes(choice.minutes) }
                                                    SleepChoice.EpisodeEnd -> runAndDismiss(onEpisodeEnd)
                                                }
                                            },
                                            role = Role.Button,
                                            onClickLabel = presetDescription,
                                        )
                                        .semantics {
                                            contentDescription = presetDescription
                                            selected = active
                                        }
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        when (choice) {
                                            is SleepChoice.Minutes -> {
                                                Text(
                                                    choice.minutes.toString(),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                                    fontWeight = FontWeight.Bold,
                                                    color = tileFg,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    stringResource(R.string.player_sleep_unit_minutes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = unitFg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            SleepChoice.EpisodeEnd -> {
                                                Icon(XmIcons.Outlined.Bedtime, null, Modifier.size(19.dp), tint = tileFg)
                                                Text(
                                                    stringResource(endPreset),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = endFg,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            // Custom duration bar
            val lengthLabel = stringResource(R.string.player_sleep_length)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = scheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FlowRow(
                    Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.player_sleep_custom),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HoldStepPill(
                            enabled = minutes > MinSleepMinutes,
                            onStep = { minutes = (minutes - 1).coerceAtLeast(MinSleepMinutes) },
                            description = stringResource(R.string.stepper_decrease, lengthLabel),
                            containerColor = raisedColor,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(XmIcons.Filled.Remove, null, Modifier.size(16.dp))
                        }
                        Text(
                            stringResource(R.string.player_sleep_minutes, minutes),
                            Modifier.widthIn(min = 58.dp),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                        HoldStepPill(
                            enabled = minutes < MaxSleepMinutes,
                            onStep = { minutes = (minutes + 1).coerceAtMost(MaxSleepMinutes) },
                            description = stringResource(R.string.stepper_increase, lengthLabel),
                            containerColor = raisedColor,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(XmIcons.Outlined.Add, null, Modifier.size(16.dp))
                        }
                    }
                    SheetPillAction(
                        label = stringResource(R.string.player_sleep_start_short),
                        onClick = { runAndDismiss { onMinutes(minutes) } },
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                        contentDescription = stringResource(R.string.player_sleep_start),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                    )
                }
            }
    }
}