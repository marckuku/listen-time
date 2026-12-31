package io.github.marckuku.listentime.shared.library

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.history_clear
import io.github.marckuku.listentime.shared.generated.resources.history_clear_body
import io.github.marckuku.listentime.shared.generated.resources.history_clear_confirm
import io.github.marckuku.listentime.shared.generated.resources.history_clear_title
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
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_empty
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_mine
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_starred
import io.github.marckuku.listentime.shared.generated.resources.library_tab_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.library_tab_music
import io.github.marckuku.listentime.shared.generated.resources.library_tab_recent
import io.github.marckuku.listentime.shared.generated.resources.library_unstar
import io.github.marckuku.listentime.shared.generated.resources.listen_tab_cloud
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
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.tab_library
import io.github.marckuku.listentime.shared.music.SharedImportMusicSheetDialog
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class LibraryTab { Recent, Music, Bookmarks, Cloud }
private enum class RecentFilter { All, Listen, Music }

/** One stable key per album or song, matching Android `LibraryScreen.recordKey`. */
private fun sharedListenRecordKey(record: ListenRecord): String = "${record.kind.key}:${record.albumId}"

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

/**
 * Shared Library screen aligned with Android Library parity & `harness/rules/ui.md` §4.2–4.4:
 * - In-library search across recent history, liked songs, user playlists, starred sheets, and local bookmarks;
 * - Recent tab with Continue-listening horizontal carousel, kind filters, direct resume, single-row removal & clear history;
 * - Music tab with Liked songs, user playlists (create / import / rename / reorder / batch delete / re-sync imported sheets / reorder songs), and starred plugin sheets;
 * - Local device bookmarks across audiobook albums (works signed out, zero account coupling);
 * - Ximalaya cloud tab (Subscriptions, Favorites, Updates, Cloud History) with sign-in prompt only inside Cloud.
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
    onPlayTrack: (Track, Long) -> Unit = { _, _ -> },
    onOpenAccounts: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val bottomInset = LocalSharedBottomInset.current
    val scope = rememberCoroutineScope()

    val recentHistory by graph.listens.records().collectAsState(initial = emptyList())
    val openedRecentKeys = remember { SharedOpenedKeys() }
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val userSheets by graph.musicLibrary.sheets.collectAsState()
    val starredSheets by graph.musicLibrary.starred.collectAsState()
    val pluginsState by graph.plugins.plugins.collectAsState()

    var activeTab by rememberSaveable { mutableStateOf(LibraryTab.Recent) }
    var recentFilter by rememberSaveable { mutableStateOf(RecentFilter.All) }
    var musicView by remember { mutableStateOf<MusicCollectionView>(MusicCollectionView.Root) }
    var bookmarks by remember { mutableStateOf<List<BookmarkEntry>>(emptyList()) }

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var showCreateSheetDialog by remember { mutableStateOf(false) }
    var showImportSheetDialog by remember { mutableStateOf(false) }
    var newSheetName by remember { mutableStateOf("") }
    var renameSheetCandidate by remember { mutableStateOf<UserSheet?>(null) }
    var renameSheetText by remember { mutableStateOf("") }
    var deleteSheetCandidate by remember { mutableStateOf<UserSheet?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    var managingSheets by remember { mutableStateOf(false) }
    var selectedSheetIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchDeleteSheetsDialog by remember { mutableStateOf(false) }

    var syncingSheetId by remember { mutableStateOf<String?>(null) }
    var syncStatusMessage by remember { mutableStateOf<String?>(null) }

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
            selectedSheetIds = emptySet()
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.tab_library),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            SharedTopGlassIconButton(
                icon = if (searchOpen) SharedIcons.Outlined.Close else SharedIcons.Outlined.Search,
                contentDescription = stringResource(if (searchOpen) Res.string.action_close else Res.string.library_search),
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                },
            )
            if (!searchOpen && activeTab == LibraryTab.Recent && recentHistory.any { it.kind != ContentKind.Narration }) {
                TextButton(onClick = { showClearHistoryDialog = true }) {
                    Text(stringResource(Res.string.history_clear))
                }
            }
            if (!searchOpen && activeTab == LibraryTab.Music && musicView == MusicCollectionView.Root) {
                if (managingSheets) {
                    if (selectedSheetIds.isNotEmpty()) {
                        TextButton(onClick = { showBatchDeleteSheetsDialog = true }) {
                            Text(
                                text = stringResource(Res.string.library_sheet_delete),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            managingSheets = false
                            selectedSheetIds = emptySet()
                        },
                    ) {
                        Text(stringResource(Res.string.action_close))
                    }
                } else {
                    if (userSheets.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                managingSheets = true
                                selectedSheetIds = emptySet()
                            },
                        ) {
                            Text(stringResource(Res.string.library_manage_sheets))
                        }
                    }
                    TextButton(onClick = { showImportSheetDialog = true }) {
                        Text(stringResource(Res.string.library_sheet_import))
                    }
                    FilledTonalButton(onClick = { showCreateSheetDialog = true }) {
                        Icon(SharedIcons.Outlined.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.library_sheet_new))
                    }
                }
            }
        }

        if (searchOpen) {
            Spacer(Modifier.height(10.dp))
            SharedSearchFieldRow(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(Res.string.library_search),
                onSubmit = {},
                onClear = { searchQuery = "" },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            LibrarySearchResultsPane(
                query = searchQuery.trim(),
                recentHistory = recentHistory,
                likedSongs = likedSongs,
                userSheets = userSheets,
                starredSheets = starredSheets,
                bookmarks = bookmarks,
                onResumeRecord = onResumeRecord,
                onPlaySong = onPlaySong,
                onOpenUserSheet = { sheet ->
                    searchOpen = false
                    searchQuery = ""
                    activeTab = LibraryTab.Music
                    musicView = MusicCollectionView.CustomSheet(sheet.id)
                },
                onOpenStarredSheet = onOpenStarredSheet,
                onOpenBookmark = onOpenBookmark,
            )
            return
        }

        Spacer(Modifier.height(10.dp))

        val tabs = listOf(
            LibraryTab.Recent to stringResource(Res.string.library_tab_recent),
            LibraryTab.Music to stringResource(Res.string.library_tab_music),
            LibraryTab.Bookmarks to stringResource(Res.string.library_tab_bookmarks),
            LibraryTab.Cloud to stringResource(Res.string.listen_tab_cloud),
        )
        SharedScrollingTabs(
            labels = tabs.map { it.second },
            selected = tabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0),
            onSelect = { idx ->
                val next = tabs[idx].first
                activeTab = next
                if (next == LibraryTab.Music) musicView = MusicCollectionView.Root
            },
        )

        Spacer(Modifier.height(12.dp))

        when (activeTab) {
            LibraryTab.Recent -> {
                val visibleHistory = remember(recentHistory) {
                    recentHistory.filter { it.kind != ContentKind.Narration }
                }
                val orderedHistory = remember(visibleHistory) {
                    if (visibleHistory.isEmpty()) {
                        emptyList()
                    } else {
                        val latestByKey = LinkedHashMap<String, ListenRecord>()
                        for (record in visibleHistory) {
                            val k = sharedListenRecordKey(record)
                            if (k !in latestByKey) latestByKey[k] = record
                        }
                        openedRecentKeys.of(latestByKey.keys.toList()).mapNotNull(latestByKey::get)
                    }
                }
                val hasEpisodes = remember(orderedHistory) { orderedHistory.any { it.kind == ContentKind.Episode } }
                val hasSongs = remember(orderedHistory) { orderedHistory.any { it.kind == ContentKind.Song } }
                val effectiveFilter = if (hasEpisodes && hasSongs) recentFilter else RecentFilter.All

                val filtered = remember(orderedHistory, effectiveFilter) {
                    orderedHistory.filter { rec ->
                        when (effectiveFilter) {
                            RecentFilter.All -> true
                            RecentFilter.Listen -> rec.kind == ContentKind.Episode
                            RecentFilter.Music -> rec.kind == ContentKind.Song
                        }
                    }.take(100)
                }

                val continueCards = remember(filtered) {
                    filtered.take(10)
                }

                if (filtered.isEmpty()) {
                    LibraryEmptyCard(stringResource(Res.string.library_recent_empty))
                } else {
                    val palette = rememberSharedSettingsPalette()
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
                                            isPlaying = when (record.kind) {
                                                ContentKind.Episode -> currentTrackId != null && record.trackId == currentTrackId
                                                ContentKind.Song -> currentSongKey != null && record.song?.key == currentSongKey
                                                ContentKind.Narration -> false
                                            },
                                            onClick = { onResumeRecord(record) },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                            }
                        }

                        if (hasEpisodes && hasSongs) {
                            item(key = "recent_filters") {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(bottom = 8.dp),
                                ) {
                                    SharedBrowseChip(
                                        label = stringResource(Res.string.library_filter_all),
                                        selected = effectiveFilter == RecentFilter.All,
                                        onClick = { recentFilter = RecentFilter.All },
                                    )
                                    SharedBrowseChip(
                                        label = stringResource(Res.string.library_filter_listen),
                                        selected = effectiveFilter == RecentFilter.Listen,
                                        onClick = { recentFilter = RecentFilter.Listen },
                                    )
                                    SharedBrowseChip(
                                        label = stringResource(Res.string.library_filter_music),
                                        selected = effectiveFilter == RecentFilter.Music,
                                        onClick = { recentFilter = RecentFilter.Music },
                                    )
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
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { record ->
                                        val isPlaying = when (record.kind) {
                                            ContentKind.Episode -> currentTrackId != null && record.trackId == currentTrackId
                                            ContentKind.Song -> currentSongKey != null && record.song?.key == currentSongKey
                                            ContentKind.Narration -> false
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = palette.cardSurface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .sharedQuietClickable(hoverShape = RoundedCornerShape(14.dp)) {
                                                    onResumeRecord(record)
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                SharedArtworkImage(
                                                    url = record.coverUrl,
                                                    shape = RoundedCornerShape(10.dp),
                                                    fallbackIcon = if (record.kind == ContentKind.Song) {
                                                        SharedIcons.Outlined.MusicNote
                                                    } else {
                                                        SharedIcons.Outlined.Headphones
                                                    },
                                                    modifier = Modifier.size(46.dp),
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    ) {
                                                        if (isPlaying) {
                                                            SharedPlayingBars(
                                                                modifier = Modifier.size(SharedPlayingMarkSize),
                                                                color = MaterialTheme.colorScheme.primary,
                                                            )
                                                        }
                                                        Text(
                                                            text = record.trackTitle,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    val meta = buildString {
                                                        if (record.albumTitle.isNotBlank()) append(record.albumTitle)
                                                        if (record.positionMs > 0L) {
                                                            if (isNotEmpty()) append(" · ")
                                                            append(formatDockTime(record.positionMs))
                                                        }
                                                    }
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
                                                IconButton(
                                                    onClick = { scope.launch { graph.listens.remove(record) } },
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = SharedIcons.Outlined.Delete,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(17.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(filtered, key = { sharedListenRecordKey(it) }) { record ->
                                val isPlaying = when (record.kind) {
                                    ContentKind.Episode -> currentTrackId != null && record.trackId == currentTrackId
                                    ContentKind.Song -> currentSongKey != null && record.song?.key == currentSongKey
                                    ContentKind.Narration -> false
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) { onResumeRecord(record) }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SharedArtworkImage(
                                        url = record.coverUrl,
                                        shape = RoundedCornerShape(10.dp),
                                        fallbackIcon = if (record.kind == ContentKind.Song) {
                                            SharedIcons.Outlined.MusicNote
                                        } else {
                                            SharedIcons.Outlined.Headphones
                                        },
                                        modifier = Modifier.size(48.dp),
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
                                                text = record.trackTitle,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        val meta = buildString {
                                            if (record.albumTitle.isNotBlank()) append(record.albumTitle)
                                            if (record.positionMs > 0L) {
                                                if (isNotEmpty()) append(" · ")
                                                append(formatDockTime(record.positionMs))
                                            }
                                        }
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
                                    IconButton(
                                        onClick = {
                                            scope.launch { graph.listens.remove(record) }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = SharedIcons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                                SharedMediaHairlineDivider(startIndent = 60.dp)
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
                            IconButton(
                                onClick = { syncStatusMessage = null },
                                modifier = Modifier.size(28.dp),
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

                when (val view = musicView) {
                    MusicCollectionView.Root -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = bottomInset),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(key = "liked_card") {
                                val palette = rememberSharedSettingsPalette()
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.cardSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedPressable(
                                            hoverShape = RoundedCornerShape(16.dp),
                                            onClick = { musicView = MusicCollectionView.Liked },
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = SharedIcons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(Res.string.library_liked_title),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = stringResource(Res.string.library_liked_count, likedSongs.size),
                                                style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (likedSongs.isNotEmpty()) {
                                            IconButton(onClick = { onPlaySong(likedSongs.first(), likedSongs) }) {
                                                Icon(
                                                    imageVector = SharedIcons.Outlined.PlayCircle,
                                                    contentDescription = stringResource(Res.string.action_play),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "mine_header") {
                                Text(
                                    text = stringResource(Res.string.library_sheets_mine, userSheets.size),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                            if (userSheets.isEmpty()) {
                                item(key = "mine_empty") {
                                    LibraryEmptyCard(stringResource(Res.string.library_sheets_empty))
                                }
                            } else {
                                itemsIndexed(userSheets, key = { _, s -> s.id }) { idx, sheet ->
                                    val isSyncing = syncingSheetId == sheet.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                                if (managingSheets) {
                                                    selectedSheetIds = if (sheet.id in selectedSheetIds) {
                                                        selectedSheetIds - sheet.id
                                                    } else {
                                                        selectedSheetIds + sheet.id
                                                    }
                                                } else {
                                                    musicView = MusicCollectionView.CustomSheet(sheet.id)
                                                }
                                            }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (managingSheets) {
                                            Checkbox(
                                                checked = sheet.id in selectedSheetIds,
                                                onCheckedChange = { checked ->
                                                    selectedSheetIds = if (checked) {
                                                        selectedSheetIds + sheet.id
                                                    } else {
                                                        selectedSheetIds - sheet.id
                                                    }
                                                },
                                            )
                                        }
                                        SharedArtworkImage(
                                            url = sheet.coverUrl,
                                            shape = RoundedCornerShape(10.dp),
                                            fallbackIcon = SharedIcons.Outlined.QueueMusic,
                                            modifier = Modifier.size(48.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = sheet.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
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
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (managingSheets) {
                                            IconButton(
                                                enabled = idx > 0,
                                                onClick = { graph.musicLibrary.moveSheet(idx, idx - 1) },
                                            ) {
                                                Icon(
                                                    imageVector = SharedIcons.Filled.KeyboardArrowUp,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            IconButton(
                                                enabled = idx < userSheets.lastIndex,
                                                onClick = { graph.musicLibrary.moveSheet(idx, idx + 1) },
                                            ) {
                                                Icon(
                                                    imageVector = SharedIcons.Filled.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        } else {
                                            if (sheet.importSource != null) {
                                                IconButton(
                                                    enabled = !isSyncing,
                                                    onClick = { syncImported(sheet) },
                                                ) {
                                                    Icon(
                                                        imageVector = SharedIcons.Outlined.Sync,
                                                        contentDescription = stringResource(Res.string.music_sheet_sync),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(19.dp),
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    renameSheetCandidate = sheet
                                                    renameSheetText = sheet.name
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = SharedIcons.Outlined.Edit,
                                                    contentDescription = stringResource(Res.string.music_sheet_rename),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(onClick = { deleteSheetCandidate = sheet }) {
                                                Icon(
                                                    imageVector = SharedIcons.Outlined.Delete,
                                                    contentDescription = stringResource(Res.string.library_sheet_delete),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                    SharedMediaHairlineDivider(startIndent = 60.dp)
                                }
                            }

                            if (starredSheets.isNotEmpty()) {
                                item(key = "starred_header") {
                                    Text(
                                        text = stringResource(Res.string.library_sheets_starred, starredSheets.size),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                                items(starredSheets, key = { "${it.platform}:${it.id}" }) { sheet ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                                onOpenStarredSheet(sheet)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SharedArtworkImage(
                                            url = sheet.coverUrl,
                                            shape = RoundedCornerShape(10.dp),
                                            fallbackIcon = SharedIcons.Outlined.MusicNote,
                                            modifier = Modifier.size(48.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                text = sheet.title,
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = sheet.artist.ifBlank { sheet.platform },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { graph.musicLibrary.unstar(sheet) }) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.Delete,
                                                contentDescription = stringResource(Res.string.library_unstar),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                    SharedMediaHairlineDivider(startIndent = 60.dp)
                                }
                            }
                        }
                    }

                    MusicCollectionView.Liked -> {
                        MusicSongCollectionPane(
                            title = stringResource(Res.string.library_liked_title),
                            songs = likedSongs,
                            currentSongKey = currentSongKey,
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
                                songs = sheet.songs,
                                currentSongKey = currentSongKey,
                                onBack = { musicView = MusicCollectionView.Root },
                                onPlaySong = onPlaySong,
                                onRemoveSong = { graph.musicLibrary.removeSongs(sheet.id, listOf(it)) },
                                onMoveSong = { from, to -> graph.musicLibrary.moveSong(sheet.id, from, to) },
                                onRename = {
                                    renameSheetCandidate = sheet
                                    renameSheetText = sheet.name
                                },
                                onSync = sheet.importSource?.let {
                                    { syncImported(sheet) }
                                },
                                syncing = syncingSheetId == sheet.id,
                            )
                        }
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) { onOpenBookmark(bm) }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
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
                                        style = MaterialTheme.typography.bodyLarge,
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
                                IconButton(
                                    onClick = {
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
                                ) {
                                    Icon(
                                        imageVector = SharedIcons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            SharedMediaHairlineDivider(startIndent = 60.dp)
                        }
                    }
                }
            }

            LibraryTab.Cloud -> {
                SharedLibraryCloudPanel(
                    graph = graph,
                    currentTrackId = currentTrackId,
                    onOpenAlbum = onOpenAlbum,
                    onPlayTrack = onPlayTrack,
                    onOpenAccounts = onOpenAccounts,
                )
            }
        }
    }
    }

    if (showCreateSheetDialog) {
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
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = newSheetName.isNotBlank(),
                    onClick = ::submitCreateSheet,
                ) {
                    Text(stringResource(Res.string.library_sheet_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateSheetDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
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
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(enabled = renameSheetText.isNotBlank(), onClick = ::submitRename) {
                    Text(stringResource(Res.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameSheetCandidate = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    deleteSheetCandidate?.let { sheet ->
        XmAlertDialog(
            onDismissRequest = { deleteSheetCandidate = null },
            title = { Text(stringResource(Res.string.library_sheet_delete)) },
            text = { Text(sheet.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        graph.musicLibrary.deleteSheets(listOf(sheet.id))
                        deleteSheetCandidate = null
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.library_sheet_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteSheetCandidate = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    if (showBatchDeleteSheetsDialog) {
        XmAlertDialog(
            onDismissRequest = { showBatchDeleteSheetsDialog = false },
            title = { Text(stringResource(Res.string.music_sheets_delete_title)) },
            text = {
                Text(
                    text = userSheets.filter { it.id in selectedSheetIds }.joinToString(", ") { it.name },
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        graph.musicLibrary.deleteSheets(selectedSheetIds)
                        selectedSheetIds = emptySet()
                        managingSheets = false
                        showBatchDeleteSheetsDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.library_sheet_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteSheetsDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    if (showClearHistoryDialog) {
        XmAlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(Res.string.history_clear_title)) },
            text = { Text(stringResource(Res.string.history_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val narrations = recentHistory.filter { it.kind == ContentKind.Narration }
                            graph.listens.replaceAll(narrations)
                        }
                        showClearHistoryDialog = false
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.history_clear_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ContinueListenCard(
    record: ListenRecord,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val progress = if (record.durationMs > 0L) {
        (record.positionMs.toFloat() / record.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardSurface,
        modifier = Modifier
            .width(236.dp)
            .sharedPressable(hoverShape = RoundedCornerShape(16.dp), onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SharedArtworkImage(
                    url = record.coverUrl,
                    shape = RoundedCornerShape(10.dp),
                    fallbackIcon = if (record.kind == ContentKind.Song) {
                        SharedIcons.Outlined.MusicNote
                    } else {
                        SharedIcons.Outlined.Headphones
                    },
                    modifier = Modifier.size(52.dp),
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
                            text = record.trackTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (record.albumTitle.isNotBlank()) {
                        Text(
                            text = record.albumTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (record.positionMs > 0L) {
                        Text(
                            text = formatDockTime(record.positionMs),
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
                )
            }
        }
    }
}

@Composable
private fun LibrarySearchResultsPane(
    query: String,
    recentHistory: List<ListenRecord>,
    likedSongs: List<MusicItem>,
    userSheets: List<UserSheet>,
    starredSheets: List<MusicSheet>,
    bookmarks: List<BookmarkEntry>,
    onResumeRecord: (ListenRecord) -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onOpenUserSheet: (UserSheet) -> Unit,
    onOpenStarredSheet: (MusicSheet) -> Unit,
    onOpenBookmark: (BookmarkEntry) -> Unit,
) {
    if (query.isEmpty()) {
        LibraryEmptyCard(stringResource(Res.string.library_search))
        return
    }
    val q = query.lowercase()
    val matchedRecent = remember(recentHistory, q) {
        recentHistory.filter {
            it.kind != ContentKind.Narration && (
                it.trackTitle.lowercase().contains(q) ||
                    it.albumTitle.lowercase().contains(q) ||
                    it.anchor.lowercase().contains(q)
                )
        }.take(20)
    }
    val matchedLiked = remember(likedSongs, q) {
        likedSongs.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }.take(20)
    }
    val matchedSheets = remember(userSheets, q) {
        userSheets.filter { sheet ->
            sheet.name.lowercase().contains(q) ||
                sheet.songs.any { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
        }
    }
    val matchedStarred = remember(starredSheets, q) {
        starredSheets.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
        }
    }
    val matchedBookmarks = remember(bookmarks, q) {
        bookmarks.filter {
            it.source.trackTitle.lowercase().contains(q) ||
                it.source.albumTitle.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
        }.take(20)
    }

    val totalMatches = matchedRecent.size + matchedLiked.size + matchedSheets.size + matchedStarred.size + matchedBookmarks.size
    if (totalMatches == 0) {
        LibraryEmptyCard(stringResource(Res.string.search_empty))
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (matchedRecent.isNotEmpty()) {
            item(key = "sr_recent_h") {
                SearchSectionHeader(stringResource(Res.string.library_recent), matchedRecent.size)
            }
            items(matchedRecent, key = { "sr_rec:${it.kind}:${it.albumId}:${it.trackId}" }) { rec ->
                SearchSimpleRow(
                    title = rec.trackTitle,
                    subtitle = rec.albumTitle,
                    coverUrl = rec.coverUrl,
                    fallbackIcon = if (rec.kind == ContentKind.Song) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                    onClick = { onResumeRecord(rec) },
                )
            }
        }
        if (matchedLiked.isNotEmpty()) {
            item(key = "sr_liked_h") {
                SearchSectionHeader(stringResource(Res.string.library_liked_title), matchedLiked.size)
            }
            items(matchedLiked, key = { "sr_liked:${it.key}" }) { song ->
                SearchSimpleRow(
                    title = song.title,
                    subtitle = song.artist,
                    coverUrl = song.artwork,
                    fallbackIcon = SharedIcons.Outlined.MusicNote,
                    onClick = { onPlaySong(song, matchedLiked) },
                )
            }
        }
        if (matchedSheets.isNotEmpty()) {
            item(key = "sr_sheets_h") {
                SearchSectionHeader(stringResource(Res.string.library_tab_music), matchedSheets.size)
            }
            items(matchedSheets, key = { "sr_sheet:${it.id}" }) { sheet ->
                SearchSimpleRow(
                    title = sheet.name,
                    subtitle = stringResource(Res.string.library_liked_count, sheet.songs.size),
                    coverUrl = sheet.coverUrl,
                    fallbackIcon = SharedIcons.Outlined.QueueMusic,
                    onClick = { onOpenUserSheet(sheet) },
                )
            }
        }
        if (matchedStarred.isNotEmpty()) {
            item(key = "sr_starred_h") {
                SearchSectionHeader(stringResource(Res.string.library_sheets_starred, matchedStarred.size), matchedStarred.size)
            }
            items(matchedStarred, key = { "sr_star:${it.platform}:${it.id}" }) { sheet ->
                SearchSimpleRow(
                    title = sheet.title,
                    subtitle = sheet.artist.ifBlank { sheet.platform },
                    coverUrl = sheet.coverUrl,
                    fallbackIcon = SharedIcons.Outlined.MusicNote,
                    onClick = { onOpenStarredSheet(sheet) },
                )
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
        style = MaterialTheme.typography.titleSmall,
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
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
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
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
    SharedMediaHairlineDivider(startIndent = 54.dp)
}

@Composable
private fun MusicSongCollectionPane(
    title: String,
    songs: List<MusicItem>,
    currentSongKey: String?,
    onBack: () -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onRemoveSong: (MusicItem) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onRename: (() -> Unit)? = null,
    onSync: (() -> Unit)? = null,
    syncing: Boolean = false,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onSync != null) {
                IconButton(enabled = !syncing, onClick = onSync) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Sync,
                        contentDescription = stringResource(Res.string.music_sheet_sync),
                    )
                }
            }
            if (onRename != null) {
                IconButton(onClick = onRename) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Edit,
                        contentDescription = stringResource(Res.string.music_sheet_rename),
                    )
                }
            }
            if (songs.isNotEmpty()) {
                Button(onClick = { onPlaySong(songs.first(), songs) }) {
                    Text(stringResource(Res.string.action_play))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (songs.isEmpty()) {
            LibraryEmptyCard(stringResource(Res.string.library_sheets_empty))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = LocalSharedBottomInset.current),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(songs, key = { _, s -> s.key }) { idx, song ->
                    val playing = currentSongKey != null && song.key == currentSongKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) { onPlaySong(song, songs) }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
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
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            enabled = idx > 0,
                            onClick = { onMoveSong(idx, idx - 1) },
                        ) {
                            Icon(
                                imageVector = SharedIcons.Filled.KeyboardArrowUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            enabled = idx < songs.lastIndex,
                            onClick = { onMoveSong(idx, idx + 1) },
                        ) {
                            Icon(
                                imageVector = SharedIcons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { onRemoveSong(song) }) {
                            Icon(
                                imageVector = SharedIcons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    SharedMediaHairlineDivider(startIndent = 58.dp)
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
