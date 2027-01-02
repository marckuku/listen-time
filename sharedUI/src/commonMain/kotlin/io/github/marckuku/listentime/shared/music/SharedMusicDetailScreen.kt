package io.github.marckuku.listentime.shared.music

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.media.SheetImportSource
import io.github.marckuku.listentime.core.model.MusicAlbum
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedTopChromeInsets
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.error_plugin_source
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_import
import io.github.marckuku.listentime.shared.generated.resources.music_add_to_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_import_failed
import io.github.marckuku.listentime.shared.generated.resources.music_import_link
import io.github.marckuku.listentime.shared.generated.resources.music_import_none
import io.github.marckuku.listentime.shared.generated.resources.music_importing
import io.github.marckuku.listentime.shared.generated.resources.music_nothing
import io.github.marckuku.listentime.shared.generated.resources.music_play_all
import io.github.marckuku.listentime.shared.generated.resources.music_star
import io.github.marckuku.listentime.shared.generated.resources.music_tab_albums
import io.github.marckuku.listentime.shared.generated.resources.music_tab_songs
import io.github.marckuku.listentime.shared.generated.resources.music_unstar
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.listen.SharedAddToSheetDialog
import io.github.marckuku.listentime.shared.listen.SharedRetryCard
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class SharedArtistTab { Songs, Albums }

/**
 * 1:1 Unified detail screen for MusicSheet (recommend/chart), MusicAlbum, and MusicArtist:
 * - Sheet star / unstar (`MusicLibrary.star` / `unstar`)
 * - Add all songs to playlist & batch download all songs
 * - Per-song like, add-to-sheet, and download status
 * - Artist Songs + paged Albums tabs
 */
@Composable
fun SharedMusicDetailScreen(
    target: SharedMusicDetailTarget,
    graph: AppGraph,
    currentSongKey: String?,
    onBack: () -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val scope = rememberCoroutineScope()
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val starredSheets by graph.musicLibrary.starred.collectAsState()
    val downloadTasks by graph.downloads.list.collectAsState()
    val downloadStateByKey = remember(downloadTasks) {
        downloadTasks.associate { it.trackId to it.state }
    }

    var songs by remember(target) { mutableStateOf<List<MusicItem>>(emptyList()) }
    var albums by remember(target) { mutableStateOf<List<MusicAlbum>>(emptyList()) }
    var currentPage by remember(target) { mutableIntStateOf(1) }
    var isEnd by remember(target) { mutableStateOf(true) }
    var albumsPage by remember(target) { mutableIntStateOf(1) }
    var albumsEnd by remember(target) { mutableStateOf(true) }
    var artistTab by rememberSaveable(target.toString()) { mutableStateOf(SharedArtistTab.Songs) }
    var loading by remember(target) { mutableStateOf(true) }
    var loadingMore by remember(target) { mutableStateOf(false) }
    var loadingMoreAlbums by remember(target) { mutableStateOf(false) }
    var failed by remember(target) { mutableStateOf(false) }
    var addToSheetSongs by remember { mutableStateOf<List<MusicItem>?>(null) }

    val sheetTarget = (target as? SharedMusicDetailTarget.Sheet)?.sheet
    val isStarred = sheetTarget != null && starredSheets.any { it.platform == sheetTarget.platform && it.id == sheetTarget.id }

    fun loadFirstPage() {
        scope.launch {
            loading = true
            failed = false
            try {
                when (target) {
                    is SharedMusicDetailTarget.Sheet -> {
                        val page = if (target.isTopList) {
                            graph.musicCatalog.topListDetail(target.sheet, page = 1)
                        } else {
                            graph.musicCatalog.sheetDetail(target.sheet, page = 1)
                        }
                        songs = page.songs.items
                        isEnd = page.songs.isEnd
                        currentPage = 1
                    }
                    is SharedMusicDetailTarget.Album -> {
                        val page = graph.musicCatalog.albumDetail(target.album, page = 1)
                        songs = page.songs.items
                        isEnd = page.songs.isEnd
                        currentPage = 1
                    }
                    is SharedMusicDetailTarget.Artist -> {
                        val songPage = graph.musicCatalog.artistSongs(target.artist, page = 1)
                        songs = songPage.items
                        isEnd = songPage.isEnd
                        currentPage = 1
                        val albumPage = runCatching { graph.musicCatalog.artistAlbums(target.artist, page = 1) }.getOrNull()
                        albums = albumPage?.items.orEmpty()
                        albumsPage = 1
                        albumsEnd = albumPage?.isEnd ?: true
                    }
                }
            } catch (_: Throwable) {
                failed = true
            } finally {
                loading = false
            }
        }
    }

    fun loadMore() {
        if (loadingMore || isEnd) return
        scope.launch {
            loadingMore = true
            runCatching {
                val nextPage = currentPage + 1
                val result = when (target) {
                    is SharedMusicDetailTarget.Sheet -> if (target.isTopList) {
                        graph.musicCatalog.topListDetail(target.sheet, nextPage).songs
                    } else {
                        graph.musicCatalog.sheetDetail(target.sheet, nextPage).songs
                    }
                    is SharedMusicDetailTarget.Album -> graph.musicCatalog.albumDetail(target.album, nextPage).songs
                    is SharedMusicDetailTarget.Artist -> graph.musicCatalog.artistSongs(target.artist, nextPage)
                }
                songs = (songs + result.items).distinctBy { it.key }
                isEnd = result.isEnd
                currentPage = nextPage
            }
            loadingMore = false
        }
    }

    fun loadMoreAlbums() {
        val artist = (target as? SharedMusicDetailTarget.Artist)?.artist ?: return
        if (loadingMoreAlbums || albumsEnd) return
        scope.launch {
            loadingMoreAlbums = true
            runCatching {
                val next = graph.musicCatalog.artistAlbums(artist, albumsPage + 1)
                albums = (albums + next.items).distinctBy { "${it.platform}:${it.id}" }
                albumsPage += 1
                albumsEnd = next.isEnd
            }
            loadingMoreAlbums = false
        }
    }

    LaunchedEffect(target) { loadFirstPage() }

    val title = when (target) {
        is SharedMusicDetailTarget.Sheet -> target.sheet.title
        is SharedMusicDetailTarget.Album -> target.album.title
        is SharedMusicDetailTarget.Artist -> target.artist.name
    }
    val subtitle = when (target) {
        is SharedMusicDetailTarget.Sheet -> target.sheet.artist
        is SharedMusicDetailTarget.Album -> target.album.artist
        is SharedMusicDetailTarget.Artist -> target.artist.description
    }
    val artwork = when (target) {
        is SharedMusicDetailTarget.Sheet -> target.sheet.coverUrl
        is SharedMusicDetailTarget.Album -> target.album.artwork
        is SharedMusicDetailTarget.Artist -> target.artist.avatar
    }
    val description = when (target) {
        is SharedMusicDetailTarget.Sheet -> target.sheet.description
        is SharedMusicDetailTarget.Album -> target.album.description
        is SharedMusicDetailTarget.Artist -> target.artist.description
    }
    val isArtist = target is SharedMusicDetailTarget.Artist

    val topChrome = LocalSharedTopChromeInsets.current
    Box(modifier = modifier.fillMaxSize()) {
        SharedDetailArtworkBackdrop(
            artworkUrl = artwork,
            fadeStartEdge = LocalWindowSpec.current.useSideNav,
            modifier = Modifier.fillMaxWidth().height(260.dp),
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 6.dp + topChrome.topInset, bottom = 6.dp),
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
            }

            val headerPane: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .xmVerticalScroll(rememberScrollState())
                        .padding(horizontal = spec.pagePadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SharedArtworkImage(
                        url = artwork,
                        shape = if (isArtist) CircleShape else RoundedCornerShape(18.dp),
                        fallbackIcon = if (isArtist) SharedIcons.Filled.Person else SharedIcons.Outlined.MusicNote,
                        fallbackIconSize = 42.dp,
                        modifier = Modifier.size(180.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (description.isNotBlank() && description != subtitle) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = songs.isNotEmpty(),
                            onClick = {
                                val first = songs.firstOrNull() ?: return@Button
                                onPlaySong(first, songs)
                            },
                        ) {
                            Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(Res.string.music_play_all))
                        }
                        if (sheetTarget != null) {
                            OutlinedButton(
                                onClick = {
                                    if (isStarred) graph.musicLibrary.unstar(sheetTarget)
                                    else graph.musicLibrary.star(sheetTarget)
                                },
                            ) {
                                Icon(
                                    imageVector = if (isStarred) SharedIcons.Filled.Star else SharedIcons.Outlined.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(if (isStarred) Res.string.music_unstar else Res.string.music_star))
                            }
                        }
                    }
                    if (songs.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { addToSheetSongs = songs }) {
                                Icon(SharedIcons.Outlined.PlaylistAdd, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.music_add_to_sheet))
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        songs.forEach { graph.downloads.enqueueSong(it) }
                                    }
                                },
                            ) {
                                Icon(SharedIcons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.player_download))
                            }
                        }
                    }
                }
            }

            val listPane: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isArtist) {
                        SharedScrollingTabs(
                            labels = listOf(
                                stringResource(Res.string.music_tab_songs),
                                stringResource(Res.string.music_tab_albums),
                            ),
                            selected = if (artistTab == SharedArtistTab.Songs) 0 else 1,
                            onSelect = { artistTab = if (it == 0) SharedArtistTab.Songs else SharedArtistTab.Albums },
                        )
                    }

                    when {
                        loading && songs.isEmpty() -> SharedListSkeleton(rows = 6)
                        failed && songs.isEmpty() -> SharedRetryCard(
                            message = stringResource(Res.string.error_plugin_source),
                            onRetry = ::loadFirstPage,
                        )
                        isArtist && artistTab == SharedArtistTab.Albums -> {
                            if (albums.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(stringResource(Res.string.music_nothing), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                val albumsListState = rememberLazyListState()
                                LazyColumn(
                                    state = albumsListState,
                                    modifier = Modifier.fillMaxSize().xmVerticalScrollbar(albumsListState, bottomPadding = 112.dp),
                                    contentPadding = PaddingValues(bottom = 112.dp),
                                ) {
                                    items(albums, key = { "${it.platform}:${it.id}" }) { album ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) { onOpenAlbum(album) }
                                                .padding(vertical = 8.dp, horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SharedArtworkImage(
                                                url = album.artwork,
                                                shape = RoundedCornerShape(10.dp),
                                                fallbackIcon = SharedIcons.Outlined.MusicNote,
                                                modifier = Modifier.size(48.dp),
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(album.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (album.date.isNotBlank()) {
                                                    Text(album.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Icon(
                                                imageVector = SharedIcons.Outlined.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        SharedMediaHairlineDivider(startIndent = 60.dp)
                                    }
                                    if (!albumsEnd) {
                                        item(key = "artist-albums-more") {
                                            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                                if (loadingMoreAlbums) {
                                                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                                } else {
                                                    TextButton(onClick = ::loadMoreAlbums) {
                                                        Text(stringResource(Res.string.search_more))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        songs.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.music_nothing), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            val songsListState = rememberLazyListState()
                            LazyColumn(
                                state = songsListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(songsListState, bottomPadding = 112.dp),
                                contentPadding = PaddingValues(end = 10.dp, bottom = 112.dp),
                            ) {
                            itemsIndexed(songs, key = { _, s -> s.key }) { idx, song ->
                                SharedSongRow(
                                    song = song,
                                    indexLabel = (idx + 1).toString(),
                                    isCurrent = song.key == currentSongKey,
                                    isLiked = likedSongs.any { it.isSame(song) },
                                    onToggleLike = { graph.musicLibrary.toggleLike(song) },
                                    onClick = { onPlaySong(song, songs) },
                                    downloadState = downloadStateByKey[song.key],
                                    onAddToSheet = { addToSheetSongs = listOf(song) },
                                    onDownload = { scope.launch { graph.downloads.enqueueSong(song) } },
                                )
                            }
                            if (!isEnd) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                        if (loadingMore) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                        } else {
                                            TextButton(onClick = ::loadMore) {
                                                Text(stringResource(Res.string.search_more))
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }

            if (spec.isDualPane) {
                SharedDualPaneContent(listPane = headerPane, detailPane = listPane)
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spec.pagePadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SharedArtworkImage(
                            url = artwork,
                            shape = if (isArtist) CircleShape else RoundedCornerShape(14.dp),
                            fallbackIcon = if (isArtist) SharedIcons.Filled.Person else SharedIcons.Outlined.MusicNote,
                            fallbackIconSize = 32.dp,
                            modifier = Modifier.size(88.dp),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = songs.isNotEmpty(),
                                    onClick = {
                                        val first = songs.firstOrNull() ?: return@Button
                                        onPlaySong(first, songs)
                                    },
                                ) {
                                    Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(Res.string.music_play_all))
                                }
                                if (sheetTarget != null) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isStarred) graph.musicLibrary.unstar(sheetTarget)
                                            else graph.musicLibrary.star(sheetTarget)
                                        },
                                    ) {
                                        Text(stringResource(if (isStarred) Res.string.music_unstar else Res.string.music_star))
                                    }
                                }
                            }
                        }
                    }
                    Box(Modifier.weight(1f)) { listPane() }
                }
            }
        }
    }

    val pendingSongs = addToSheetSongs
    if (pendingSongs != null) {
        SharedAddToSheetDialog(
            songs = pendingSongs,
            graph = graph,
            onDismiss = { addToSheetSongs = null },
        )
    }
}

/** 1:1 Reusable external playlist import dialog using plugin `importMusicSheet`. */
@Composable
fun SharedImportMusicSheetDialog(
    graph: AppGraph,
    onDismiss: () -> Unit,
    onImported: (String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val pluginsState by graph.plugins.plugins.collectAsState()
    val importers = remember(pluginsState) {
        pluginsState.orEmpty().filter { it.enabled && "importMusicSheet" in it.info.methods }
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var url by rememberSaveable { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }

    fun submit() {
        val plugin = importers.getOrNull(selectedIdx) ?: return
        val link = url.trim()
        if (link.isEmpty() || importing) return
        importing = true
        failed = false
        scope.launch {
            try {
                val res = graph.musicCatalog.importSheet(plugin.platform, link)
                if (res.songs.isEmpty()) {
                    failed = true
                } else {
                    val sheetName = res.title?.takeIf { it.isNotBlank() } ?: plugin.displayName
                    val id = graph.musicLibrary.createSheet(
                        name = sheetName,
                        importSource = SheetImportSource(plugin.platform, link),
                    )
                    graph.musicLibrary.addSongs(id, res.songs)
                    onImported(id)
                    onDismiss()
                }
            } catch (_: Throwable) {
                failed = true
            } finally {
                importing = false
            }
        }
    }

    XmAlertDialog(
        onDismissRequest = { if (!importing) onDismiss() },
        title = { Text(stringResource(Res.string.library_sheet_import)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (importers.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.music_import_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(importers.indices.toList()) { idx ->
                            SharedBrowseChip(
                                label = importers[idx].displayName,
                                selected = idx == selectedIdx,
                                onClick = { selectedIdx = idx },
                            )
                        }
                    }
                    SharedXmTextField(
                        value = url,
                        onValueChange = { url = it; failed = false },
                        label = stringResource(Res.string.music_import_link),
                        enabled = !importing,
                        imeAction = ImeAction.Done,
                        onImeAction = ::submit,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (failed) {
                        Text(
                            text = stringResource(Res.string.music_import_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (importers.isNotEmpty()) {
                Button(enabled = !importing && url.isNotBlank(), onClick = ::submit) {
                    Text(stringResource(if (importing) Res.string.music_importing else Res.string.library_sheet_import))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !importing, onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    )
}
