package io.github.marckuku.listentime.shared.listen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.download.DownloadRequest
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.media.MusicPlayMode
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.core.model.AlbumSkip
import io.github.marckuku.listentime.core.model.MusicAlbum
import io.github.marckuku.listentime.core.model.MusicArtist
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.error_plugin_source
import io.github.marckuku.listentime.shared.generated.resources.music_add_to_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_like
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_empty
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_search
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_translation
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.generated.resources.music_quality
import io.github.marckuku.listentime.shared.generated.resources.music_queue_clear
import io.github.marckuku.listentime.shared.generated.resources.music_queue_clear_title
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_down
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_up
import io.github.marckuku.listentime.shared.generated.resources.music_queue_remove
import io.github.marckuku.listentime.shared.generated.resources.music_source_value
import io.github.marckuku.listentime.shared.generated.resources.music_type_lyric
import io.github.marckuku.listentime.shared.generated.resources.music_view_album
import io.github.marckuku.listentime.shared.generated.resources.music_view_artist
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.player_go_to_start
import io.github.marckuku.listentime.shared.generated.resources.player_minimize
import io.github.marckuku.listentime.shared.generated.resources.player_more
import io.github.marckuku.listentime.shared.generated.resources.player_page_comments
import io.github.marckuku.listentime.shared.generated.resources.player_page_playing
import io.github.marckuku.listentime.shared.generated.resources.player_page_transcript
import io.github.marckuku.listentime.shared.generated.resources.player_queue
import io.github.marckuku.listentime.shared.generated.resources.player_queue_locate
import io.github.marckuku.listentime.shared.generated.resources.player_skip_title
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
import io.github.marckuku.listentime.shared.generated.resources.player_view_album
import io.github.marckuku.listentime.shared.generated.resources.player_volume
import io.github.marckuku.listentime.shared.music.SharedSongRow
import io.github.marckuku.listentime.shared.playback.SharedNowPlayingState
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.playback.findActiveLyricIndex
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwap
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

enum class SharedPlayerCompanionTab {
    Lyrics,
    Transcript,
    Comments,
    Bookmarks,
    Queue,
    Speed,
    Sleep,
}

/**
 * 1:1 Unified fullscreen / dual-stage cross-platform player overlay (`ui.md` §5 & `desktop.md` §5.2):
 * - Audiobook (`Episode`): `-15s/+15s`, album speed, album volume & mute, intro/outro skip, bookmarks, download,
 *   manuscript transcript, comments, editable queue, and Ximalaya auth recovery.
 * - Music (`Song`): PlayMode, like, online quality switch, add to playlist, download, synced LRC lyrics with
 *   translation toggle & online lyric search, conditional comments, editable queue, speed, and sleep timer.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedListenPlayerOverlay(
    state: SharedNowPlayingState,
    graph: AppGraph,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onRetry: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekBack15s: () -> Unit,
    onSeekForward15s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onSetMuted: (Boolean) -> Unit,
    onSetAlbumSkip: (AlbumSkip) -> Unit,
    onStartSleepMinutes: (Int) -> Unit,
    onExtendSleepFiveMin: () -> Unit,
    onSleepEpisodeEnd: () -> Unit,
    onCancelSleep: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onSwitchSongQuality: (MusicQuality) -> Unit,
    onReloadLyrics: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenMusicArtist: ((MusicArtist) -> Unit)? = null,
    onOpenMusicAlbum: ((MusicAlbum) -> Unit)? = null,
    isCurrentSongLiked: Boolean = false,
    onToggleSongLike: () -> Unit = {},
    onCyclePlayMode: () -> Unit = {},
    initialTab: SharedPlayerCompanionTab? = null,
    modifier: Modifier = Modifier,
) {
    val content = state.content ?: return
    val isSong = content is SharedPlaybackContent.Song
    val episode = content as? SharedPlaybackContent.Episode
    val songContent = content as? SharedPlaybackContent.Song
    val spec = LocalWindowSpec.current
    val scope = rememberCoroutineScope()
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val downloadTasks by graph.downloads.list.collectAsState()

    val supportsMusicComments = remember(songContent?.item?.platform) {
        songContent != null && graph.musicLyrics.supportsComments(songContent.item.platform)
    }

    val defaultTab = initialTab ?: if (isSong) SharedPlayerCompanionTab.Lyrics else SharedPlayerCompanionTab.Transcript
    var companionTab by rememberSaveable(isSong) { mutableStateOf(defaultTab) }
    var compactShowCompanion by rememberSaveable(isSong) { mutableStateOf(false) }
    var showTranslations by rememberSaveable { mutableStateOf(true) }
    var draggingRatio by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(initialTab, isSong) {
        companionTab = initialTab ?: if (isSong) SharedPlayerCompanionTab.Lyrics else SharedPlayerCompanionTab.Transcript
    }

    var showSkipDialog by remember { mutableStateOf(false) }
    var showVolumeDialog by remember { mutableStateOf(false) }
    var showAddToSheetDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showLyricSearchDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var confirmClearQueue by remember { mutableStateOf(false) }

    LaunchedEffect(isSong, supportsMusicComments) {
        if (isSong && companionTab in setOf(SharedPlayerCompanionTab.Transcript, SharedPlayerCompanionTab.Bookmarks)) {
            companionTab = SharedPlayerCompanionTab.Lyrics
        }
        if (isSong && companionTab == SharedPlayerCompanionTab.Comments && !supportsMusicComments) {
            companionTab = SharedPlayerCompanionTab.Lyrics
        }
        if (!isSong && companionTab == SharedPlayerCompanionTab.Lyrics) {
            companionTab = SharedPlayerCompanionTab.Transcript
        }
    }

    val currentDownloadState = remember(downloadTasks, episode?.track?.id, songContent?.item?.key) {
        when {
            episode != null -> downloadTasks.firstOrNull { it.trackId == episode.track.id }?.state
            songContent != null -> downloadTasks.firstOrNull { it.trackId == songContent.item.key }?.state
            else -> null
        }
    }

    val authRecoverable = !isSong && state.errorCode in setOf("login_required", "login_expired", "insufficient_quota")
    val palette = rememberSharedSettingsPalette()

    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.94f,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "playerCoverScale",
    )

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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!spec.isDualStagePlayer) {
                            SharedBrowseChip(
                                label = stringResource(Res.string.player_page_playing),
                                selected = !compactShowCompanion,
                                onClick = { compactShowCompanion = false },
                            )
                        }
                        if (isSong) {
                            SharedBrowseChip(
                                label = stringResource(Res.string.music_type_lyric),
                                selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Lyrics,
                                onClick = {
                                    companionTab = SharedPlayerCompanionTab.Lyrics
                                    compactShowCompanion = true
                                },
                            )
                            if (supportsMusicComments) {
                                SharedBrowseChip(
                                    label = stringResource(Res.string.player_page_comments),
                                    selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Comments,
                                    onClick = {
                                        companionTab = SharedPlayerCompanionTab.Comments
                                        compactShowCompanion = true
                                    },
                                )
                            }
                        } else {
                            SharedBrowseChip(
                                label = stringResource(Res.string.player_page_transcript),
                                selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Transcript,
                                onClick = {
                                    companionTab = SharedPlayerCompanionTab.Transcript
                                    compactShowCompanion = true
                                },
                            )
                            SharedBrowseChip(
                                label = stringResource(Res.string.player_page_comments),
                                selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Comments,
                                onClick = {
                                    companionTab = SharedPlayerCompanionTab.Comments
                                    compactShowCompanion = true
                                },
                            )
                            SharedBrowseChip(
                                label = stringResource(Res.string.player_bookmarks),
                                selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Bookmarks,
                                onClick = {
                                    companionTab = SharedPlayerCompanionTab.Bookmarks
                                    compactShowCompanion = true
                                },
                            )
                        }
                        SharedBrowseChip(
                            label = stringResource(Res.string.player_queue),
                            selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Queue,
                            onClick = {
                                companionTab = SharedPlayerCompanionTab.Queue
                                compactShowCompanion = true
                            },
                        )
                        SharedBrowseChip(
                            label = stringResource(Res.string.player_speed_value, formatSpeedTag(state.speed)),
                            selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Speed,
                            onClick = {
                                companionTab = SharedPlayerCompanionTab.Speed
                                compactShowCompanion = true
                            },
                        )
                        SharedBrowseChip(
                            label = stringResource(Res.string.player_sleep),
                            selected = (spec.isDualStagePlayer || compactShowCompanion) && companionTab == SharedPlayerCompanionTab.Sleep,
                            onClick = {
                                companionTab = SharedPlayerCompanionTab.Sleep
                                compactShowCompanion = true
                            },
                        )
                    }
                }

                val stagePane: @Composable (Modifier) -> Unit = { paneModifier ->
                    Column(
                        modifier = paneModifier.padding(horizontal = 28.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        SharedArtworkImage(
                            url = content.artworkUrl,
                            shape = RoundedCornerShape(24.dp),
                            fallbackIcon = if (isSong) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                            fallbackIconSize = 54.dp,
                            modifier = Modifier
                                .size(if (spec.isDualStagePlayer) 256.dp else 216.dp)
                                .graphicsLayer {
                                    scaleX = coverScale
                                    scaleY = coverScale
                                },
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = content.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        if (content.subtitle.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            val episodeAlbumId = episode?.album?.id
                            Text(
                                text = content.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    enabled = !episodeAlbumId.isNullOrBlank() || (songContent != null && onOpenMusicArtist != null),
                                ) {
                                    if (!episodeAlbumId.isNullOrBlank()) {
                                        onDismiss()
                                        onOpenAlbum(episodeAlbumId)
                                    } else if (songContent != null && onOpenMusicArtist != null) {
                                        onDismiss()
                                        onOpenMusicArtist(
                                            MusicArtist(
                                                platform = songContent.item.platform,
                                                id = songContent.item.artist,
                                                name = songContent.item.artist,
                                                avatar = songContent.item.artwork,
                                                fans = null,
                                                description = "",
                                                worksNum = null,
                                                raw = songContent.item.raw,
                                            ),
                                        )
                                    }
                                },
                            )
                        }

                        // Single-line live lyric preview beneath title/artist on music playback (ui.md §5)
                        if (isSong && state.activeLyricLine.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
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
                                    ) {
                                        companionTab = SharedPlayerCompanionTab.Lyrics
                                        compactShowCompanion = true
                                    },
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // Content-specific quick action strip (ui.md §5)
                        Row(
                            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (episode != null) {
                                IconButton(
                                    onClick = {
                                        companionTab = SharedPlayerCompanionTab.Bookmarks
                                        compactShowCompanion = true
                                    },
                                ) {
                                    Icon(
                                        SharedIcons.Outlined.BookmarkAdd,
                                        contentDescription = stringResource(Res.string.player_bookmarks),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            graph.downloads.enqueue(
                                                albumId = episode.album.id,
                                                albumTitle = episode.album.title,
                                                coverUrl = episode.artworkUrl,
                                                albumTotal = episode.queue.size,
                                                requests = listOf(DownloadRequest(episode.track, confirmedSeconds = null)),
                                            )
                                        }
                                    },
                                ) {
                                    val dlIcon = when (currentDownloadState) {
                                        DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
                                        DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
                                        else -> SharedIcons.Outlined.Download
                                    }
                                    Icon(
                                        dlIcon,
                                        contentDescription = stringResource(Res.string.player_download),
                                        tint = if (currentDownloadState == DownloadState.Completed) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                IconButton(onClick = { showVolumeDialog = true }) {
                                    Icon(
                                        if (state.muted) SharedIcons.Outlined.VolumeOff else SharedIcons.Outlined.VolumeUp,
                                        contentDescription = stringResource(Res.string.player_volume),
                                        tint = if (state.muted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { showSkipDialog = true }) {
                                    Icon(
                                        SharedIcons.Outlined.Tune,
                                        contentDescription = stringResource(Res.string.player_skip_title),
                                        tint = if (!state.albumSkip.isOff) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            } else if (songContent != null) {
                                val activeQuality = MusicQuality.fromKey(songContent.qualityKey) ?: graph.musicQuality.play.value
                                SharedSettingsPillButton(
                                    label = sharedMusicQualityLabel(activeQuality),
                                    onClick = { showQualityDialog = true },
                                )
                                IconButton(onClick = { showAddToSheetDialog = true }) {
                                    Icon(
                                        SharedIcons.Outlined.PlaylistAdd,
                                        contentDescription = stringResource(Res.string.music_add_to_sheet),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            graph.downloads.enqueueSong(songContent.item)
                                        }
                                    },
                                ) {
                                    val dlIcon = when (currentDownloadState) {
                                        DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
                                        DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
                                        else -> SharedIcons.Outlined.Download
                                    }
                                    Icon(
                                        dlIcon,
                                        contentDescription = stringResource(Res.string.player_download),
                                        tint = if (currentDownloadState == DownloadState.Completed) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                IconButton(onClick = { showVolumeDialog = true }) {
                                    Icon(
                                        if (state.muted) SharedIcons.Outlined.VolumeOff else SharedIcons.Outlined.VolumeUp,
                                        contentDescription = stringResource(Res.string.player_volume),
                                        tint = if (state.muted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Box {
                                IconButton(onClick = { showMoreMenu = true }) {
                                    Icon(
                                        SharedIcons.Outlined.MoreHoriz,
                                        contentDescription = stringResource(Res.string.player_more),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                SharedMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                    if (episode != null) {
                                        SharedMenuItem(
                                            text = stringResource(Res.string.player_view_album),
                                            icon = SharedIcons.Outlined.Album,
                                            onClick = {
                                                showMoreMenu = false
                                                onDismiss()
                                                onOpenAlbum(episode.album.id)
                                            },
                                        )
                                        SharedMenuItem(
                                            text = stringResource(Res.string.player_skip_title),
                                            icon = SharedIcons.Outlined.Tune,
                                            onClick = {
                                                showMoreMenu = false
                                                showSkipDialog = true
                                            },
                                        )
                                        SharedMenuItem(
                                            text = stringResource(Res.string.player_go_to_start),
                                            icon = SharedIcons.Filled.Replay,
                                            onClick = {
                                                showMoreMenu = false
                                                onSeekTo(0L)
                                            },
                                        )
                                    } else if (songContent != null) {
                                        SharedMenuItem(
                                            text = stringResource(Res.string.music_quality),
                                            icon = SharedIcons.Outlined.GraphicEq,
                                            onClick = {
                                                showMoreMenu = false
                                                showQualityDialog = true
                                            },
                                        )
                                        if (onOpenMusicArtist != null && songContent.item.artist.isNotBlank()) {
                                            SharedMenuItem(
                                                text = stringResource(Res.string.music_view_artist),
                                                icon = SharedIcons.Outlined.Person,
                                                onClick = {
                                                    showMoreMenu = false
                                                    onDismiss()
                                                    onOpenMusicArtist(
                                                        MusicArtist(
                                                            platform = songContent.item.platform,
                                                            id = songContent.item.artist,
                                                            name = songContent.item.artist,
                                                            avatar = songContent.item.artwork,
                                                            fans = null,
                                                            description = "",
                                                            worksNum = null,
                                                            raw = songContent.item.raw,
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                        if (onOpenMusicAlbum != null && songContent.item.album.isNotBlank()) {
                                            SharedMenuItem(
                                                text = stringResource(Res.string.music_view_album),
                                                icon = SharedIcons.Outlined.Album,
                                                onClick = {
                                                    showMoreMenu = false
                                                    onDismiss()
                                                    onOpenMusicAlbum(
                                                        MusicAlbum(
                                                            platform = songContent.item.platform,
                                                            id = songContent.item.album,
                                                            title = songContent.item.album,
                                                            artist = songContent.item.artist,
                                                            artwork = songContent.item.artwork,
                                                            date = "",
                                                            description = "",
                                                            worksNum = null,
                                                            raw = songContent.item.raw,
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                        SharedMenuItem(
                                            text = stringResource(Res.string.music_source_value, songContent.item.platform),
                                            icon = SharedIcons.Outlined.Extension,
                                            enabled = false,
                                            onClick = {},
                                        )
                                    }
                                }
                            }
                        }

                        if (state.errorCode != null) {
                            Spacer(Modifier.height(10.dp))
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

                        Spacer(Modifier.height(12.dp))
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

                        Spacer(Modifier.height(14.dp))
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
                                Column(Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.music_type_lyric),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (state.translations.isNotEmpty()) {
                                            SharedBrowseChip(
                                                label = stringResource(Res.string.music_lyric_translation),
                                                selected = showTranslations,
                                                onClick = { showTranslations = !showTranslations },
                                            )
                                        }
                                        if (songContent != null) {
                                            SharedSettingsPillButton(
                                                label = stringResource(Res.string.music_lyric_search),
                                                onClick = { showLyricSearchDialog = true },
                                            )
                                        }
                                    }

                                    if (state.lyrics.isEmpty()) {
                                        Column(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.music_lyric_empty),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (songContent != null) {
                                                OutlinedButton(onClick = { showLyricSearchDialog = true }) {
                                                    Text(stringResource(Res.string.music_lyric_search))
                                                }
                                            }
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
                                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        ) {
                                            itemsIndexed(state.lyrics) { idx, line ->
                                                val isCurrentLine = idx == activeIndex
                                                val transText = if (showTranslations && state.translations.isNotEmpty()) {
                                                    val tIdx = findActiveLyricIndex(state.translations, line.timeMs)
                                                    tIdx.takeIf {
                                                        it in state.translations.indices &&
                                                            kotlin.math.abs(state.translations[it].timeMs - line.timeMs) <= 800L
                                                    }?.let { state.translations[it].text }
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
                            }

                            SharedPlayerCompanionTab.Transcript -> {
                                if (episode != null) {
                                    SharedTranscriptPanel(trackId = episode.track.id, graph = graph)
                                }
                            }

                            SharedPlayerCompanionTab.Comments -> {
                                when {
                                    episode != null -> SharedEpisodeCommentsPanel(
                                        trackId = episode.track.id,
                                        graph = graph,
                                        onOpenAccounts = { onDismiss(); onOpenAccounts() },
                                    )
                                    songContent != null -> SharedMusicCommentsPanel(
                                        song = songContent.item,
                                        graph = graph,
                                    )
                                }
                            }

                            SharedPlayerCompanionTab.Bookmarks -> {
                                if (episode != null) {
                                    SharedBookmarksPanel(
                                        episode = episode,
                                        positionMs = state.positionMs,
                                        graph = graph,
                                        onJumpToMs = onSeekTo,
                                    )
                                }
                            }

                            SharedPlayerCompanionTab.Queue -> {
                                val queueListState = rememberLazyListState()
                                val queueSize = when (content) {
                                    is SharedPlaybackContent.Episode -> content.queue.size
                                    is SharedPlaybackContent.Song -> content.queue.size
                                }
                                val currentIdx = when (content) {
                                    is SharedPlaybackContent.Episode -> content.index
                                    is SharedPlaybackContent.Song -> content.index
                                }
                                Column(Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.player_queue),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = queueSize.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    if (currentIdx >= 0) queueListState.animateScrollToItem(currentIdx)
                                                }
                                            },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                SharedIcons.Outlined.MyLocation,
                                                contentDescription = stringResource(Res.string.player_queue_locate),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        TextButton(onClick = { confirmClearQueue = true }) {
                                            Text(
                                                text = stringResource(Res.string.music_queue_clear),
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }

                                    when (content) {
                                        is SharedPlaybackContent.Episode -> LazyColumn(
                                            state = queueListState,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        ) {
                                            itemsIndexed(content.queue, key = { idx, t -> "${t.id}-$idx" }) { idx, track ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Box(Modifier.weight(1f)) {
                                                        SharedEpisodeRow(
                                                            track = track,
                                                            indexLabel = (track.orderNo ?: track.episode ?: (idx + 1)).toString(),
                                                            isCurrent = idx == content.index,
                                                            onClick = { onSelectQueueIndex(idx) },
                                                        )
                                                    }
                                                    QueueRowControls(
                                                        canMoveUp = idx > 0,
                                                        canMoveDown = idx < content.queue.lastIndex,
                                                        onMoveUp = { onMoveQueueItem(idx, idx - 1) },
                                                        onMoveDown = { onMoveQueueItem(idx, idx + 1) },
                                                        onRemove = { onRemoveQueueIndex(idx) },
                                                    )
                                                }
                                            }
                                        }
                                        is SharedPlaybackContent.Song -> LazyColumn(
                                            state = queueListState,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        ) {
                                            itemsIndexed(content.queue, key = { idx, s -> "${s.key}-$idx" }) { idx, song ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Box(Modifier.weight(1f)) {
                                                        SharedSongRow(
                                                            song = song,
                                                            indexLabel = (idx + 1).toString(),
                                                            isCurrent = idx == content.index,
                                                            isLiked = idx == content.index && isCurrentSongLiked,
                                                            onToggleLike = { if (idx == content.index) onToggleSongLike() },
                                                            onClick = { onSelectQueueIndex(idx) },
                                                        )
                                                    }
                                                    QueueRowControls(
                                                        canMoveUp = idx > 0,
                                                        canMoveDown = idx < content.queue.lastIndex,
                                                        onMoveUp = { onMoveQueueItem(idx, idx - 1) },
                                                        onMoveDown = { onMoveQueueItem(idx, idx + 1) },
                                                        onRemove = { onRemoveQueueIndex(idx) },
                                                    )
                                                }
                                            }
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
                    if (compactShowCompanion) {
                        companionPane(Modifier.weight(1f).fillMaxWidth())
                    } else {
                        stagePane(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
    }

    if (showSkipDialog && episode != null) {
        SharedSkipDialog(
            albumId = episode.album.id,
            skip = state.albumSkip,
            durationMs = state.durationMs,
            graph = graph,
            onApplySkip = onSetAlbumSkip,
            onDismiss = { showSkipDialog = false },
        )
    }

    if (showVolumeDialog) {
        SharedVolumeDialog(
            volume = state.volume,
            muted = state.muted,
            isAlbumScoped = episode != null,
            onSetVolume = onSetVolume,
            onSetMuted = onSetMuted,
            onDismiss = { showVolumeDialog = false },
        )
    }

    if (showAddToSheetDialog && songContent != null) {
        SharedAddToSheetDialog(
            songs = listOf(songContent.item),
            graph = graph,
            onDismiss = { showAddToSheetDialog = false },
        )
    }

    if (showQualityDialog && songContent != null) {
        SharedSongQualityDialog(
            currentQualityKey = songContent.qualityKey ?: graph.musicQuality.play.value.key,
            onSelect = onSwitchSongQuality,
            onDismiss = { showQualityDialog = false },
        )
    }

    if (showLyricSearchDialog && songContent != null) {
        SharedLyricSearchDialog(
            song = songContent.item,
            graph = graph,
            onApplied = onReloadLyrics,
            onDismiss = { showLyricSearchDialog = false },
        )
    }

    if (confirmClearQueue) {
        XmAlertDialog(
            onDismissRequest = { confirmClearQueue = false },
            title = { Text(stringResource(Res.string.music_queue_clear_title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearQueue = false
                        onClearQueue()
                        onDismiss()
                    },
                ) {
                    Text(stringResource(Res.string.music_queue_clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearQueue = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun QueueRowControls(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(28.dp)) {
            Icon(
                SharedIcons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(Res.string.music_queue_move_up),
                modifier = Modifier.size(16.dp),
            )
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(28.dp)) {
            Icon(
                SharedIcons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.music_queue_move_down),
                modifier = Modifier.size(16.dp),
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
            Icon(
                SharedIcons.Outlined.Close,
                contentDescription = stringResource(Res.string.music_queue_remove),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
