package io.github.marckuku.listentime.shared.downloads

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.download.DownloadTask
import io.github.marckuku.listentime.core.download.song
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedDetailPaneLayout
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.batch_cancel_audio_body
import io.github.marckuku.listentime.shared.generated.resources.batch_cancel_downloads
import io.github.marckuku.listentime.shared.generated.resources.batch_cancel_music_body
import io.github.marckuku.listentime.shared.generated.resources.batch_clear_selection
import io.github.marckuku.listentime.shared.generated.resources.batch_delete_downloads
import io.github.marckuku.listentime.shared.generated.resources.batch_stop_downloads
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_manage
import io.github.marckuku.listentime.shared.generated.resources.download_error_album_size
import io.github.marckuku.listentime.shared.generated.resources.download_error_confirm
import io.github.marckuku.listentime.shared.generated.resources.download_error_file_missing
import io.github.marckuku.listentime.shared.generated.resources.download_error_index
import io.github.marckuku.listentime.shared.generated.resources.download_error_login
import io.github.marckuku.listentime.shared.generated.resources.download_error_quota
import io.github.marckuku.listentime.shared.generated.resources.download_error_range
import io.github.marckuku.listentime.shared.generated.resources.download_error_range_ambiguous
import io.github.marckuku.listentime.shared.generated.resources.download_error_range_missing
import io.github.marckuku.listentime.shared.generated.resources.download_error_source
import io.github.marckuku.listentime.shared.generated.resources.download_error_space
import io.github.marckuku.listentime.shared.generated.resources.downloads_album_meta
import io.github.marckuku.listentime.shared.generated.resources.downloads_cancel
import io.github.marckuku.listentime.shared.generated.resources.downloads_cancel_all
import io.github.marckuku.listentime.shared.generated.resources.downloads_cancel_charged_body
import io.github.marckuku.listentime.shared.generated.resources.downloads_cancel_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_album
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_album_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_body
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_song_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_deleted
import io.github.marckuku.listentime.shared.generated.resources.downloads_empty_active
import io.github.marckuku.listentime.shared.generated.resources.downloads_empty_done
import io.github.marckuku.listentime.shared.generated.resources.downloads_hide_episodes
import io.github.marckuku.listentime.shared.generated.resources.downloads_open_album
import io.github.marckuku.listentime.shared.generated.resources.downloads_open_folder
import io.github.marckuku.listentime.shared.generated.resources.downloads_pause
import io.github.marckuku.listentime.shared.generated.resources.downloads_pause_all
import io.github.marckuku.listentime.shared.generated.resources.downloads_paused
import io.github.marckuku.listentime.shared.generated.resources.downloads_progress_size
import io.github.marckuku.listentime.shared.generated.resources.downloads_resume
import io.github.marckuku.listentime.shared.generated.resources.downloads_resume_all
import io.github.marckuku.listentime.shared.generated.resources.downloads_retry
import io.github.marckuku.listentime.shared.generated.resources.downloads_reveal_file
import io.github.marckuku.listentime.shared.generated.resources.downloads_running
import io.github.marckuku.listentime.shared.generated.resources.downloads_show_episodes
import io.github.marckuku.listentime.shared.generated.resources.downloads_speed
import io.github.marckuku.listentime.shared.generated.resources.downloads_storage_free
import io.github.marckuku.listentime.shared.generated.resources.downloads_storage_summary
import io.github.marckuku.listentime.shared.generated.resources.downloads_storage_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_tab_active
import io.github.marckuku.listentime.shared.generated.resources.downloads_tab_count
import io.github.marckuku.listentime.shared.generated.resources.downloads_tab_done
import io.github.marckuku.listentime.shared.generated.resources.downloads_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_waiting
import io.github.marckuku.listentime.shared.generated.resources.error_generic
import io.github.marckuku.listentime.shared.generated.resources.error_network
import io.github.marckuku.listentime.shared.generated.resources.error_rate_limited
import io.github.marckuku.listentime.shared.generated.resources.history_select_all
import io.github.marckuku.listentime.shared.generated.resources.history_selected
import io.github.marckuku.listentime.shared.generated.resources.library_filter_all
import io.github.marckuku.listentime.shared.generated.resources.library_filter_listen
import io.github.marckuku.listentime.shared.generated.resources.library_filter_music
import io.github.marckuku.listentime.shared.generated.resources.music_play_all
import io.github.marckuku.listentime.shared.generated.resources.player_more
import io.github.marckuku.listentime.shared.generated.resources.settings_action_done
import io.github.marckuku.listentime.shared.generated.resources.tab_music
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.animateSharedFloat
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val DoneTabIndex = 0
private const val ActiveTabIndex = 1
private val DownloadCoverSize = 46.dp
private val DownloadRowHPad = 8.dp
private val DownloadDividerIndent = DownloadRowHPad + DownloadCoverSize + 12.dp
private const val SpeedSampleMs = 1_000L

private enum class DoneKindFilter { All, Episode, Song }

private sealed interface DownloadDoneEntry {
    val createdAt: Long
}

private class DownloadedAlbumGroup(
    val id: String,
    val episodes: List<DownloadTask>,
) : DownloadDoneEntry {
    override val createdAt: Long = episodes.maxOf { it.createdAt }
    val title: String get() = episodes.first().albumTitle
    val coverUrl: String? get() = episodes.firstNotNullOfOrNull { it.coverUrl }
    val bytes: Long get() = episodes.sumOf { it.totalBytes ?: it.bytes }
}

private class DownloadedSongEntry(val task: DownloadTask) : DownloadDoneEntry {
    override val createdAt: Long = task.createdAt
}

private sealed interface PendingDownloadRemoval {
    data class Episode(val task: DownloadTask) : PendingDownloadRemoval
    data class Album(val group: DownloadedAlbumGroup) : PendingDownloadRemoval
    data class Song(val task: DownloadTask) : PendingDownloadRemoval
    data class Charged(val task: DownloadTask) : PendingDownloadRemoval
    data class Selected(val tasks: List<DownloadTask>, val completed: Boolean) : PendingDownloadRemoval
}

/**
 * Shared Downloads manager matching Android `DownloadsScreen` + `harness/rules/ui.md` §4.2/§4.3 + `desktop.md`:
 * - M3E storage usage card with free-space bar and desktop "Open folder" action;
 * - Swipeable `HorizontalPager` for Completed & Active tabs with smart default tab;
 * - Audiobook album grouping with inline expand/collapse, open album, whole-album delete, full offline queue playback,
 *   and Music "Play all" + queue playback;
 * - Playing state highlight (`primary` + `SharedPlayingBars`, never filling row background);
 * - Multi-select batch actions, charged-episode cancellation confirmation, accurate error mapping (zero raw error codes),
 *   and desktop right-click `SharedMenu` with "Show in folder".
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SharedDownloadsScreen(
    graph: AppGraph,
    onPlayOfflineEpisode: (Album, Track, List<Track>) -> Unit,
    onPlayOfflineSongs: (List<MusicItem>, Int) -> Unit,
    onOpenAlbum: ((String) -> Unit)? = null,
    onRevealPath: ((String) -> Unit)? = null,
    onShowSnackbar: ((String) -> Unit)? = null,
    playingTrackId: String? = null,
    playingSongKey: String? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val tasks by graph.downloads.list.collectAsState()

    val completed = remember(tasks) { tasks.filter { it.state == DownloadState.Completed } }
    val active = remember(tasks) { tasks.filter { it.state != DownloadState.Completed } }
    val albums = remember(completed) {
        completed.filter { it.kind == ContentKind.Episode }
            .groupBy { it.albumId }
            .map { (id, episodes) -> DownloadedAlbumGroup(id, episodes.sortedBy { it.index ?: Int.MAX_VALUE }) }
            .sortedByDescending { it.createdAt }
    }
    val songs = remember(completed) {
        completed.filter { it.kind == ContentKind.Song }.sortedByDescending { it.createdAt }
    }
    val totalUsedBytes = remember(completed) { completed.sumOf { it.totalBytes ?: it.bytes } }

    var freeBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(completed.size, totalUsedBytes) {
        freeBytes = withContext(Dispatchers.Default) {
            runCatching { graph.downloads.freeBytes() }.getOrNull()?.takeIf { it > 0L }
        }
    }

    val bothKinds = albums.isNotEmpty() && songs.isNotEmpty()
    val pagerState = rememberPagerState(
        initialPage = if (completed.isEmpty() && active.isNotEmpty()) ActiveTabIndex else DoneTabIndex,
        pageCount = { 2 },
    )
    var kindFilter by rememberSaveable { mutableStateOf(DoneKindFilter.All) }
    val effectiveFilter = if (bothKinds) kindFilter else if (songs.isEmpty()) DoneKindFilter.Episode else DoneKindFilter.Song

    var selecting by rememberSaveable { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingRemoval by remember { mutableStateOf<PendingDownloadRemoval?>(null) }

    val onDoneTab = pagerState.currentPage == DoneTabIndex
    val visibleTasks = remember(onDoneTab, active, completed, songs, effectiveFilter) {
        when {
            !onDoneTab -> active
            effectiveFilter == DoneKindFilter.All -> completed
            effectiveFilter == DoneKindFilter.Song -> songs
            else -> completed.filter { it.kind == ContentKind.Episode }
        }
    }
    val visibleTaskIds = remember(visibleTasks) { visibleTasks.mapTo(linkedSetOf()) { it.taskId } }

    // Reset selection when switching tab/filter or when list empties.
    LaunchedEffect(onDoneTab, effectiveFilter) {
        if (selecting) {
            selecting = false
            selectedIds = emptySet()
        }
    }
    LaunchedEffect(visibleTaskIds) {
        if (selecting) {
            val pruned = selectedIds.intersect(visibleTaskIds)
            if (pruned != selectedIds) selectedIds = pruned
            if (visibleTaskIds.isEmpty()) selecting = false
        }
    }

    SharedBackHandler(enabled = selecting) {
        selecting = false
        selectedIds = emptySet()
    }

    fun toggleSelection(taskId: String) {
        if (!selecting) selecting = true
        selectedIds = if (taskId in selectedIds) selectedIds - taskId else selectedIds + taskId
    }

    fun toggleGroupSelection(ids: Set<String>) {
        if (!selecting) selecting = true
        selectedIds = if (ids.all { it in selectedIds }) selectedIds - ids else selectedIds + ids
    }

    fun playAlbumEpisode(group: DownloadedAlbumGroup, target: DownloadTask) {
        val album = Album(
            id = group.id,
            title = group.title,
            artist = "",
            coverUrl = group.coverUrl,
        )
        val tracks = group.episodes.map { ep ->
            Track(
                id = ep.trackId,
                title = ep.title,
                artist = "",
                albumTitle = ep.albumTitle,
                albumId = ep.albumId,
                durationSeconds = ep.durationSeconds,
                coverUrl = ep.coverUrl,
            )
        }
        val selected = tracks.firstOrNull { it.id == target.trackId } ?: tracks.firstOrNull() ?: return
        onPlayOfflineEpisode(album, selected, tracks)
    }

    fun playDownloadedSongs(startTask: DownloadTask? = null) {
        val pairs = songs.mapNotNull { t -> t.song()?.let { t.taskId to it } }
        if (pairs.isEmpty()) return
        val startIndex = if (startTask == null) 0 else pairs.indexOfFirst { it.first == startTask.taskId }.coerceAtLeast(0)
        onPlayOfflineSongs(pairs.map { it.second }, startIndex)
    }

    val chosenTasks = remember(visibleTasks, selectedIds) {
        visibleTasks.filter { it.taskId in selectedIds }
    }
    val anyActiveRunning = remember(active) {
        active.any { it.state == DownloadState.Running || it.state == DownloadState.Queued }
    }
    val bottomInset = LocalSharedBottomInset.current + if (selecting) 76.dp else 0.dp

    val detailLayout = LocalSharedDetailPaneLayout.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val startPad = detailLayout.startPadding
        val endPad = detailLayout.endPadding + detailLayout.extraEndPadding(maxWidth)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPad, end = endPad, top = detailLayout.topPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            // Top bar: Title + batch management / global active controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (selecting) {
                        stringResource(Res.string.history_selected, chosenTasks.size)
                    } else {
                        stringResource(Res.string.downloads_title)
                    },
                    style = MaterialTheme.typography.titleLarge.sharedTabular(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selecting) {
                    val allSelected = visibleTaskIds.isNotEmpty() && chosenTasks.size == visibleTaskIds.size
                    SharedSettingsPillButton(
                        label = stringResource(
                            if (allSelected) Res.string.batch_clear_selection else Res.string.history_select_all,
                        ),
                        neutral = true,
                        onClick = {
                            selectedIds = if (allSelected) emptySet() else visibleTaskIds
                        },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.settings_action_done),
                        primary = true,
                        onClick = {
                            selecting = false
                            selectedIds = emptySet()
                        },
                    )
                } else {
                    if (!onDoneTab && active.isNotEmpty()) {
                        SharedSettingsPillButton(
                            label = stringResource(
                                if (anyActiveRunning) Res.string.downloads_pause_all else Res.string.downloads_resume_all,
                            ),
                            onClick = {
                                scope.launch {
                                    if (anyActiveRunning) graph.downloads.pauseAll()
                                    else graph.downloads.resumeAll()
                                }
                            },
                        )
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.downloads_cancel_all),
                            danger = true,
                            onClick = {
                                pendingRemoval = PendingDownloadRemoval.Selected(active, completed = false)
                            },
                        )
                    }
                    if (visibleTasks.isNotEmpty()) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.book_shelf_manage),
                            neutral = true,
                            onClick = {
                                selecting = true
                                selectedIds = emptySet()
                            },
                        )
                    }
                }
            }

            // M3E Storage card
            DownloadsStorageCard(
                usedBytes = totalUsedBytes,
                freeBytes = freeBytes,
                doneCount = completed.size,
                activeCount = active.size,
                onOpenFolder = onRevealPath?.let { reveal ->
                    { reveal(graph.downloads.downloadDirectoryPath) }
                },
            )

            // Swipe-synced Completed / Active tabs
            SharedScrollingTabs(
                labels = listOf(
                    stringResource(Res.string.downloads_tab_count, stringResource(Res.string.downloads_tab_done), completed.size),
                    stringResource(Res.string.downloads_tab_count, stringResource(Res.string.downloads_tab_active), active.size),
                ),
                selected = pagerState.currentPage,
                onSelect = { page ->
                    scope.launch { pagerState.animateScrollToPage(page) }
                },
            )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                if (page == DoneTabIndex) {
                    DownloadsDoneTab(
                        albums = albums,
                        songs = songs,
                        showKindFilter = bothKinds,
                        filter = effectiveFilter,
                        onFilter = { kindFilter = it },
                        selecting = selecting,
                        selectedIds = selectedIds,
                        onToggleSelect = ::toggleSelection,
                        onToggleGroupSelect = ::toggleGroupSelection,
                        playingTrackId = playingTrackId,
                        playingSongKey = playingSongKey,
                        startPadding = startPad,
                        endPadding = endPad,
                        bottomPadding = bottomInset,
                        onPlayEpisode = ::playAlbumEpisode,
                        onPlaySong = ::playDownloadedSongs,
                        onPlayAllSongs = { playDownloadedSongs(null) },
                        onOpenAlbum = onOpenAlbum,
                        onRevealTask = onRevealPath?.let { reveal ->
                            { task ->
                                val filePath = if (task.kind == ContentKind.Song) {
                                    task.song()?.let { graph.downloads.completedSongFilePath(it) }
                                } else {
                                    graph.downloads.completedFilePath(task.trackId)
                                }
                                reveal(filePath ?: graph.downloads.downloadDirectoryPath)
                            }
                        },
                        onRevealFolder = onRevealPath?.let { reveal ->
                            { reveal(graph.downloads.downloadDirectoryPath) }
                        },
                        onDeleteEpisode = { pendingRemoval = PendingDownloadRemoval.Episode(it) },
                        onDeleteAlbum = { pendingRemoval = PendingDownloadRemoval.Album(it) },
                        onDeleteSong = { pendingRemoval = PendingDownloadRemoval.Song(it) },
                    )
                } else {
                    DownloadsActiveTab(
                        active = active,
                        selecting = selecting,
                        selectedIds = selectedIds,
                        onToggleSelect = ::toggleSelection,
                        startPadding = startPad,
                        endPadding = endPad,
                        bottomPadding = bottomInset,
                        onPause = { task -> scope.launch { graph.downloads.pause(task.trackId) } },
                        onResume = { task -> scope.launch { graph.downloads.resume(task.trackId) } },
                        onCancel = { task ->
                            if (task.receiptId != null) {
                                pendingRemoval = PendingDownloadRemoval.Charged(task)
                            } else {
                                scope.launch { graph.downloads.cancel(task.trackId) }
                            }
                        },
                    )
                }
            }
        }

        // Floating batch action bar in multi-select mode
        if (selecting) {
            val palette = rememberSharedSettingsPalette()
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.raisedSurface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = startPad,
                        end = endPad,
                        bottom = (LocalSharedBottomInset.current - 8.dp).coerceAtLeast(16.dp),
                    )
                    .xmShadow(XmShadowLevel.Floating, RoundedCornerShape(22.dp), darkOverride = palette.isDark),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onDoneTab) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.downloads_delete),
                            danger = true,
                            enabled = chosenTasks.isNotEmpty(),
                            onClick = {
                                pendingRemoval = PendingDownloadRemoval.Selected(chosenTasks, completed = true)
                            },
                        )
                    } else {
                        val canPause = chosenTasks.any {
                            it.state == DownloadState.Queued || it.state == DownloadState.Running
                        }
                        val hasPaused = chosenTasks.any { it.state == DownloadState.Paused }
                        val hasFailed = chosenTasks.any { it.state == DownloadState.Failed }
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.downloads_pause),
                            neutral = true,
                            enabled = canPause,
                            onClick = {
                                val ids = selectedIds
                                scope.launch { graph.downloads.pauseAll(ids) }
                                selecting = false
                                selectedIds = emptySet()
                            },
                        )
                        SharedSettingsPillButton(
                            label = stringResource(
                                if (hasFailed && !hasPaused) Res.string.downloads_retry else Res.string.downloads_resume,
                            ),
                            enabled = hasPaused || hasFailed,
                            onClick = {
                                val ids = selectedIds
                                scope.launch { graph.downloads.resumeAll(ids) }
                                selecting = false
                                selectedIds = emptySet()
                            },
                        )
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.downloads_cancel),
                            danger = true,
                            enabled = chosenTasks.isNotEmpty(),
                            onClick = {
                                pendingRemoval = PendingDownloadRemoval.Selected(chosenTasks, completed = false)
                            },
                        )
                    }
                }
            }
        }
    }

    pendingRemoval?.let { pending ->
        DownloadRemovalDialog(
            removal = pending,
            onDismiss = { pendingRemoval = null },
            onConfirm = {
                pendingRemoval = null
                scope.launch {
                    val removedCompleted = when (pending) {
                        is PendingDownloadRemoval.Episode -> {
                            graph.downloads.delete(pending.task.trackId)
                            true
                        }
                        is PendingDownloadRemoval.Song -> {
                            graph.downloads.delete(pending.task.trackId)
                            true
                        }
                        is PendingDownloadRemoval.Album -> {
                            graph.downloads.deleteAlbum(pending.group.id)
                            true
                        }
                        is PendingDownloadRemoval.Charged -> {
                            graph.downloads.cancel(pending.task.trackId)
                            false
                        }
                        is PendingDownloadRemoval.Selected -> {
                            val ids = pending.tasks.mapTo(hashSetOf()) { it.taskId }
                            if (pending.completed) {
                                graph.downloads.deleteCompleted(ids)
                            } else {
                                graph.downloads.cancelAll(ids)
                            }
                            selecting = false
                            selectedIds = emptySet()
                            pending.completed
                        }
                    }
                    if (removedCompleted) {
                        onShowSnackbar?.invoke(getString(Res.string.downloads_deleted))
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadsStorageCard(
    usedBytes: Long,
    freeBytes: Long?,
    doneCount: Int,
    activeCount: Int,
    onOpenFolder: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedSettingsToneBadge(
                icon = SharedIcons.Outlined.Storage,
                tone = SharedSettingsTone.Listen,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.downloads_storage_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = formatHumanBytes(usedBytes),
                        style = MaterialTheme.typography.titleSmall.sharedTabular(),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.downloads_storage_summary, doneCount, activeCount),
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = scheme.onSurfaceVariant,
                    )
                    if (freeBytes != null) {
                        Text(
                            text = stringResource(Res.string.downloads_storage_free, formatHumanBytes(freeBytes)),
                            style = MaterialTheme.typography.bodySmall.sharedTabular(),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                if (freeBytes != null && usedBytes + freeBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { (usedBytes.toFloat() / (usedBytes + freeBytes).toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        trackColor = palette.softSurface,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
            if (onOpenFolder != null) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.downloads_open_folder),
                    neutral = true,
                    onClick = onOpenFolder,
                )
            }
        }
    }
}

@Composable
private fun DownloadsDoneTab(
    albums: List<DownloadedAlbumGroup>,
    songs: List<DownloadTask>,
    showKindFilter: Boolean,
    filter: DoneKindFilter,
    onFilter: (DoneKindFilter) -> Unit,
    selecting: Boolean,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onToggleGroupSelect: (Set<String>) -> Unit,
    playingTrackId: String?,
    playingSongKey: String?,
    startPadding: androidx.compose.ui.unit.Dp,
    endPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPlayEpisode: (DownloadedAlbumGroup, DownloadTask) -> Unit,
    onPlaySong: (DownloadTask) -> Unit,
    onPlayAllSongs: () -> Unit,
    onOpenAlbum: ((String) -> Unit)?,
    onRevealTask: ((DownloadTask) -> Unit)?,
    onRevealFolder: (() -> Unit)?,
    onDeleteEpisode: (DownloadTask) -> Unit,
    onDeleteAlbum: (DownloadedAlbumGroup) -> Unit,
    onDeleteSong: (DownloadTask) -> Unit,
) {
    if (albums.isEmpty() && songs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(start = startPadding, end = endPadding)) {
            DownloadsEmptyState(
                icon = SharedIcons.Outlined.DownloadDone,
                text = stringResource(Res.string.downloads_empty_done),
            )
        }
        return
    }

    var expandedAlbums by rememberSaveable { mutableStateOf(listOf<String>()) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showKindFilter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPadding, end = endPadding, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedBrowseChip(
                    label = stringResource(Res.string.library_filter_all),
                    selected = filter == DoneKindFilter.All,
                    onClick = { onFilter(DoneKindFilter.All) },
                )
                SharedBrowseChip(
                    label = stringResource(Res.string.library_filter_listen),
                    selected = filter == DoneKindFilter.Episode,
                    onClick = { onFilter(DoneKindFilter.Episode) },
                )
                SharedBrowseChip(
                    label = stringResource(Res.string.library_filter_music),
                    selected = filter == DoneKindFilter.Song,
                    onClick = { onFilter(DoneKindFilter.Song) },
                )
            }
        }

        if (filter == DoneKindFilter.Song) {
            val doneSongsState = rememberLazyListState()
            LazyColumn(
                state = doneSongsState,
                contentPadding = PaddingValues(start = startPadding, end = endPadding.coerceAtLeast(10.dp), bottom = bottomPadding),
                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(doneSongsState, bottomPadding = bottomPadding),
            ) {
                if (!selecting && songs.isNotEmpty()) {
                    item(key = "play-all-songs") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onPlayAllSongs)
                                .padding(horizontal = DownloadRowHPad, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = stringResource(Res.string.music_play_all),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${songs.size}", // ui-text: data
                                style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SharedMediaHairlineDivider(startIndent = DownloadRowHPad)
                    }
                }
                items(songs, key = { "song-${it.taskId}" }) { task ->
                    DownloadedMediaRow(
                        task = task,
                        mixed = false,
                        playing = task.trackId == playingSongKey,
                        selecting = selecting,
                        checked = task.taskId in selectedIds,
                        onClick = {
                            if (selecting) onToggleSelect(task.taskId) else onPlaySong(task)
                        },
                        onReveal = onRevealTask?.let { { it(task) } },
                        onDelete = { onDeleteSong(task) },
                    )
                }
            }
        } else {
            val entries = remember(albums, songs, filter) {
                if (filter == DoneKindFilter.Episode) {
                    albums
                } else {
                    (albums + songs.map(::DownloadedSongEntry)).sortedByDescending { it.createdAt }
                }
            }
            val doneAllState = rememberLazyListState()
            LazyColumn(
                state = doneAllState,
                contentPadding = PaddingValues(start = startPadding, end = endPadding.coerceAtLeast(10.dp), bottom = bottomPadding),
                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(doneAllState, bottomPadding = bottomPadding),
            ) {
                for (entry in entries) {
                    when (entry) {
                        is DownloadedSongEntry -> {
                            val task = entry.task
                            item(key = "song-${task.taskId}") {
                                DownloadedMediaRow(
                                    task = task,
                                    mixed = true,
                                    playing = task.trackId == playingSongKey,
                                    selecting = selecting,
                                    checked = task.taskId in selectedIds,
                                    onClick = {
                                        if (selecting) onToggleSelect(task.taskId) else onPlaySong(task)
                                    },
                                    onReveal = onRevealTask?.let { { it(task) } },
                                    onDelete = { onDeleteSong(task) },
                                )
                            }
                        }
                        is DownloadedAlbumGroup -> {
                            val open = entry.id in expandedAlbums
                            item(key = "album-${entry.id}") {
                                DownloadedAlbumRow(
                                    group = entry,
                                    open = open,
                                    selecting = selecting,
                                    selectedIds = selectedIds,
                                    onToggleExpand = {
                                        expandedAlbums = if (open) expandedAlbums - entry.id else expandedAlbums + entry.id
                                    },
                                    onToggleGroupSelect = onToggleGroupSelect,
                                    onOpenAlbum = onOpenAlbum?.let { { it(entry.id) } },
                                    onRevealFolder = onRevealFolder,
                                    onDelete = { onDeleteAlbum(entry) },
                                )
                                SharedMediaHairlineDivider(startIndent = DownloadDividerIndent)
                            }
                            if (open) {
                                items(entry.episodes, key = { "ep-${it.taskId}" }) { ep ->
                                    DownloadedMediaRow(
                                        task = ep,
                                        mixed = false,
                                        playing = ep.trackId == playingTrackId,
                                        selecting = selecting,
                                        checked = ep.taskId in selectedIds,
                                        onClick = {
                                            if (selecting) onToggleSelect(ep.taskId) else onPlayEpisode(entry, ep)
                                        },
                                        onReveal = onRevealTask?.let { { it(ep) } },
                                        onDelete = { onDeleteEpisode(ep) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadedAlbumRow(
    group: DownloadedAlbumGroup,
    open: Boolean,
    selecting: Boolean,
    selectedIds: Set<String>,
    onToggleExpand: () -> Unit,
    onToggleGroupSelect: (Set<String>) -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onRevealFolder: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val rotation = animateSharedFloat(if (open) 180f else 0f, "dlAlbumChevron")
    val groupIds = remember(group) { group.episodes.mapTo(hashSetOf()) { it.taskId } }
    val selectedCount = groupIds.count { it in selectedIds }

    var menuExpanded by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSecondaryClick { pos ->
                if (!selecting) {
                    menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                    menuExpanded = true
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(
                    hoverShape = RoundedCornerShape(12.dp),
                    onClick = {
                        if (selecting) onToggleGroupSelect(groupIds) else onToggleExpand()
                    },
                )
                .padding(horizontal = DownloadRowHPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedArtworkImage(
                url = group.coverUrl,
                shape = RoundedCornerShape(10.dp),
                fallbackIcon = SharedIcons.Outlined.Headphones,
                modifier = Modifier.size(DownloadCoverSize),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = group.title,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pluralStringResource(
                        Res.plurals.downloads_album_meta,
                        group.episodes.size,
                        group.episodes.size,
                        formatHumanBytes(group.bytes),
                    ),
                    style = MaterialTheme.typography.bodySmall.sharedTabular(),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .sharedPressable(onClick = onToggleExpand, role = Role.Button),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SharedIcons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(
                        if (open) Res.string.downloads_hide_episodes else Res.string.downloads_show_episodes,
                    ),
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = rotation },
                )
            }
            if (selecting) {
                TriStateCheckbox(
                    state = when (selectedCount) {
                        0 -> ToggleableState.Off
                        groupIds.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    },
                    onClick = { onToggleGroupSelect(groupIds) },
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .sharedPressable(
                            onClick = {
                                menuOffset = DpOffset.Zero
                                menuExpanded = true
                            },
                            role = Role.Button,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.MoreVert,
                        contentDescription = stringResource(Res.string.player_more),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        SharedMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            offset = menuOffset,
        ) {
            SharedMenuItem(
                text = stringResource(if (open) Res.string.downloads_hide_episodes else Res.string.downloads_show_episodes),
                onClick = {
                    menuExpanded = false
                    onToggleExpand()
                },
                icon = SharedIcons.Filled.KeyboardArrowDown,
            )
            if (onOpenAlbum != null) {
                SharedMenuItem(
                    text = stringResource(Res.string.downloads_open_album),
                    onClick = {
                        menuExpanded = false
                        onOpenAlbum()
                    },
                    icon = SharedIcons.Outlined.Album,
                )
            }
            if (onRevealFolder != null) {
                SharedMenuItem(
                    text = stringResource(Res.string.downloads_reveal_file),
                    onClick = {
                        menuExpanded = false
                        onRevealFolder()
                    },
                    icon = SharedIcons.Outlined.FileOpen,
                )
            }
            SharedMenuItem(
                text = stringResource(Res.string.downloads_delete_album),
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
                icon = SharedIcons.Outlined.Delete,
                destructive = true,
            )
        }
    }
}

@Composable
private fun DownloadedMediaRow(
    task: DownloadTask,
    mixed: Boolean,
    playing: Boolean,
    selecting: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
    onReveal: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isSong = task.kind == ContentKind.Song

    var menuExpanded by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSecondaryClick { pos ->
                    if (!selecting) {
                        menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                        menuExpanded = true
                    }
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onClick)
                    .padding(horizontal = DownloadRowHPad, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isSong) {
                    SharedArtworkImage(
                        url = task.coverUrl,
                        shape = RoundedCornerShape(10.dp),
                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                        modifier = Modifier.size(DownloadCoverSize),
                    )
                } else {
                    Text(
                        text = task.index?.toString().orEmpty(), // ui-text: data
                        style = MaterialTheme.typography.labelLarge.sharedTabular(),
                        color = if (playing) scheme.primary else scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(DownloadCoverSize),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = task.title,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (playing) scheme.primary else scheme.onSurface,
                        maxLines = if (isSong) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val kindTag = if (mixed && isSong) stringResource(Res.string.tab_music) else null
                    val detail = if (isSong) {
                        task.albumTitle.takeIf { it.isNotBlank() }
                    } else {
                        task.durationSeconds.takeIf { it > 0 }?.let(::formatCompactDuration)
                    }
                    val sizeStr = formatHumanBytes(task.totalBytes ?: task.bytes)
                    Text(
                        text = listOfNotNull(kindTag, detail, sizeStr).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (playing) {
                    Spacer(Modifier.width(8.dp))
                    SharedPlayingBars(modifier = Modifier.size(SharedPlayingMarkSize))
                }
                if (selecting) {
                    Checkbox(checked = checked, onCheckedChange = { onClick() })
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .sharedPressable(
                                onClick = {
                                    menuOffset = DpOffset.Zero
                                    menuExpanded = true
                                },
                                role = Role.Button,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.MoreVert,
                            contentDescription = stringResource(Res.string.player_more),
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            SharedMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                offset = menuOffset,
            ) {
                SharedMenuItem(
                    text = stringResource(Res.string.action_play),
                    onClick = {
                        menuExpanded = false
                        onClick()
                    },
                    icon = SharedIcons.Filled.PlayArrow,
                )
                if (onReveal != null) {
                    SharedMenuItem(
                        text = stringResource(Res.string.downloads_reveal_file),
                        onClick = {
                            menuExpanded = false
                            onReveal()
                        },
                        icon = SharedIcons.Outlined.FileOpen,
                    )
                }
                SharedMenuItem(
                    text = stringResource(Res.string.downloads_delete),
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    },
                    icon = SharedIcons.Outlined.Delete,
                    destructive = true,
                )
            }
        }
        SharedMediaHairlineDivider(startIndent = DownloadDividerIndent)
    }
}

@Composable
private fun DownloadsActiveTab(
    active: List<DownloadTask>,
    selecting: Boolean,
    selectedIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    startPadding: androidx.compose.ui.unit.Dp,
    endPadding: androidx.compose.ui.unit.Dp,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onPause: (DownloadTask) -> Unit,
    onResume: (DownloadTask) -> Unit,
    onCancel: (DownloadTask) -> Unit,
) {
    if (active.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(start = startPadding, end = endPadding)) {
            DownloadsEmptyState(
                icon = SharedIcons.Outlined.Downloading,
                text = stringResource(Res.string.downloads_empty_active),
            )
        }
        return
    }
    val activeListState = rememberLazyListState()
    LazyColumn(
        state = activeListState,
        contentPadding = PaddingValues(start = startPadding, end = endPadding.coerceAtLeast(10.dp), bottom = bottomPadding),
        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(activeListState, bottomPadding = bottomPadding),
    ) {
        items(active, key = { it.taskId }) { task ->
            ActiveDownloadRow(
                task = task,
                selecting = selecting,
                checked = task.taskId in selectedIds,
                onToggleSelect = { onToggleSelect(task.taskId) },
                onPause = { onPause(task) },
                onResume = { onResume(task) },
                onCancel = { onCancel(task) },
            )
            SharedMediaHairlineDivider(startIndent = DownloadDividerIndent)
        }
    }
}

@Composable
private fun ActiveDownloadRow(
    task: DownloadTask,
    selecting: Boolean,
    checked: Boolean,
    onToggleSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val running = task.state == DownloadState.Running
    val waiting = task.state == DownloadState.Queued
    val total = task.totalBytes?.takeIf { it > 0L }
    val speed = rememberDownloadSpeed(task.bytes, running)

    var menuExpanded by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    val (primaryIcon, primaryLabel, primaryAction) = when {
        running || waiting -> Triple(SharedIcons.Filled.Pause, Res.string.downloads_pause, onPause)
        task.state == DownloadState.Failed -> Triple(SharedIcons.Outlined.Refresh, Res.string.downloads_retry, onResume)
        else -> Triple(SharedIcons.Filled.PlayArrow, Res.string.downloads_resume, onResume)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSecondaryClick { pos ->
                if (!selecting) {
                    menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                    menuExpanded = true
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(
                    hoverShape = RoundedCornerShape(12.dp),
                    onClick = { if (selecting) onToggleSelect() else primaryAction() },
                )
                .padding(horizontal = DownloadRowHPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedArtworkImage(
                url = task.coverUrl,
                shape = RoundedCornerShape(10.dp),
                fallbackIcon = if (task.kind == ContentKind.Song) {
                    SharedIcons.Outlined.MusicNote
                } else {
                    SharedIcons.Outlined.Headphones
                },
                modifier = Modifier.size(DownloadCoverSize),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.albumTitle.isNotBlank()) {
                    Text(
                        text = task.albumTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val barMod = Modifier.fillMaxWidth().padding(top = 7.dp).height(3.dp).clip(CircleShape)
                when {
                    running && total == null -> LinearProgressIndicator(
                        modifier = barMod,
                        trackColor = scheme.surfaceContainerHighest,
                        gapSize = 0.dp,
                    )
                    total != null -> LinearProgressIndicator(
                        progress = { (task.bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                        modifier = barMod,
                        color = if (running) scheme.primary else scheme.outline,
                        trackColor = scheme.surfaceContainerHighest,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val statusLabel = when (task.state) {
                        DownloadState.Failed -> downloadErrorText(task.error)
                        DownloadState.Queued -> stringResource(Res.string.downloads_waiting)
                        DownloadState.Paused -> stringResource(Res.string.downloads_paused)
                        DownloadState.Running -> total?.let {
                            stringResource(
                                Res.string.downloads_progress_size,
                                formatHumanBytes(task.bytes),
                                formatHumanBytes(it),
                            )
                        } ?: stringResource(Res.string.downloads_running)
                        DownloadState.Completed -> ""
                    }
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = if (task.state == DownloadState.Failed) scheme.error else scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (running && speed != null) {
                        Text(
                            text = stringResource(Res.string.downloads_speed, formatHumanBytes(speed)),
                            style = MaterialTheme.typography.bodySmall.sharedTabular(),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            if (selecting) {
                Checkbox(checked = checked, onCheckedChange = { onToggleSelect() })
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .sharedPressable(onClick = primaryAction, role = Role.Button),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = primaryIcon,
                        contentDescription = stringResource(primaryLabel),
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .sharedPressable(
                            onClick = {
                                menuOffset = DpOffset.Zero
                                menuExpanded = true
                            },
                            role = Role.Button,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.MoreVert,
                        contentDescription = stringResource(Res.string.player_more),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        SharedMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            offset = menuOffset,
        ) {
            SharedMenuItem(
                text = stringResource(primaryLabel),
                onClick = {
                    menuExpanded = false
                    primaryAction()
                },
                icon = primaryIcon,
            )
            SharedMenuItem(
                text = stringResource(Res.string.downloads_cancel),
                onClick = {
                    menuExpanded = false
                    onCancel()
                },
                icon = SharedIcons.Outlined.Close,
                destructive = true,
            )
        }
    }
}

@Composable
private fun rememberDownloadSpeed(bytes: Long, running: Boolean): Long? {
    var speed by remember { mutableStateOf<Long?>(null) }
    val latest by rememberUpdatedState(bytes)
    LaunchedEffect(running) {
        speed = null
        if (!running) return@LaunchedEffect
        var lastBytes = latest
        var lastAt = currentTimeMillis()
        while (true) {
            delay(SpeedSampleMs)
            val now = currentTimeMillis()
            val current = latest
            speed = ((current - lastBytes).coerceAtLeast(0L) * 1_000L / (now - lastAt).coerceAtLeast(1L))
            lastBytes = current
            lastAt = now
        }
    }
    return speed
}

@Composable
private fun DownloadsEmptyState(icon: ImageVector, text: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DownloadRemovalDialog(
    removal: PendingDownloadRemoval,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val (title, body, actionLabel) = when (removal) {
        is PendingDownloadRemoval.Selected -> if (removal.completed) {
            Triple(
                stringResource(Res.string.batch_delete_downloads, removal.tasks.size),
                stringResource(Res.string.downloads_delete_body, formatHumanBytes(removal.tasks.sumOf { it.totalBytes ?: it.bytes })),
                stringResource(Res.string.downloads_delete),
            )
        } else {
            Triple(
                stringResource(Res.string.batch_cancel_downloads, removal.tasks.size),
                stringResource(
                    if (removal.tasks.any { it.kind == ContentKind.Episode }) {
                        Res.string.batch_cancel_audio_body
                    } else {
                        Res.string.batch_cancel_music_body
                    },
                ),
                stringResource(Res.string.batch_stop_downloads),
            )
        }
        is PendingDownloadRemoval.Episode -> Triple(
            stringResource(Res.string.downloads_delete_title),
            stringResource(Res.string.downloads_delete_body, formatHumanBytes(removal.task.totalBytes ?: removal.task.bytes)),
            stringResource(Res.string.downloads_delete),
        )
        is PendingDownloadRemoval.Album -> Triple(
            stringResource(Res.string.downloads_delete_album_title),
            stringResource(Res.string.downloads_delete_body, formatHumanBytes(removal.group.bytes)),
            stringResource(Res.string.downloads_delete),
        )
        is PendingDownloadRemoval.Song -> Triple(
            stringResource(Res.string.downloads_delete_song_title, removal.task.title),
            stringResource(Res.string.downloads_delete_body, formatHumanBytes(removal.task.totalBytes ?: removal.task.bytes)),
            stringResource(Res.string.downloads_delete),
        )
        is PendingDownloadRemoval.Charged -> Triple(
            stringResource(Res.string.downloads_cancel_title),
            stringResource(Res.string.downloads_cancel_charged_body),
            stringResource(Res.string.downloads_cancel),
        )
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = actionLabel,
                danger = true,
                onClick = onConfirm,
            )
        },
    )
}

@Composable
private fun downloadErrorText(code: String?): String = when (code) {
    "insufficient_quota" -> stringResource(Res.string.download_error_quota)
    "login_required", "login_expired" -> stringResource(Res.string.download_error_login)
    "disk_space" -> stringResource(Res.string.download_error_space)
    "album_too_large" -> stringResource(Res.string.download_error_album_size)
    "missing_index" -> stringResource(Res.string.download_error_index)
    "confirmation_required", "confirmation_changed" -> stringResource(Res.string.download_error_confirm)
    "range_invalid" -> stringResource(Res.string.download_error_range)
    "range_missing" -> stringResource(Res.string.download_error_range_missing)
    "range_ambiguous" -> stringResource(Res.string.download_error_range_ambiguous)
    "file_missing" -> stringResource(Res.string.download_error_file_missing)
    "no_source", "invalid_item" -> stringResource(Res.string.download_error_source)
    "rate_limited" -> stringResource(Res.string.error_rate_limited)
    "network", "http_error" -> stringResource(Res.string.error_network)
    else -> stringResource(Res.string.error_generic)
}

private fun formatCompactDuration(seconds: Double): String {
    val safe = seconds.toInt().coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    fun pad(v: Int) = if (v < 10) "0$v" else "$v"
    return if (h > 0) "$h:${pad(m)}:${pad(s)}" else "${pad(m)}:${pad(s)}"
}

/** Formats byte counts into compact human-readable strings (`KB`, `MB`, `GB`). */
fun formatHumanBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> "${((bytes / gb) * 10).toInt() / 10.0} GB"
        bytes >= mb -> "${((bytes / mb) * 10).toInt() / 10.0} MB"
        bytes >= kb -> "${((bytes / kb) * 10).toInt() / 10.0} KB"
        else -> "$bytes B"
    }
}
