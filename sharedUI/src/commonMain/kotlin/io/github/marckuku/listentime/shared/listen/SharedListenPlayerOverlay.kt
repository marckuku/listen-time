package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.generated.resources.player_minimize
import io.github.marckuku.listentime.shared.generated.resources.player_queue
import io.github.marckuku.listentime.shared.generated.resources.player_seek_back
import io.github.marckuku.listentime.shared.generated.resources.player_seek_forward
import io.github.marckuku.listentime.shared.generated.resources.player_sleep
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_add_five
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_episode_end_short
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_minutes
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_off_short
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_remaining
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_status_episode_end
import io.github.marckuku.listentime.shared.generated.resources.player_speed
import io.github.marckuku.listentime.shared.generated.resources.player_speed_reset
import io.github.marckuku.listentime.shared.generated.resources.player_speed_scope_tag
import io.github.marckuku.listentime.shared.generated.resources.player_speed_step_down
import io.github.marckuku.listentime.shared.generated.resources.player_speed_step_up
import io.github.marckuku.listentime.shared.generated.resources.player_speed_value
import io.github.marckuku.listentime.shared.playback.SharedNowPlayingState
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import org.jetbrains.compose.resources.stringResource

enum class SharedPlayerCompanionTab { Queue, Speed, Sleep }

/**
 * Fullscreen / dual-stage cross-platform player overlay (`harness/rules/ui.md` §5 & §6.2).
 * Left stage centers artwork, seek bar & primary transport controls; right companion panel on `≥840dp`
 * hosts Queue, Album-scoped Speed (`0.5×–3.0×`), and Sleep timer.
 */
@Composable
fun SharedListenPlayerOverlay(
    state: SharedNowPlayingState,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onRetry: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekBack15s: () -> Unit,
    onSeekForward15s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onStartSleepMinutes: (Int) -> Unit,
    onExtendSleepFiveMin: () -> Unit,
    onSleepEpisodeEnd: () -> Unit,
    onCancelSleep: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAccounts: () -> Unit,
    initialTab: SharedPlayerCompanionTab = SharedPlayerCompanionTab.Queue,
    modifier: Modifier = Modifier,
) {
    val content = state.content ?: return
    val spec = LocalWindowSpec.current
    var companionTab by rememberSaveable { mutableStateOf(initialTab) }
    var draggingRatio by remember { mutableStateOf<Float?>(null) }

    val authRecoverable = state.errorCode in setOf("login_required", "login_expired", "insufficient_quota")

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            // Top dismiss bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        SharedIcons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.player_minimize),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SharedModePill(
                        label = stringResource(Res.string.player_queue),
                        selected = companionTab == SharedPlayerCompanionTab.Queue,
                        onClick = { companionTab = SharedPlayerCompanionTab.Queue },
                    )
                    SharedModePill(
                        label = stringResource(Res.string.player_speed_value, formatSpeedTag(state.speed)),
                        selected = companionTab == SharedPlayerCompanionTab.Speed,
                        onClick = { companionTab = SharedPlayerCompanionTab.Speed },
                    )
                    SharedModePill(
                        label = stringResource(Res.string.player_sleep),
                        selected = companionTab == SharedPlayerCompanionTab.Sleep,
                        onClick = { companionTab = SharedPlayerCompanionTab.Sleep },
                    )
                }
            }

            val stagePane: @Composable (Modifier) -> Unit = { paneModifier ->
                Column(
                    modifier = paneModifier.padding(horizontal = 28.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SharedArtworkImage(
                        url = content.artworkUrl,
                        shape = RoundedCornerShape(24.dp),
                        fallbackIconSize = 54.dp,
                        modifier = Modifier.size(if (spec.isDualStagePlayer) 260.dp else 220.dp),
                    )
                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = content.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (content.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        val episodeAlbumId = (content as? SharedPlaybackContent.Episode)?.album?.id
                        Text(
                            text = content.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !episodeAlbumId.isNullOrBlank(),
                            ) {
                                if (!episodeAlbumId.isNullOrBlank()) {
                                    onDismiss()
                                    onOpenAlbum(episodeAlbumId)
                                }
                            },
                        )
                    }

                    if (state.errorCode != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(listenErrorRes(state.errorCode)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                if (authRecoverable) {
                                    TextButton(onClick = { onDismiss(); onOpenAccounts() }) {
                                        Text(stringResource(Res.string.account_manage))
                                    }
                                } else {
                                    TextButton(onClick = onRetry) {
                                        Text(stringResource(Res.string.action_retry))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    val ratio = draggingRatio ?: if (state.durationMs > 0L) {
                        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val previewMs = (ratio * state.durationMs).toLong()

                    Column(Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
                        Slider(
                            value = ratio,
                            enabled = state.durationMs > 0L,
                            onValueChange = { draggingRatio = it },
                            onValueChangeFinished = {
                                draggingRatio?.let { targetRatio ->
                                    onSeekTo((targetRatio * state.durationMs).toLong())
                                }
                                draggingRatio = null
                            },
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = formatDockTime(previewMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatDockTime(state.durationMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(onClick = onSeekBack15s) {
                            Text(
                                text = "-${PlaybackSkipSeconds}s", // ui-text: data
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                        IconButton(onClick = onPrevious, enabled = state.canPrevious) {
                            Icon(
                                SharedIcons.Filled.SkipPrevious,
                                contentDescription = stringResource(Res.string.music_previous),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(64.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onTogglePlay,
                                ),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(26.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (state.isPlaying) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                        contentDescription = stringResource(
                                            if (state.isPlaying) Res.string.action_pause else Res.string.action_play,
                                        ),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onNext, enabled = state.canNext) {
                            Icon(
                                SharedIcons.Filled.SkipNext,
                                contentDescription = stringResource(Res.string.music_next),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        TextButton(onClick = onSeekForward15s) {
                            Text(
                                text = "+${PlaybackSkipSeconds}s", // ui-text: data
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }

            val companionPane: @Composable (Modifier) -> Unit = { paneModifier ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = paneModifier.padding(18.dp),
                ) {
                    when (companionTab) {
                        SharedPlayerCompanionTab.Queue -> {
                            val ep = content as? SharedPlaybackContent.Episode
                            if (ep == null) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(Res.string.player_queue),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(ep.queue, key = { _, t -> t.id }) { idx, track ->
                                        SharedEpisodeRow(
                                            track = track,
                                            indexLabel = (track.orderNo ?: track.episode ?: (idx + 1)).toString(),
                                            isCurrent = idx == ep.index,
                                            onClick = { onSelectQueueIndex(idx) },
                                        )
                                    }
                                }
                            }
                        }

                        SharedPlayerCompanionTab.Speed -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(Res.string.player_speed),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    if (content is SharedPlaybackContent.Episode) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.player_speed_scope_tag),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (state.speed != 1f) {
                                        TextButton(onClick = { onSetSpeed(1f) }) {
                                            Text(stringResource(Res.string.player_speed_reset))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    OutlinedButton(onClick = { onSetSpeed((state.speed - 0.05f).coerceAtLeast(0.5f)) }) {
                                        Text(stringResource(Res.string.player_speed_step_down, "0.05"))
                                    }
                                    Text(
                                        text = stringResource(Res.string.player_speed_value, formatSpeedTag(state.speed)),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    OutlinedButton(onClick = { onSetSpeed((state.speed + 0.05f).coerceAtMost(3.0f)) }) {
                                        Text(stringResource(Res.string.player_speed_step_up, "0.05"))
                                    }
                                }

                                Slider(
                                    value = state.speed.coerceIn(0.5f, 2.0f),
                                    valueRange = 0.5f..2.0f,
                                    onValueChange = { raw ->
                                        val snapped = ((raw * 20f).toInt() / 20f).coerceIn(0.5f, 2.0f)
                                        onSetSpeed(snapped)
                                    },
                                )

                                val presets = listOf(0.8f, 1.0f, 1.2f, 1.25f, 1.5f, 2.0f)
                                presets.chunked(3).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        for (preset in row) {
                                            SharedModePill(
                                                label = stringResource(Res.string.player_speed_value, formatSpeedTag(preset)),
                                                selected = kotlin.math.abs(state.speed - preset) < 0.01f,
                                                onClick = { onSetSpeed(preset) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SharedPlayerCompanionTab.Sleep -> {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.player_sleep),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (state.sleepTimer.active) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            val label = if (state.sleepTimer.atEpisodeEnd) {
                                                stringResource(Res.string.player_sleep_status_episode_end)
                                            } else {
                                                stringResource(
                                                    Res.string.player_sleep_remaining,
                                                    formatDockTime(state.sleepTimer.remainingMs ?: 0L),
                                                )
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (!state.sleepTimer.atEpisodeEnd) {
                                                TextButton(onClick = onExtendSleepFiveMin) {
                                                    Text(stringResource(Res.string.player_sleep_add_five))
                                                }
                                            }
                                            TextButton(onClick = onCancelSleep) {
                                                Text(
                                                    text = stringResource(Res.string.player_sleep_off_short),
                                                    color = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    }
                                }

                                val presets = listOf(15, 30, 45, 60, 90)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (min in presets.take(3)) {
                                        SharedModePill(
                                            label = stringResource(Res.string.player_sleep_minutes, min),
                                            selected = false,
                                            onClick = { onStartSleepMinutes(min) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    for (min in presets.drop(3)) {
                                        SharedModePill(
                                            label = stringResource(Res.string.player_sleep_minutes, min),
                                            selected = false,
                                            onClick = { onStartSleepMinutes(min) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    SharedModePill(
                                        label = stringResource(Res.string.player_sleep_episode_end_short),
                                        selected = state.sleepTimer.atEpisodeEnd,
                                        onClick = onSleepEpisodeEnd,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (spec.isDualStagePlayer) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    stagePane(Modifier.weight(1f).fillMaxHeight())
                    companionPane(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    stagePane(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}
