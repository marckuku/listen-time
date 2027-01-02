package io.github.marckuku.listentime.shared.library

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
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
import io.github.marckuku.listentime.shared.generated.resources.library_favorites
import io.github.marckuku.listentime.shared.generated.resources.library_filter_all
import io.github.marckuku.listentime.shared.generated.resources.library_filter_listen
import io.github.marckuku.listentime.shared.generated.resources.library_filter_music
import io.github.marckuku.listentime.shared.generated.resources.library_following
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
import io.github.marckuku.listentime.shared.generated.resources.library_sign_in_hint
import io.github.marckuku.listentime.shared.generated.resources.library_tab_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.library_unstar
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_cloud
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_subscriptions
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_updates
import io.github.marckuku.listentime.shared.generated.resources.music_likes_empty
import io.github.marckuku.listentime.shared.generated.resources.music_play_all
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
import io.github.marckuku.listentime.shared.generated.resources.settings_me_listen_error
import io.github.marckuku.listentime.shared.generated.resources.settings_me_listen_loading
import io.github.marckuku.listentime.shared.generated.resources.tab_discover
import io.github.marckuku.listentime.shared.generated.resources.tab_library
import io.github.marckuku.listentime.shared.generated.resources.tab_music
import io.github.marckuku.listentime.shared.music.SharedImportMusicSheetDialog
import io.github.marckuku.listentime.shared.settings.SharedContentModule
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class RecentFilter { All, Listen, Music, Narration }

private sealed interface LibraryDestination {
    data object Recent : LibraryDestination
    data object LikedMusic : LibraryDestination
    data class UserPlaylist(val sheetId: String) : LibraryDestination
    data object Bookmarks : LibraryDestination
    data class Cloud(val section: LibraryCloudSection) : LibraryDestination
}

/** One stable key per album, song, or narrated book, matching Android `LibraryScreen.recordKey`. */
private fun sharedListenRecordKey(record: ListenRecord): String = "${record.kind.key}:${record.albumId}"

private fun ListenRecord.isFinished(): Boolean =
    durationMs > 0L && positionMs >= (durationMs - 1_000L).coerceAtLeast(0L)

private fun ListenRecord.displayPrimaryTitle(): String = when (kind) {
    ContentKind.Episode -> albumTitle.ifBlank { trackTitle }
    ContentKind.Song -> trackTitle.ifBlank { albumTitle }
    ContentKind.Narration -> albumTitle.ifBlank { trackTitle }
}

private fun ListenRecord.displaySecondaryTitle(): String = when (kind) {
    ContentKind.Episode -> if (albumTitle.isNotBlank()) trackTitle else anchor
    ContentKind.Song -> anchor.ifBlank { albumTitle }
    ContentKind.Narration -> if (albumTitle.isNotBlank()) trackTitle else anchor
}

private fun ListenRecord.isCurrentlyPlaying(
    currentTrackId: String?,
    currentSongKey: String?,
    currentNarrationBookKey: String? = null,
): Boolean = when (kind) {
    ContentKind.Episode -> currentTrackId != null && trackId == currentTrackId
    ContentKind.Song -> currentSongKey != null && albumId == currentSongKey
    ContentKind.Narration -> currentNarrationBookKey != null && albumId == "tts:$currentNarrationBookKey"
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

private fun starredSelectionKey(sheet: MusicSheet): String = "star:${sheet.platform}:${sheet.id}"
private fun userSheetSelectionKey(sheet: UserSheet): String = "mine:${sheet.id}"

/**
 * Shared Library screen redesigned as a unified Desktop Dual-Pane Library Hub (`≥840dp`, aligned with
 * `DesktopMePane`, `harness/rules/ui.md` §4.2–4.4, and `desktop.md`) with graceful single-pane drill-in on `<840dp`:
 * - Left pane: M3E spliced library directory ordered by `contentModules`, exposing Recent, Music (Liked + Playlists +
 *   Starred), and Listen (Bookmarks + direct Cloud collections when signed in) in one flat scan without nested tab bars;
 * - Right pane: spacious full-width stage for Continue-listening artwork cards & aligned history list, playlist hero
 *   header & numbered track list, bookmarks, direct cloud sections, or live debounced search (`⌘/Ctrl+F`).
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
    currentNarrationBookKey: String? = null,
    onResumeSong: ((MusicItem, List<MusicItem>, Long) -> Unit)? = null,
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

    val accountsState by graph.accounts.state.collectAsState()
    val recentHistory by graph.listens.records().collectAsState(initial = emptyList())
    val openedRecentKeys = remember { SharedOpenedKeys() }
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val userSheets by graph.musicLibrary.sheets.collectAsState()
    val starredSheets by graph.musicLibrary.starred.collectAsState()
    val pluginsState by graph.plugins.plugins.collectAsState()

    val canImportSheets = remember(pluginsState) {
        pluginsState.orEmpty().any { it.enabled && "importMusicSheet" in it.info.methods }
    }

    var destination by remember { mutableStateOf<LibraryDestination>(LibraryDestination.Recent) }
    var compactShowingDetail by remember { mutableStateOf(false) }
    var recentFilter by rememberSaveable { mutableStateOf(RecentFilter.All) }
    var bookmarks by remember { mutableStateOf<List<BookmarkEntry>>(emptyList()) }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(listenEnabled, musicEnabled, userSheets) {
        destination = when (val cur = destination) {
            LibraryDestination.Recent -> cur
            LibraryDestination.LikedMusic -> if (musicEnabled) cur else LibraryDestination.Recent
            is LibraryDestination.UserPlaylist -> when {
                !musicEnabled -> LibraryDestination.Recent
                userSheets.any { it.id == cur.sheetId } -> cur
                else -> LibraryDestination.LikedMusic
            }
            LibraryDestination.Bookmarks, is LibraryDestination.Cloud -> {
                if (listenEnabled) cur else LibraryDestination.Recent
            }
        }
    }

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

    fun selectDestination(next: LibraryDestination) {
        destination = next
        if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        }
        if (!spec.isDualPane) compactShowingDetail = true
    }

    // Layered Esc dismissal matching `desktop.md` §2.2
    SharedBackHandler(enabled = !spec.isDualPane && compactShowingDetail && !searchOpen) {
        compactShowingDetail = false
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
    LaunchedEffect(destination) {
        if (destination == LibraryDestination.Bookmarks) refreshBookmarks()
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
    val continueCards = remember(orderedHistory) { orderedHistory.take(10) }
    val recentSongsQueue = remember(orderedHistory) {
        orderedHistory.mapNotNull { rec -> rec.takeIf { it.kind == ContentKind.Song }?.song }
    }
    val handleResumeRecord: (ListenRecord) -> Unit = { record ->
        if (record.kind == ContentKind.Song) {
            val target = record.song
            if (target != null && onResumeSong != null) {
                val queue = recentSongsQueue.takeIf { list -> list.any { it.isSame(target) } } ?: listOf(target)
                val resumePos = if (record.isFinished()) 0L else record.positionMs
                onResumeSong(target, queue, resumePos)
            } else {
                onResumeRecord(record)
            }
        } else {
            onResumeRecord(record)
        }
    }

    val indexPane: @Composable () -> Unit = {
        LibraryIndexPane(
            isDualPane = spec.isDualPane,
            bottomInset = bottomInset,
            activeDestination = if (searchOpen) null else destination,
            searchOpen = searchOpen,
            listenEnabled = listenEnabled,
            musicEnabled = musicEnabled,
            musicFirst = contentModules.first == SharedContentModule.Music,
            accountsState = accountsState,
            recentCount = orderedHistory.size,
            compactContinueCards = if (!spec.isDualPane && !managingSheets) continueCards else emptyList(),
            currentTrackId = currentTrackId,
            currentSongKey = currentSongKey,
            currentNarrationBookKey = currentNarrationBookKey,
            bookmarksCount = bookmarks.size,
            likedSongs = likedSongs,
            userSheets = userSheets,
            starredSheets = starredSheets,
            canImportSheets = canImportSheets,
            managingSheets = managingSheets,
            selectedSheetKeys = selectedSheetKeys,
            allManageableSheetKeys = allManageableSheetKeys,
            syncingSheetId = syncingSheetId,
            onToggleSearch = {
                searchOpen = !searchOpen
                if (!searchOpen) searchQuery = ""
            },
            onSelectDestination = ::selectDestination,
            onResumeRecord = handleResumeRecord,
            onOpenAlbum = onOpenAlbum,
            onRemoveRecord = { record -> scope.launch { graph.listens.remove(record) } },
            onOpenStarredSheet = onOpenStarredSheet,
            onCreateSheet = { showCreateSheetDialog = true },
            onImportSheet = { showImportSheetDialog = true },
            onStartManageSheets = {
                managingSheets = true
                selectedSheetKeys = emptySet()
            },
            onFinishManageSheets = {
                managingSheets = false
                selectedSheetKeys = emptySet()
            },
            onToggleSelectAllSheets = {
                val allSelected = allManageableSheetKeys.isNotEmpty() && selectedSheetKeys.size == allManageableSheetKeys.size
                selectedSheetKeys = if (allSelected) emptySet() else allManageableSheetKeys
            },
            onRequestBatchDeleteSheets = { showBatchDeleteSheetsDialog = true },
            onToggleSelectSheetKey = { key ->
                selectedSheetKeys = if (key in selectedSheetKeys) selectedSheetKeys - key else selectedSheetKeys + key
            },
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

    val stagePane: @Composable (Boolean) -> Unit = { showBack ->
        val stageHorizontalPad = if (spec.isDualPane) 20.dp else (spec.pagePadding - 8.dp).coerceAtLeast(8.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = stageHorizontalPad, end = stageHorizontalPad, top = 16.dp),
        ) {
            if (searchOpen) {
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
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
                    onResumeRecord = handleResumeRecord,
                    onOpenAlbum = onOpenAlbum,
                    onPlaySong = onPlaySong,
                    onOpenLiked = {
                        if (musicEnabled) selectDestination(LibraryDestination.LikedMusic)
                    },
                    onOpenUserSheet = { sheet ->
                        if (musicEnabled) selectDestination(LibraryDestination.UserPlaylist(sheet.id))
                    },
                    onOpenStarredSheet = onOpenStarredSheet,
                    onOpenBookmark = onOpenBookmark,
                )
            } else {
                when (val dest = destination) {
                    LibraryDestination.Recent -> {
                        RecentStagePane(
                            orderedHistory = orderedHistory,
                            recentFilter = recentFilter,
                            onSelectFilter = { recentFilter = it },
                            currentTrackId = currentTrackId,
                            currentSongKey = currentSongKey,
                            currentNarrationBookKey = currentNarrationBookKey,
                            showBack = showBack,
                            onBack = { compactShowingDetail = false },
                            onRequestClear = { showClearHistoryDialog = true },
                            onResumeRecord = handleResumeRecord,
                            onOpenAlbum = onOpenAlbum,
                            onRemoveRecord = { record -> scope.launch { graph.listens.remove(record) } },
                        )
                    }

                    LibraryDestination.LikedMusic -> {
                        MusicSongCollectionPane(
                            title = stringResource(Res.string.library_liked_title),
                            emptyText = stringResource(Res.string.music_likes_empty),
                            songs = likedSongs,
                            coverUrl = null,
                            isLiked = true,
                            currentSongKey = currentSongKey,
                            showBack = showBack,
                            onBack = { compactShowingDetail = false },
                            syncStatusMessage = syncStatusMessage,
                            onDismissSyncStatus = { syncStatusMessage = null },
                            onPlaySong = onPlaySong,
                            onRemoveSong = { graph.musicLibrary.unlike(it) },
                            onMoveSong = { from, to -> graph.musicLibrary.moveSong(MusicLibrary.LikesId, from, to) },
                        )
                    }

                    is LibraryDestination.UserPlaylist -> {
                        val sheet = userSheets.firstOrNull { it.id == dest.sheetId }
                        if (sheet != null) {
                            MusicSongCollectionPane(
                                title = sheet.name,
                                emptyText = stringResource(Res.string.library_sheet_songs_empty),
                                songs = sheet.songs,
                                coverUrl = sheet.coverUrl,
                                isLiked = false,
                                currentSongKey = currentSongKey,
                                showBack = showBack,
                                onBack = { compactShowingDetail = false },
                                syncStatusMessage = syncStatusMessage,
                                onDismissSyncStatus = { syncStatusMessage = null },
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

                    LibraryDestination.Bookmarks -> {
                        BookmarksStagePane(
                            bookmarks = bookmarks,
                            showBack = showBack,
                            onBack = { compactShowingDetail = false },
                            onOpenBookmark = onOpenBookmark,
                            onOpenAlbum = onOpenAlbum,
                            onRequestDelete = { deleteBookmarkCandidate = it },
                        )
                    }

                    is LibraryDestination.Cloud -> {
                        SharedLibraryCloudPanel(
                            graph = graph,
                            section = dest.section,
                            currentTrackId = currentTrackId,
                            showBack = showBack,
                            onBack = { compactShowingDetail = false },
                            onOpenAlbum = onOpenAlbum,
                            onOpenAnchor = onOpenAnchor,
                            onPlayTrack = onPlayTrack,
                            onOpenAccounts = onOpenAccounts,
                        )
                    }
                }
            }
        }
    }

    if (spec.isDualPane) {
        SharedDualPaneContent(
            listPane = indexPane,
            detailPane = { stagePane(false) },
            modifier = modifier.fillMaxSize(),
        )
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            if (searchOpen || compactShowingDetail) {
                stagePane(true)
            } else {
                indexPane()
            }
        }
    }

    if (showCreateSheetDialog) {
        val createFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { createFocus.requestFocus() } }
        fun submitCreateSheet() {
            if (newSheetName.isBlank()) return
            val createdId = graph.musicLibrary.createSheet(newSheetName.trim())
            newSheetName = ""
            showCreateSheetDialog = false
            selectDestination(LibraryDestination.UserPlaylist(createdId))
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
                selectDestination(LibraryDestination.UserPlaylist(sheetId))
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
private fun LibraryIndexPane(
    isDualPane: Boolean,
    bottomInset: Dp,
    activeDestination: LibraryDestination?,
    searchOpen: Boolean,
    listenEnabled: Boolean,
    musicEnabled: Boolean,
    musicFirst: Boolean,
    accountsState: AccountsState,
    recentCount: Int,
    compactContinueCards: List<ListenRecord>,
    currentTrackId: String?,
    currentSongKey: String?,
    currentNarrationBookKey: String?,
    bookmarksCount: Int,
    likedSongs: List<MusicItem>,
    userSheets: List<UserSheet>,
    starredSheets: List<MusicSheet>,
    canImportSheets: Boolean,
    managingSheets: Boolean,
    selectedSheetKeys: Set<String>,
    allManageableSheetKeys: Set<String>,
    syncingSheetId: String?,
    onToggleSearch: () -> Unit,
    onSelectDestination: (LibraryDestination) -> Unit,
    onResumeRecord: (ListenRecord) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onRemoveRecord: (ListenRecord) -> Unit,
    onOpenStarredSheet: (MusicSheet) -> Unit,
    onCreateSheet: () -> Unit,
    onImportSheet: () -> Unit,
    onStartManageSheets: () -> Unit,
    onFinishManageSheets: () -> Unit,
    onToggleSelectAllSheets: () -> Unit,
    onRequestBatchDeleteSheets: () -> Unit,
    onToggleSelectSheetKey: (String) -> Unit,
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
    val primaryAccount = (accountsState as? AccountsState.Ready)?.let { ready ->
        ready.accounts.firstOrNull { it.primary } ?: ready.accounts.firstOrNull()
    }
    val hasMultipleCompactKinds = remember(compactContinueCards) {
        compactContinueCards.map { it.kind }.distinct().size >= 2
    }

    val indexListState = rememberLazyListState()
    LazyColumn(
        state = indexListState,
        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(indexListState, bottomPadding = bottomInset),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header row matching DesktopMePane (`我的`)
        item(key = "lib_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.tab_library),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                SharedTopGlassIconButton(
                    icon = if (searchOpen) SharedIcons.Outlined.Close else SharedIcons.Outlined.Search,
                    contentDescription = stringResource(if (searchOpen) Res.string.action_close else Res.string.library_search),
                    active = searchOpen,
                    onClick = onToggleSearch,
                )
            }
        }

        // Compact (<840dp) quick Continue-listening shelf matching Android LibraryScreen
        if (compactContinueCards.isNotEmpty()) {
            item(key = "compact_continue") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.library_continue),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(compactContinueCards, key = { "cc:${sharedListenRecordKey(it)}" }) { record ->
                            ContinueCoverCard(
                                record = record,
                                showKindBadge = hasMultipleCompactKinds,
                                isPlaying = record.isCurrentlyPlaying(currentTrackId, currentSongKey, currentNarrationBookKey),
                                onClick = { onResumeRecord(record) },
                                onOpenAlbum = record.toAlbumOrNull()?.let { alb -> { onOpenAlbum(alb) } },
                                onRemove = { onRemoveRecord(record) },
                            )
                        }
                    }
                }
            }
        }

        // Primary Recent entry
        item(key = "lib_recent_entry") {
            SharedSplicedSettingsGroup {
                item { shape ->
                    SharedSplicedSettingsRow(
                        shape = shape,
                        icon = SharedIcons.Outlined.History,
                        tone = SharedSettingsTone.Neutral,
                        title = stringResource(Res.string.library_recent),
                        endValue = recentCount.takeIf { it > 0 }?.toString(),
                        selected = isDualPane && activeDestination == LibraryDestination.Recent,
                        showChevron = !isDualPane,
                        onClick = { onSelectDestination(LibraryDestination.Recent) },
                    )
                }
            }
        }

        fun addMusicSection() {
            if (!musicEnabled) return
            item(key = "lib_music_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.tab_music),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (!managingSheets) {
                            if (canImportSheets) {
                                IndexSectionIconButton(
                                    icon = SharedIcons.Outlined.Input,
                                    contentDescription = stringResource(Res.string.library_sheet_import),
                                    onClick = onImportSheet,
                                )
                            }
                            IndexSectionIconButton(
                                icon = SharedIcons.Outlined.Add,
                                contentDescription = stringResource(Res.string.library_sheet_new),
                                onClick = onCreateSheet,
                            )
                            if (allManageableSheetKeys.isNotEmpty()) {
                                IndexSectionIconButton(
                                    icon = SharedIcons.Outlined.Checklist,
                                    contentDescription = stringResource(Res.string.library_manage_sheets),
                                    onClick = onStartManageSheets,
                                )
                            }
                        }
                    }

                    if (managingSheets) {
                        val allSelected = allManageableSheetKeys.isNotEmpty() && selectedSheetKeys.size == allManageableSheetKeys.size
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.cardSurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(Res.string.history_selected, selectedSheetKeys.size),
                                        style = MaterialTheme.typography.titleSmall.sharedTabular(),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.settings_action_done),
                                        primary = true,
                                        onClick = onFinishManageSheets,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SharedSettingsPillButton(
                                        label = stringResource(
                                            if (allSelected) Res.string.batch_clear_selection else Res.string.history_select_all,
                                        ),
                                        neutral = true,
                                        onClick = onToggleSelectAllSheets,
                                    )
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.downloads_delete),
                                        danger = true,
                                        enabled = selectedSheetKeys.isNotEmpty(),
                                        onClick = onRequestBatchDeleteSheets,
                                    )
                                }
                            }
                        }
                    }

                    // Liked songs card
                    SharedSplicedSettingsGroup {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Filled.Favorite,
                                tone = SharedSettingsTone.Music,
                                title = stringResource(Res.string.library_liked_title),
                                endValue = likedSongs.size.toString(),
                                selected = isDualPane && activeDestination == LibraryDestination.LikedMusic,
                                showChevron = !isDualPane,
                                onClick = { onSelectDestination(LibraryDestination.LikedMusic) },
                            )
                        }
                    }

                    // User-created playlists
                    SharedSplicedSettingsGroup(label = stringResource(Res.string.library_sheets_mine, userSheets.size)) {
                        if (userSheets.isEmpty()) {
                            item { shape ->
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    icon = SharedIcons.Outlined.Add,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.library_sheet_new),
                                    supporting = stringResource(Res.string.library_sheets_empty),
                                    onClick = onCreateSheet,
                                )
                            }
                        } else {
                            userSheets.forEachIndexed { idx, sheet ->
                                val isSyncing = syncingSheetId == sheet.id
                                val selKey = userSheetSelectionKey(sheet)
                                val isSelected = isDualPane && activeDestination is LibraryDestination.UserPlaylist &&
                                    activeDestination.sheetId == sheet.id
                                item { shape ->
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
                                        SharedSplicedSettingsRow(
                                            shape = shape,
                                            title = sheet.name,
                                            supporting = if (isSyncing) stringResource(Res.string.music_sheet_syncing) else null,
                                            endValue = if (managingSheets || isSyncing) null else sheet.songs.size.toString(),
                                            selected = isSelected,
                                            showChevron = !isDualPane && !managingSheets,
                                            leading = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    if (managingSheets) {
                                                        Checkbox(
                                                            checked = selKey in selectedSheetKeys,
                                                            onCheckedChange = { onToggleSelectSheetKey(selKey) },
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                    SharedArtworkImage(
                                                        url = sheet.coverUrl ?: sheet.songs.firstOrNull { !it.artwork.isNullOrBlank() }?.artwork,
                                                        shape = RoundedCornerShape(10.dp),
                                                        fallbackIcon = SharedIcons.Outlined.QueueMusic,
                                                        modifier = Modifier.size(36.dp),
                                                    )
                                                }
                                            },
                                            trailing = if (managingSheets) {
                                                {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IndexMoveButton(
                                                            icon = SharedIcons.Filled.KeyboardArrowUp,
                                                            contentDescription = stringResource(Res.string.music_queue_move_up),
                                                            enabled = idx > 0,
                                                            onClick = { onMoveUserSheet(idx, idx - 1) },
                                                        )
                                                        IndexMoveButton(
                                                            icon = SharedIcons.Filled.KeyboardArrowDown,
                                                            contentDescription = stringResource(Res.string.music_queue_move_down),
                                                            enabled = idx < userSheets.lastIndex,
                                                            onClick = { onMoveUserSheet(idx, idx + 1) },
                                                        )
                                                    }
                                                }
                                            } else null,
                                            onClick = {
                                                if (managingSheets) onToggleSelectSheetKey(selKey)
                                                else onSelectDestination(LibraryDestination.UserPlaylist(sheet.id))
                                            },
                                        )
                                        SharedMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false },
                                            offset = menuOffset,
                                        ) {
                                            if (sheet.importSource != null) {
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
                                }
                            }
                        }
                    }

                    // Starred online playlists
                    if (starredSheets.isNotEmpty()) {
                        SharedSplicedSettingsGroup(label = stringResource(Res.string.library_sheets_starred, starredSheets.size)) {
                            starredSheets.forEachIndexed { idx, sheet ->
                                val selKey = starredSelectionKey(sheet)
                                item { shape ->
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
                                        SharedSplicedSettingsRow(
                                            shape = shape,
                                            title = sheet.title,
                                            supporting = sheet.artist.ifBlank { sheet.platform },
                                            supportingMaxLines = 1,
                                            showChevron = !managingSheets,
                                            leading = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    if (managingSheets) {
                                                        Checkbox(
                                                            checked = selKey in selectedSheetKeys,
                                                            onCheckedChange = { onToggleSelectSheetKey(selKey) },
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                    SharedArtworkImage(
                                                        url = sheet.coverUrl,
                                                        shape = RoundedCornerShape(10.dp),
                                                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                                                        modifier = Modifier.size(36.dp),
                                                    )
                                                }
                                            },
                                            trailing = if (managingSheets) {
                                                {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        IndexMoveButton(
                                                            icon = SharedIcons.Filled.KeyboardArrowUp,
                                                            contentDescription = stringResource(Res.string.music_queue_move_up),
                                                            enabled = idx > 0,
                                                            onClick = { onMoveStarredSheet(idx, idx - 1) },
                                                        )
                                                        IndexMoveButton(
                                                            icon = SharedIcons.Filled.KeyboardArrowDown,
                                                            contentDescription = stringResource(Res.string.music_queue_move_down),
                                                            enabled = idx < starredSheets.lastIndex,
                                                            onClick = { onMoveStarredSheet(idx, idx + 1) },
                                                        )
                                                    }
                                                }
                                            } else null,
                                            onClick = {
                                                if (managingSheets) onToggleSelectSheetKey(selKey)
                                                else onOpenStarredSheet(sheet)
                                            },
                                        )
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
                                }
                            }
                        }
                    }
                }
            }
        }

        fun addListenSection() {
            if (!listenEnabled) return
            item(key = "lib_listen_section") {
                if (primaryAccount != null) {
                    val tiles = listOf(
                        ListenShortcutItem(
                            label = stringResource(Res.string.listen_tab_subscriptions),
                            icon = SharedIcons.Outlined.CollectionsBookmark,
                            destination = LibraryDestination.Cloud(LibraryCloudSection.Subscriptions),
                        ),
                        ListenShortcutItem(
                            label = stringResource(Res.string.library_favorites),
                            icon = SharedIcons.Outlined.Star,
                            destination = LibraryDestination.Cloud(LibraryCloudSection.Favorites),
                        ),
                        ListenShortcutItem(
                            label = stringResource(Res.string.listen_tab_updates),
                            icon = SharedIcons.Outlined.AutoAwesome,
                            destination = LibraryDestination.Cloud(LibraryCloudSection.Updates),
                        ),
                        ListenShortcutItem(
                            label = stringResource(Res.string.library_tab_bookmarks),
                            icon = SharedIcons.Outlined.BookmarkBorder,
                            destination = LibraryDestination.Bookmarks,
                            count = bookmarksCount.takeIf { it > 0 },
                        ),
                        ListenShortcutItem(
                            label = stringResource(Res.string.library_following),
                            icon = SharedIcons.Outlined.Person,
                            destination = LibraryDestination.Cloud(LibraryCloudSection.Anchors),
                        ),
                        ListenShortcutItem(
                            label = stringResource(Res.string.listen_tab_cloud),
                            icon = SharedIcons.Outlined.Sync,
                            destination = LibraryDestination.Cloud(LibraryCloudSection.History),
                        ),
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(Res.string.tab_discover),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, bottom = 7.dp),
                        )
                        ListenShortcutTileGrid(
                            tiles = tiles,
                            activeDestination = if (isDualPane) activeDestination else null,
                            onSelect = onSelectDestination,
                        )
                    }
                } else {
                    val cloudHint = when (accountsState) {
                        AccountsState.Loading -> Res.string.settings_me_listen_loading
                        AccountsState.Unavailable -> Res.string.settings_me_listen_error
                        is AccountsState.Ready -> Res.string.library_sign_in_hint
                    }
                    SharedSplicedSettingsGroup(label = stringResource(Res.string.tab_discover)) {
                        // Local bookmarks are always accessible regardless of Ximalaya sign-in status
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.BookmarkBorder,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.library_tab_bookmarks),
                                endValue = bookmarksCount.takeIf { it > 0 }?.toString(),
                                selected = isDualPane && activeDestination == LibraryDestination.Bookmarks,
                                showChevron = !isDualPane,
                                onClick = { onSelectDestination(LibraryDestination.Bookmarks) },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Sync,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.listen_tab_cloud),
                                supporting = stringResource(cloudHint),
                                supportingMaxLines = 1,
                                selected = isDualPane && activeDestination is LibraryDestination.Cloud,
                                showChevron = !isDualPane,
                                onClick = { onSelectDestination(LibraryDestination.Cloud(LibraryCloudSection.Subscriptions)) },
                            )
                        }
                    }
                }
            }
        }

        if (musicFirst) {
            addMusicSection()
            addListenSection()
        } else {
            addListenSection()
            addMusicSection()
        }
    }
}

private data class ListenShortcutItem(
    val label: String,
    val icon: ImageVector,
    val destination: LibraryDestination,
    val count: Int? = null,
)

@Composable
private fun ListenShortcutTileGrid(
    tiles: List<ListenShortcutItem>,
    activeDestination: LibraryDestination?,
    onSelect: (LibraryDestination) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 520.dp && fontScale <= 1.2f -> 3
            maxWidth < 230.dp || fontScale > 1.4f -> 1
            else -> 2
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tiles.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { tile ->
                        ListenShortcutTile(
                            tile = tile,
                            selected = activeDestination == tile.destination,
                            onClick = { onSelect(tile.destination) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ListenShortcutTile(
    tile: ListenShortcutItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val hoverInteraction = remember { MutableInteractionSource() }
    val hovered by hoverInteraction.collectIsHoveredAsState()

    val selectedContainerColor = scheme.primary
        .copy(alpha = if (palette.isDark) 0.16f else 0.10f)
        .compositeOver(scheme.background)
    val containerColor = animateSharedColor(
        when {
            selected -> selectedContainerColor
            hovered -> palette.softSurface
            else -> palette.cardSurface
        },
        label = "listenShortcutTileBg",
    )
    val titleColor = animateSharedColor(
        if (selected) scheme.primary else scheme.onSurface,
        label = "listenShortcutTileTitle",
    )

    Surface(
        modifier = modifier
            .hoverable(hoverInteraction)
            .sharedPressable(onClick = onClick, role = Role.Button),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.listenBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = palette.listenFg,
                )
            }
            Text(
                text = tile.label,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (tile.count != null) {
                Text(
                    text = tile.count.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                    color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun IndexSectionIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .sharedPressable(onClick = onClick, role = Role.Button, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun IndexMoveButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .sharedPressable(enabled = enabled, onClick = onClick, role = Role.Button, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RecentStagePane(
    orderedHistory: List<ListenRecord>,
    recentFilter: RecentFilter,
    onSelectFilter: (RecentFilter) -> Unit,
    currentTrackId: String?,
    currentSongKey: String?,
    currentNarrationBookKey: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    onRequestClear: () -> Unit,
    onResumeRecord: (ListenRecord) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onRemoveRecord: (ListenRecord) -> Unit,
) {
    val bottomInset = LocalSharedBottomInset.current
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

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (showBack) 0.dp else 8.dp, end = 8.dp),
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
                text = stringResource(Res.string.library_recent),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 28.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (orderedHistory.isNotEmpty()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.history_clear),
                    neutral = true,
                    onClick = onRequestClear,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (orderedHistory.isEmpty()) {
            LibraryEmptyCard(stringResource(Res.string.library_recent_empty))
            return
        }

        if (presentKinds >= 2) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            ) {
                item(key = "f_all") {
                    SharedBrowseChip(
                        label = stringResource(Res.string.library_filter_all),
                        selected = effectiveFilter == RecentFilter.All,
                        onClick = { onSelectFilter(RecentFilter.All) },
                    )
                }
                if (hasEpisodes) {
                    item(key = "f_listen") {
                        SharedBrowseChip(
                            label = stringResource(Res.string.library_filter_listen),
                            selected = effectiveFilter == RecentFilter.Listen,
                            onClick = { onSelectFilter(RecentFilter.Listen) },
                        )
                    }
                }
                if (hasSongs) {
                    item(key = "f_music") {
                        SharedBrowseChip(
                            label = stringResource(Res.string.library_filter_music),
                            selected = effectiveFilter == RecentFilter.Music,
                            onClick = { onSelectFilter(RecentFilter.Music) },
                        )
                    }
                }
                if (hasNarrations) {
                    item(key = "f_narration") {
                        SharedBrowseChip(
                            label = stringResource(Res.string.recent_novels),
                            selected = effectiveFilter == RecentFilter.Narration,
                            onClick = { onSelectFilter(RecentFilter.Narration) },
                        )
                    }
                }
            }
        }

        val recentListState = rememberLazyListState()
        LazyColumn(
            state = recentListState,
            contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(recentListState, bottomPadding = bottomInset),
        ) {
            items(filtered, key = { sharedListenRecordKey(it) }) { record ->
                Column(Modifier.fillMaxWidth()) {
                    RecentHistoryRow(
                        record = record,
                        showKindBadge = effectiveFilter == RecentFilter.All && presentKinds >= 2,
                        isPlaying = record.isCurrentlyPlaying(currentTrackId, currentSongKey, currentNarrationBookKey),
                        onClick = { onResumeRecord(record) },
                        onOpenAlbum = record.toAlbumOrNull()?.let { alb -> { onOpenAlbum(alb) } },
                        onRemove = { onRemoveRecord(record) },
                    )
                    SharedMediaHairlineDivider(startIndent = 66.dp, endIndent = 8.dp)
                }
            }
        }
    }
}

private fun ListenRecord.toAlbumOrNull(): Album? =
    if (kind == ContentKind.Episode && albumId.isNotBlank()) {
        Album(
            id = albumId,
            title = albumTitle.ifBlank { trackTitle },
            artist = anchor,
            coverUrl = coverUrl,
        )
    } else null

@Composable
private fun CoverWithKindBadge(
    url: String?,
    kind: ContentKind,
    showBadge: Boolean,
    size: Dp,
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
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

/**
 * Sleek artwork-first Continue Listening card aligned with Android `ContinueCard` (`ui.md` §4.3):
 * square 120×120 cover for audiobooks & music, 3:4 portrait 90×120 for novel narration, with
 * bottom progress bar overlay, subtle corner kind disc, live playing waveform badge, and right-click menu.
 */
@Composable
private fun ContinueCoverCard(
    record: ListenRecord,
    showKindBadge: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onOpenAlbum: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val density = LocalDensity.current
    val isNovel = record.kind == ContentKind.Narration
    val isSong = record.kind == ContentKind.Song
    val cardWidth = if (isNovel) 90.dp else 120.dp
    val coverShape = RoundedCornerShape(if (isNovel) 11.dp else 14.dp)
    val kindIcon = when (record.kind) {
        ContentKind.Song -> SharedIcons.Filled.MusicNote
        ContentKind.Narration -> SharedIcons.Filled.MenuBook
        ContentKind.Episode -> SharedIcons.Filled.Headphones
    }
    val fallbackIcon = when (record.kind) {
        ContentKind.Song -> SharedIcons.Outlined.MusicNote
        ContentKind.Narration -> SharedIcons.Outlined.MenuBook
        ContentKind.Episode -> SharedIcons.Outlined.Headphones
    }
    val progress = if (!isSong && record.durationMs > 0L) {
        (record.positionMs.toFloat() / record.durationMs.toFloat()).coerceIn(0f, 1f)
    } else null

    var menuOpen by remember { mutableStateOf(false) }
    var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

    Box(
        modifier = Modifier.onSecondaryClick { pos ->
            menuOffset = with(density) { DpOffset(pos.x.toDp(), pos.y.toDp()) }
            menuOpen = true
        },
    ) {
        Column(
            modifier = Modifier
                .width(cardWidth)
                .sharedPressable(hoverShape = coverShape, onClick = onClick),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(coverShape),
            ) {
                SharedArtworkImage(
                    url = record.coverUrl,
                    shape = coverShape,
                    fallbackIcon = fallbackIcon,
                    modifier = Modifier.fillMaxSize(),
                )
                if (progress != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f)),
                                ),
                            ),
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                            .fillMaxWidth()
                            .height(3.dp),
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.34f),
                    )
                }
                if (showKindBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = kindIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                if (isPlaying) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        SharedPlayingBars(
                            modifier = Modifier.size(12.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = record.displayPrimaryTitle(),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val secondary = record.displaySecondaryTitle()
            if (secondary.isNotBlank() && secondary != record.displayPrimaryTitle()) {
                Text(
                    text = secondary,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
    val posText = when {
        finished -> stringResource(Res.string.history_finished)
        record.positionMs > 0L -> formatDockTime(record.positionMs)
        else -> ""
    }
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
                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onClick)
                .padding(vertical = 9.dp, horizontal = 8.dp),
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
                if (secondary.isNotBlank()) {
                    Text(
                        text = secondary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (posText.isNotBlank()) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = posText,
                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(4.dp))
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
private fun BookmarksStagePane(
    bookmarks: List<BookmarkEntry>,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenBookmark: (BookmarkEntry) -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onRequestDelete: (BookmarkEntry) -> Unit,
) {
    val bottomInset = LocalSharedBottomInset.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (showBack) 0.dp else 8.dp, end = 8.dp),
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
                text = stringResource(Res.string.library_tab_bookmarks),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 28.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (bookmarks.isNotEmpty()) {
                Text(
                    text = bookmarks.size.toString(),
                    style = MaterialTheme.typography.titleSmall.sharedTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (bookmarks.isEmpty()) {
            LibraryEmptyCard(stringResource(Res.string.library_bookmarks_empty))
        } else {
            val bmListState = rememberLazyListState()
            LazyColumn(
                state = bmListState,
                contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(bmListState, bottomPadding = bottomInset),
            ) {
                items(bookmarks, key = { "${it.albumId}:${it.trackId}:${it.createdAtMs}:${it.positionMs}" }) { bm ->
                    Column(Modifier.fillMaxWidth()) {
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
                            onDelete = { onRequestDelete(bm) },
                        )
                        SharedMediaHairlineDivider(startIndent = 68.dp, endIndent = 8.dp)
                    }
                }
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
                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onClick)
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedArtworkImage(
                url = bm.source.coverUrl,
                shape = RoundedCornerShape(10.dp),
                fallbackIcon = SharedIcons.Outlined.BookmarkBorder,
                modifier = Modifier.size(48.dp),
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
                if (bm.source.albumTitle.isNotBlank()) {
                    Text(
                        text = bm.source.albumTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = formatDockTime(bm.positionMs),
                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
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

@Composable
private fun PlaylistHeroCover(
    coverUrl: String?,
    songs: List<MusicItem>,
    isLiked: Boolean,
    size: Dp = 76.dp,
) {
    val shape = RoundedCornerShape(16.dp)
    val palette = rememberSharedSettingsPalette()
    val distinctCovers = remember(songs) {
        songs.mapNotNull { it.artwork?.takeIf { u -> u.isNotBlank() } }.distinct().take(4)
    }

    when {
        !coverUrl.isNullOrBlank() -> {
            SharedArtworkImage(
                url = coverUrl,
                shape = shape,
                fallbackIcon = SharedIcons.Outlined.QueueMusic,
                modifier = Modifier.size(size),
            )
        }
        distinctCovers.size >= 4 -> {
            Column(
                modifier = Modifier.size(size).clip(shape),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    SharedArtworkImage(
                        url = distinctCovers[0],
                        shape = RoundedCornerShape(0.dp),
                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SharedArtworkImage(
                        url = distinctCovers[1],
                        shape = RoundedCornerShape(0.dp),
                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    SharedArtworkImage(
                        url = distinctCovers[2],
                        shape = RoundedCornerShape(0.dp),
                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SharedArtworkImage(
                        url = distinctCovers[3],
                        shape = RoundedCornerShape(0.dp),
                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        distinctCovers.isNotEmpty() -> {
            SharedArtworkImage(
                url = distinctCovers.first(),
                shape = shape,
                fallbackIcon = if (isLiked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.QueueMusic,
                modifier = Modifier.size(size),
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(shape)
                    .background(if (isLiked) palette.musicBg else palette.softSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isLiked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.QueueMusic,
                    contentDescription = null,
                    tint = if (isLiked) palette.musicFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusicSongCollectionPane(
    title: String,
    emptyText: String,
    songs: List<MusicItem>,
    coverUrl: String?,
    isLiked: Boolean,
    currentSongKey: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    syncStatusMessage: String?,
    onDismissSyncStatus: () -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onRemoveSong: (MusicItem) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onRename: (() -> Unit)? = null,
    onSync: (() -> Unit)? = null,
    syncing: Boolean = false,
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    var reordering by remember(title) { mutableStateOf(false) }

    SharedBackHandler(enabled = reordering) { reordering = false }

    Column(modifier = Modifier.fillMaxSize()) {
        if (showBack) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = onBack,
                )
            }
        }

        if (!syncStatusMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = syncStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .sharedPressable(onClick = onDismissSyncStatus, role = Role.Button),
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

        // Desktop-grade playlist hero header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PlaylistHeroCover(
                coverUrl = coverUrl,
                songs = songs,
                isLiked = isLiked,
                size = 76.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (syncing) {
                        stringResource(Res.string.music_sheet_syncing)
                    } else {
                        stringResource(Res.string.library_liked_count, songs.size)
                    },
                    style = MaterialTheme.typography.bodySmall.sharedTabular(),
                    color = scheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (songs.isNotEmpty() && !reordering) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.music_play_all),
                            primary = true,
                            onClick = { onPlaySong(songs.first(), songs) },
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
                    if (onSync != null) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.music_sheet_sync),
                            neutral = true,
                            enabled = !syncing,
                            onClick = onSync,
                        )
                    }
                    if (onRename != null) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.music_sheet_rename),
                            neutral = true,
                            onClick = onRename,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SharedMediaHairlineDivider(startIndent = 8.dp, endIndent = 8.dp)
        Spacer(Modifier.height(4.dp))

        if (songs.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            LibraryEmptyCard(emptyText)
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val showAlbumColumn = maxWidth >= 560.dp
                val songsListState = rememberLazyListState()
                val songsBottomInset = LocalSharedBottomInset.current
                LazyColumn(
                    state = songsListState,
                    contentPadding = PaddingValues(end = 10.dp, bottom = songsBottomInset),
                    modifier = Modifier.fillMaxSize().xmVerticalScrollbar(songsListState, bottomPadding = songsBottomInset),
                ) {
                    itemsIndexed(songs, key = { _, s -> s.key }) { idx, song ->
                        val playing = currentSongKey != null && song.key == currentSongKey
                        var menuOpen by remember { mutableStateOf(false) }
                        var menuOffset by remember { mutableStateOf(DpOffset.Zero) }

                        Column(Modifier.fillMaxWidth()) {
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
                                        .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp)) {
                                            if (!reordering) onPlaySong(song, songs)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.width(26.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        if (playing) {
                                            SharedPlayingBars(
                                                modifier = Modifier.size(SharedPlayingMarkSize),
                                                color = scheme.primary,
                                            )
                                        } else {
                                            Text(
                                                text = (idx + 1).toString(),
                                                style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                                color = scheme.onSurfaceVariant,
                                                textAlign = TextAlign.End,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    SharedArtworkImage(
                                        url = song.artwork,
                                        shape = RoundedCornerShape(8.dp),
                                        fallbackIcon = SharedIcons.Outlined.MusicNote,
                                        modifier = Modifier.size(42.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = song.title,
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (playing) scheme.primary else scheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = if (showAlbumColumn) {
                                            song.artist
                                        } else {
                                            listOfNotNull(
                                                song.artist.takeIf { it.isNotBlank() },
                                                song.album.takeIf { it.isNotBlank() },
                                            ).joinToString(" · ")
                                        }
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
                                    if (showAlbumColumn && song.album.isNotBlank()) {
                                        Spacer(Modifier.width(16.dp))
                                        Text(
                                            text = song.album,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.42f),
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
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
                            SharedMediaHairlineDivider(startIndent = 100.dp, endIndent = 8.dp)
                        }
                    }
                }
            }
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

    val libSearchState = rememberLazyListState()
    val libSearchBottom = LocalSharedBottomInset.current
    LazyColumn(
        state = libSearchState,
        contentPadding = PaddingValues(end = 10.dp, bottom = libSearchBottom),
        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(libSearchState, bottomPadding = libSearchBottom),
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
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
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
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 8.dp),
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
        SharedMediaHairlineDivider(startIndent = 62.dp, endIndent = 8.dp)
    }
}

@Composable
private fun LibraryEmptyCard(message: String) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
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
