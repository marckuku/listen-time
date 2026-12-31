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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.media.BookmarkEntry
import io.github.marckuku.listentime.core.media.ListenRecord
import io.github.marckuku.listentime.core.media.UserSheet
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.MusicSheet
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.library_bookmarks_empty
import io.github.marckuku.listentime.shared.generated.resources.library_filter_all
import io.github.marckuku.listentime.shared.generated.resources.library_filter_listen
import io.github.marckuku.listentime.shared.generated.resources.library_filter_music
import io.github.marckuku.listentime.shared.generated.resources.library_liked_count
import io.github.marckuku.listentime.shared.generated.resources.library_liked_title
import io.github.marckuku.listentime.shared.generated.resources.library_recent_empty
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_create
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_delete
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_name
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_new
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_empty
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_mine
import io.github.marckuku.listentime.shared.generated.resources.library_sheets_starred
import io.github.marckuku.listentime.shared.generated.resources.library_tab_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.library_tab_music
import io.github.marckuku.listentime.shared.generated.resources.library_tab_recent
import io.github.marckuku.listentime.shared.generated.resources.library_unstar
import io.github.marckuku.listentime.shared.generated.resources.tab_library
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class LibraryTab { Recent, Music, Bookmarks }
private enum class RecentFilter { All, Listen, Music }

private sealed interface MusicCollectionView {
    data object Root : MusicCollectionView
    data object Liked : MusicCollectionView
    data class CustomSheet(val sheetId: String) : MusicCollectionView
}

/**
 * Shared Library screen following `harness/rules/ui.md` §4.2 & §4.3:
 * - Recent history with All / Audiobooks / Music filtering, direct resume, and single-row removal;
 * - Music library: Liked songs, user playlists (create / browse / play / delete), and starred plugin sheets;
 * - Local device bookmarks across all audiobook albums (works signed out, zero account coupling).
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
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val scope = rememberCoroutineScope()

    val recentHistory by graph.listens.records().collectAsState(initial = emptyList())
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val userSheets by graph.musicLibrary.sheets.collectAsState()
    val starredSheets by graph.musicLibrary.starred.collectAsState()

    var activeTab by rememberSaveable { mutableStateOf(LibraryTab.Recent) }
    var recentFilter by rememberSaveable { mutableStateOf(RecentFilter.All) }
    var musicView by remember { mutableStateOf<MusicCollectionView>(MusicCollectionView.Root) }
    var bookmarks by remember { mutableStateOf<List<BookmarkEntry>>(emptyList()) }
    var showCreateSheetDialog by remember { mutableStateOf(false) }
    var newSheetName by remember { mutableStateOf("") }
    var deleteSheetCandidate by remember { mutableStateOf<UserSheet?>(null) }

    LaunchedEffect(activeTab) {
        if (activeTab == LibraryTab.Bookmarks) {
            bookmarks = runCatching { graph.bookmarks.all() }.getOrDefault(emptyList())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spec.pagePadding, vertical = 14.dp),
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
            if (activeTab == LibraryTab.Music && musicView == MusicCollectionView.Root) {
                FilledTonalButton(onClick = { showCreateSheetDialog = true }) {
                    Icon(SharedIcons.Outlined.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.library_sheet_new))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        val tabs = listOf(
            LibraryTab.Recent to stringResource(Res.string.library_tab_recent),
            LibraryTab.Music to stringResource(Res.string.library_tab_music),
            LibraryTab.Bookmarks to stringResource(Res.string.library_tab_bookmarks),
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
                val hasEpisodes = remember(recentHistory) { recentHistory.any { it.kind == ContentKind.Episode } }
                val hasSongs = remember(recentHistory) { recentHistory.any { it.kind == ContentKind.Song } }
                val effectiveFilter = if (hasEpisodes && hasSongs) recentFilter else RecentFilter.All

                if (hasEpisodes && hasSongs) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Spacer(Modifier.height(10.dp))
                }

                val filtered = remember(recentHistory, effectiveFilter) {
                    recentHistory.filter { rec ->
                        when (effectiveFilter) {
                            RecentFilter.All -> rec.kind != ContentKind.Narration
                            RecentFilter.Listen -> rec.kind == ContentKind.Episode
                            RecentFilter.Music -> rec.kind == ContentKind.Song
                        }
                    }.take(100)
                }

                if (filtered.isEmpty()) {
                    LibraryEmptyCard(stringResource(Res.string.library_recent_empty))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 92.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { "${it.kind}:${it.albumId}:${it.trackId}" }) { record ->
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

            LibraryTab.Music -> {
                when (val view = musicView) {
                    MusicCollectionView.Root -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 92.dp),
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
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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
                                items(userSheets, key = { it.id }) { sheet ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                                musicView = MusicCollectionView.CustomSheet(sheet.id)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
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
                                                text = stringResource(Res.string.library_liked_count, sheet.songs.size),
                                                style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        contentPadding = PaddingValues(bottom = 92.dp),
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
                            }
                            SharedMediaHairlineDivider(startIndent = 60.dp)
                        }
                    }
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
}

@Composable
private fun MusicSongCollectionPane(
    title: String,
    songs: List<MusicItem>,
    currentSongKey: String?,
    onBack: () -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    onRemoveSong: (MusicItem) -> Unit,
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
                modifier = Modifier.weight(1f),
            )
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
                contentPadding = PaddingValues(bottom = 112.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(songs, key = { it.key }) { song ->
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
