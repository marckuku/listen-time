package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.media.MusicPlayMode
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.error_plugin_source
import io.github.marckuku.listentime.shared.generated.resources.music_like
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_empty
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.generated.resources.music_type_lyric
import io.github.marckuku.listentime.shared.generated.resources.player_minimize
import io.github.marckuku.listentime.shared.generated.resources.player_queue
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
import io.github.marckuku.listentime.shared.music.SharedSongRow
import io.github.marckuku.listentime.shared.playback.SharedNowPlayingState
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.playback.findActiveLyricIndex
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwap
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import org.jetbrains.compose.resources.stringResource

enum class SharedPlayerCompanionTab { Lyrics, Queue, Speed, Sleep }

/**
 * Unified fullscreen / dual-stage cross-platform player overlay adapting cleanly to content type:
 * - Audiobook (`Episode`): `-15s / +15s`, album-scoped Speed (`0.5×–3.0×`), Sleep timer, Queue, and Ximalaya auth recovery
 * - Music (`Song`): PlayMode (`Queue / Shuffle / Single`), Like heart, synced LRC Lyrics (click line to seek), and Queue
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
    isCurrentSongLiked: Boolean = false,
    onToggleSongLike: () -> Unit = {},
    onCyclePlayMode: () -> Unit = {},
    initialTab: SharedPlayerCompanionTab? = null,
    modifier: Modifier = Modifier,
) {
    val content = state.content ?: return
    val isSong = content is SharedPlaybackContent.Song
    val spec = LocalWindowSpec.current
    val defaultTab = initialTab ?: if (isSong) SharedPlayerCompanionTab.Lyrics else SharedPlayerCompanionTab.Queue
    var companionTab by rememberSaveable(isSong) { mutableStateOf(defaultTab) }
    var draggingRatio by remember { mutableStateOf<Float?>(null) }

    val authRecoverable = !isSong && state.errorCode in setOf("login_required", "login_expired", "insufficient_quota")
    val palette = rememberSharedSettingsPalette()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(Modifier.fillMaxSize()) {
            SharedDetailArtworkBackdrop(
                artworkUrl = content.artworkUrl,
                modifier = Modifier.fillMaxSize(),
            )
            Column(Modifier.fillMaxSize()) {
                // Top dismiss & companion switcher bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.player_minimize),
                        onClick = onDismiss,
                    )
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isSong) {
                            SharedBrowseChip(
                                label = stringResource(Res.string.music_type_lyric),
                                selected = companionTab == SharedPlayerCompanionTab.Lyrics,
                                onClick = { companionTab = SharedPlayerCompanionTab.Lyrics },
                            )
                        }
                        SharedBrowseChip(
                            label = stringResource(Res.string.player_queue),
                            selected = companionTab == SharedPlayerCompanionTab.Queue,
                            onClick = { companionTab = SharedPlayerCompanionTab.Queue },
                        )
                        if (!isSong) {
                            SharedBrowseChip(
                                label = stringResource(Res.string.player_speed_value, formatSpeedTag(state.speed)),
                                selected = companionTab == SharedPlayerCompanionTab.Speed,
                                onClick = { companionTab = SharedPlayerCompanionTab.Speed },
                            )
                        }
                        SharedBrowseChip(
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
                        fallbackIcon = if (isSong) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                        fallbackIconSize = 54.dp,
                        modifier = Modifier.size(if (spec.isDualStagePlayer) 264.dp else 220.dp),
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

                    // Single-line live lyric preview right beneath title/artist on music playback (ui.md §5)
                    if (isSong && state.activeLyricLine.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = state.activeLyricLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { companionTab = SharedPlayerCompanionTab.Lyrics },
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
                                val errorRes = if (state.errorCode == "plugin_source") {
                                    Res.string.error_plugin_source
                                } else {
                                    listenErrorRes(state.errorCode)
                                }
                                Text(
                                    text = stringResource(errorRes),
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
                        if (isSong) {
                            IconButton(onClick = onCyclePlayMode) {
                                val modeIcon = when (state.playMode) {
                                    MusicPlayMode.Queue -> SharedIcons.Outlined.Repeat
                                    MusicPlayMode.Shuffle -> SharedIcons.Outlined.Shuffle
                                    MusicPlayMode.Single -> SharedIcons.Outlined.RepeatOne
                                }
                                Icon(modeIcon, contentDescription = null, modifier = Modifier.size(22.dp))
                            }
                        } else {
                            TextButton(onClick = onSeekBack15s) {
                                Text(
                                    text = "-${PlaybackSkipSeconds}s", // ui-text: data
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                )
                            }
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
                                .sharedPressable(onClick = onTogglePlay),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(26.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    SharedXmSwap(target = state.isPlaying) { playing ->
                                        Icon(
                                            imageVector = if (playing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                            contentDescription = stringResource(
                                                if (playing) Res.string.action_pause else Res.string.action_play,
                                            ),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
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

                        if (isSong) {
                            IconButton(onClick = onToggleSongLike) {
                                Icon(
                                    imageVector = if (isCurrentSongLiked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.FavoriteBorder,
                                    contentDescription = stringResource(Res.string.music_like),
                                    tint = if (isCurrentSongLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        } else {
                            TextButton(onClick = onSeekForward15s) {
                                Text(
                                    text = "+${PlaybackSkipSeconds}s", // ui-text: data
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                )
                            }
                        }
                    }
                }
            }

            val companionPane: @Composable (Modifier) -> Unit = { paneModifier ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.cardSurface.copy(alpha = 0.88f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = paneModifier.padding(18.dp),
                ) {
                    when (companionTab) {
                        SharedPlayerCompanionTab.Lyrics -> {
                            if (state.lyrics.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(Res.string.music_lyric_empty),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                val listState = rememberLazyListState()
                                val activeIndex = state.activeLyricIndex
                                LaunchedEffect(activeIndex) {
                                    if (activeIndex >= 0) {
                                        val target = (activeIndex - 3).coerceAtLeast(0)
                                        listState.animateScrollToItem(target)
                                    }
                                }
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 32.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(state.lyrics) { idx, line ->
                                        val isCurrentLine = idx == activeIndex
                                        val transText = if (state.translations.isNotEmpty()) {
                                            val tIdx = findActiveLyricIndex(state.translations, line.timeMs)
                                            tIdx.takeIf { it in state.translations.indices && kotlin.math.abs(state.translations[it].timeMs - line.timeMs) <= 800L }
                                                ?.let { state.translations[it].text }
                                        } else null
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                ) { onSeekTo(line.timeMs) }
                                                .padding(vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = line.text,
                                                style = if (isCurrentLine) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isCurrentLine) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isCurrentLine) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                                },
                                            )
                                            if (!transText.isNullOrBlank()) {
                                                Text(
                                                    text = transText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isCurrentLine) {
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SharedPlayerCompanionTab.Queue -> {
                            when (content) {
                                is SharedPlaybackContent.Episode -> LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(content.queue, key = { _, t -> t.id }) { idx, track ->
                                        SharedEpisodeRow(
                                            track = track,
                                            indexLabel = (track.orderNo ?: track.episode ?: (idx + 1)).toString(),
                                            isCurrent = idx == content.index,
                                            onClick = { onSelectQueueIndex(idx) },
                                        )
                                    }
                                }
                                is SharedPlaybackContent.Song -> LazyColumn(
                                    contentPadding = PaddingValues(16.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    itemsIndexed(content.queue, key = { _, s -> s.key }) { idx, song ->
                                        SharedSongRow(
                                            song = song,
                                            indexLabel = (idx + 1).toString(),
                                            isCurrent = idx == content.index,
                                            isLiked = idx == content.index && isCurrentSongLiked,
                                            onToggleLike = { if (idx == content.index) onToggleSongLike() },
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
                                    if (!isSong) {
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
}
