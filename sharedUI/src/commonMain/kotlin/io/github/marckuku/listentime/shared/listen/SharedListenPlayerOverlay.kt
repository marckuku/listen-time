package io.github.marckuku.listentime.shared.listen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.download.DownloadRequest
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.media.MusicPlayMode
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.PlaybackAlbumPageSize
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.core.media.PlaybackQueueState
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.core.model.AlbumSkip
import io.github.marckuku.listentime.core.model.MusicAlbum
import io.github.marckuku.listentime.core.model.MusicArtist
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.plugin.InstalledPlugin
import io.github.marckuku.listentime.core.plugin.ResolverConfig
import io.github.marckuku.listentime.core.plugin.SourceAttemptOutcome
import io.github.marckuku.listentime.core.plugin.SourceAttemptTrace
import io.github.marckuku.listentime.core.plugin.splitArtists
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedTopChromeInsets
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_speed
import io.github.marckuku.listentime.shared.generated.resources.error_plugin_source
import io.github.marckuku.listentime.shared.generated.resources.narration_chapter_end
import io.github.marckuku.listentime.shared.generated.resources.music_add_to_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_cross_source_value
import io.github.marckuku.listentime.shared.generated.resources.music_like
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_empty
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_search
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_translation
import io.github.marckuku.listentime.shared.generated.resources.music_mode_queue
import io.github.marckuku.listentime.shared.generated.resources.music_mode_shuffle
import io.github.marckuku.listentime.shared.generated.resources.music_mode_single
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.generated.resources.music_quality
import io.github.marckuku.listentime.shared.generated.resources.music_queue_clear
import io.github.marckuku.listentime.shared.generated.resources.music_queue_clear_title
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_down
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_up
import io.github.marckuku.listentime.shared.generated.resources.music_queue_remove
import io.github.marckuku.listentime.shared.generated.resources.music_resolver_failed
import io.github.marckuku.listentime.shared.generated.resources.music_resolver_switched
import io.github.marckuku.listentime.shared.generated.resources.music_resolver_value
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_cross
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_cross_named
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_generic
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_source
import io.github.marckuku.listentime.shared.generated.resources.music_sleep_song_end
import io.github.marckuku.listentime.shared.generated.resources.music_sleep_status_song_end
import io.github.marckuku.listentime.shared.generated.resources.music_song_count
import io.github.marckuku.listentime.shared.generated.resources.music_source_sheet_title
import io.github.marckuku.listentime.shared.generated.resources.music_source_switch_resolver
import io.github.marckuku.listentime.shared.generated.resources.music_source_trace_title
import io.github.marckuku.listentime.shared.generated.resources.music_source_try_cross
import io.github.marckuku.listentime.shared.generated.resources.music_source_value
import io.github.marckuku.listentime.shared.generated.resources.music_switch_source
import io.github.marckuku.listentime.shared.generated.resources.music_trace_cross_search
import io.github.marckuku.listentime.shared.generated.resources.music_trace_error
import io.github.marckuku.listentime.shared.generated.resources.music_trace_network
import io.github.marckuku.listentime.shared.generated.resources.music_trace_no_link
import io.github.marckuku.listentime.shared.generated.resources.music_trace_success
import io.github.marckuku.listentime.shared.generated.resources.music_trace_timeout
import io.github.marckuku.listentime.shared.generated.resources.music_type_lyric
import io.github.marckuku.listentime.shared.generated.resources.music_view_album
import io.github.marckuku.listentime.shared.generated.resources.music_view_artist
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_route_own
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.player_companion_toggle
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.player_go_to_start
import io.github.marckuku.listentime.shared.generated.resources.player_lyric_back_to_current
import io.github.marckuku.listentime.shared.generated.resources.player_minimize
import io.github.marckuku.listentime.shared.generated.resources.player_more
import io.github.marckuku.listentime.shared.generated.resources.player_page_comments
import io.github.marckuku.listentime.shared.generated.resources.player_page_playing
import io.github.marckuku.listentime.shared.generated.resources.player_page_transcript
import io.github.marckuku.listentime.shared.generated.resources.player_queue
import io.github.marckuku.listentime.shared.generated.resources.player_queue_check
import io.github.marckuku.listentime.shared.generated.resources.player_queue_check_added
import io.github.marckuku.listentime.shared.generated.resources.player_queue_check_none
import io.github.marckuku.listentime.shared.generated.resources.player_queue_locate
import io.github.marckuku.listentime.shared.generated.resources.player_seek_back
import io.github.marckuku.listentime.shared.generated.resources.player_seek_forward
import io.github.marckuku.listentime.shared.generated.resources.player_skip_title
import io.github.marckuku.listentime.shared.generated.resources.player_sleep
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_add_five
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_auto_pause
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_custom
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_custom_decrease
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_custom_increase
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_off_short
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_preset_episode_end
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_remaining
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_start_short
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_status_episode_end
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_unit_minutes
import io.github.marckuku.listentime.shared.generated.resources.player_speed
import io.github.marckuku.listentime.shared.generated.resources.player_speed_decrease
import io.github.marckuku.listentime.shared.generated.resources.player_speed_increase
import io.github.marckuku.listentime.shared.generated.resources.player_speed_reset
import io.github.marckuku.listentime.shared.generated.resources.player_speed_scope_tag
import io.github.marckuku.listentime.shared.generated.resources.player_speed_step_down
import io.github.marckuku.listentime.shared.generated.resources.player_speed_step_up
import io.github.marckuku.listentime.shared.generated.resources.player_speed_value
import io.github.marckuku.listentime.shared.generated.resources.player_view_album
import io.github.marckuku.listentime.shared.generated.resources.player_view_anchor
import io.github.marckuku.listentime.shared.generated.resources.player_volume
import io.github.marckuku.listentime.shared.playback.SharedNowPlayingState
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.playback.SharedPlaybackProgress
import io.github.marckuku.listentime.shared.playback.findActiveLyricIndex
import io.github.marckuku.listentime.shared.speech.SharedLiveTranscriptPanel
import io.github.marckuku.listentime.shared.ui.LocalSharedRenderingPaused
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedSeekBar
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwap
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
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

private enum class CompactPlayerPage {
    Playing,
    Secondary, // Transcript for audiobook, Lyrics for music
    Comments,
}

private fun normalizeCompanionTab(
    candidate: SharedPlayerCompanionTab?,
    isSong: Boolean,
    supportsMusicComments: Boolean,
): SharedPlayerCompanionTab {
    val fallback = if (isSong) SharedPlayerCompanionTab.Lyrics else SharedPlayerCompanionTab.Transcript
    val chosen = candidate ?: return fallback
    if (chosen == SharedPlayerCompanionTab.Speed || chosen == SharedPlayerCompanionTab.Sleep) return fallback
    if (isSong && chosen in setOf(SharedPlayerCompanionTab.Transcript, SharedPlayerCompanionTab.Bookmarks)) return fallback
    if (isSong && chosen == SharedPlayerCompanionTab.Comments && !supportsMusicComments) return fallback
    if (!isSong && chosen == SharedPlayerCompanionTab.Lyrics) return fallback
    return chosen
}

/**
 * 1:1 Unified fullscreen / dual-stage cross-platform player overlay (`ui.md` §5 & `desktop.md` §5.2):
 * - Compact (`<840dp`): `PlayerTopBar` (minimize + centered `SharedModeSwitch` + contextual action) synced with
 *   a 2–3 page `HorizontalPager` + pull-down dismiss + modal tool panels for Queue/Speed/Sleep/Bookmarks.
 * - Wide (`≥840dp`): `0.45:0.55` dual-stage layout with responsive scrollable stage (never clips at 840×480)
 *   and right companion card with `SharedScrollingTabs` + optional focus-mode collapse toggle.
 * - Strictly separates Audiobook (`SeekGlyph -15s/+15s`, album speed/volume/skip, bookmarks, transcript,
 *   Ximalaya auth recovery) from Music (`PlayMode`, quality pill + like, synced lyrics, conditional comments,
 *   playlist & download — zero listening-time / account coupling).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedListenPlayerOverlay(
    state: SharedNowPlayingState,
    progressFlow: StateFlow<SharedPlaybackProgress>,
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
    onLoadMoreEpisodeQueue: ((forward: Boolean) -> Unit)? = null,
    onJumpToEpisodePage: ((page: Int) -> Unit)? = null,
    onLocateCurrentEpisode: (() -> Unit)? = null,
    onCheckNewEpisodes: (() -> Unit)? = null,
    onSwitchSongQuality: (MusicQuality) -> Unit,
    onSwitchSongResolver: ((String, (Boolean) -> Unit) -> Unit)? = null,
    onReloadLyrics: () -> Unit,
    onRequestTranscribe: ((resetExisting: Boolean) -> Unit)? = null,
    onOpenAlbum: (String) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenAnchor: ((String) -> Unit)? = null,
    onOpenMusicArtist: ((MusicArtist) -> Unit)? = null,
    onOpenMusicAlbum: ((MusicAlbum) -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null,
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
    val palette = rememberSharedSettingsPalette()
    val downloadTasks by graph.downloads.list.collectAsState()
    val installedPlugins by graph.plugins.plugins.collectAsState()
    val songCatalogName = remember(songContent?.item?.platform, installedPlugins) {
        val platform = songContent?.item?.platform ?: return@remember ""
        installedPlugins.orEmpty().firstOrNull { it.platform == platform }?.displayName ?: platform
    }
    val availableSongResolvers = remember(songContent?.item?.key, installedPlugins) {
        songContent?.item?.let { graph.musicSources.availableResolversFor(it) }.orEmpty()
    }
    val canSongCrossSource = remember(songContent?.item?.key, installedPlugins) {
        songContent?.item?.let { graph.musicSources.hasCrossSourceCandidates(it) } == true
    }

    val supportsMusicComments = remember(songContent?.item?.platform) {
        songContent != null && graph.musicLyrics.supportsComments(songContent.item.platform)
    }

    val songArtists = remember(songContent?.item?.key) {
        songContent?.item?.artist?.let(::splitArtists).orEmpty()
    }
    val canOpenMusicArtist = songContent != null &&
        onOpenMusicArtist != null &&
        songArtists.isNotEmpty() &&
        graph.musicCatalog.canFindArtist(songContent.item.platform)
    val canOpenMusicAlbum = songContent != null &&
        onOpenMusicAlbum != null &&
        songContent.item.album.isNotBlank() &&
        graph.musicCatalog.canFindAlbum(songContent.item.platform)

    val wideTabs = remember(isSong, supportsMusicComments) {
        if (isSong) {
            buildList {
                add(SharedPlayerCompanionTab.Lyrics)
                if (supportsMusicComments) add(SharedPlayerCompanionTab.Comments)
                add(SharedPlayerCompanionTab.Queue)
            }
        } else {
            listOf(
                SharedPlayerCompanionTab.Transcript,
                SharedPlayerCompanionTab.Comments,
                SharedPlayerCompanionTab.Bookmarks,
                SharedPlayerCompanionTab.Queue,
            )
        }
    }

    val compactPages = remember(isSong, supportsMusicComments) {
        buildList {
            add(CompactPlayerPage.Playing)
            add(CompactPlayerPage.Secondary)
            if (!isSong || supportsMusicComments) add(CompactPlayerPage.Comments)
        }
    }

    var companionTab by rememberSaveable(isSong) {
        mutableStateOf(normalizeCompanionTab(initialTab, isSong, supportsMusicComments))
    }
    var wideShowCompanion by rememberSaveable { mutableStateOf(true) }
    var compactModalTab by remember { mutableStateOf<SharedPlayerCompanionTab?>(null) }
    var showTranslations by rememberSaveable { mutableStateOf(true) }

    val compactPagerState = rememberPagerState(
        initialPage = when (normalizeCompanionTab(initialTab, isSong, supportsMusicComments)) {
            SharedPlayerCompanionTab.Lyrics, SharedPlayerCompanionTab.Transcript ->
                if (initialTab != null) 1 else 0
            SharedPlayerCompanionTab.Comments ->
                if (initialTab != null && compactPages.size > 2) 2 else 0
            else -> 0
        },
        pageCount = { compactPages.size },
    )

    var showSpeedDialog by remember { mutableStateOf(initialTab == SharedPlayerCompanionTab.Speed) }
    var showSleepDialog by remember { mutableStateOf(initialTab == SharedPlayerCompanionTab.Sleep) }
    var showSkipDialog by remember { mutableStateOf(false) }
    var showVolumeDialog by remember { mutableStateOf(false) }
    var addToSheetSongs by remember { mutableStateOf<List<MusicItem>?>(null) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    var showLyricSearchDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showArtistPicker by remember { mutableStateOf(false) }
    var confirmClearQueue by remember { mutableStateOf(false) }

    // Normalize companion tab & compact modal cleanly whenever initialTab, content kind, or comment capability changes.
    LaunchedEffect(initialTab, isSong, supportsMusicComments) {
        when (initialTab) {
            SharedPlayerCompanionTab.Speed -> {
                showSpeedDialog = true
                showSleepDialog = false
            }
            SharedPlayerCompanionTab.Sleep -> {
                showSleepDialog = true
                showSpeedDialog = false
            }
            else -> Unit
        }
        val normalized = normalizeCompanionTab(initialTab, isSong, supportsMusicComments)
        companionTab = normalized
        if (initialTab != null &&
            initialTab != SharedPlayerCompanionTab.Speed &&
            initialTab != SharedPlayerCompanionTab.Sleep &&
            !spec.isDualStagePlayer
        ) {
            when (normalized) {
                SharedPlayerCompanionTab.Lyrics, SharedPlayerCompanionTab.Transcript -> {
                    compactModalTab = null
                    compactPagerState.scrollToPage(1.coerceAtMost(compactPages.lastIndex))
                }
                SharedPlayerCompanionTab.Comments -> {
                    compactModalTab = null
                    compactPagerState.scrollToPage(2.coerceAtMost(compactPages.lastIndex))
                }
                else -> compactModalTab = normalized
            }
        } else if (compactPagerState.currentPage >= compactPages.size) {
            compactPagerState.scrollToPage(0)
        }
    }

    // Layered Esc dismissal contract (`desktop.md` §2.2): close topmost nested dialog/menu/sheet before overlay.
    SharedBackHandler(enabled = !spec.isDualStagePlayer && compactPagerState.currentPage != 0) {
        scope.launch { compactPagerState.animateScrollToPage(0) }
    }
    SharedBackHandler(enabled = compactModalTab != null) { compactModalTab = null }
    SharedBackHandler(enabled = showMoreMenu) { showMoreMenu = false }
    SharedBackHandler(enabled = showSpeedDialog) { showSpeedDialog = false }
    SharedBackHandler(enabled = showSleepDialog) { showSleepDialog = false }
    SharedBackHandler(enabled = showSkipDialog) { showSkipDialog = false }
    SharedBackHandler(enabled = showVolumeDialog) { showVolumeDialog = false }
    SharedBackHandler(enabled = addToSheetSongs != null) { addToSheetSongs = null }
    SharedBackHandler(enabled = showQualityDialog) { showQualityDialog = false }
    SharedBackHandler(enabled = showSourceDialog) { showSourceDialog = false }
    SharedBackHandler(enabled = showLyricSearchDialog) { showLyricSearchDialog = false }
    SharedBackHandler(enabled = showArtistPicker) { showArtistPicker = false }
    SharedBackHandler(enabled = confirmClearQueue) { confirmClearQueue = false }

    fun openCompanion(tab: SharedPlayerCompanionTab) {
        when (tab) {
            SharedPlayerCompanionTab.Speed -> {
                showSpeedDialog = true
                return
            }
            SharedPlayerCompanionTab.Sleep -> {
                showSleepDialog = true
                return
            }
            else -> Unit
        }
        val normalized = normalizeCompanionTab(tab, isSong, supportsMusicComments)
        companionTab = normalized
        if (spec.isDualStagePlayer) {
            wideShowCompanion = true
        } else {
            when (normalized) {
                SharedPlayerCompanionTab.Lyrics, SharedPlayerCompanionTab.Transcript -> {
                    compactModalTab = null
                    scope.launch { compactPagerState.animateScrollToPage(1.coerceAtMost(compactPages.lastIndex)) }
                }
                SharedPlayerCompanionTab.Comments -> {
                    compactModalTab = null
                    scope.launch { compactPagerState.animateScrollToPage(2.coerceAtMost(compactPages.lastIndex)) }
                }
                else -> compactModalTab = normalized
            }
        }
    }

    fun navigateToMusicArtist(name: String) {
        val song = songContent?.item ?: return
        val callback = onOpenMusicArtist ?: return
        scope.launch {
            val resolved = runCatching { graph.musicCatalog.findArtist(song, name) }.getOrNull()
                ?: MusicArtist(
                    platform = song.platform,
                    id = name,
                    name = name,
                    avatar = song.artwork,
                    fans = null,
                    description = "",
                    worksNum = null,
                    raw = song.raw,
                )
            onDismiss()
            callback(resolved)
        }
    }

    fun navigateToMusicAlbum() {
        val song = songContent?.item ?: return
        val callback = onOpenMusicAlbum ?: return
        scope.launch {
            val resolved = runCatching { graph.musicCatalog.findAlbum(song) }.getOrNull()
                ?: MusicAlbum(
                    platform = song.platform,
                    id = song.album,
                    title = song.album,
                    artist = song.artist,
                    artwork = song.artwork,
                    date = "",
                    description = "",
                    worksNum = null,
                    raw = song.raw,
                )
            onDismiss()
            callback(resolved)
        }
    }

    val currentDownloadTask = remember(downloadTasks, episode?.track?.id, songContent?.item?.key) {
        when {
            episode != null -> downloadTasks.firstOrNull { it.trackId == episode.track.id }
            songContent != null -> downloadTasks.firstOrNull { it.trackId == songContent.item.key }
            else -> null
        }
    }
    val currentDownloadState = currentDownloadTask?.state

    val authRecoverable = !isSong && isAccountRecoverableError(state.errorCode)

    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.94f,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "playerCoverScale",
    )

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f

    @Composable
    fun companionTabLabel(tab: SharedPlayerCompanionTab): String = when (tab) {
        SharedPlayerCompanionTab.Lyrics -> stringResource(Res.string.music_type_lyric)
        SharedPlayerCompanionTab.Transcript -> stringResource(Res.string.player_page_transcript)
        SharedPlayerCompanionTab.Comments -> stringResource(Res.string.player_page_comments)
        SharedPlayerCompanionTab.Bookmarks -> stringResource(Res.string.player_bookmarks)
        SharedPlayerCompanionTab.Queue -> stringResource(Res.string.player_queue)
        SharedPlayerCompanionTab.Speed -> stringResource(Res.string.player_speed_value, formatSpeedTag(state.speed))
        SharedPlayerCompanionTab.Sleep -> if (state.sleepTimer.active && !state.sleepTimer.atEpisodeEnd) {
            formatDockTime(state.sleepTimer.remainingMs ?: 0L)
        } else {
            stringResource(Res.string.player_sleep)
        }
    }

    val renderCompanionBody: @Composable (SharedPlayerCompanionTab, Modifier) -> Unit = { activeTab, bodyModifier ->
        when (activeTab) {
            SharedPlayerCompanionTab.Lyrics -> {
                Column(bodyModifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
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

                    when {
                        state.lyricsLoading -> {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp,
                                    color = scheme.primary,
                                )
                            }
                        }
                        state.lyrics.isEmpty() -> {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                            ) {
                                Text(
                                    text = stringResource(Res.string.music_lyric_empty),
                                    color = scheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.action_retry),
                                        neutral = true,
                                        onClick = onReloadLyrics,
                                    )
                                    if (songContent != null) {
                                        SharedSettingsPillButton(
                                            label = stringResource(Res.string.music_lyric_search),
                                            primary = true,
                                            onClick = { showLyricSearchDialog = true },
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            PlayerLyricsList(
                                state = state,
                                progressFlow = progressFlow,
                                showTranslations = showTranslations,
                                onSeekTo = onSeekTo,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            SharedPlayerCompanionTab.Transcript -> {
                if (episode != null) {
                    SharedLiveTranscriptPanel(
                        episode = episode,
                        progressFlow = progressFlow,
                        isPlaying = state.isPlaying,
                        graph = graph,
                        onSeekTo = onSeekTo,
                        onRequestTranscribe = { reset -> onRequestTranscribe?.invoke(reset) },
                        modifier = bodyModifier,
                    )
                }
            }

            SharedPlayerCompanionTab.Comments -> {
                when {
                    episode != null -> SharedEpisodeCommentsPanel(
                        trackId = episode.track.id,
                        graph = graph,
                        onOpenAccounts = { onDismiss(); onOpenAccounts() },
                        onShowMessage = onShowMessage,
                        modifier = bodyModifier,
                    )
                    songContent != null -> SharedMusicCommentsPanel(
                        song = songContent.item,
                        graph = graph,
                        onShowMessage = onShowMessage,
                        modifier = bodyModifier,
                    )
                }
            }

            SharedPlayerCompanionTab.Bookmarks -> {
                if (episode != null) {
                    SharedBookmarksPanel(
                        episode = episode,
                        getPositionMs = { progressFlow.value.positionMs },
                        canSeek = state.durationMs > 0L,
                        graph = graph,
                        onJumpToMs = onSeekTo,
                        modifier = bodyModifier,
                    )
                }
            }

            SharedPlayerCompanionTab.Queue -> {
                PlayerQueuePanel(
                    content = content,
                    episodeQueue = state.episodeQueue,
                    playMode = state.playMode,
                    onCyclePlayMode = onCyclePlayMode,
                    onSelectQueueIndex = onSelectQueueIndex,
                    onRemoveQueueIndex = onRemoveQueueIndex,
                    onMoveQueueItem = onMoveQueueItem,
                    onAddSongToSheet = { song -> addToSheetSongs = listOf(song) },
                    onRequestClearQueue = { confirmClearQueue = true },
                    onLoadMoreEpisodeQueue = onLoadMoreEpisodeQueue,
                    onJumpToEpisodePage = onJumpToEpisodePage,
                    onLocateCurrentEpisode = onLocateCurrentEpisode,
                    onCheckNewEpisodes = onCheckNewEpisodes,
                    modifier = bodyModifier,
                )
            }

            SharedPlayerCompanionTab.Speed -> {
                PlayerSpeedPanel(
                    speed = state.speed,
                    isAlbumScoped = !isSong,
                    onSetSpeed = onSetSpeed,
                    modifier = bodyModifier,
                )
            }

            SharedPlayerCompanionTab.Sleep -> {
                PlayerSleepPanel(
                    sleepTimer = state.sleepTimer,
                    isSong = isSong,
                    initialCustomMinutes = remember { graph.sleepTimerStore.minutes() },
                    onStartMinutes = { mins ->
                        graph.sleepTimerStore.setMinutes(mins)
                        onStartSleepMinutes(mins)
                    },
                    onExtendFiveMin = onExtendSleepFiveMin,
                    onStopAtItemEnd = onSleepEpisodeEnd,
                    onCancel = onCancelSleep,
                    modifier = bodyModifier,
                )
            }
        }
    }

    val stagePane: @Composable (Modifier) -> Unit = { paneModifier ->
        BoxWithConstraints(
            modifier = paneModifier.then(
                if (!spec.isDualStagePlayer) {
                    Modifier.pointerInput(onDismiss) {
                        var draggedY = 0f
                        detectVerticalDragGestures(
                            onDragStart = { draggedY = 0f },
                            onDragEnd = {
                                if (draggedY > 110f) onDismiss()
                                draggedY = 0f
                            },
                            onDragCancel = { draggedY = 0f },
                        ) { _, dragAmount ->
                            if (dragAmount > 0f) draggedY += dragAmount
                        }
                    }
                } else {
                    Modifier
                },
            ),
        ) {
            val coverSize = (minOf(maxWidth - 64.dp, maxHeight * 0.42f))
                .coerceIn(164.dp, if (spec.isDualStagePlayer) 264.dp else 256.dp)
            val tightVertical = maxHeight < 560.dp
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .xmVerticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = if (tightVertical) 6.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val coverShape = RoundedCornerShape(24.dp)
                SharedArtworkImage(
                    url = content.artworkUrl,
                    shape = coverShape,
                    fallbackIcon = if (isSong) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                    fallbackIconSize = 54.dp,
                    modifier = Modifier
                        .size(coverSize)
                        .graphicsLayer {
                            scaleX = coverScale
                            scaleY = coverScale
                        }
                        .xmShadow(XmShadowLevel.Hero, coverShape, darkOverride = isDark),
                )

                Spacer(Modifier.height(if (tightVertical) 14.dp else 20.dp))

                // PlayerMetaHeader (`ui.md` §5): Title + calm muted subtitle on left, trailing glass actions on right
                Row(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = content.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (content.subtitle.isNotBlank() && content.subtitle != content.title) {
                            val episodeAlbumId = episode?.album?.id
                            val canClickSub = !episodeAlbumId.isNullOrBlank() || canOpenMusicArtist
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 24.dp)
                                    .sharedQuietClickable(enabled = canClickSub) {
                                        if (!episodeAlbumId.isNullOrBlank()) {
                                            onDismiss()
                                            onOpenAlbum(episodeAlbumId)
                                        } else if (canOpenMusicArtist) {
                                            if (songArtists.size > 1) {
                                                showArtistPicker = true
                                            } else {
                                                navigateToMusicArtist(songArtists.first())
                                            }
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = content.subtitle,
                                    modifier = Modifier.weight(1f, fill = false),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (canClickSub) {
                                    Icon(
                                        imageVector = SharedIcons.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (songContent != null) {
                        val activeQuality = MusicQuality.fromKey(songContent.qualityKey) ?: graph.musicQuality.play.value
                        PlayerGlassPillButton(
                            label = sharedMusicQualityLabel(activeQuality),
                            onClick = { showQualityDialog = true },
                        )
                        PlayerGlassCircleButton(
                            icon = if (isCurrentSongLiked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(Res.string.music_like),
                            tint = if (isCurrentSongLiked) scheme.primary else scheme.onSurface,
                            onClick = onToggleSongLike,
                        )
                    }
                }

                // Single-line plain theme-colored live lyric / timed transcript preview (zero card/border, `ui.md` §5).
                // Smoothly expands/collapses as lyrics appear or when the dual-stage companion panel toggles.
                val companionShowingLiveText = spec.isDualStagePlayer && wideShowCompanion && (
                    (isSong && companionTab == SharedPlayerCompanionTab.Lyrics) ||
                        (!isSong && companionTab == SharedPlayerCompanionTab.Transcript)
                    )
                val showPreviewSlot = state.hasTimedLyrics && !companionShowingLiveText
                AnimatedVisibility(
                    visible = showPreviewSlot,
                    enter = if (animate) {
                        expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animate) {
                        shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                    } else {
                        fadeOut(snap())
                    },
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                ) {
                    PlayerLiveLyricPreview(
                        state = state,
                        progressFlow = progressFlow,
                        onOpen = {
                            openCompanion(
                                if (isSong) SharedPlayerCompanionTab.Lyrics else SharedPlayerCompanionTab.Transcript,
                            )
                        },
                    )
                }

                if (!isSong && state.errorCode != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.errorContainer,
                        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(listenErrorRes(state.errorCode)),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            if (authRecoverable) {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.account_manage),
                                    primary = true,
                                    onClick = { onDismiss(); onOpenAccounts() },
                                )
                            } else {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.action_retry),
                                    primary = true,
                                    onClick = onRetry,
                                )
                            }
                        }
                    }
                }

                // Audiobook direct 4-action row above progress (`ui.md` §5: Bookmarks, Download, Album Volume, More)
                if (episode != null) {
                    Spacer(Modifier.height(if (tightVertical) 8.dp else 12.dp))
                    Row(
                        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerStageIconAction(
                            icon = SharedIcons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(Res.string.player_bookmarks),
                            onClick = { openCompanion(SharedPlayerCompanionTab.Bookmarks) },
                        )
                        val dlIcon = when (currentDownloadState) {
                            DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
                            DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
                            else -> SharedIcons.Outlined.Download
                        }
                        PlayerStageIconAction(
                            icon = dlIcon,
                            contentDescription = stringResource(Res.string.player_download),
                            tint = if (currentDownloadState == DownloadState.Completed) scheme.primary else scheme.onSurfaceVariant,
                            onClick = {
                                scope.launch {
                                    when (currentDownloadState) {
                                        DownloadState.Running, DownloadState.Queued ->
                                            graph.downloads.pause(episode.track.id)
                                        DownloadState.Paused, DownloadState.Failed ->
                                            graph.downloads.resume(episode.track.id)
                                        DownloadState.Completed -> Unit
                                        null -> graph.downloads.enqueue(
                                            albumId = episode.album.id,
                                            albumTitle = episode.album.title,
                                            coverUrl = episode.artworkUrl,
                                            albumTotal = episode.queue.size,
                                            requests = listOf(DownloadRequest(episode.track, confirmedSeconds = null)),
                                        )
                                    }
                                }
                            },
                        )
                        PlayerStageIconAction(
                            icon = if (state.muted || state.volume <= 0.001f) SharedIcons.Outlined.VolumeOff else SharedIcons.Outlined.VolumeUp,
                            contentDescription = stringResource(Res.string.player_volume),
                            tint = if (state.muted) scheme.error else scheme.onSurfaceVariant,
                            onClick = { showVolumeDialog = true },
                        )
                        Box {
                            PlayerStageIconAction(
                                icon = SharedIcons.Outlined.MoreHoriz,
                                contentDescription = stringResource(Res.string.player_more),
                                onClick = { showMoreMenu = true },
                            )
                            AudiobookMoreMenu(
                                expanded = showMoreMenu,
                                episode = episode,
                                canGoToStart = state.durationMs > 0L && progressFlow.value.positionMs > 0L,
                                onDismissMenu = { showMoreMenu = false },
                                onOpenAlbum = {
                                    showMoreMenu = false
                                    onDismiss()
                                    onOpenAlbum(episode.album.id)
                                },
                                onOpenAnchor = episode.album.anchorUid?.takeIf { it.isNotBlank() && onOpenAnchor != null }?.let { uid ->
                                    {
                                        showMoreMenu = false
                                        onDismiss()
                                        onOpenAnchor?.invoke(uid)
                                    }
                                },
                                onOpenSkip = {
                                    showMoreMenu = false
                                    showSkipDialog = true
                                },
                                onGoToStart = {
                                    showMoreMenu = false
                                    onSeekTo(0L)
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (tightVertical) 8.dp else 12.dp))
                PlayerProgressSection(
                    fallbackDurationMs = state.durationMs,
                    progressFlow = progressFlow,
                    onSeekTo = onSeekTo,
                )

                Spacer(Modifier.height(if (tightVertical) 10.dp else 14.dp))

                // Main transport row (`ui.md` §5):
                // Audiobook: SeekGlyph(-15) · Prev · 68dp Play · Next · SeekGlyph(+15)
                // Music: PlayMode · Prev · 68dp Play · Next · Queue
                Row(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    if (isSong) {
                        val modeIcon = when (state.playMode) {
                            MusicPlayMode.Queue -> SharedIcons.Outlined.Repeat
                            MusicPlayMode.Shuffle -> SharedIcons.Outlined.Shuffle
                            MusicPlayMode.Single -> SharedIcons.Outlined.RepeatOne
                        }
                        val modeDesc = stringResource(
                            when (state.playMode) {
                                MusicPlayMode.Queue -> Res.string.music_mode_queue
                                MusicPlayMode.Shuffle -> Res.string.music_mode_shuffle
                                MusicPlayMode.Single -> Res.string.music_mode_single
                            },
                        )
                        PlayerStageIconAction(
                            icon = modeIcon,
                            contentDescription = modeDesc,
                            tint = scheme.onSurfaceVariant,
                            iconSize = 23.dp,
                            onClick = onCyclePlayMode,
                        )
                    } else {
                        val seekEnabled = state.durationMs > 0L
                        val backDesc = stringResource(Res.string.player_seek_back, PlaybackSkipSeconds)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .sharedPressable(
                                    enabled = seekEnabled,
                                    hoverShape = CircleShape,
                                    role = Role.Button,
                                    onClickLabel = backDesc,
                                    onClick = onSeekBack15s,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SharedSeekGlyph(
                                seconds = PlaybackSkipSeconds,
                                forward = false,
                                color = if (seekEnabled) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                            )
                        }
                    }

                    PlayerStageIconAction(
                        icon = SharedIcons.Filled.SkipPrevious,
                        contentDescription = stringResource(Res.string.music_previous),
                        enabled = state.canPrevious,
                        tint = if (state.canPrevious) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                        buttonSize = 48.dp,
                        iconSize = 30.dp,
                        onClick = onPrevious,
                    )

                    // 68dp primary play/pause/retry button with Floating elevation (`ui.md` §5)
                    val isFailed = state.phase == PlaybackPhase.Failed
                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        modifier = Modifier
                            .size(68.dp)
                            .xmShadow(XmShadowLevel.Floating, CircleShape, darkOverride = isDark)
                            .sharedPressable(onClick = if (isFailed) onRetry else onTogglePlay),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (state.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    color = scheme.onPrimary,
                                    strokeWidth = 2.5.dp,
                                )
                            } else {
                                val iconKey = when {
                                    isFailed -> 2
                                    state.isPlaying -> 1
                                    else -> 0
                                }
                                SharedXmSwap(target = iconKey) { key ->
                                    Icon(
                                        imageVector = when (key) {
                                            2 -> SharedIcons.Outlined.Refresh
                                            1 -> SharedIcons.Filled.Pause
                                            else -> SharedIcons.Filled.PlayArrow
                                        },
                                        contentDescription = stringResource(
                                            when (key) {
                                                2 -> Res.string.action_retry
                                                1 -> Res.string.action_pause
                                                else -> Res.string.action_play
                                            },
                                        ),
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                        }
                    }

                    PlayerStageIconAction(
                        icon = SharedIcons.Filled.SkipNext,
                        contentDescription = stringResource(Res.string.music_next),
                        enabled = state.canNext,
                        tint = if (state.canNext) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                        buttonSize = 48.dp,
                        iconSize = 30.dp,
                        onClick = onNext,
                    )

                    if (isSong) {
                        PlayerStageIconAction(
                            icon = SharedIcons.Outlined.QueueMusic,
                            contentDescription = stringResource(Res.string.player_queue),
                            tint = scheme.onSurfaceVariant,
                            iconSize = 24.dp,
                            onClick = { openCompanion(SharedPlayerCompanionTab.Queue) },
                        )
                    } else {
                        val seekEnabled = state.durationMs > 0L
                        val fwdDesc = stringResource(Res.string.player_seek_forward, PlaybackSkipSeconds)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .sharedPressable(
                                    enabled = seekEnabled,
                                    hoverShape = CircleShape,
                                    role = Role.Button,
                                    onClickLabel = fwdDesc,
                                    onClick = onSeekForward15s,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            SharedSeekGlyph(
                                seconds = PlaybackSkipSeconds,
                                forward = true,
                                color = if (seekEnabled) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                            )
                        }
                    }
                }

                val musicSourceLabel = if (songContent != null) {
                    when {
                        songContent.isCrossSource && !songContent.resolverName.isNullOrBlank() ->
                            stringResource(Res.string.music_cross_source_value, songContent.resolverName)
                        !songContent.resolverName.isNullOrBlank() ->
                            stringResource(Res.string.music_resolver_value, songContent.resolverName)
                        else ->
                            stringResource(Res.string.music_source_value, songCatalogName)
                    }
                } else ""

                // Live music resolver loading indicator & failure recovery (no permanent idle source pill; source switching stays in More menu).
                if (songContent != null) {
                    val isResolvingSong = state.phase == PlaybackPhase.Preparing || state.resolveProgress != null
                    val isFailedSong = state.phase == PlaybackPhase.Failed && !isResolvingSong
                    val showStatusSlot = isResolvingSong || isFailedSong
                    val pillBg = if (isDark) Color(0xCC1E2229) else Color(0xD8FFFFFF)
                    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else scheme.outlineVariant.copy(alpha = 0.45f)
                    AnimatedVisibility(
                        visible = showStatusSlot,
                        enter = if (animate) {
                            expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
                        } else {
                            fadeIn(snap())
                        },
                        exit = if (animate) {
                            shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                        } else {
                            fadeOut(snap())
                        },
                        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (tightVertical) 8.dp else 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isResolvingSong) {
                                val progress = state.resolveProgress
                                val resolvingText = when {
                                    progress == null -> stringResource(Res.string.music_resolving_generic)
                                    progress.isCrossSource && progress.sourceName.isNotBlank() ->
                                        stringResource(Res.string.music_resolving_cross_named, progress.sourceName)
                                    progress.isCrossSource -> stringResource(Res.string.music_resolving_cross)
                                    progress.sourceName.isNotBlank() ->
                                        stringResource(Res.string.music_resolving_source, progress.sourceName)
                                    else -> stringResource(Res.string.music_resolving_generic)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(pillBg)
                                        .border(0.6.dp, pillBorder, CircleShape)
                                        .sharedQuietClickable(role = Role.Button, onClick = { showSourceDialog = true })
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.6.dp,
                                        color = scheme.primary,
                                    )
                                    AnimatedContent(
                                        targetState = resolvingText,
                                        transitionSpec = {
                                            if (animate) {
                                                fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                                            } else {
                                                fadeIn(snap()) togetherWith fadeOut(snap())
                                            }
                                        },
                                        label = "playerResolvingText",
                                    ) { text ->
                                        Text(
                                            text = text,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            } else if (isFailedSong) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val errorRes = if (state.errorCode == "plugin_source" || state.errorCode == null) {
                                        Res.string.error_plugin_source
                                    } else {
                                        listenErrorRes(state.errorCode)
                                    }
                                    Text(
                                        text = stringResource(errorRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.error,
                                        textAlign = TextAlign.Center,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SharedSettingsPillButton(
                                            label = stringResource(Res.string.music_switch_source),
                                            primary = true,
                                            onClick = { showSourceDialog = true },
                                        )
                                        SharedSettingsPillButton(
                                            label = stringResource(Res.string.action_retry),
                                            neutral = true,
                                            onClick = onRetry,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (tightVertical) 10.dp else 14.dp))

                // Bottom Static Liquid Glass Tool Island (`ui.md` §5: Audiobook 3-slot; Music 3-4 slot)
                PlayerGlassToolIsland(modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
                    if (episode != null) {
                        PlayerIslandSlot(
                            icon = SharedIcons.Outlined.QueueMusic,
                            label = stringResource(Res.string.player_queue),
                            active = spec.isDualStagePlayer && wideShowCompanion && companionTab == SharedPlayerCompanionTab.Queue,
                            onClick = { openCompanion(SharedPlayerCompanionTab.Queue) },
                            modifier = Modifier.weight(1f),
                        )
                        val speedActive = abs(state.speed - 1f) >= 0.01f
                        PlayerIslandSlot(
                            label = stringResource(Res.string.player_speed_value, formatSpeedTag(state.speed)),
                            active = speedActive || showSpeedDialog,
                            tabular = true,
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                        val sleepLabel = if (state.sleepTimer.active && !state.sleepTimer.atEpisodeEnd) {
                            formatDockTime(state.sleepTimer.remainingMs ?: 0L)
                        } else {
                            stringResource(Res.string.player_sleep)
                        }
                        PlayerIslandSlot(
                            icon = if (state.sleepTimer.active) SharedIcons.Filled.Timer else SharedIcons.Outlined.Timer,
                            label = sleepLabel,
                            active = state.sleepTimer.active || showSleepDialog,
                            tabular = state.sleepTimer.active,
                            onClick = { showSleepDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    } else if (songContent != null) {
                        PlayerIslandSlot(
                            icon = SharedIcons.Outlined.PlaylistAdd,
                            label = stringResource(Res.string.music_add_to_sheet),
                            onClick = { addToSheetSongs = listOf(songContent.item) },
                            modifier = Modifier.weight(1f),
                        )
                        val dlIcon = when (currentDownloadState) {
                            DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
                            DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
                            else -> SharedIcons.Outlined.Download
                        }
                        PlayerIslandSlot(
                            icon = dlIcon,
                            label = stringResource(Res.string.player_download),
                            active = currentDownloadState == DownloadState.Completed,
                            onClick = {
                                scope.launch {
                                    when (currentDownloadState) {
                                        DownloadState.Running, DownloadState.Queued ->
                                            graph.downloads.pause(songContent.item.key)
                                        DownloadState.Paused, DownloadState.Failed ->
                                            graph.downloads.resume(songContent.item.key)
                                        DownloadState.Completed -> Unit
                                        null -> graph.downloads.enqueueSong(songContent.item)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (supportsMusicComments) {
                            PlayerIslandSlot(
                                icon = SharedIcons.Outlined.ChatBubbleOutline,
                                label = stringResource(Res.string.player_page_comments),
                                active = spec.isDualStagePlayer && wideShowCompanion && companionTab == SharedPlayerCompanionTab.Comments,
                                onClick = { openCompanion(SharedPlayerCompanionTab.Comments) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            PlayerIslandSlot(
                                icon = SharedIcons.Outlined.MoreHoriz,
                                label = stringResource(Res.string.player_more),
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            SharedMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                if (canOpenMusicArtist) {
                                    SharedMenuItem(
                                        text = stringResource(Res.string.music_view_artist),
                                        icon = SharedIcons.Outlined.Person,
                                        onClick = {
                                            showMoreMenu = false
                                            if (songArtists.size > 1) {
                                                showArtistPicker = true
                                            } else {
                                                navigateToMusicArtist(songArtists.first())
                                            }
                                        },
                                    )
                                }
                                if (canOpenMusicAlbum) {
                                    SharedMenuItem(
                                        text = stringResource(Res.string.music_view_album),
                                        icon = SharedIcons.Outlined.Album,
                                        onClick = {
                                            showMoreMenu = false
                                            navigateToMusicAlbum()
                                        },
                                    )
                                }
                                SharedMenuItem(
                                    text = stringResource(Res.string.music_quality),
                                    icon = SharedIcons.Outlined.GraphicEq,
                                    onClick = {
                                        showMoreMenu = false
                                        showQualityDialog = true
                                    },
                                )
                                SharedMenuItem(
                                    text = stringResource(Res.string.player_sleep),
                                    icon = if (state.sleepTimer.active) SharedIcons.Filled.Timer else SharedIcons.Outlined.Timer,
                                    onClick = {
                                        showMoreMenu = false
                                        openCompanion(SharedPlayerCompanionTab.Sleep)
                                    },
                                )
                                SharedMenuItem(
                                    text = stringResource(Res.string.player_speed),
                                    icon = SharedIcons.Outlined.Tune,
                                    onClick = {
                                        showMoreMenu = false
                                        openCompanion(SharedPlayerCompanionTab.Speed)
                                    },
                                )
                                SharedMenuItem(
                                    text = musicSourceLabel,
                                    icon = SharedIcons.Outlined.Link,
                                    onClick = {
                                        showMoreMenu = false
                                        showSourceDialog = true
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = scheme.background,
    ) {
        Box(Modifier.fillMaxSize()) {
            SharedDetailArtworkBackdrop(
                artworkUrl = content.artworkUrl,
                modifier = Modifier.fillMaxSize(),
            )
            Column(Modifier.fillMaxSize()) {
                // Top Player Bar: compact uses centered borderless ModeSwitch synced with HorizontalPager (`ui.md` §5);
                // wide uses clean minimize + focus-mode side panel toggle, respecting OS traffic lights / caption buttons.
                val topChromeInsets = LocalSharedTopChromeInsets.current
                val compactTopPad = if (!spec.isDualStagePlayer && topChromeInsets.trailingInset > 0.dp) {
                    topChromeInsets.topInset.coerceAtLeast(32.dp)
                } else {
                    topChromeInsets.topInset
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 14.dp + topChromeInsets.leadingInset,
                            end = 14.dp + if (spec.isDualStagePlayer) topChromeInsets.trailingInset else 0.dp,
                            top = 10.dp + compactTopPad,
                            bottom = 10.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.player_minimize),
                        onClick = onDismiss,
                    )
                    if (!spec.isDualStagePlayer) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            val activeCompactPage = compactPages.getOrElse(compactPagerState.currentPage) { CompactPlayerPage.Playing }
                            SharedModeSwitch(
                                items = compactPages,
                                selected = activeCompactPage,
                                label = { page ->
                                    when (page) {
                                        CompactPlayerPage.Playing -> stringResource(Res.string.player_page_playing)
                                        CompactPlayerPage.Secondary -> stringResource(
                                            if (isSong) Res.string.music_type_lyric else Res.string.player_page_transcript,
                                        )
                                        CompactPlayerPage.Comments -> stringResource(Res.string.player_page_comments)
                                    }
                                },
                                onSelect = { page ->
                                    val idx = compactPages.indexOf(page).coerceAtLeast(0)
                                    scope.launch { compactPagerState.animateScrollToPage(idx) }
                                },
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                            )
                        }
                        // Symmetric trailing slot: quick lyric search on Lyrics page, else balanced spacer
                        if (isSong && compactPagerState.currentPage == 1) {
                            SharedTopGlassIconButton(
                                icon = SharedIcons.Outlined.Search,
                                contentDescription = stringResource(Res.string.music_lyric_search),
                                onClick = { showLyricSearchDialog = true },
                            )
                        } else {
                            Spacer(Modifier.size(40.dp))
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                        SharedTopGlassIconButton(
                            icon = if (wideShowCompanion) SharedIcons.Outlined.LeftPanelClose else SharedIcons.Outlined.LeftPanelOpen,
                            contentDescription = stringResource(Res.string.player_companion_toggle),
                            onClick = { wideShowCompanion = !wideShowCompanion },
                        )
                    }
                }

                if (spec.isDualStagePlayer) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val companionWidth = (maxWidth * 0.55f).coerceAtLeast(360.dp).coerceAtMost(maxWidth * 0.62f)
                        Row(Modifier.fillMaxSize()) {
                            stagePane(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            AnimatedVisibility(
                                visible = wideShowCompanion,
                                enter = if (animate) {
                                    expandHorizontally(motion.defaultSpatialSpec(), expandFrom = Alignment.Start) +
                                        slideInHorizontally(motion.defaultSpatialSpec()) { it / 8 } +
                                        fadeIn(motion.fastEffectsSpec())
                                } else {
                                    fadeIn(snap())
                                },
                                exit = if (animate) {
                                    shrinkHorizontally(motion.defaultSpatialSpec(), shrinkTowards = Alignment.Start) +
                                        slideOutHorizontally(motion.defaultSpatialSpec()) { it / 8 } +
                                        fadeOut(motion.fastEffectsSpec())
                                } else {
                                    fadeOut(snap())
                                },
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                val selectedWideIdx = wideTabs.indexOf(companionTab).coerceAtLeast(0)
                                val wideTabLabels = wideTabs.map { companionTabLabel(it) }
                                val isOled = isDark && scheme.background == Color.Black
                                val companionShape = RoundedCornerShape(26.dp)
                                val glassFill = remember(isDark, isOled) {
                                    when {
                                        isOled -> Brush.verticalGradient(listOf(Color(0xE013161C), Color(0xD40D0F14)))
                                        isDark -> Brush.verticalGradient(listOf(Color(0xE01D2129), Color(0xD4161A21)))
                                        else -> Brush.verticalGradient(listOf(Color(0xEBFFFFFF), Color(0xDCF6F8FB)))
                                    }
                                }
                                val edgeBrush = remember(isDark, scheme.outlineVariant) {
                                    if (isDark) {
                                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f)))
                                    } else {
                                        Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.40f)))
                                    }
                                }
                                val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)
                                Box(
                                    modifier = Modifier
                                        .width(companionWidth)
                                        .fillMaxHeight()
                                        .padding(top = 4.dp, end = 20.dp, bottom = 18.dp, start = 6.dp)
                                        .xmShadow(XmShadowLevel.Floating, companionShape, darkOverride = isDark)
                                        .clip(companionShape)
                                        .background(glassFill)
                                        .border(0.6.dp, edgeBrush, companionShape)
                                        .drawWithContent {
                                            drawContent()
                                            val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
                                            drawLine(
                                                color = topRim,
                                                start = Offset(inset, 0.75.dp.toPx()),
                                                end = Offset(size.width - inset, 0.75.dp.toPx()),
                                                strokeWidth = 1.dp.toPx(),
                                            )
                                        },
                                ) {
                                    Column(Modifier.fillMaxSize()) {
                                        PlayerCompanionTabBar(
                                            labels = wideTabLabels,
                                            selected = selectedWideIdx,
                                            onSelect = { idx ->
                                                wideTabs.getOrNull(idx)?.let { companionTab = it }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
                                        )
                                        renderCompanionBody(companionTab, Modifier.weight(1f).fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }
                } else {
                    HorizontalPager(
                        state = compactPagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) { pageIdx ->
                        when (compactPages.getOrElse(pageIdx) { CompactPlayerPage.Playing }) {
                            CompactPlayerPage.Playing -> stagePane(Modifier.fillMaxSize())
                            CompactPlayerPage.Secondary -> Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = palette.cardSurface.copy(alpha = 0.90f),
                                border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                renderCompanionBody(
                                    if (isSong) SharedPlayerCompanionTab.Lyrics else SharedPlayerCompanionTab.Transcript,
                                    Modifier.fillMaxSize(),
                                )
                            }
                            CompactPlayerPage.Comments -> Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = palette.cardSurface.copy(alpha = 0.90f),
                                border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                renderCompanionBody(SharedPlayerCompanionTab.Comments, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }

    // Compact modal dialog for Queue / Speed / Sleep / Bookmarks
    val activeCompactModal = compactModalTab
    if (!spec.isDualStagePlayer && activeCompactModal != null) {
        XmAlertDialog(
            onDismissRequest = { compactModalTab = null },
            title = null,
            text = {
                Box(Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 460.dp)) {
                    renderCompanionBody(activeCompactModal, Modifier.fillMaxSize())
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { compactModalTab = null },
                )
            },
        )
    }

    if (showSpeedDialog) {
        SharedSpeedDialog(
            speed = state.speed,
            isAlbumScoped = !isSong,
            onSetSpeed = onSetSpeed,
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showSleepDialog) {
        SharedSleepDialog(
            sleepTimer = state.sleepTimer,
            isSong = isSong,
            initialCustomMinutes = remember { graph.sleepTimerStore.minutes() },
            onStartMinutes = { mins ->
                graph.sleepTimerStore.setMinutes(mins)
                onStartSleepMinutes(mins)
            },
            onExtendFiveMin = onExtendSleepFiveMin,
            onStopAtItemEnd = onSleepEpisodeEnd,
            onCancel = onCancelSleep,
            onDismiss = { showSleepDialog = false },
        )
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

    if (showVolumeDialog && episode != null) {
        SharedVolumeDialog(
            volume = state.volume,
            muted = state.muted,
            isAlbumScoped = true,
            onSetVolume = onSetVolume,
            onSetMuted = onSetMuted,
            onDismiss = { showVolumeDialog = false },
        )
    }

    val pendingSheetSongs = addToSheetSongs
    if (pendingSheetSongs != null) {
        SharedAddToSheetDialog(
            songs = pendingSheetSongs,
            graph = graph,
            onShowMessage = onShowMessage,
            onDismiss = { addToSheetSongs = null },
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

    if (showArtistPicker && songArtists.size > 1) {
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.music_view_artist),
            options = songArtists.map { name -> SharedChoiceOption(value = name, label = name) },
            selected = "",
            onSelect = { name ->
                showArtistPicker = false
                navigateToMusicArtist(name)
            },
            onDismiss = { showArtistPicker = false },
        )
    }

    if (showSourceDialog && songContent != null) {
        val activeResolver = when {
            songContent.isCrossSource -> ResolverConfig.RouteCrossSource
            !songContent.resolverPlatform.isNullOrBlank() -> songContent.resolverPlatform
            else -> ResolverConfig.RouteOwn
        }
        SharedMusicSourceResolverDialog(
            catalogName = songCatalogName,
            activeResolver = activeResolver,
            resolvers = availableSongResolvers,
            canCrossSource = canSongCrossSource,
            trace = state.resolveTrace,
            onSelect = if (onSwitchSongResolver != null) {
                { chosen ->
                    showSourceDialog = false
                    onSwitchSongResolver(chosen) { ok ->
                        scope.launch {
                            onShowMessage?.invoke(
                                getString(if (ok) Res.string.music_resolver_switched else Res.string.music_resolver_failed),
                            )
                        }
                    }
                }
            } else null,
            onDismiss = { showSourceDialog = false },
        )
    }

    if (confirmClearQueue) {
        XmAlertDialog(
            onDismissRequest = { confirmClearQueue = false },
            title = { Text(stringResource(Res.string.music_queue_clear_title)) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.music_queue_clear),
                    danger = true,
                    onClick = {
                        confirmClearQueue = false
                        onClearQueue()
                        onDismiss()
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { confirmClearQueue = false },
                )
            },
        )
    }
}

@Composable
private fun AudiobookMoreMenu(
    expanded: Boolean,
    episode: SharedPlaybackContent.Episode,
    canGoToStart: Boolean,
    onDismissMenu: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenAnchor: (() -> Unit)?,
    onOpenSkip: () -> Unit,
    onGoToStart: () -> Unit,
) {
    SharedMenu(expanded = expanded, onDismissRequest = onDismissMenu) {
        SharedMenuItem(
            text = stringResource(Res.string.player_view_album),
            icon = SharedIcons.Outlined.Album,
            onClick = onOpenAlbum,
        )
        if (onOpenAnchor != null) {
            SharedMenuItem(
                text = stringResource(Res.string.player_view_anchor),
                icon = SharedIcons.Outlined.Person,
                onClick = onOpenAnchor,
            )
        }
        SharedMenuItem(
            text = stringResource(Res.string.player_skip_title),
            icon = SharedIcons.Outlined.ContentCut,
            onClick = onOpenSkip,
        )
        SharedMenuItem(
            text = stringResource(Res.string.player_go_to_start),
            icon = SharedIcons.Filled.Replay,
            enabled = canGoToStart,
            onClick = onGoToStart,
        )
    }
}

/** Static Liquid Glass pill container for bottom player tool islands (`ui.md` §2.2 & §5). */
@Composable
internal fun PlayerGlassToolIsland(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val shape = CircleShape
    val container = if (isDark) Color(0xCC1E2229) else Color(0xD8FFFFFF)
    val border = if (isDark) Color.White.copy(alpha = 0.14f) else scheme.outlineVariant.copy(alpha = 0.45f)
    val topRim = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.96f)
    Row(
        modifier = modifier
            .height(50.dp)
            .xmShadow(XmShadowLevel.Floating, shape, darkOverride = isDark)
            .clip(shape)
            .background(container)
            .border(0.5.dp, border, shape)
            .drawWithContent {
                drawContent()
                val inset = 20.dp.toPx().coerceAtMost(size.width / 4f)
                drawLine(
                    color = topRim,
                    start = Offset(inset, 0.75.dp.toPx()),
                    end = Offset(size.width - inset, 0.75.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}

@Composable
internal fun PlayerIslandSlot(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    active: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    accentOverride: Color? = null,
    tabular: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val accent = accentOverride ?: scheme.primary
    val activeBg = accent
        .copy(alpha = if (isDark) 0.22f else 0.12f)
        .compositeOver(if (isDark) Color(0xFF1E2229) else Color.White)
    val bg = animateSharedColor(
        if (active && enabled) activeBg else activeBg.copy(alpha = 0f),
        label = "playerIslandBg",
    )
    val fg = animateSharedColor(
        when {
            !enabled -> scheme.onSurface.copy(alpha = 0.36f)
            danger -> scheme.error
            active -> accent
            else -> scheme.onSurfaceVariant
        },
        label = "playerIslandFg",
    )
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .background(bg)
            .sharedPressable(enabled = enabled, hoverShape = CircleShape, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            style = if (tabular) MaterialTheme.typography.labelMedium.sharedTabular() else MaterialTheme.typography.labelMedium,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlayerGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val bg = if (isDark) Color(0xB820242C) else Color(0xCCFFFFFF)
    val border = if (isDark) Color.White.copy(alpha = 0.14f) else scheme.outlineVariant.copy(alpha = 0.45f)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.5.dp, border, CircleShape)
            .sharedPressable(hoverShape = CircleShape, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PlayerGlassPillButton(
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val bg = if (isDark) Color(0xB820242C) else Color(0xCCFFFFFF)
    val border = if (isDark) Color.White.copy(alpha = 0.14f) else scheme.outlineVariant.copy(alpha = 0.45f)
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.5.dp, border, CircleShape)
            .sharedPressable(hoverShape = CircleShape, role = Role.Button, onClickLabel = label, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
internal fun PlayerStageIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    buttonSize: Dp = 42.dp,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .sharedPressable(
                enabled = enabled,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Circular arc-arrow + real seconds glyph synced 1:1 with Android `PlayerScreen.SeekGlyph` (`ui.md` §3). */
@Composable
private fun SharedSeekGlyph(
    seconds: Int,
    forward: Boolean,
    color: Color,
) {
    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val mirror = if (forward) -1f else 1f
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.width * 0.36f
            fun ring(deg: Float): Offset {
                val rad = deg.toDouble() * PI / 180.0
                return Offset(cx + mirror * radius * cos(rad).toFloat(), cy + radius * sin(rad).toFloat())
            }
            val startDeg = 150f
            val sweepDeg = -300f
            val steps = 48
            val arc = Path()
            for (i in 0..steps) {
                val p = ring(startDeg + sweepDeg * i / steps)
                if (i == 0) arc.moveTo(p.x, p.y) else arc.lineTo(p.x, p.y)
            }
            drawPath(arc, color, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val endRad = (startDeg + sweepDeg).toDouble() * PI / 180.0
            val tip = ring(startDeg + sweepDeg)
            val dir = Offset(mirror * sin(endRad).toFloat(), -cos(endRad).toFloat())
            val across = Offset(-dir.y, dir.x)
            val length = 4.dp.toPx()
            val half = 3.dp.toPx()
            val head = Path().apply {
                moveTo(tip.x + dir.x * length, tip.y + dir.y * length)
                lineTo(tip.x + across.x * half, tip.y + across.y * half)
                lineTo(tip.x - across.x * half, tip.y - across.y * half)
                close()
            }
            drawPath(head, color)
        }
        Text(
            text = seconds.toString(), // ui-text: data
            modifier = Modifier.clearAndSetSemantics {},
            color = color,
            style = MaterialTheme.typography.labelMedium.sharedTabular(),
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Global Liquid Glass sliding pill tab bar for the wide fullscreen player companion panel:
 * translucent capsule track with spring-animated raised glass thumb, matching `SharedSlidingSegments`
 * and `SharedRailSlidingThumb` with zero Material ripple.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlayerCompanionTabBar(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (labels.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val isOled = isDark && scheme.background == Color.Black
    val trackColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.048f)
    val trackBorder = if (isDark) Color.White.copy(alpha = 0.08f) else scheme.outlineVariant.copy(alpha = 0.22f)
    val thumbFill = remember(isDark, isOled) {
        when {
            isOled -> Brush.verticalGradient(listOf(Color(0xFF232833), Color(0xFF1A1E27)))
            isDark -> Brush.verticalGradient(listOf(Color(0xFF2C3240), Color(0xFF222732)))
            else -> Brush.verticalGradient(listOf(Color.White, Color(0xFFFBFBFD)))
        }
    }
    val thumbBorder = remember(isDark, scheme.outlineVariant) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)))
        } else {
            Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.42f)))
        }
    }
    val thumbTopRim = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White
    val tabHeight = with(LocalDensity.current) {
        maxOf(36.dp, MaterialTheme.typography.labelLarge.lineHeight.toDp() + 12.dp)
    }
    val spec = if (rememberPlatformAnimationsEnabled()) {
        MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    } else {
        snap()
    }
    val safeSelected = selected.coerceIn(0, labels.lastIndex)
    val thumbX by animateFloatAsState(safeSelected.toFloat(), spec, label = "playerCompanionTabX")

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(trackColor)
            .border(0.5.dp, trackBorder, CircleShape)
            .padding(4.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val slotWidth = maxWidth / labels.size
            Box(
                modifier = Modifier
                    .offset { IntOffset((slotWidth.toPx() * thumbX).roundToInt(), 0) }
                    .width(slotWidth)
                    .height(tabHeight)
                    .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = isDark)
                    .clip(CircleShape)
                    .background(thumbFill)
                    .border(0.55.dp, thumbBorder, CircleShape)
                    .drawWithContent {
                        drawContent()
                        val inset = 14.dp.toPx().coerceAtMost(size.width / 4f)
                        drawLine(
                            color = thumbTopRim,
                            start = Offset(inset, 0.75.dp.toPx()),
                            end = Offset(size.width - inset, 0.75.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
            )
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                labels.forEachIndexed { index, label ->
                    val fraction = (1f - abs(thumbX - index)).coerceIn(0f, 1f)
                    val active = index == safeSelected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(tabHeight)
                            .sharedQuietSelectable(
                                selected = active,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.sharedTabular(),
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = lerp(scheme.onSurfaceVariant, scheme.onSurface, fraction),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Floating speed tuner dialog (`ui.md` §6.2) shared by fullscreen players and wide playback dock. */
@Composable
fun SharedSpeedDialog(
    speed: Float,
    isAlbumScoped: Boolean,
    onSetSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
    narration: Boolean = false,
) {
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            PlayerSpeedPanel(
                speed = speed,
                isAlbumScoped = isAlbumScoped && !narration,
                narration = narration,
                onSetSpeed = onSetSpeed,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}

/** Floating sleep timer dialog (`ui.md` §6.2) shared by fullscreen players and wide playback dock. */
@Composable
fun SharedSleepDialog(
    sleepTimer: io.github.marckuku.listentime.core.media.SleepTimerState,
    isSong: Boolean,
    initialCustomMinutes: Int,
    onStartMinutes: (Int) -> Unit,
    onExtendFiveMin: () -> Unit,
    onStopAtItemEnd: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    isNarration: Boolean = false,
) {
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            PlayerSleepPanel(
                sleepTimer = sleepTimer,
                isSong = isSong,
                isNarration = isNarration,
                initialCustomMinutes = initialCustomMinutes,
                onStartMinutes = { mins ->
                    onStartMinutes(mins)
                    onDismiss()
                },
                onExtendFiveMin = onExtendFiveMin,
                onStopAtItemEnd = {
                    onStopAtItemEnd()
                    onDismiss()
                },
                onCancel = onCancel,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}

/** 1:1 Speed tuner panel (`ui.md` §6.2 & `PlayerSpeedSheet.kt`): integer hundredths, 34sp tabular readout, 0.5–2× ticks, 2×3 presets. */
@Composable
private fun PlayerSpeedPanel(
    speed: Float,
    isAlbumScoped: Boolean,
    onSetSpeed: (Float) -> Unit,
    modifier: Modifier = Modifier,
    narration: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val stepHundredths = if (narration) 10 else 5
    val stepLabel = if (narration) "0.1" else "0.05"
    val presets = if (narration) listOf(80, 100, 120, 150, 180, 200) else listOf(80, 100, 120, 125, 150, 200)
    val hundredths = (speed * 100f).roundToInt().coerceIn(50, 300)
    fun commitHundredths(next: Int) {
        onSetSpeed(next.coerceIn(50, 300) / 100f)
    }

    Column(
        modifier = modifier
            .xmVerticalScroll(rememberScrollState(), contentEndPadding = 8.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(if (narration) Res.string.book_tts_speed else Res.string.player_speed),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (isAlbumScoped && !narration) {
                Surface(
                    shape = CircleShape,
                    color = palette.softSurface,
                ) {
                    Text(
                        text = stringResource(Res.string.player_speed_scope_tag),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (hundredths != 100) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.player_speed_reset),
                    neutral = true,
                    trailingIcon = SharedIcons.Outlined.RestartAlt,
                    onClick = { commitHundredths(100) },
                )
            }
        }

        // Raised inner tuner card (`ui.md` §6.2)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.raisedSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TactileStepPill(
                        label = stringResource(Res.string.player_speed_step_down, stepLabel),
                        contentDescription = stringResource(Res.string.player_speed_decrease),
                        enabled = hundredths > 50,
                        onClick = { commitHundredths(hundredths - stepHundredths) },
                    )
                    Text(
                        text = stringResource(Res.string.player_speed_value, formatSpeedTag(hundredths / 100f)),
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        style = MaterialTheme.typography.headlineLarge.sharedTabular(),
                    )
                    TactileStepPill(
                        label = stringResource(Res.string.player_speed_step_up, stepLabel),
                        contentDescription = stringResource(Res.string.player_speed_increase),
                        enabled = hundredths < 300,
                        onClick = { commitHundredths(hundredths + stepHundredths) },
                    )
                }

                SharedThinSlider(
                    value = (hundredths.coerceIn(50, 200)) / 100f,
                    valueRange = 0.5f..2.0f,
                    steps = if (narration) 14 else 29,
                    onValueChange = { raw ->
                        val div = if (narration) 10f else 20f
                        val snapped = ((raw * div).roundToInt() * stepHundredths).coerceIn(50, 200)
                        commitHundredths(snapped)
                    },
                    label = stringResource(if (narration) Res.string.book_tts_speed else Res.string.player_speed),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("0.5×", "1.0×", "1.5×", "2.0×").forEach { tick ->
                        Text(
                            text = tick, // ui-text: data
                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 2×3 preset grid (`ui.md` §6.2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { preset ->
                        val selected = hundredths == preset
                        val bg = animateSharedColor(
                            if (selected) scheme.primaryContainer else palette.raisedSurface,
                            label = "speedPresetBg",
                        )
                        val fg = animateSharedColor(
                            if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                            label = "speedPresetFg",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(bg)
                                .sharedPressable(
                                    hoverShape = RoundedCornerShape(15.dp),
                                    role = Role.RadioButton,
                                    onClick = { commitHundredths(preset) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.player_speed_value, formatSpeedTag(preset / 100f)),
                                style = MaterialTheme.typography.labelLarge.sharedTabular(),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 1:1 Sleep timer panel (`ui.md` §6.2 & `PlayerSleepSheet.kt`): active banner, 2×3 cards, 1–120 min custom bar. */
@Composable
private fun PlayerSleepPanel(
    sleepTimer: io.github.marckuku.listentime.core.media.SleepTimerState,
    isSong: Boolean,
    initialCustomMinutes: Int,
    onStartMinutes: (Int) -> Unit,
    onExtendFiveMin: () -> Unit,
    onStopAtItemEnd: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isNarration: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    var customMinutes by rememberSaveable { mutableIntStateOf(initialCustomMinutes.coerceIn(1, 120)) }

    Column(
        modifier = modifier
            .xmVerticalScroll(rememberScrollState(), contentEndPadding = 8.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.player_sleep),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        if (sleepTimer.active) {
            val bannerBg = scheme.primaryContainer.copy(alpha = 0.55f).compositeOver(palette.cardSurface)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bannerBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        SharedIcons.Filled.Timer,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val statusLabel = if (sleepTimer.atEpisodeEnd) {
                            stringResource(
                                when {
                                    isNarration -> Res.string.narration_chapter_end
                                    isSong -> Res.string.music_sleep_status_song_end
                                    else -> Res.string.player_sleep_status_episode_end
                                },
                            )
                        } else {
                            stringResource(
                                Res.string.player_sleep_remaining,
                                formatDockTime(sleepTimer.remainingMs ?: 0L),
                            )
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.player_sleep_auto_pause),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    if (!sleepTimer.atEpisodeEnd) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.player_sleep_add_five),
                            neutral = true,
                            onClick = onExtendFiveMin,
                        )
                    }
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.player_sleep_off_short),
                        danger = true,
                        onClick = onCancel,
                    )
                }
            }
        }

        // 2×3 preset cards (`ui.md` §6.2)
        val presets = listOf(15, 30, 45, 60, 90)
        val unitLabel = stringResource(Res.string.player_sleep_unit_minutes)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.take(3).forEach { mins ->
                    SleepPresetCard(
                        number = mins.toString(),
                        unit = unitLabel,
                        onClick = { onStartMinutes(mins) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.drop(3).forEach { mins ->
                    SleepPresetCard(
                        number = mins.toString(),
                        unit = unitLabel,
                        onClick = { onStartMinutes(mins) },
                        modifier = Modifier.weight(1f),
                    )
                }
                val endSelected = sleepTimer.active && sleepTimer.atEpisodeEnd
                val endBg = animateSharedColor(
                    if (endSelected) scheme.primaryContainer else palette.raisedSurface,
                    label = "sleepEndBg",
                )
                val endFg = animateSharedColor(
                    if (endSelected) scheme.onPrimaryContainer else scheme.onSurface,
                    label = "sleepEndFg",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 66.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(endBg)
                        .sharedPressable(
                            hoverShape = RoundedCornerShape(16.dp),
                            role = Role.Button,
                            onClick = onStopAtItemEnd,
                        )
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(SharedIcons.Outlined.Bedtime, contentDescription = null, tint = endFg, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(
                            when {
                                isNarration -> Res.string.book_tts_sleep_chapter
                                isSong -> Res.string.music_sleep_song_end
                                else -> Res.string.player_sleep_preset_episode_end
                            },
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = endFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Custom 1–120 min stepper + Start bar (`ui.md` §6.2)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.raisedSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.player_sleep_custom),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                TactileIconStepButton(
                    icon = SharedIcons.Filled.Remove,
                    contentDescription = stringResource(Res.string.player_sleep_custom_decrease),
                    enabled = customMinutes > 1,
                    onClick = { customMinutes = (customMinutes - 5).coerceAtLeast(1) },
                )
                Text(
                    text = "$customMinutes $unitLabel", // ui-text: data
                    style = MaterialTheme.typography.labelLarge.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    modifier = Modifier.widthIn(min = 52.dp),
                    textAlign = TextAlign.Center,
                )
                TactileIconStepButton(
                    icon = SharedIcons.Outlined.Add,
                    contentDescription = stringResource(Res.string.player_sleep_custom_increase),
                    enabled = customMinutes < 120,
                    onClick = { customMinutes = (customMinutes + 5).coerceAtMost(120) },
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.player_sleep_start_short),
                    primary = true,
                    onClick = { onStartMinutes(customMinutes) },
                )
            }
        }
    }
}

@Composable
private fun SleepPresetCard(
    number: String,
    unit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.raisedSurface)
            .sharedPressable(hoverShape = RoundedCornerShape(16.dp), role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = number, // ui-text: data
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge.sharedTabular(),
            color = scheme.onSurface,
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TactileStepPill(
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(CircleShape)
            .background(palette.softSurface)
            .sharedPressable(
                enabled = enabled,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .heightIn(min = 36.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.sharedTabular(),
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
        )
    }
}

@Composable
private fun TactileIconStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    Box(
        modifier = Modifier
            .size(32.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .background(palette.softSurface)
            .sharedPressable(
                enabled = enabled,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = scheme.onSurface, modifier = Modifier.size(16.dp))
    }
}

/** 1:1 Audiobook & Music Queue panel (`ui.md` §6.2): opens directly at current item, separates album vs song queues, supports 200-episode album paging. */
@Composable
private fun PlayerQueuePanel(
    content: SharedPlaybackContent,
    episodeQueue: PlaybackQueueState,
    playMode: MusicPlayMode,
    onCyclePlayMode: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onAddSongToSheet: (MusicItem) -> Unit,
    onRequestClearQueue: () -> Unit,
    onLoadMoreEpisodeQueue: ((forward: Boolean) -> Unit)? = null,
    onJumpToEpisodePage: ((page: Int) -> Unit)? = null,
    onLocateCurrentEpisode: (() -> Unit)? = null,
    onCheckNewEpisodes: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val queueSize = when (content) {
        is SharedPlaybackContent.Episode -> content.queue.size
        is SharedPlaybackContent.Song -> content.queue.size
    }
    val totalEpisodeCount = if (content is SharedPlaybackContent.Episode) {
        episodeQueue.totalEpisodes.takeIf { it > 0 } ?: queueSize
    } else {
        queueSize
    }
    val currentIdx = when (content) {
        is SharedPlaybackContent.Episode -> content.queue.indexOfFirst { it.id == content.track.id }
        is SharedPlaybackContent.Song -> content.index
    }
    val queueListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (currentIdx - 1).coerceAtLeast(0),
    )

    // When an audiobook queue hydrates asynchronously from 1 track -> full 200-episode album page, center on the playing episode once.
    // Guard edge paging until initial scroll-to-current settles so opening page 2+ never eagerly pulls page 1.
    val activeEpisodeId = (content as? SharedPlaybackContent.Episode)?.track?.id
    var lastScrolledEpisodeId by remember { mutableStateOf<String?>(null) }
    var episodePagingArmed by remember(activeEpisodeId) { mutableStateOf(queueSize > 1) }
    var userScrolledQueue by remember(episodeQueue.firstPage, episodeQueue.lastPage) { mutableStateOf(false) }
    var pendingLocate by remember { mutableStateOf(false) }
    var prevPageSpan by remember { mutableStateOf(episodeQueue.firstPage to episodeQueue.lastPage) }

    LaunchedEffect(queueListState.isScrollInProgress) {
        if (queueListState.isScrollInProgress) userScrolledQueue = true
    }

    LaunchedEffect(activeEpisodeId, queueSize, currentIdx) {
        if (activeEpisodeId != null && queueSize > 1 && currentIdx >= 0 && lastScrolledEpisodeId != activeEpisodeId) {
            lastScrolledEpisodeId = activeEpisodeId
            queueListState.scrollToItem((currentIdx - 2).coerceAtLeast(0))
            episodePagingArmed = true
        }
    }

    LaunchedEffect(pendingLocate, currentIdx, episodeQueue.firstPage, episodeQueue.lastPage) {
        if (pendingLocate && currentIdx >= 0) {
            pendingLocate = false
            queueListState.scrollToItem((currentIdx - 1).coerceAtLeast(0))
        }
    }

    // When the user jumps directly to a disjoint 200-episode range chip, start cleanly at the top of that page.
    LaunchedEffect(episodeQueue.firstPage, episodeQueue.lastPage) {
        val (prevFirst, prevLast) = prevPageSpan
        val curFirst = episodeQueue.firstPage
        val curLast = episodeQueue.lastPage
        prevPageSpan = curFirst to curLast
        if (prevFirst > 0 && curFirst > 0 && (curFirst > prevLast || curLast < prevFirst) && !pendingLocate) {
            queueListState.scrollToItem(0)
        }
    }

    if (content is SharedPlaybackContent.Episode && onLoadMoreEpisodeQueue != null) {
        val latestQueue by rememberUpdatedState(episodeQueue)
        val nearBottom by remember(content.queue.size) {
            derivedStateOf {
                val total = queueListState.layoutInfo.totalItemsCount
                val last = queueListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                total > 0 && last >= total - 5
            }
        }
        val nearTop by remember(content.queue.size) {
            derivedStateOf { queueListState.firstVisibleItemIndex <= 3 }
        }
        LaunchedEffect(episodePagingArmed, nearBottom, episodeQueue.reachedEnd, episodeQueue.pagingErrorCode, content.queue.size) {
            if (episodePagingArmed && nearBottom && latestQueue.items.isNotEmpty() && !latestQueue.reachedEnd && latestQueue.pagingErrorCode == null) {
                onLoadMoreEpisodeQueue(true)
            }
        }
        LaunchedEffect(episodePagingArmed, userScrolledQueue, nearTop, episodeQueue.hasEarlier, episodeQueue.pagingErrorCode, content.queue.size) {
            if (episodePagingArmed && userScrolledQueue && nearTop && latestQueue.hasEarlier && latestQueue.pagingErrorCode == null) {
                onLoadMoreEpisodeQueue(false)
            }
        }
    }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (content is SharedPlaybackContent.Song) {
                val modeIcon = when (playMode) {
                    MusicPlayMode.Queue -> SharedIcons.Outlined.Repeat
                    MusicPlayMode.Shuffle -> SharedIcons.Outlined.Shuffle
                    MusicPlayMode.Single -> SharedIcons.Outlined.RepeatOne
                }
                val modeLabel = stringResource(
                    when (playMode) {
                        MusicPlayMode.Queue -> Res.string.music_mode_queue
                        MusicPlayMode.Shuffle -> Res.string.music_mode_shuffle
                        MusicPlayMode.Single -> Res.string.music_mode_single
                    },
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .sharedPressable(hoverShape = CircleShape, role = Role.Button, onClick = onCyclePlayMode)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(modeIcon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = pluralStringResource(Res.plurals.music_song_count, queueSize, queueSize),
                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(
                    text = stringResource(Res.string.player_queue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = totalEpisodeCount.toString(), // ui-text: data
                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }

            val locateEnabled = currentIdx >= 0 || (content is SharedPlaybackContent.Episode && onLocateCurrentEpisode != null)
            PlayerStageIconAction(
                icon = SharedIcons.Outlined.MyLocation,
                contentDescription = stringResource(Res.string.player_queue_locate),
                enabled = locateEnabled,
                tint = if (locateEnabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                buttonSize = 34.dp,
                iconSize = 18.dp,
                onClick = {
                    if (currentIdx >= 0) {
                        scope.launch {
                            queueListState.animateScrollToItem((currentIdx - 1).coerceAtLeast(0))
                        }
                    } else if (content is SharedPlaybackContent.Episode && onLocateCurrentEpisode != null) {
                        pendingLocate = true
                        onLocateCurrentEpisode()
                    }
                },
            )
            if (content is SharedPlaybackContent.Song) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.music_queue_clear),
                    danger = true,
                    enabled = queueSize > 0,
                    onClick = onRequestClearQueue,
                )
            }
        }

        if (content is SharedPlaybackContent.Episode) {
            if (episodeQueue.totalEpisodes > PlaybackAlbumPageSize && onJumpToEpisodePage != null) {
                val totalPages = (episodeQueue.totalEpisodes + PlaybackAlbumPageSize - 1) / PlaybackAlbumPageSize
                val visiblePage by remember(content.queue, episodeQueue.firstPage, totalPages) {
                    derivedStateOf {
                        val firstTrack = content.queue.getOrNull(queueListState.firstVisibleItemIndex)
                        val pos = firstTrack?.officialPosition ?: firstTrack?.orderNo ?: firstTrack?.episode
                        if (pos != null && pos > 0) {
                            ((pos - 1) / PlaybackAlbumPageSize + 1).coerceIn(1, totalPages)
                        } else {
                            episodeQueue.firstPage.coerceIn(1, totalPages)
                        }
                    }
                }
                val playingPage = remember(content.track.officialPosition, content.track.orderNo, totalPages) {
                    val pos = content.track.officialPosition ?: content.track.orderNo
                    if (pos != null && pos > 0) ((pos - 1) / PlaybackAlbumPageSize + 1).coerceIn(1, totalPages) else 0
                }
                val rangeRowState = rememberLazyListState(initialFirstVisibleItemIndex = (visiblePage - 1).coerceAtLeast(0))
                LaunchedEffect(visiblePage) {
                    val target = (visiblePage - 1).coerceIn(0, totalPages - 1)
                    val info = rangeRowState.layoutInfo.visibleItemsInfo
                    val alreadyVisible = info.any { it.index == target }
                    if (!alreadyVisible) {
                        rangeRowState.animateScrollToItem((target - 1).coerceAtLeast(0))
                    }
                }
                val palette = rememberSharedSettingsPalette()
                LazyRow(
                    state = rangeRowState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                ) {
                    items(totalPages, key = { it + 1 }) { idx ->
                        val pageNum = idx + 1
                        val startEp = idx * PlaybackAlbumPageSize + 1
                        val endEp = minOf(pageNum * PlaybackAlbumPageSize, episodeQueue.totalEpisodes)
                        val selected = pageNum == visiblePage
                        val isPlayingPage = pageNum == playingPage
                        val chipBg = animateSharedColor(
                            when {
                                selected -> scheme.primaryContainer
                                isPlayingPage -> scheme.primaryContainer.copy(alpha = 0.42f)
                                else -> palette.softSurface
                            },
                            label = "epRangeBg",
                        )
                        val chipFg = animateSharedColor(
                            when {
                                selected -> scheme.onPrimaryContainer
                                isPlayingPage -> scheme.primary
                                else -> scheme.onSurfaceVariant
                            },
                            label = "epRangeFg",
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(chipBg)
                                .sharedPressable(
                                    hoverShape = CircleShape,
                                    role = Role.Tab,
                                    onClick = {
                                        if (pageNum in episodeQueue.firstPage..episodeQueue.lastPage) {
                                            val firstIdx = content.queue.indexOfFirst { t ->
                                                (t.officialPosition ?: t.orderNo ?: t.episode ?: 0) >= startEp
                                            }
                                            if (firstIdx >= 0) {
                                                scope.launch { queueListState.animateScrollToItem(firstIdx) }
                                            }
                                        } else {
                                            pendingLocate = false
                                            onJumpToEpisodePage(pageNum)
                                        }
                                    },
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$startEp–$endEp", // ui-text: data
                                style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                fontWeight = if (selected || isPlayingPage) FontWeight.SemiBold else FontWeight.Medium,
                                color = chipFg,
                            )
                        }
                    }
                }
            }
            if (episodeQueue.isLoading || episodeQueue.pagingForward == false) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = scheme.primary,
                    trackColor = scheme.surfaceContainer,
                )
            }
            val topError = episodeQueue.errorCode ?: episodeQueue.pagingErrorCode?.takeIf { !episodeQueue.pagingErrorForward }
            if (topError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(listenErrorRes(topError)),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    if (!episodeQueue.pagingErrorForward && episodeQueue.pagingErrorCode != null && onLoadMoreEpisodeQueue != null) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            neutral = true,
                            onClick = { onLoadMoreEpisodeQueue(false) },
                        )
                    }
                }
            }
        }

        when (content) {
            is SharedPlaybackContent.Episode -> LazyColumn(
                state = queueListState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(queueListState),
            ) {
                itemsIndexed(content.queue, key = { _, t -> t.id }) { idx, track ->
                    SharedEpisodeRow(
                        track = track,
                        indexLabel = (track.officialPosition ?: track.orderNo ?: track.episode ?: (idx + 1)).toString(),
                        isCurrent = track.id == content.track.id,
                        onClick = { onSelectQueueIndex(idx) },
                    )
                }
                when {
                    episodeQueue.pagingForward == true -> item(key = "ep-queue-paging") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    }
                    episodeQueue.pagingErrorCode != null && episodeQueue.pagingErrorForward && onLoadMoreEpisodeQueue != null -> {
                        item(key = "ep-queue-paging-error") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(listenErrorRes(episodeQueue.pagingErrorCode)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.action_retry),
                                    neutral = true,
                                    onClick = { onLoadMoreEpisodeQueue(true) },
                                )
                            }
                        }
                    }
                    episodeQueue.reachedEnd && episodeQueue.items.isNotEmpty() && onCheckNewEpisodes != null -> {
                        item(key = "ep-queue-check-new") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.player_queue_check),
                                    neutral = true,
                                    enabled = !episodeQueue.isLoading,
                                    trailingIcon = SharedIcons.Outlined.Refresh,
                                    onClick = onCheckNewEpisodes,
                                )
                                episodeQueue.addedCount?.let { added ->
                                    Text(
                                        text = if (added > 0) {
                                            stringResource(Res.string.player_queue_check_added, added)
                                        } else {
                                            stringResource(Res.string.player_queue_check_none)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is SharedPlaybackContent.Song -> LazyColumn(
                state = queueListState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(queueListState),
            ) {
                itemsIndexed(content.queue, key = { idx, s -> "${s.key}-$idx" }) { idx, song ->
                    SharedMusicQueueRow(
                        song = song,
                        index = idx,
                        isCurrent = idx == content.index,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < content.queue.lastIndex,
                        onClick = { onSelectQueueIndex(idx) },
                        onMoveUp = { onMoveQueueItem(idx, idx - 1) },
                        onMoveDown = { onMoveQueueItem(idx, idx + 1) },
                        onRemove = { onRemoveQueueIndex(idx) },
                        onAddToSheet = { onAddSongToSheet(song) },
                    )
                }
            }
        }
    }
}

/** Dedicated Music Queue row (`ui.md` §6.2 & `MusicQueueSheet.kt`): 38dp square cover, `SharedPlayingBars`, right-click Add to playlist. */
@Composable
private fun SharedMusicQueueRow(
    song: MusicItem,
    index: Int,
    isCurrent: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onAddToSheet: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var contextMenuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSecondaryClick { contextMenuOpen = true }
                    .sharedQuietClickable(
                        hoverShape = RoundedCornerShape(12.dp),
                        onLongClick = { contextMenuOpen = true },
                        onClick = onClick,
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                    if (isCurrent) {
                        SharedPlayingBars(modifier = Modifier.size(SharedPlayingMarkSize))
                    } else {
                        Text(
                            text = (index + 1).toString(), // ui-text: data
                            style = MaterialTheme.typography.labelMedium.sharedTabular(),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                SharedArtworkImage(
                    url = song.artwork,
                    shape = RoundedCornerShape(9.dp),
                    fallbackIcon = SharedIcons.Outlined.MusicNote,
                    modifier = Modifier.size(38.dp),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isCurrent) scheme.primary else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (song.artist.isNotBlank()) {
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                QueueRowControls(
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onRemove = onRemove,
                )
            }
            SharedMenu(expanded = contextMenuOpen, onDismissRequest = { contextMenuOpen = false }) {
                SharedMenuItem(
                    text = stringResource(Res.string.music_add_to_sheet),
                    icon = SharedIcons.Outlined.PlaylistAdd,
                    onClick = {
                        contextMenuOpen = false
                        onAddToSheet()
                    },
                )
                SharedMenuItem(
                    text = stringResource(Res.string.music_queue_remove),
                    icon = SharedIcons.Outlined.Close,
                    destructive = true,
                    onClick = {
                        contextMenuOpen = false
                        onRemove()
                    },
                )
            }
        }
        SharedMediaHairlineDivider(startIndent = 82.dp)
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
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        PlayerStageIconAction(
            icon = SharedIcons.Filled.KeyboardArrowUp,
            contentDescription = stringResource(Res.string.music_queue_move_up),
            enabled = canMoveUp,
            tint = if (canMoveUp) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.28f),
            buttonSize = 28.dp,
            iconSize = 16.dp,
            onClick = onMoveUp,
        )
        PlayerStageIconAction(
            icon = SharedIcons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(Res.string.music_queue_move_down),
            enabled = canMoveDown,
            tint = if (canMoveDown) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.28f),
            buttonSize = 28.dp,
            iconSize = 16.dp,
            onClick = onMoveDown,
        )
        PlayerStageIconAction(
            icon = SharedIcons.Outlined.Close,
            contentDescription = stringResource(Res.string.music_queue_remove),
            tint = scheme.onSurfaceVariant,
            buttonSize = 28.dp,
            iconSize = 15.dp,
            onClick = onRemove,
        )
    }
}

@Composable
private fun PlayerProgressSection(
    fallbackDurationMs: Long,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    onSeekTo: (Long) -> Unit,
) {
    val renderingPaused = LocalSharedRenderingPaused.current
    val live = if (!renderingPaused) progressFlow.collectAsState().value else progressFlow.value
    var draggingRatio by remember { mutableStateOf<Float?>(null) }
    val durationMs = live.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
    val ratio = draggingRatio ?: if (durationMs > 0L) {
        (live.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val previewMs = (ratio * durationMs).toLong()
    val posLabel = formatDockTime(previewMs)
    val durLabel = formatDockTime(durationMs)

    Column(Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
        SharedSeekBar(
            value = ratio,
            enabled = durationMs > 0L,
            compact = false,
            stateDescriptionText = "$posLabel / $durLabel",
            onValueChange = { draggingRatio = it },
            onValueChangeFinished = {
                draggingRatio?.let { targetRatio ->
                    onSeekTo((targetRatio * durationMs).toLong())
                }
                draggingRatio = null
            },
            onValueChangeCancelled = { draggingRatio = null },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = posLabel,
                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                color = if (draggingRatio != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = durLabel,
                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerLiveLyricPreview(
    state: SharedNowPlayingState,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    onOpen: () -> Unit,
) {
    val renderingPaused = LocalSharedRenderingPaused.current
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val lineFlow = remember(state) {
        progressFlow.map { state.activeLyricLine(it.positionMs) }.distinctUntilChanged()
    }
    val line = if (!renderingPaused) {
        lineFlow.collectAsState(initial = state.activeLyricLine(progressFlow.value.positionMs)).value
    } else {
        state.activeLyricLine(progressFlow.value.positionMs)
    }
    AnimatedVisibility(
        visible = line.isNotBlank(),
        enter = if (animate) {
            expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
        } else {
            fadeIn(snap())
        },
        exit = if (animate) {
            shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
        } else {
            fadeOut(snap())
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                targetState = line,
                transitionSpec = {
                    if (animate) {
                        (fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { it / 4 }) togetherWith
                            (fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 4 })
                    } else {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    }
                },
                label = "playerLiveLyricLine",
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedQuietClickable(onClick = onOpen),
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Music source & resolver switcher dialog with live resolution trace (`MusicSourceResolverSheet` parity). */
@Composable
private fun SharedMusicSourceResolverDialog(
    catalogName: String,
    activeResolver: String,
    resolvers: List<InstalledPlugin>,
    canCrossSource: Boolean,
    trace: List<SourceAttemptTrace>,
    onSelect: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.music_source_sheet_title))
                Text(
                    text = stringResource(Res.string.music_source_value, catalogName),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (trace.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(Res.string.music_source_trace_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                            trace.forEachIndexed { index, record ->
                                val name = record.sourceName.ifBlank {
                                    if (record.isCrossSource) stringResource(Res.string.music_trace_cross_search) else catalogName
                                }
                                val (statusLabel, badgeBg, badgeFg) = when (record.outcome) {
                                    SourceAttemptOutcome.Success -> {
                                        val q = MusicQuality.fromKey(record.quality)?.let { sharedMusicQualityLabel(it) }
                                        val label = if (q != null) {
                                            "${stringResource(Res.string.music_trace_success)} · $q"
                                        } else {
                                            stringResource(Res.string.music_trace_success)
                                        }
                                        Triple(label, scheme.primaryContainer, scheme.onPrimaryContainer)
                                    }
                                    SourceAttemptOutcome.NoLink -> Triple(
                                        stringResource(Res.string.music_trace_no_link),
                                        palette.softSurface,
                                        scheme.onSurfaceVariant,
                                    )
                                    SourceAttemptOutcome.Timeout -> Triple(
                                        stringResource(Res.string.music_trace_timeout),
                                        scheme.errorContainer,
                                        scheme.onErrorContainer,
                                    )
                                    SourceAttemptOutcome.NetworkError -> Triple(
                                        stringResource(Res.string.music_trace_network),
                                        scheme.errorContainer,
                                        scheme.onErrorContainer,
                                    )
                                    SourceAttemptOutcome.Error -> Triple(
                                        stringResource(Res.string.music_trace_error),
                                        scheme.errorContainer,
                                        scheme.onErrorContainer,
                                    )
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = sharedSplicedItemShape(index, trace.size),
                                    color = palette.cardSurface,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = name,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = statusLabel,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(badgeBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = badgeFg,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val rows = buildList<Pair<String, String>> {
                    resolvers.forEach { add(it.platform to it.displayName) }
                    add(ResolverConfig.RouteOwn to stringResource(Res.string.plugin_resolver_route_own))
                    if (canCrossSource) add(ResolverConfig.RouteCrossSource to stringResource(Res.string.music_source_try_cross))
                }
                if (rows.size > 1 && onSelect != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(Res.string.music_source_switch_resolver),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                            rows.forEachIndexed { index, (id, label) ->
                                val selected = id == activeResolver
                                val selectedBg = scheme.primary
                                    .copy(alpha = if (palette.isDark) 0.16f else 0.10f)
                                    .compositeOver(scheme.background)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = sharedSplicedItemShape(index, rows.size),
                                    color = if (selected) selectedBg else palette.cardSurface,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedQuietClickable(role = Role.RadioButton) { onSelect(id) }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) scheme.primary else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.Check,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerLyricsList(
    state: SharedNowPlayingState,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    showTranslations: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val renderingPaused = LocalSharedRenderingPaused.current
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var userHoldAutoScroll by remember { mutableStateOf(false) }

    val activeIndexFlow = remember(state) {
        progressFlow.map { state.activeLyricIndex(it.positionMs) }.distinctUntilChanged()
    }
    val activeIndex = if (!renderingPaused) {
        activeIndexFlow.collectAsState(initial = state.activeLyricIndex(progressFlow.value.positionMs)).value
    } else {
        state.activeLyricIndex(progressFlow.value.positionMs)
    }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            userHoldAutoScroll = true
        } else if (userHoldAutoScroll) {
            delay(3200)
            userHoldAutoScroll = false
        }
    }

    LaunchedEffect(activeIndex, userHoldAutoScroll, renderingPaused) {
        if (!renderingPaused && !userHoldAutoScroll && activeIndex >= 0) {
            val target = (activeIndex - 3).coerceAtLeast(0)
            if (animated) {
                listState.animateScrollToItem(target)
            } else {
                listState.scrollToItem(target)
            }
        }
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(listState, topPadding = 16.dp, bottomPadding = 56.dp),
        ) {
            itemsIndexed(state.lyrics, key = { idx, line -> "${line.timeMs}-$idx" }) { idx, line ->
                val isCurrentLine = state.hasTimedLyrics && idx == activeIndex
                val distance = if (activeIndex >= 0 && state.hasTimedLyrics) abs(idx - activeIndex) else 0
                val lineAlpha = when {
                    isCurrentLine -> 1f
                    !state.hasTimedLyrics -> 0.88f
                    distance == 1 -> 0.72f
                    distance == 2 -> 0.56f
                    else -> 0.42f
                }
                val transText = if (showTranslations && state.translations.isNotEmpty()) {
                    val tIdx = findActiveLyricIndex(state.translations, line.timeMs)
                    tIdx.takeIf {
                        it in state.translations.indices &&
                            abs(state.translations[it].timeMs - line.timeMs) <= 800L
                    }?.let { state.translations[it].text }
                } else null
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .sharedQuietClickable(
                            enabled = state.hasTimedLyrics,
                            hoverShape = RoundedCornerShape(10.dp),
                        ) {
                            userHoldAutoScroll = false
                            onSeekTo(line.timeMs)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = line.text,
                        style = if (isCurrentLine) {
                            MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 27.sp)
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp)
                        },
                        fontWeight = if (isCurrentLine) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isCurrentLine) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = lineAlpha)
                        },
                    )
                    if (!transText.isNullOrBlank()) {
                        Text(
                            text = transText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isCurrentLine) {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = (lineAlpha * 0.85f).coerceAtLeast(0.32f))
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = userHoldAutoScroll && activeIndex >= 0 && state.hasTimedLyrics,
            enter = if (animated) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
            exit = if (animated) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            SharedSettingsPillButton(
                label = stringResource(Res.string.player_lyric_back_to_current),
                primary = true,
                onClick = {
                    userHoldAutoScroll = false
                    scope.launch {
                        val target = (activeIndex - 3).coerceAtLeast(0)
                        if (animated) listState.animateScrollToItem(target) else listState.scrollToItem(target)
                    }
                },
            )
        }
    }
}
