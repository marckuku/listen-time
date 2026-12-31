package io.github.marckuku.listentime.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.media.BookmarkEntry
import io.github.marckuku.listentime.core.media.BookmarkEpisode
import io.github.marckuku.listentime.core.media.ListenRecord
import io.github.marckuku.listentime.core.media.MusicLibrary
import io.github.marckuku.listentime.core.media.UserSheet
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.MusicSheet
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.batch_clear_selection
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_manage
import io.github.marckuku.listentime.shared.generated.resources.bookmark_delete_action
import io.github.marckuku.listentime.shared.generated.resources.bookmark_delete_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete
import io.github.marckuku.listentime.shared.generated.resources.downloads_open_album
import io.github.marckuku.listentime.shared.generated.resources.history_clear
import io.github.marckuku.listentime.shared.generated.resources.history_clear_body
import io.github.marckuku.listentime.shared.generated.resources.history_clear_confirm
import io.github.marckuku.listentime.shared.generated.resources.history_clear_title
import io.github.marckuku.listentime.shared.generated.resources.history_finished
import io.github.marckuku.listentime.shared.generated.resources.history_select_all
import io.github.marckuku.listentime.shared.generated.resources.history_selected
import io.github.marckuku.listentime.shared.generated.resources.library_bookmarks_empty
import io.github.marckuku.listentime.shared.generated.resources.library_continue
import io.github.marckuku.listentime.shared.generated.resources.library_filter_all
import io.github.marckuku.listentime.shared.generated.resources.library_filter_listen
import io.github.marckuku.listentime.shared.generated.resources.library_filter_music
import io.github.marckuku.listentime.shared.generated.resources.library_liked_count
import io.github.marckuku.listentime.shared.generated.resources.library_liked_title
import io.github.marckuku.listentime.shared.generated.resources.library_manage_sheets
import io.github.marckuku.listentime.shared.generated.resources.library_recent
import io.github.marckuku.listentime.shared.generated.resources.library_recent_empty
import io.github.marckuku.listentime.shared.generated.resources.library_search
import io.github.marckuku.listentime.shared.generated.resources.library_search_section
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_create
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_delete
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_import
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_name
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_new
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_songs_empty
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_empty
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_mine
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_starred
import io.github.marckuku.listentime.shared.generated.resources.library_tab_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.library_tab_music
import io.github.marckuku.listentime.shared.generated.resources.library_tab_recent
import io.github.marckuku.listentime.shared.generated.resources.library_unstar
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_cloud
import io.github.marckuku.listentime.shared.generated.resources.music_likes_empty
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_down
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_up
import io.github.marckuku.listentime.shared.generated.resources.music_queue_remove
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_rename
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync_added
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync_diff
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync_failed
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync_plugin_unavailable
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync_removed
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_sync_up_to_date
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_syncing
import io.github.marckuku.listentime.shared.generated.resources.music_sheets_delete_title
import io.github.marckuku.listentime.shared.generated.resources.music_tab_albums
import io.github.marckuku.listentime.shared.generated.resources.music_tab_songs
import io.github.marckuku.listentime.shared.generated.resources.music_type_sheet
import io.github.marckuku.listentime.shared.generated.resources.player_more
import io.github.marckuku.listentime.shared.generated.resources.recent_novels
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.settings_action_done
import io.github.marckuku.listentime.shared.generated.resources.tab_discover
import io.github.marckuku.listentime.shared.generated.resources.tab_library
import io.github.marckuku.listentime.shared.music.SharedImportMusicSheetDialog
import io.github.marckuku.listentime.shared.settings.SharedContentModule
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class LibraryTab { Recent, Music, Bookmarks, Cloud }
private enum class RecentFilter { All, Listen, Music, Narration }

/** One stable key per album, song, or narrated book, matching Android `LibraryScreen.recordKey`. */
private fun sharedListenRecordKey(record: ListenRecord): String = "${record.kind.key}:${record.albumId}"

private fun ListenRecord.isFinished(): Boolean =
    durationMs > 0L && positionMs >= (durationMs - 1_000L).coerceAtLeast(0L)

private fun ListenRecord.displayPrimaryTitle(): String = when (kind) {
    ContentKind.Episode -> albumTitle.ifBlank { trackTitle }
    ContentKind.Song -> trackTitle
    ContentKind.Narration -> albumTitle.ifBlank { trackTitle }
}

private fun ListenRecord.displaySecondaryTitle(): String = when (kind) {
    ContentKind.Episode -> if (albumTitle.isNotBlank()) trackTitle else anchor
    ContentKind.Song -> anchor.ifBlank { albumTitle }
    ContentKind.Narration -> if (albumTitle.isNotBlank()) trackTitle else anchor
}

private fun ListenRecord.isCurrentlyPlaying(currentTrackId: String?, currentSongKey: String?): Boolean = when (kind) {
    ContentKind.Episode -> currentTrackId != null && trackId == currentTrackId
    // Match albumId directly to avoid deserializing `record.song` JSON on every recomposition.
    ContentKind.Song -> currentSongKey != null && albumId == currentSongKey
    ContentKind.Narration -> false
}

/**
 * Holds the display order of recent / continue-listening items while the screen stays open,
 * matching Android `LibraryScreen.OpenedKeys`: clicking an item highlights it in place instead
 * of jumping it to position #1 under the user's cursor, while genuinely new items prepend cleanly.
 */
private class SharedOpenedKeys {
    private val shown = ArrayList<String>()

    fun of(keys: List<String>): List<String> {
        val unique = keys.distinct()
        val fresh = unique.filterNot { it in shown }
        shown.retainAll(unique.toSet())
        if (fresh.isNotEmpty()) shown.addAll(0, fresh)
        return shown.toList()
    }
}

private sealed interface MusicCollectionView {
    data object Root : MusicCollectionView
    data object Liked : MusicCollectionView
    data class CustomSheet(val sheetId: String) : MusicCollectionView
}

private fun starredSelectionKey(sheet: MusicSheet): String = "star:${sheet.platform}:${sheet.id}"
private fun userSheetSelectionKey(sheet: UserSheet): String = "mine:${sheet.id}"

/**
 * Shared Library screen aligned with Android Library parity, `harness/rules/ui.md` §4.2–4.4, and `desktop.md`:
 * - Respects `contentModules` enabled/first preference for tab visibility, order, history filters, and search scope;
 * - Supports `Cmd/Ctrl+F` auto-focused debounced search across audiobooks, albums, narration, songs (liked + playlists), playlists, and bookmarks;
 * - Keeps Continue-listening independent from the recent filter chips, uses correct per-kind titles and zero-JSON-parse playing checks;
 * - Music tab uses `SharedDualPaneContent` on `≥840dp` desktop/tablet and single-pane drill-in on compact widths, with full playlist & starred management;
 * - Desktop right-click `SharedMenu` across recent, playlists, songs, bookmarks, and cloud rows, plus `SharedBackHandler` layered Escape handling.
 */
@Composable
fun SharedLibraryScreen(
    graph: AppGraph,
    currentTrackId: String?,
    currentSongKey: String?,
    onResumeRecord: (ListenRecord) -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onOpenStarredSheet: (MusicSheet) -> Unit,
    onOpenBookmark: (BookmarkEntry) -> Unit,
    onOpenAlbum: (Album) -> Unit = {},
    onOpenAnchor: (String) -> Unit = {},
    onPlayTrack: (Track, Long) -> Unit = { _, _ -> },
    onOpenAccounts: () -> Unit = {},
    onShowSnackbar: ((String) -> Unit)? = null,
    searchTriggerNonce: Int = 0,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val bottomInset = LocalSharedBottomInset.current
    val scope = rememberCoroutineScope()

    val contentModules by graph.contentModules.state.collectAsState()
    val listenEnabled = SharedContentModule.Listen in contentModules.enabled
    val musicEnabled = SharedContentModule.Music in contentModules.enabled
    val bookEnabled = SharedContentModule.Book in contentModules.enabled

    val recentHistory by graph.listens.records().collectAsState(initial = emptyList())
    val openedRecentKeys = remember { SharedOpenedKeys() }
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val userSheets by graph.musicLibrary.sheets.collectAsState()
    val starredSheets by graph.musicLibrary.starred.collectAsState()
    val pluginsState by graph.plugins.plugins.collectAsState()

    val canImportSheets = remember(pluginsState) {
        pluginsState.orEmpty().any { it.enabled && "importMusicSheet" in it.info.methods }
    }

    val availableTabs = remember(contentModules) {
        buildList {
            add(LibraryTab.Recent)
            if (contentModules.first == SharedContentModule.Music) {
                if (SharedContentModule.Music in contentModules.enabled) add(LibraryTab.Music)
                if (SharedContentModule.Listen in contentModules.enabled) {
                    add(LibraryTab.Bookmarks)
                    add(LibraryTab.Cloud)
                }
            } else {
                if (SharedContentModule.Listen in contentModules.enabled) {
                    add(LibraryTab.Bookmarks)
                    add(LibraryTab.Cloud)
                }
                if (SharedContentModule.Music in contentModules.enabled) add(LibraryTab.Music)
            }
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(LibraryTab.Recent) }
    LaunchedEffect(availableTabs) {
        if (activeTab !in availableTabs) activeTab = LibraryTab.Recent
    }

    var recentFilter by rememberSaveable { mutableStateOf(RecentFilter.All) }
    var musicView by remember { mutableStateOf<MusicCollectionView>(MusicCollectionView.Root) }
    var bookmarks by remember { mutableStateOf<List<BookmarkEntry>>(emptyList()) }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchTriggerNonce) {
        if (searchTriggerNonce > 0) {
            searchOpen = true
        }
    }
    LaunchedEffect(searchOpen, searchTriggerNonce) {
        if (searchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(180L)
            debouncedQuery = searchQuery.trim()
        }
    }

    var showCreateSheetDialog by remember { mutableStateOf(false) }
    var showImportSheetDialog by remember { mutableStateOf(false) }
    var newSheetName by remember { mutableStateOf("") }
    var renameSheetCandidate by remember { mutableStateOf<UserSheet?>(null) }
    var renameSheetText by remember { mutableStateOf("") }
    var deleteSheetCandidate by remember { mutableStateOf<UserSheet?>(null) }
    var unstarSheetCandidate by remember { mutableStateOf<MusicSheet?>(null) }
    var deleteBookmarkCandidate by remember { mutableStateOf<BookmarkEntry?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    var managingSheets by remember { mutableStateOf(false) }
    var selectedSheetKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteSheetsDialog by remember { mutableStateOf(false) }

    var syncingSheetId by remember { mutableStateOf<String?>(null) }
    var syncStatusMessage by remember { mutableStateOf<String?>(null) }

    val allManageableSheetKeys = remember(userSheets, starredSheets) {
        buildSet {
            userSheets.forEach { add(userSheetSelectionKey(it)) }
            starredSheets.forEach { add(starredSelectionKey(it)) }
        }
    }
    LaunchedEffect(allManageableSheetKeys) {
        if (managingSheets) {
            selectedSheetKeys = selectedSheetKeys.intersect(allManageableSheetKeys)
            if (allManageableSheetKeys.isEmpty()) managingSheets = false
        }
    }

    // Layered Esc dismissal matching `desktop.md` §2.2
    SharedBackHandler(enabled = !spec.isDualPane && activeTab == LibraryTab.Music && musicView != MusicCollectionView.Root) {
        musicView = MusicCollectionView.Root
    }
    SharedBackHandler(enabled = managingSheets) {
        managingSheets = false
        selectedSheetKeys = emptySet()
    }
    SharedBackHandler(enabled = searchOpen) {
        searchOpen = false
        searchQuery = ""
    }

    fun refreshBookmarks() {
        scope.launch {
            bookmarks = runCatching { graph.bookmarks.all() }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(Unit) { refreshBookmarks() }
    LaunchedEffect(activeTab) {
        if (activeTab == LibraryTab.Bookmarks) refreshBookmarks()
        if (activeTab != LibraryTab.Music) {
            managingSheets = false
            selectedSheetKeys = emptySet()
        }
    }

    fun syncImported(sheet: UserSheet) {
        val source = sheet.importSource ?: return
        if (syncingSheetId != null) return
        val enabled = pluginsState.orEmpty().any { it.enabled && it.platform == source.platform }
        if (!enabled) {
            scope.launch { syncStatusMessage = getString(Res.string.music_sheet_sync_plugin_unavailable) }
            return
        }
        syncingSheetId = sheet.id
        syncStatusMessage = null
        scope.launch {
            try {
                val res = graph.musicCatalog.importSheet(source.platform, source.url)
                val diff = graph.musicLibrary.syncImportedSheet(sheet.id, res.songs, source.platform)
                syncStatusMessage = when {
                    diff == null -> getString(Res.string.music_sheet_sync_failed)
                    diff.added == 0 && diff.removed == 0 -> getString(Res.string.music_sheet_sync_up_to_date)
                    diff.added > 0 && diff.removed == 0 -> getString(Res.string.music_sheet_sync_added, diff.added)
                    diff.added == 0 && diff.removed > 0 -> getString(Res.string.music_sheet_sync_removed, diff.removed)
                    else -> getString(Res.string.music_sheet_sync_diff, diff.added, diff.removed)
                }
            } catch (_: Throwable) {
                syncStatusMessage = getString(Res.string.music_sheet_sync_failed)
            } finally {
                syncingSheetId = null
            }
        }
    }

    val moduleHistory = remember(recentHistory, listenEnabled, musicEnabled, bookEnabled) {
        recentHistory.filter { rec ->
            when (rec.kind) {
                ContentKind.Episode -> listenEnabled
                ContentKind.Song -> musicEnabled
                ContentKind.Narration -> bookEnabled
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1080.dp)
                .fillMaxSize()
                .padding(start = spec.pagePadding, end = spec.pagePadding, top = 14.dp),
        ) {
            // Top bar: cleanly swaps to batch selection header when managing playlists
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (managingSheets && !searchOpen && activeTab == LibraryTab.Music) {
                    Text(
                        text = stringResource(Res.string.history_selected, selectedSheetKeys.size),
                        style = MaterialTheme.typography.headlineSmall.sharedTabular(),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    val allSelected = allManageableSheetKeys.isNotEmpty() && selectedSheetKeys.size == allManageableSheetKeys.size
                    SharedSettingsPillButton(
                        label = stringResource(
                            if (allSelected) Res.string.batch_clear_selection else Res.string.history_select_all,
                        ),
                        neutral = true,
                        onClick = {
                            selectedSheetKeys = if (allSelected) emptySet() else allManageableSheetKeys
                        },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.downloads_delete),
                        danger = true,
                        enabled = selectedSheetKeys.isNotEmpty(),
                        onClick = { showBatchDeleteSheetsDialog = true },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.settings_action_done),
                        primary = true,
                        onClick = {
                            managingSheets = false
                            selectedSheetKeys = emptySet()
                        },
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.tab_library),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (!searchOpen && activeTab == LibraryTab.Recent && moduleHistory.isNotEmpty()) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.history_clear),
                            neutral = true,
                            onClick = { showClearHistoryDialog = true },
                        )
                    }
                    if (!searchOpen && activeTab == LibraryTab.Music && (spec.isDualPane || musicView == MusicCollectionView.Root) && allManageableSheetKeys.isNotEmpty()) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.library_manage_sheets),
                            neutral = true,
                            onClick = {
                                managingSheets = true
                                selectedSheetKeys = emptySet()
                            },
                        )
                    }
                    SharedTopGlassIconButton(
                        icon = if (searchOpen) SharedIcons.Outlined.Close else SharedIcons.Outlined.Search,
                        contentDescription = stringResource(if (searchOpen) Res.string.action_close else Res.string.library_search),
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                    )
                }
            }

            if (searchOpen) {
                Spacer(Modifier.height(10.dp))
                SharedSearchFieldRow(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(Res.string.library_search),
                    onSubmit = { debouncedQuery = searchQuery.trim() },
                    onClear = { searchQuery = "" },
                    onBack = {
                        searchOpen = false
                        searchQuery = ""
                    },
                    focusRequester = searchFocusRequester,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                LibrarySearchResultsPane(
                    query = debouncedQuery,
                    listenEnabled = listenEnabled,
                    musicEnabled = musicEnabled,
                    bookEnabled = bookEnabled,
                    recentHistory = moduleHistory,
                    likedSongs = likedSongs,
                    userSheets = userSheets,
                    starredSheets = starredSheets,
                    bookmarks = bookmarks,
                    currentTrackId = currentTrackId,
                    currentSongKey = currentSongKey,
                    onResumeRecord = onResumeRecord,
                    onOpenAlbum = onOpenAlbum,
                    onPlaySong = onPlaySong,
                    onOpenLiked = {
                        searchOpen = false
                        searchQuery = ""
                        if (musicEnabled) {
                            activeTab = LibraryTab.Music
                            musicView = MusicCollectionView.Liked
                        }
                    },
                    onOpenUserSheet = { sheet ->
                        searchOpen = false
                        searchQuery = ""
                        if (musicEnabled) {
                            activeTab = LibraryTab.Music
                            musicView = MusicCollectionView.CustomSheet(sheet.id)
                        }
                    },
                    onOpenStarredSheet = onOpenStarredSheet,
                    onOpenBookmark = onOpenBookmark,
                )
                return
            }

            Spacer(Modifier.height(10.dp))

            val tabLabels = availableTabs.map { tab ->
                stringResource(
                    when (tab) {
                        LibraryTab.Recent -> Res.string.library_tab_recent
                        LibraryTab.Music -> Res.string.library_tab_music
                        LibraryTab.Bookmarks -> Res.string.library_tab_bookmarks
                        LibraryTab.Cloud -> Res.string.listen_tab_cloud
                    },
                )
            }
            SharedScrollingTabs(
                labels = tabLabels,
                selected = availableTabs.indexOf(activeTab).coerceAtLeast(0),
                onSelect = { idx ->
                    val next = availableTabs[idx]
                    activeTab = next
                    if (next == LibraryTab.Music && !spec.isDualPane) {
                        musicView = MusicCollectionView.Root
                    }
                },
            )

            Spacer(Modifier.height(12.dp))

            when (activeTab) {
                LibraryTab.Recent -> {
                    val orderedHistory = remember(moduleHistory) {
                        if (moduleHistory.isEmpty()) {
                            emptyList()
                        } else {
                            val latestByKey = LinkedHashMap<String, ListenRecord>()
                            for (record in moduleHistory) {
                                val k = sharedListenRecordKey(record)
                                if (k !in latestByKey) latestByKey[k] = record
                            }
                            openedRecentKeys.of(latestByKey.keys.toList()).mapNotNull(latestByKey::get)
                        }
                    }
                    val hasEpisodes = remember(orderedHistory) { orderedHistory.any { it.kind == ContentKind.Episode } }
                    val hasSongs = remember(orderedHistory) { orderedHistory.any { it.kind == ContentKind.Song } }
                    val hasNarrations = remember(orderedHistory) { orderedHistory.any { it.kind == ContentKind.Narration } }
                    val presentKinds = (if (hasEpisodes) 1 else 0) + (if (hasSongs) 1 else 0) + (if (hasNarrations) 1 else 0)
                    val effectiveFilter = when {
                        presentKinds < 2 -> RecentFilter.All
                        recentFilter == RecentFilter.Listen && !hasEpisodes -> RecentFilter.All
                        recentFilter == RecentFilter.Music && !hasSongs -> RecentFilter.All
                        recentFilter == RecentFilter.Narration && !hasNarrations -> RecentFilter.All
                        else -> recentFilter
                    }

                    // Continue listening stays anchored to the unfiltered ordered history (never shifts when filtering below).
                    val continueCards = remember(orderedHistory) { orderedHistory.take(10) }
                    val filtered = remember(orderedHistory, effectiveFilter) {
                        orderedHistory.filter { rec ->
                            when (effectiveFilter) {
                                RecentFilter.All -> true
                                RecentFilter.Listen -> rec.kind == ContentKind.Episode
                                RecentFilter.Music -> rec.kind == ContentKind.Song
                                RecentFilter.Narration -> rec.kind == ContentKind.Narration
                            }
                        }.take(100)
                    }

                    if (orderedHistory.isEmpty()) {
                        LibraryEmptyCard(stringResource(Res.string.library_recent_empty))
                    } else {
                        val useTwoCols = spec.isDualPane
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomInset),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (continueCards.isNotEmpty()) {
                                item(key = "continue_section") {
                                    Text(
                                        text = stringResource(Res.string.library_continue),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        items(continueCards, key = { "cont:${sharedListenRecordKey(it)}" }) { record ->
                                            ContinueListenCard(
                                                record = record,
                                                showKindBadge = presentKinds >= 2,
                                                isPlaying = record.isCurrentlyPlaying(currentTrackId, currentSongKey),
                                                onClick = { onResumeRecord(record) },
                                                onOpenAlbum = if (record.kind == ContentKind.Episode && record.albumId.isNotBlank()) {
                                                    {
                                                        onOpenAlbum(
                                                            Album(
                                                                id = record.albumId,
                                                                title = record.albumTitle.ifBlank { record.trackTitle },
                                                                artist = record.anchor,
                                                                coverUrl = record.coverUrl,
                                                            ),
                                                        )
                                                    }
                                                } else null,
                                                onRemove = {
                                                    scope.launch { graph.listens.remove(record) }
                                                },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                }
                            }

                            if (presentKinds >= 2) {
                                item(key = "recent_filters") {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    ) {
                                        item(key = "f_all") {
                                            SharedBrowseChip(
                                                label = stringResource(Res.string.library_filter_all),
                                                selected = effectiveFilter == RecentFilter.All,
                                                onClick = { recentFilter = RecentFilter.All },
                                            )
                                        }
                                        if (hasEpisodes) {
                                            item(key = "f_listen") {
                                                SharedBrowseChip(
                                                    label = stringResource(Res.string.library_filter_listen),
                                                    selected = effectiveFilter == RecentFilter.Listen,
                                                    onClick = { recentFilter = RecentFilter.Listen },
                                                )
                                            }
                                        }
                                        if (hasSongs) {
                                            item(key = "f_music") {
                                                SharedBrowseChip(
                                                    label = stringResource(Res.string.library_filter_music),
                                                    selected = effectiveFilter == RecentFilter.Music,
                                                    onClick = { recentFilter = RecentFilter.Music },
                                                )
                                            }
                                        }
                                        if (hasNarrations) {
                                            item(key = "f_narration") {
                                                SharedBrowseChip(
                                                    label = stringResource(Res.string.recent_novels),
                                                    selected = effectiveFilter == RecentFilter.Narration,
                                                    onClick = { recentFilter = RecentFilter.Narration },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "recent_list_header") {
                                Text(
                                    text = stringResource(Res.string.library_recent),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                )
                            }

                            if (useTwoCols) {
                                val pairs = filtered.chunked(2)
                                items(pairs, key = { pair -> pair.joinToString("|") { sharedListenRecordKey(it) } }) { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        pair.forEach { record ->
                                            Column(Modifier.weight(1f)) {
                                                RecentHistoryRow(
                                                    record = record,
                                                    showKindBadge = effectiveFilter == RecentFilter.All && presentKinds >= 2,
                                                    isPlaying = record.isCurrentlyPlaying(currentTrackId, currentSongKey),
                                                    onClick = { onResumeRecord(record) },
                                                    onOpenAlbum = if (record.kind == ContentKind.Episode && record.albumId.isNotBlank()) {
                                                        {
                                                            onOpenAlbum(
                                                                Album(
                                                                    id = record.albumId,
                                                                    title = record.albumTitle.ifBlank { record.trackTitle },
                                                                    artist = record.anchor,
                                                                    coverUrl = record.coverUrl,
                                                                ),
                                                            )
                                                        }
                                                    } else null,
                                                    onRemove = { scope.launch { graph.listens.remove(record) } },
                                                )
                                                SharedMediaHairlineDivider(startIndent = 64.dp)
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(filtered, key = { sharedListenRecordKey(it) }) { record ->
                                    RecentHistoryRow(
                                        record = record,
                                        showKindBadge = effectiveFilter == RecentFilter.All && presentKinds >= 2,
                                        isPlaying = record.isCurrentlyPlaying(currentTrackId, currentSongKey),
                                        onClick = { onResumeRecord(record) },
                                        onOpenAlbum = if (record.kind == ContentKind.Episode && record.albumId.isNotBlank()) {
                                            {
                                                onOpenAlbum(
                                                    Album(
                                                        id = record.albumId,
                                                        title = record.albumTitle.ifBlank { record.trackTitle },
                                                        artist = record.anchor,
                                                        coverUrl = record.coverUrl,
                                                    ),
                                                )
                                            }
                                        } else null,
                                        onRemove = { scope.launch { graph.listens.remove(record) } },
                                    )
                                    SharedMediaHairlineDivider(startIndent = 64.dp)
                                }
                            }
                        }
                    }
                }

                LibraryTab.Music -> {
                    val banner = syncStatusMessage
                    if (!banner.isNullOrBlank()) {
                        val palette = rememberSharedSettingsPalette()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = banner,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(onClick = { syncStatusMessage = null }, role = Role.Button),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = SharedIcons.Outlined.Close,
                                        contentDescription = stringResource(Res.string.action_close),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    val activeDualSelection = when (val cur = musicView) {
                        MusicCollectionView.Root -> MusicCollectionView.Liked
                        MusicCollectionView.Liked -> MusicCollectionView.Liked
                        is MusicCollectionView.CustomSheet -> {
                            if (userSheets.any { it.id == cur.sheetId }) cur else MusicCollectionView.Liked
                        }
                    }

                    val musicIndexPane: @Composable () -> Unit = {
                        MusicIndexListPane(
                            likedSongs = likedSongs,
                            userSheets = userSheets,
                            starredSheets = starredSheets,
                            selectedView = if (spec.isDualPane) activeDualSelection else null,
                            managingSheets = managingSheets,
                            selectedSheetKeys = selectedSheetKeys,
                            syncingSheetId = syncingSheetId,
                            canImportSheets = canImportSheets,
                            bottomInset = bottomInset,
                            onToggleSelectKey = { key ->
                                selectedSheetKeys = if (key in selectedSheetKeys) {
                                    selectedSheetKeys - key
                                } else {
                                    selectedSheetKeys + key
                                }
                            },
                            onOpenLiked = { musicView = MusicCollectionView.Liked },
                            onPlayLiked = {
                                if (likedSongs.isNotEmpty()) onPlaySong(likedSongs.first(), likedSongs)
                            },
                            onOpenUserSheet = { sheet -> musicView = MusicCollectionView.CustomSheet(sheet.id) },
                            onOpenStarredSheet = onOpenStarredSheet,
                            onCreateSheet = { showCreateSheetDialog = true },
                            onImportSheet = { showImportSheetDialog = true },
                            onSyncSheet = ::syncImported,
                            onRenameSheet = { sheet ->
                                renameSheetCandidate = sheet
                                renameSheetText = sheet.name
                            },
                            onDeleteSheet = { sheet -> deleteSheetCandidate = sheet },
                            onUnstarSheet = { sheet -> unstarSheetCandidate = sheet },
                            onMoveUserSheet = { from, to -> graph.musicLibrary.moveSheet(from, to) },
                            onMoveStarredSheet = { from, to -> graph.musicLibrary.moveStarred(from, to) },
                        )
                    }

                    val musicDetailPane: @Composable (MusicCollectionView, Boolean) -> Unit = { view, showBack ->
                        when (view) {
                            MusicCollectionView.Root, MusicCollectionView.Liked -> {
                                MusicSongCollectionPane(
                                    title = stringResource(Res.string.library_liked_title),
                                    emptyText = stringResource(Res.string.music_likes_empty),
                                    songs = likedSongs,
                                    currentSongKey = currentSongKey,
                                    showBack = showBack,
                                    onBack = { musicView = MusicCollectionView.Root },
                                    onPlaySong = onPlaySong,
                                    onRemoveSong = { graph.musicLibrary.unlike(it) },
                                    onMoveSong = { from, to -> graph.musicLibrary.moveSong(MusicLibrary.LikesId, from, to) },
                                )
                            }
                            is MusicCollectionView.CustomSheet -> {
                                val sheet = userSheets.firstOrNull { it.id == view.sheetId }
                                if (sheet == null) {
                                    musicView = MusicCollectionView.Root
                                } else {
                                    MusicSongCollectionPane(
                                        title = sheet.name,
                                        emptyText = stringResource(Res.string.library_sheet_songs_empty),
                                        songs = sheet.songs,
                                        currentSongKey = currentSongKey,
                                        showBack = showBack,
                                        onBack = { musicView = MusicCollectionView.Root },
                                        onPlaySong = onPlaySong,
                                        onRemoveSong = { graph.musicLibrary.removeSongs(sheet.id, listOf(it)) },
                                        onMoveSong = { from, to -> graph.musicLibrary.moveSong(sheet.id, from, to) },
                                        onRename = {
                                            renameSheetCandidate = sheet
                                            renameSheetText = sheet.name
                                        },
                                        onSync = sheet.importSource?.let { { syncImported(sheet) } },
                                        syncing = syncingSheetId == sheet.id,
                                    )
                                }
                            }
                        }
                    }

                    if (spec.isDualPane) {
                        SharedDualPaneContent(
                            listPane = musicIndexPane,
                            detailPane = {
                                Box(Modifier.fillMaxSize().padding(start = 16.dp)) {
                                    musicDetailPane(activeDualSelection, false)
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    } else {
                        if (musicView == MusicCollectionView.Root) {
                            musicIndexPane()
                        } else {
                            musicDetailPane(musicView, true)
                        }
                    }
                }

                LibraryTab.Bookmarks -> {
                    if (bookmarks.isEmpty()) {
                        LibraryEmptyCard(stringResource(Res.string.library_bookmarks_empty))
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomInset),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(bookmarks, key = { "${it.albumId}:${it.trackId}:${it.createdAtMs}:${it.positionMs}" }) { bm ->
                                BookmarkRow(
                                    bm = bm,
                                    onClick = { onOpenBookmark(bm) },
                                    onOpenAlbum = bm.albumId.takeIf { it.isNotBlank() }?.let { albumId ->
                                        {
                                            onOpenAlbum(
                                                Album(
                                                    id = albumId,
                                                    title = bm.source.albumTitle.ifBlank { albumId },
                                                    artist = bm.source.anchor,
                                                    coverUrl = bm.source.coverUrl,
                                                ),
                                            )
                                        }
                                    },
                                    onDelete = { deleteBookmarkCandidate = bm },
                                )
                                SharedMediaHairlineDivider(startIndent = 64.dp)
                            }
                        }
                    }
                }

                LibraryTab.Cloud -> {
                    SharedLibraryCloudPanel(
                        graph = graph,
                        currentTrackId = currentTrackId,
                        onOpenAlbum = onOpenAlbum,
                        onOpenAnchor = onOpenAnchor,
                        onPlayTrack = onPlayTrack,
                        onOpenAccounts = onOpenAccounts,
                    )
                }
            }
        }
    }

    if (showCreateSheetDialog) {
        val createFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { createFocus.requestFocus() } }
        fun submitCreateSheet() {
            if (newSheetName.isBlank()) return
            graph.musicLibrary.createSheet(newSheetName.trim())
            newSheetName = ""
            showCreateSheetDialog = false
        }
        XmAlertDialog(
            onDismissRequest = { showCreateSheetDialog = false },
            title = { Text(stringResource(Res.string.library_sheet_new)) },
            text = {
                SharedXmTextField(
                    value = newSheetName,
                    onValueChange = { newSheetName = it },
                    placeholder = stringResource(Res.string.library_sheet_name),
                    imeAction = ImeAction.Done,
                    onImeAction = ::submitCreateSheet,
                    modifier = Modifier.fillMaxWidth().focusRequester(createFocus),
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.library_sheet_create),
                    primary = true,
                    enabled = newSheetName.isNotBlank(),
                    onClick = ::submitCreateSheet,
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showCreateSheetDialog = false },
                )
            },
        )
    }

    if (showImportSheetDialog) {
        SharedImportMusicSheetDialog(
            graph = graph,
            onDismiss = { showImportSheetDialog = false },
            onImported = { sheetId ->
                musicView = MusicCollectionView.CustomSheet(sheetId)
            },
        )
    }

    renameSheetCandidate?.let { sheet ->
        val renameFocus = remember(sheet.id) { FocusRequester() }
        LaunchedEffect(sheet.id) { runCatching { renameFocus.requestFocus() } }
        fun submitRename() {
            val next = renameSheetText.trim()
            if (next.isEmpty()) return
            graph.musicLibrary.renameSheet(sheet.id, next)
            renameSheetCandidate = null
        }
        XmAlertDialog(
            onDismissRequest = { renameSheetCandidate = null },
            title = { Text(stringResource(Res.string.music_sheet_rename)) },
            text = {
                SharedXmTextField(
                    value = renameSheetText,
                    onValueChange = { renameSheetText = it },
                    placeholder = stringResource(Res.string.library_sheet_name),
                    imeAction = ImeAction.Done,
                    onImeAction = ::submitRename,
                    modifier = Modifier.fillMaxWidth().focusRequester(renameFocus),
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    enabled = renameSheetText.isNotBlank(),
                    onClick = ::submitRename,
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { renameSheetCandidate = null },
                )
            },
        )
    }

    deleteSheetCandidate?.let { sheet ->
        XmAlertDialog(
            onDismissRequest = { deleteSheetCandidate = null },
            title = { Text(stringResource(Res.string.library_sheet_delete)) },
            text = { Text(sheet.name) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.library_sheet_delete),
                    danger = true,
                    onClick = {
                        graph.musicLibrary.deleteSheets(listOf(sheet.id))
                        deleteSheetCandidate = null
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { deleteSheetCandidate = null },
                )
            },
        )
    }

    unstarSheetCandidate?.let { sheet ->
        XmAlertDialog(
            onDismissRequest = { unstarSheetCandidate = null },
            title = { Text(stringResource(Res.string.library_unstar)) },
            text = { Text(sheet.title) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.library_unstar),
                    danger = true,
                    onClick = {
                        graph.musicLibrary.unstar(sheet)
                        unstarSheetCandidate = null
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { unstarSheetCandidate = null },
                )
            },
        )
    }

    deleteBookmarkCandidate?.let { bm ->
        XmAlertDialog(
            onDismissRequest = { deleteBookmarkCandidate = null },
            title = { Text(stringResource(Res.string.bookmark_delete_title)) },
            text = {
                Text(
                    text = bm.note.ifBlank { bm.source.trackTitle.ifBlank { bm.trackId } },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.bookmark_delete_action),
                    danger = true,
                    onClick = {
                        deleteBookmarkCandidate = null
                        scope.launch {
                            val match = runCatching {
                                graph.bookmarks.list(BookmarkEpisode(bm.albumId, bm.trackId))
                                    .firstOrNull {
                                        it.createdAtMs == bm.createdAtMs &&
                                            it.positionMs == bm.positionMs &&
                                            it.note == bm.note
                                    }
                            }.getOrNull()
                            if (match != null) {
                                runCatching { graph.bookmarks.delete(match) }
                            }
                            bookmarks = runCatching { graph.bookmarks.all() }.getOrDefault(emptyList())
                        }
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { deleteBookmarkCandidate = null },
                )
            },
        )
    }

    if (showBatchDeleteSheetsDialog) {
        val chosenUser = userSheets.filter { userSheetSelectionKey(it) in selectedSheetKeys }
        val chosenStarred = starredSheets.filter { starredSelectionKey(it) in selectedSheetKeys }
        val names = (chosenUser.map { it.name } + chosenStarred.map { it.title }).joinToString(", ")
        XmAlertDialog(
            onDismissRequest = { showBatchDeleteSheetsDialog = false },
            title = { Text(stringResource(Res.string.music_sheets_delete_title)) },
            text = {
                Text(
                    text = names,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.downloads_delete),
                    danger = true,
                    onClick = {
                        if (chosenUser.isNotEmpty()) {
                            graph.musicLibrary.deleteSheets(chosenUser.map { it.id })
                        }
                        chosenStarred.forEach { graph.musicLibrary.unstar(it) }
                        selectedSheetKeys = emptySet()
                        managingSheets = false
                        showBatchDeleteSheetsDialog = false
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showBatchDeleteSheetsDialog = false },
                )
            },
        )
    }

    if (showClearHistoryDialog) {
        XmAlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(Res.string.history_clear_title)) },
            text = { Text(stringResource(Res.string.history_clear_body)) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.history_clear_confirm),
                    danger = true,
                    onClick = {
                        scope.launch {
                            val preserved = recentHistory.filterNot { rec ->
                                when (rec.kind) {
                                    ContentKind.Episode -> listenEnabled
                                    ContentKind.Song -> musicEnabled
                                    ContentKind.Narration -> bookEnabled
                                }
                            }
                            graph.listens.replaceAll(preserved)
                            onShowSnackbar?.invoke(getString(Res.string.history_clear_confirm))
                        }
                        showClearHistoryDialog = false
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showClearHistoryDialog = false },
                )
            },
        )
    }
}

@Composable
private fun CoverWithKindBadge(
    url: String?,
    kind: ContentKind,
    showBadge: Boolean,
    size: androidx.compose.ui.unit.Dp,
) {
    val fallback = when (kind) {
        ContentKind.Song -> SharedIcons.Outlined.MusicNote
        ContentKind.Narration -> SharedIcons.Outlined.MenuBook
        ContentKind.Episode -> SharedIcons.Outlined.Headphones
    }
    Box(modifier = Modifier.size(size)) {
        SharedArtworkImage(
            url = url,
            shape = RoundedCornerShape(10.dp),
            fallbackIcon = fallback,
            modifier = Modifier.fillMaxSize(),
        )
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = fallback,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
private fun ContinueListenCard(
    record: ListenRecord,
    showKindBadge: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val density = LocalDensity.current
    val finished = record.isFinished()
    val progress = if (record.durationMs > 0L) {
        (record.positionMs.toFloat() / record.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    var menuOpen by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Box(
        modifier = Modifier.onSecondaryClick { pos ->
            menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
            menuOpen = true
        },
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.cardSurface,
            modifier = Modifier
                .width(244.dp)
                .sharedPressable(hoverShape = RoundedCornerShape(16.dp), onClick = onClick),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoverWithKindBadge(
                        url = record.coverUrl,
                        kind = record.kind,
                        showBadge = showKindBadge,
                        size = 52.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isPlaying) {
                                SharedPlayingBars(
                                    modifier = Modifier.size(SharedPlayingMarkSize),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Text(
                                text = record.displayPrimaryTitle(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val secondary = record.displaySecondaryTitle()
                        if (secondary.isNotBlank()) {
                            Text(
                                text = secondary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val posText = when {
                            finished -> stringResource(Res.string.history_finished)
                            record.positionMs > 0L -> formatDockTime(record.positionMs)
                            else -> ""
                        }
                        if (posText.isNotBlank()) {
                            Text(
                                text = posText,
                                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                if (record.durationMs > 0L) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        drawStopIndicator = {},
                    )
                }
            }
        }
        SharedMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            offset = menuOffset,
        ) {
            SharedMenuItem(
                text = stringResource(Res.string.action_play),
                onClick = {
                    menuOpen = false
                    onClick()
                },
                icon = SharedIcons.Filled.PlayArrow,
            )
            if (onOpenAlbum != null) {
                SharedMenuItem(
                    text = stringResource(Res.string.downloads_open_album),
                    onClick = {
                        menuOpen = false
                        onOpenAlbum()
                    },
                    icon = SharedIcons.Outlined.Album,
                )
            }
            SharedMenuItem(
                text = stringResource(Res.string.music_queue_remove),
                onClick = {
                    menuOpen = false
                    onRemove()
                },
                icon = SharedIcons.Outlined.Delete,
                destructive = true,
            )
        }
    }
}

@Composable
private fun RecentHistoryRow(
    record: ListenRecord,
    showKindBadge: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val density = LocalDensity.current
    val finished = record.isFinished()
    var menuOpen by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSecondaryClick { pos ->
                menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                menuOpen = true
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
                .padding(vertical = 9.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverWithKindBadge(
                url = record.coverUrl,
                kind = record.kind,
                showBadge = showKindBadge,
                size = 46.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isPlaying) {
                        SharedPlayingBars(
                            modifier = Modifier.size(SharedPlayingMarkSize),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = record.displayPrimaryTitle(),
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val secondary = record.displaySecondaryTitle()
                val posText = when {
                    finished -> stringResource(Res.string.history_finished)
                    record.positionMs > 0L -> formatDockTime(record.positionMs)
                    else -> ""
                }
                val meta = listOfNotNull(
                    secondary.takeIf { it.isNotBlank() },
                    posText.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .sharedPressable(
                        onClick = {
                            menuOffset = DpOffset.Zero
                            menuOpen = true
                        },
                        role = Role.Button,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SharedIcons.Outlined.MoreVert,
                    contentDescription = stringResource(Res.string.player_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        SharedMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            offset = menuOffset,
        ) {
            SharedMenuItem(
                text = stringResource(Res.string.action_play),
                onClick = {
                    menuOpen = false
                    onClick()
                },
                icon = SharedIcons.Filled.PlayArrow,
            )
            if (onOpenAlbum != null) {
                SharedMenuItem(
                    text = stringResource(Res.string.downloads_open_album),
                    onClick = {
                        menuOpen = false
                        onOpenAlbum()
                    },
                    icon = SharedIcons.Outlined.Album,
                )
            }
            SharedMenuItem(
                text = stringResource(Res.string.music_queue_remove),
                onClick = {
                    menuOpen = false
                    onRemove()
                },
                icon = SharedIcons.Outlined.Delete,
                destructive = true,
            )
        }
    }
}

@Composable
private fun MusicIndexListPane(
    likedSongs: List<MusicItem>,
    userSheets: List<UserSheet>,
    starredSheets: List<MusicSheet>,
    selectedView: MusicCollectionView?,
    managingSheets: Boolean,
    selectedSheetKeys: Set<String>,
    syncingSheetId: String?,
    canImportSheets: Boolean,
    bottomInset: androidx.compose.ui.unit.Dp,
    onToggleSelectKey: (String) -> Unit,
    onOpenLiked: () -> Unit,
    onPlayLiked: () -> Unit,
    onOpenUserSheet: (UserSheet) -> Unit,
    onOpenStarredSheet: (MusicSheet) -> Unit,
    onCreateSheet: () -> Unit,
    onImportSheet: () -> Unit,
    onSyncSheet: (UserSheet) -> Unit,
    onRenameSheet: (UserSheet) -> Unit,
    onDeleteSheet: (UserSheet) -> Unit,
    onUnstarSheet: (MusicSheet) -> Unit,
    onMoveUserSheet: (Int, Int) -> Unit,
    onMoveStarredSheet: (Int, Int) -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "liked_card") {
            val isSelected = selectedView == MusicCollectionView.Liked
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) scheme.primary.copy(alpha = if (palette.isDark) 0.16f else 0.10f) else palette.cardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedPressable(
                        hoverShape = RoundedCornerShape(16.dp),
                        onClick = onOpenLiked,
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SharedIcons.Filled.Favorite,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.library_liked_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) scheme.primary else scheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.library_liked_count, likedSongs.size),
                            style = MaterialTheme.typography.bodySmall.sharedTabular(),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    if (likedSongs.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .sharedPressable(onClick = onPlayLiked, role = Role.Button),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = SharedIcons.Outlined.PlayCircle,
                                contentDescription = stringResource(Res.string.action_play),
                                tint = scheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "mine_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.library_sheets_mine, userSheets.size),
                    style = MaterialTheme.typography.titleSmall.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (!managingSheets) {
                    if (canImportSheets) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.library_sheet_import),
                            neutral = true,
                            onClick = onImportSheet,
                        )
                    }
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.library_sheet_new),
                        onClick = onCreateSheet,
                    )
                }
            }
        }

        if (userSheets.isEmpty()) {
            item(key = "mine_empty") {
                LibraryEmptyCard(stringResource(Res.string.library_sheets_empty))
            }
        } else {
            itemsIndexed(userSheets, key = { _, s -> s.id }) { idx, sheet ->
                val isSyncing = syncingSheetId == sheet.id
                val selKey = userSheetSelectionKey(sheet)
                val isSelected = selectedView is MusicCollectionView.CustomSheet && selectedView.sheetId == sheet.id
                var menuOpen by remember { mutableStateOf(false) }
                var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSecondaryClick { pos ->
                            if (!managingSheets) {
                                menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                                menuOpen = true
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) scheme.primary.copy(alpha = if (palette.isDark) 0.14f else 0.08f)
                                else androidx.compose.ui.graphics.Color.Transparent,
                            )
                            .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp)) {
                                if (managingSheets) onToggleSelectKey(selKey) else onOpenUserSheet(sheet)
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (managingSheets) {
                            Checkbox(
                                checked = selKey in selectedSheetKeys,
                                onCheckedChange = { onToggleSelectKey(selKey) },
                            )
                        }
                        SharedArtworkImage(
                            url = sheet.coverUrl,
                            shape = RoundedCornerShape(10.dp),
                            fallbackIcon = SharedIcons.Outlined.QueueMusic,
                            modifier = Modifier.size(46.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = sheet.name,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) scheme.primary else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isSyncing) {
                                    stringResource(Res.string.music_sheet_syncing)
                                } else {
                                    stringResource(Res.string.library_liked_count, sheet.songs.size)
                                },
                                style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        if (managingSheets) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(enabled = idx > 0, onClick = { onMoveUserSheet(idx, idx - 1) }, role = Role.Button),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Filled.KeyboardArrowUp,
                                    contentDescription = stringResource(Res.string.music_queue_move_up),
                                    tint = scheme.onSurfaceVariant.copy(alpha = if (idx > 0) 1f else 0.3f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(enabled = idx < userSheets.lastIndex, onClick = { onMoveUserSheet(idx, idx + 1) }, role = Role.Button),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Filled.KeyboardArrowDown,
                                    contentDescription = stringResource(Res.string.music_queue_move_down),
                                    tint = scheme.onSurfaceVariant.copy(alpha = if (idx < userSheets.lastIndex) 1f else 0.3f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(
                                        onClick = {
                                            menuOffset = DpOffset.Zero
                                            menuOpen = true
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
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        offset = menuOffset,
                    ) {
                        val hasSync = sheet.importSource != null
                        if (hasSync) {
                            SharedMenuItem(
                                text = stringResource(Res.string.music_sheet_sync),
                                onClick = {
                                    menuOpen = false
                                    if (!isSyncing) onSyncSheet(sheet)
                                },
                                icon = SharedIcons.Outlined.Sync,
                            )
                        }
                        SharedMenuItem(
                            text = stringResource(Res.string.music_sheet_rename),
                            onClick = {
                                menuOpen = false
                                onRenameSheet(sheet)
                            },
                            icon = SharedIcons.Outlined.Edit,
                        )
                        SharedMenuItem(
                            text = stringResource(Res.string.library_sheet_delete),
                            onClick = {
                                menuOpen = false
                                onDeleteSheet(sheet)
                            },
                            icon = SharedIcons.Outlined.Delete,
                            destructive = true,
                        )
                    }
                }
                SharedMediaHairlineDivider(startIndent = 64.dp)
            }
        }

        if (starredSheets.isNotEmpty()) {
            item(key = "starred_header") {
                Text(
                    text = stringResource(Res.string.library_sheets_starred, starredSheets.size),
                    style = MaterialTheme.typography.titleSmall.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            itemsIndexed(starredSheets, key = { _, s -> "${s.platform}:${s.id}" }) { idx, sheet ->
                val selKey = starredSelectionKey(sheet)
                var menuOpen by remember { mutableStateOf(false) }
                var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSecondaryClick { pos ->
                            if (!managingSheets) {
                                menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                                menuOpen = true
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                if (managingSheets) onToggleSelectKey(selKey) else onOpenStarredSheet(sheet)
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (managingSheets) {
                            Checkbox(
                                checked = selKey in selectedSheetKeys,
                                onCheckedChange = { onToggleSelectKey(selKey) },
                            )
                        }
                        SharedArtworkImage(
                            url = sheet.coverUrl,
                            shape = RoundedCornerShape(10.dp),
                            fallbackIcon = SharedIcons.Outlined.MusicNote,
                            modifier = Modifier.size(46.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = sheet.title,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = sheet.artist.ifBlank { sheet.platform },
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (managingSheets) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(enabled = idx > 0, onClick = { onMoveStarredSheet(idx, idx - 1) }, role = Role.Button),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Filled.KeyboardArrowUp,
                                    contentDescription = stringResource(Res.string.music_queue_move_up),
                                    tint = scheme.onSurfaceVariant.copy(alpha = if (idx > 0) 1f else 0.3f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(enabled = idx < starredSheets.lastIndex, onClick = { onMoveStarredSheet(idx, idx + 1) }, role = Role.Button),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Filled.KeyboardArrowDown,
                                    contentDescription = stringResource(Res.string.music_queue_move_down),
                                    tint = scheme.onSurfaceVariant.copy(alpha = if (idx < starredSheets.lastIndex) 1f else 0.3f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(
                                        onClick = {
                                            menuOffset = DpOffset.Zero
                                            menuOpen = true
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
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        offset = menuOffset,
                    ) {
                        SharedMenuItem(
                            text = stringResource(Res.string.library_unstar),
                            onClick = {
                                menuOpen = false
                                onUnstarSheet(sheet)
                            },
                            icon = SharedIcons.Outlined.Delete,
                            destructive = true,
                        )
                    }
                }
                SharedMediaHairlineDivider(startIndent = 64.dp)
            }
        }
    }
}

@Composable
private fun BookmarkRow(
    bm: BookmarkEntry,
    onClick: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val density = LocalDensity.current
    var menuOpen by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSecondaryClick { pos ->
                menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                menuOpen = true
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
                .padding(vertical = 10.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedArtworkImage(
                url = bm.source.coverUrl,
                shape = RoundedCornerShape(10.dp),
                fallbackIcon = SharedIcons.Outlined.BookmarkBorder,
                modifier = Modifier.size(46.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = bm.source.trackTitle.ifBlank { bm.trackId },
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = buildString {
                    if (bm.source.albumTitle.isNotBlank()) append(bm.source.albumTitle)
                    if (isNotEmpty()) append(" · ")
                    append(formatDockTime(bm.positionMs))
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall.sharedTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (bm.note.isNotBlank()) {
                    Text(
                        text = bm.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .sharedPressable(
                        onClick = {
                            menuOffset = DpOffset.Zero
                            menuOpen = true
                        },
                        role = Role.Button,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SharedIcons.Outlined.MoreVert,
                    contentDescription = stringResource(Res.string.player_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        SharedMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            offset = menuOffset,
        ) {
            SharedMenuItem(
                text = stringResource(Res.string.action_play),
                onClick = {
                    menuOpen = false
                    onClick()
                },
                icon = SharedIcons.Filled.PlayArrow,
            )
            if (onOpenAlbum != null) {
                SharedMenuItem(
                    text = stringResource(Res.string.downloads_open_album),
                    onClick = {
                        menuOpen = false
                        onOpenAlbum()
                    },
                    icon = SharedIcons.Outlined.Album,
                )
            }
            SharedMenuItem(
                text = stringResource(Res.string.bookmark_delete_action),
                onClick = {
                    menuOpen = false
                    onDelete()
                },
                icon = SharedIcons.Outlined.Delete,
                destructive = true,
            )
        }
    }
}

private sealed interface MatchedSheetItem {
    data class Liked(val count: Int) : MatchedSheetItem
    data class User(val sheet: UserSheet) : MatchedSheetItem
    data class Starred(val sheet: MusicSheet) : MatchedSheetItem
}

@Composable
private fun LibrarySearchResultsPane(
    query: String,
    listenEnabled: Boolean,
    musicEnabled: Boolean,
    bookEnabled: Boolean,
    recentHistory: List<ListenRecord>,
    likedSongs: List<MusicItem>,
    userSheets: List<UserSheet>,
    starredSheets: List<MusicSheet>,
    bookmarks: List<BookmarkEntry>,
    currentTrackId: String?,
    currentSongKey: String?,
    onResumeRecord: (ListenRecord) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onOpenLiked: () -> Unit,
    onOpenUserSheet: (UserSheet) -> Unit,
    onOpenStarredSheet: (MusicSheet) -> Unit,
    onOpenBookmark: (BookmarkEntry) -> Unit,
) {
    if (query.isEmpty()) {
        LibraryEmptyCard(stringResource(Res.string.library_search))
        return
    }
    val q = query.lowercase()
    val likedTitle = stringResource(Res.string.library_liked_title)

    val matchedEpisodes = remember(recentHistory, listenEnabled, q) {
        if (!listenEnabled) emptyList()
        else recentHistory.filter {
            it.kind == ContentKind.Episode && (
                it.trackTitle.lowercase().contains(q) ||
                    it.albumTitle.lowercase().contains(q) ||
                    it.anchor.lowercase().contains(q)
                )
        }.take(20)
    }

    val matchedAlbums = remember(recentHistory, bookmarks, listenEnabled, q) {
        if (!listenEnabled) emptyList()
        else {
            val map = LinkedHashMap<String, Album>()
            recentHistory.filter { it.kind == ContentKind.Episode && it.albumId.isNotBlank() }.forEach { rec ->
                if (rec.albumId !in map && (rec.albumTitle.lowercase().contains(q) || rec.anchor.lowercase().contains(q))) {
                    map[rec.albumId] = Album(
                        id = rec.albumId,
                        title = rec.albumTitle.ifBlank { rec.trackTitle },
                        artist = rec.anchor,
                        coverUrl = rec.coverUrl,
                    )
                }
            }
            bookmarks.filter { it.albumId.isNotBlank() }.forEach { bm ->
                if (bm.albumId !in map && (bm.source.albumTitle.lowercase().contains(q) || bm.source.anchor.lowercase().contains(q))) {
                    map[bm.albumId] = Album(
                        id = bm.albumId,
                        title = bm.source.albumTitle.ifBlank { bm.albumId },
                        artist = bm.source.anchor,
                        coverUrl = bm.source.coverUrl,
                    )
                }
            }
            map.values.take(20)
        }
    }

    val matchedNarrations = remember(recentHistory, bookEnabled, q) {
        if (!bookEnabled) emptyList()
        else recentHistory.filter {
            it.kind == ContentKind.Narration && (
                it.albumTitle.lowercase().contains(q) ||
                    it.trackTitle.lowercase().contains(q) ||
                    it.anchor.lowercase().contains(q)
                )
        }.take(20)
    }

    val matchedSongs = remember(likedSongs, userSheets, musicEnabled, q) {
        if (!musicEnabled) emptyList()
        else {
            val seen = HashSet<String>()
            val results = mutableListOf<MusicItem>()
            fun consider(song: MusicItem) {
                if (results.size >= 30) return
                if (!seen.add(song.key)) return
                if (song.title.lowercase().contains(q) ||
                    song.artist.lowercase().contains(q) ||
                    song.album.lowercase().contains(q)
                ) {
                    results.add(song)
                }
            }
            likedSongs.forEach(::consider)
            userSheets.forEach { sheet -> sheet.songs.forEach(::consider) }
            results
        }
    }

    val matchedPlaylists = remember(likedTitle, likedSongs.size, userSheets, starredSheets, musicEnabled, q) {
        if (!musicEnabled) emptyList()
        else buildList {
            if (likedTitle.lowercase().contains(q)) {
                add(MatchedSheetItem.Liked(likedSongs.size))
            }
            userSheets.filter { sheet ->
                sheet.name.lowercase().contains(q)
            }.forEach { add(MatchedSheetItem.User(it)) }
            starredSheets.filter { sheet ->
                sheet.title.lowercase().contains(q) || sheet.artist.lowercase().contains(q)
            }.forEach { add(MatchedSheetItem.Starred(it)) }
        }
    }

    val matchedBookmarks = remember(bookmarks, listenEnabled, q) {
        if (!listenEnabled) emptyList()
        else bookmarks.filter {
            it.source.trackTitle.lowercase().contains(q) ||
                it.source.albumTitle.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
        }.take(20)
    }

    val totalMatches = matchedEpisodes.size + matchedAlbums.size + matchedNarrations.size +
        matchedSongs.size + matchedPlaylists.size + matchedBookmarks.size
    if (totalMatches == 0) {
        LibraryEmptyCard(stringResource(Res.string.search_empty))
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (matchedEpisodes.isNotEmpty()) {
            item(key = "sr_ep_h") {
                SearchSectionHeader(stringResource(Res.string.tab_discover), matchedEpisodes.size)
            }
            items(matchedEpisodes, key = { "sr_ep:${it.albumId}:${it.trackId}" }) { rec ->
                SearchSimpleRow(
                    title = rec.trackTitle,
                    subtitle = rec.albumTitle.ifBlank { rec.anchor },
                    coverUrl = rec.coverUrl,
                    fallbackIcon = SharedIcons.Outlined.Headphones,
                    isPlaying = currentTrackId != null && rec.trackId == currentTrackId,
                    onClick = { onResumeRecord(rec) },
                )
            }
        }
        if (matchedAlbums.isNotEmpty()) {
            item(key = "sr_alb_h") {
                SearchSectionHeader(stringResource(Res.string.music_tab_albums), matchedAlbums.size)
            }
            items(matchedAlbums, key = { "sr_alb:${it.id}" }) { album ->
                SearchSimpleRow(
                    title = album.title,
                    subtitle = album.artist,
                    coverUrl = album.coverUrl,
                    fallbackIcon = SharedIcons.Outlined.Album,
                    isPlaying = false,
                    onClick = { onOpenAlbum(album) },
                )
            }
        }
        if (matchedNarrations.isNotEmpty()) {
            item(key = "sr_nar_h") {
                SearchSectionHeader(stringResource(Res.string.recent_novels), matchedNarrations.size)
            }
            items(matchedNarrations, key = { "sr_nar:${it.albumId}:${it.trackId}" }) { rec ->
                SearchSimpleRow(
                    title = rec.displayPrimaryTitle(),
                    subtitle = rec.displaySecondaryTitle(),
                    coverUrl = rec.coverUrl,
                    fallbackIcon = SharedIcons.Outlined.MenuBook,
                    isPlaying = false,
                    onClick = { onResumeRecord(rec) },
                )
            }
        }
        if (matchedSongs.isNotEmpty()) {
            item(key = "sr_songs_h") {
                SearchSectionHeader(stringResource(Res.string.music_tab_songs), matchedSongs.size)
            }
            items(matchedSongs, key = { "sr_song:${it.key}" }) { song ->
                SearchSimpleRow(
                    title = song.title,
                    subtitle = listOfNotNull(
                        song.artist.takeIf { it.isNotBlank() },
                        song.album.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    coverUrl = song.artwork,
                    fallbackIcon = SharedIcons.Outlined.MusicNote,
                    isPlaying = currentSongKey != null && song.key == currentSongKey,
                    onClick = { onPlaySong(song, matchedSongs) },
                )
            }
        }
        if (matchedPlaylists.isNotEmpty()) {
            item(key = "sr_sheets_h") {
                SearchSectionHeader(stringResource(Res.string.music_type_sheet), matchedPlaylists.size)
            }
            items(
                matchedPlaylists,
                key = { item ->
                    when (item) {
                        is MatchedSheetItem.Liked -> "sr_sh_liked"
                        is MatchedSheetItem.User -> "sr_sh_user:${item.sheet.id}"
                        is MatchedSheetItem.Starred -> "sr_sh_star:${item.sheet.platform}:${item.sheet.id}"
                    }
                },
            ) { item ->
                when (item) {
                    is MatchedSheetItem.Liked -> SearchSimpleRow(
                        title = likedTitle,
                        subtitle = stringResource(Res.string.library_liked_count, item.count),
                        coverUrl = null,
                        fallbackIcon = SharedIcons.Filled.Favorite,
                        isPlaying = false,
                        onClick = onOpenLiked,
                    )
                    is MatchedSheetItem.User -> SearchSimpleRow(
                        title = item.sheet.name,
                        subtitle = stringResource(Res.string.library_liked_count, item.sheet.songs.size),
                        coverUrl = item.sheet.coverUrl,
                        fallbackIcon = SharedIcons.Outlined.QueueMusic,
                        isPlaying = false,
                        onClick = { onOpenUserSheet(item.sheet) },
                    )
                    is MatchedSheetItem.Starred -> SearchSimpleRow(
                        title = item.sheet.title,
                        subtitle = item.sheet.artist.ifBlank { item.sheet.platform },
                        coverUrl = item.sheet.coverUrl,
                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                        isPlaying = false,
                        onClick = { onOpenStarredSheet(item.sheet) },
                    )
                }
            }
        }
        if (matchedBookmarks.isNotEmpty()) {
            item(key = "sr_bm_h") {
                SearchSectionHeader(stringResource(Res.string.library_tab_bookmarks), matchedBookmarks.size)
            }
            items(matchedBookmarks, key = { "sr_bm:${it.albumId}:${it.trackId}:${it.createdAtMs}" }) { bm ->
                SearchSimpleRow(
                    title = bm.source.trackTitle.ifBlank { bm.trackId },
                    subtitle = bm.note.ifBlank { bm.source.albumTitle },
                    coverUrl = bm.source.coverUrl,
                    fallbackIcon = SharedIcons.Outlined.BookmarkBorder,
                    isPlaying = false,
                    onClick = { onOpenBookmark(bm) },
                )
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(label: String, count: Int) {
    Text(
        text = stringResource(Res.string.library_search_section, label, count),
        style = MaterialTheme.typography.titleSmall.sharedTabular(),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun SearchSimpleRow(
    title: String,
    subtitle: String,
    coverUrl: String?,
    fallbackIcon: ImageVector,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SharedArtworkImage(
            url = coverUrl,
            shape = RoundedCornerShape(8.dp),
            fallbackIcon = fallbackIcon,
            modifier = Modifier.size(42.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isPlaying) {
                    SharedPlayingBars(
                        modifier = Modifier.size(SharedPlayingMarkSize),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    SharedMediaHairlineDivider(startIndent = 60.dp)
}

@Composable
private fun MusicSongCollectionPane(
    title: String,
    emptyText: String,
    songs: List<MusicItem>,
    currentSongKey: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onRemoveSong: (MusicItem) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onRename: (() -> Unit)? = null,
    onSync: (() -> Unit)? = null,
    syncing: Boolean = false,
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    var reordering by remember(title) { mutableStateOf(false) }

    SharedBackHandler(enabled = reordering) { reordering = false }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showBack) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = onBack,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onSync != null) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.Sync,
                    contentDescription = stringResource(Res.string.music_sheet_sync),
                    onClick = { if (!syncing) onSync() },
                )
            }
            if (onRename != null) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.Edit,
                    contentDescription = stringResource(Res.string.music_sheet_rename),
                    onClick = onRename,
                )
            }
            if (songs.size > 1) {
                SharedSettingsPillButton(
                    label = stringResource(
                        if (reordering) Res.string.settings_action_done else Res.string.book_shelf_manage,
                    ),
                    neutral = !reordering,
                    primary = reordering,
                    onClick = { reordering = !reordering },
                )
            }
            if (songs.isNotEmpty() && !reordering) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_play),
                    primary = true,
                    onClick = { onPlaySong(songs.first(), songs) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (songs.isEmpty()) {
            LibraryEmptyCard(emptyText)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(songs, key = { _, s -> s.key }) { idx, song ->
                    val playing = currentSongKey != null && song.key == currentSongKey
                    var menuOpen by remember { mutableStateOf(false) }
                    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSecondaryClick { pos ->
                                if (!reordering) {
                                    menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
                                    menuOpen = true
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                    if (!reordering) onPlaySong(song, songs)
                                }
                                .padding(vertical = 9.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SharedArtworkImage(
                                url = song.artwork,
                                shape = RoundedCornerShape(10.dp),
                                fallbackIcon = SharedIcons.Outlined.MusicNote,
                                modifier = Modifier.size(46.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (playing) {
                                        SharedPlayingBars(
                                            modifier = Modifier.size(SharedPlayingMarkSize),
                                            color = scheme.primary,
                                        )
                                    }
                                    Text(
                                        text = song.title,
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (playing) scheme.primary else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val sub = listOfNotNull(
                                    song.artist.takeIf { it.isNotBlank() },
                                    song.album.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (reordering) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(enabled = idx > 0, onClick = { onMoveSong(idx, idx - 1) }, role = Role.Button),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = SharedIcons.Filled.KeyboardArrowUp,
                                        contentDescription = stringResource(Res.string.music_queue_move_up),
                                        tint = scheme.onSurfaceVariant.copy(alpha = if (idx > 0) 1f else 0.3f),
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(enabled = idx < songs.lastIndex, onClick = { onMoveSong(idx, idx + 1) }, role = Role.Button),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = SharedIcons.Filled.KeyboardArrowDown,
                                        contentDescription = stringResource(Res.string.music_queue_move_down),
                                        tint = scheme.onSurfaceVariant.copy(alpha = if (idx < songs.lastIndex) 1f else 0.3f),
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(onClick = { onRemoveSong(song) }, role = Role.Button),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = SharedIcons.Outlined.Delete,
                                        contentDescription = stringResource(Res.string.music_queue_remove),
                                        tint = scheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(
                                            onClick = {
                                                menuOffset = DpOffset.Zero
                                                menuOpen = true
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
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            offset = menuOffset,
                        ) {
                            val canUp = idx > 0
                            val canDown = idx < songs.lastIndex
                            SharedMenuItem(
                                text = stringResource(Res.string.action_play),
                                onClick = {
                                    menuOpen = false
                                    onPlaySong(song, songs)
                                },
                                icon = SharedIcons.Filled.PlayArrow,
                            )
                            if (canUp) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.music_queue_move_up),
                                    onClick = {
                                        menuOpen = false
                                        onMoveSong(idx, idx - 1)
                                    },
                                    icon = SharedIcons.Filled.KeyboardArrowUp,
                                )
                            }
                            if (canDown) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.music_queue_move_down),
                                    onClick = {
                                        menuOpen = false
                                        onMoveSong(idx, idx + 1)
                                    },
                                    icon = SharedIcons.Filled.KeyboardArrowDown,
                                )
                            }
                            SharedMenuItem(
                                text = stringResource(Res.string.music_queue_remove),
                                onClick = {
                                    menuOpen = false
                                    onRemoveSong(song)
                                },
                                icon = SharedIcons.Outlined.Delete,
                                destructive = true,
                            )
                        }
                    }
                    SharedMediaHairlineDivider(startIndent = 64.dp)
                }
            }
        }
    }
}

@Composable
private fun LibraryEmptyCard(message: String) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(20.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
