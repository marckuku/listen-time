package io.github.marckuku.listentime.shared.listen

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import io.github.marckuku.listentime.core.download.DownloadRequest
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.AlbumReview
import io.github.marckuku.listentime.core.model.AlbumSimilar
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.album_continue_play
import io.github.marckuku.listentime.shared.generated.resources.album_download_selected
import io.github.marckuku.listentime.shared.generated.resources.album_episodes_empty
import io.github.marckuku.listentime.shared.generated.resources.album_intro_empty
import io.github.marckuku.listentime.shared.generated.resources.album_listeners_also
import io.github.marckuku.listentime.shared.generated.resources.album_more_from_anchor
import io.github.marckuku.listentime.shared.generated.resources.album_order_short_asc
import io.github.marckuku.listentime.shared.generated.resources.album_order_short_desc
import io.github.marckuku.listentime.shared.generated.resources.album_play_all
import io.github.marckuku.listentime.shared.generated.resources.album_range_hint
import io.github.marckuku.listentime.shared.generated.resources.album_range_title
import io.github.marckuku.listentime.shared.generated.resources.album_review_newest
import io.github.marckuku.listentime.shared.generated.resources.album_review_top
import io.github.marckuku.listentime.shared.generated.resources.album_reviews_empty
import io.github.marckuku.listentime.shared.generated.resources.album_search_hint
import io.github.marckuku.listentime.shared.generated.resources.album_select_range
import io.github.marckuku.listentime.shared.generated.resources.album_subscribe
import io.github.marckuku.listentime.shared.generated.resources.album_subscribed
import io.github.marckuku.listentime.shared.generated.resources.album_tab_episodes
import io.github.marckuku.listentime.shared.generated.resources.album_tab_introduction
import io.github.marckuku.listentime.shared.generated.resources.album_tab_reviews
import io.github.marckuku.listentime.shared.generated.resources.album_total
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class SharedAlbumTab { Introduction, Episodes, Reviews }

/** Strips HTML tags & decodes common entities into clean readable paragraphs for album introduction. */
private fun cleanHtmlToParagraphs(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    val withBreaks = raw
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</(p|div|li|h[1-6])>"), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
    return withBreaks.lines().map { it.trim() }.filter { it.isNotEmpty() }
}

/** Parses expressions like `1,3,5-8` into 1-based episode numbers. */
private fun parseEpisodeRangeExpr(expr: String, maxCount: Int): Set<Int> {
    val result = LinkedHashSet<Int>()
    for (token in expr.split(',', '，', ' ', ';')) {
        val part = token.trim()
        if (part.isEmpty()) continue
        if ('-' in part) {
            val bounds = part.split('-', limit = 2)
            val a = bounds[0].trim().toIntOrNull() ?: continue
            val b = bounds[1].trim().toIntOrNull() ?: continue
            val lo = minOf(a, b).coerceAtLeast(1)
            val hi = maxOf(a, b).coerceAtMost(maxCount.coerceAtLeast(lo))
            for (n in lo..hi) result += n
        } else {
            part.toIntOrNull()?.takeIf { it in 1..maxCount }?.let { result += it }
        }
    }
    return result
}

/**
 * 1:1 Cross-platform Album Detail view:
 * - Smart resume from last listening position (`ListenHistoryStore.albumRecord`)
 * - Subscribe / unsubscribe when signed in
 * - Clean HTML-to-paragraph introduction + similar / anchor albums carousel
 * - Single-episode download status + range batch download dialog (`1,3,5-8`)
 * - Reviews with Top / Newest sorting
 */
@Composable
fun SharedAlbumDetailScreen(
    albumId: String,
    graph: AppGraph,
    currentTrackId: String?,
    onBack: () -> Unit,
    onOpenAnchor: (String) -> Unit,
    onPlayEpisode: (Album, Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    onResumeEpisode: ((Album, Track, List<Track>, Long) -> Unit)? = null,
    onOpenAlbum: ((String) -> Unit)? = null,
) {
    val spec = LocalWindowSpec.current
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()

    val listenRecord by graph.listens.albumRecord(albumId).collectAsState(initial = null)
    val downloadTasks by graph.downloads.list.collectAsState()
    val downloadStateByTrack = remember(downloadTasks) {
        downloadTasks.associate { it.trackId to it.state }
    }

    var detail by remember(albumId) { mutableStateOf<AlbumDetail?>(null) }
    var introText by remember(albumId) { mutableStateOf("") }
    var similar by remember(albumId) { mutableStateOf<AlbumSimilar?>(null) }
    var subscribed by remember(albumId) { mutableStateOf<Boolean?>(null) }
    var subscribeBusy by remember(albumId) { mutableStateOf(false) }

    var episodes by remember(albumId) { mutableStateOf<List<Track>>(emptyList()) }
    var currentPage by remember(albumId) { mutableStateOf(1) }
    var hasMorePages by remember(albumId) { mutableStateOf(false) }
    var ascending by rememberSaveable(albumId) { mutableStateOf(true) }
    var reviews by remember(albumId) { mutableStateOf<List<AlbumReview>>(emptyList()) }
    var reviewsNewest by rememberSaveable(albumId) { mutableStateOf(false) }
    var tab by rememberSaveable(albumId) { mutableStateOf(SharedAlbumTab.Episodes) }
    var searchKeyword by rememberSaveable(albumId) { mutableStateOf("") }
    var searchResults by remember(albumId) { mutableStateOf<List<Track>?>(null) }
    var loading by remember(albumId) { mutableStateOf(true) }
    var loadingMore by remember(albumId) { mutableStateOf(false) }
    var errorCode by remember(albumId) { mutableStateOf<String?>(null) }

    var showRangeDownloadDialog by remember(albumId) { mutableStateOf(false) }
    var rangeExpr by rememberSaveable(albumId) { mutableStateOf("") }

    fun loadAlbum(orderAsc: Boolean) {
        scope.launch {
            loading = true
            errorCode = null
            try {
                val creds = graph.accounts.primaryCredentials()
                val loadedDetail = detail ?: graph.album.detail(albumId)
                detail = loadedDetail
                val page = graph.album.episodePage(
                    albumId = albumId,
                    page = 1,
                    ascending = orderAsc,
                    recordDescending = loadedDetail.recordDescending,
                    credentials = creds,
                )
                episodes = page.items
                currentPage = page.page
                hasMorePages = page.hasMore
                if (introText.isBlank()) {
                    introText = runCatching { graph.album.introduction(albumId, creds) }.getOrDefault(loadedDetail.album.intro)
                }
                if (similar == null) {
                    runCatching { similar = graph.album.similar(albumId) }
                }
                if (creds != null && subscribed == null) {
                    runCatching {
                        val firstPage = graph.library.subscriptionIdPage(creds, 1)
                        subscribed = albumId in firstPage.ids
                    }
                }
            } catch (e: XmlyException) {
                errorCode = e.code
            } catch (_: Throwable) {
                errorCode = "network"
            } finally {
                loading = false
            }
        }
    }

    fun loadNextPage() {
        val loadedDetail = detail ?: return
        if (loadingMore || !hasMorePages) return
        scope.launch {
            loadingMore = true
            runCatching {
                val creds = graph.accounts.primaryCredentials()
                val next = graph.album.episodePage(
                    albumId = albumId,
                    page = currentPage + 1,
                    ascending = ascending,
                    recordDescending = loadedDetail.recordDescending,
                    credentials = creds,
                )
                episodes = (episodes + next.items).distinctBy { it.id }
                currentPage = next.page
                hasMorePages = next.hasMore
            }
            loadingMore = false
        }
    }

    fun searchInsideAlbum(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            searchResults = null
            return
        }
        scope.launch {
            runCatching {
                searchResults = graph.album.searchEpisodes(albumId, trimmed, page = 1, pageSize = 30).items
            }
        }
    }

    fun toggleSubscribe() {
        if (subscribeBusy) return
        scope.launch {
            val creds = graph.accounts.primaryCredentials() ?: return@launch
            subscribeBusy = true
            val target = !(subscribed ?: false)
            runCatching {
                graph.library.setSubscribed(creds, albumId, target)
                subscribed = target
            }
            subscribeBusy = false
        }
    }

    fun primaryPlay(album: Album) {
        val rec = listenRecord
        if (rec != null) {
            val matched = episodes.firstOrNull { it.id == rec.trackId } ?: Track(
                id = rec.trackId,
                title = rec.trackTitle,
                artist = album.artist,
                albumTitle = album.title,
                albumId = album.id,
                durationSeconds = rec.durationMs / 1000.0,
                coverUrl = rec.coverUrl ?: album.coverUrl,
            )
            val queue = if (episodes.any { it.id == matched.id }) episodes else listOf(matched) + episodes
            if (onResumeEpisode != null) {
                onResumeEpisode(album, matched, queue, rec.positionMs)
            } else {
                onPlayEpisode(album, matched, queue)
            }
        } else {
            val first = episodes.firstOrNull() ?: return
            onPlayEpisode(album, first, episodes)
        }
    }

    LaunchedEffect(albumId) { loadAlbum(ascending) }
    LaunchedEffect(tab, reviewsNewest) {
        if (tab == SharedAlbumTab.Reviews) {
            runCatching { reviews = graph.album.reviews(albumId, page = 1, newest = reviewsNewest).items }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SharedDetailArtworkBackdrop(
            artworkUrl = detail?.album?.coverUrl,
            modifier = Modifier.fillMaxWidth().height(260.dp),
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = onBack,
                )
                Text(
                    text = detail?.album?.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            when {
                loading && detail == null -> SharedListSkeleton(
                    modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 12.dp),
                    rows = 6,
                )
                errorCode != null && detail == null -> Box(Modifier.padding(spec.pagePadding)) {
                    SharedRetryCard(
                        message = stringResource(listenErrorRes(errorCode)),
                        onRetry = { loadAlbum(ascending) },
                    )
                }
                else -> {
                    val loaded = detail ?: return@Column
                    val album = loaded.album

                    val headerPane: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = spec.pagePadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SharedArtworkImage(
                                url = album.coverUrl,
                                shape = RoundedCornerShape(18.dp),
                                fallbackIconSize = 40.dp,
                                modifier = Modifier.size(if (spec.isDualPane) 180.dp else 112.dp),
                            )
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (album.artist.isNotBlank()) {
                                Text(
                                    text = album.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.sharedQuietClickable(
                                        enabled = !album.anchorUid.isNullOrBlank(),
                                        onClick = { album.anchorUid?.takeIf { it.isNotBlank() }?.let(onOpenAnchor) },
                                    ),
                                )
                            }
                            if (album.trackCount > 0) {
                                Text(
                                    text = stringResource(Res.string.album_total, album.trackCount),
                                    style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (loaded.tags.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    loaded.tags.take(3).forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.softSurface,
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { primaryPlay(album) },
                                    enabled = episodes.isNotEmpty() || listenRecord != null,
                                ) {
                                    Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        stringResource(
                                            if (listenRecord != null) Res.string.album_continue_play else Res.string.album_play_all,
                                        ),
                                    )
                                }
                                if (subscribed != null) {
                                    OutlinedButton(
                                        enabled = !subscribeBusy,
                                        onClick = ::toggleSubscribe,
                                    ) {
                                        Icon(
                                            imageVector = if (subscribed == true) SharedIcons.Filled.Star else SharedIcons.Outlined.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            stringResource(
                                                if (subscribed == true) Res.string.album_subscribed else Res.string.album_subscribe,
                                            ),
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        ascending = !ascending
                                        loadAlbum(ascending)
                                    },
                                ) {
                                    Icon(SharedIcons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        stringResource(
                                            if (ascending) Res.string.album_order_short_asc else Res.string.album_order_short_desc,
                                        ),
                                    )
                                }
                                OutlinedButton(
                                    enabled = episodes.isNotEmpty(),
                                    onClick = {
                                        rangeExpr = "1-${episodes.size.coerceAtMost(20)}"
                                        showRangeDownloadDialog = true
                                    },
                                ) {
                                    Icon(SharedIcons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(Res.string.album_select_range))
                                }
                            }
                        }
                    }

                    val contentPane: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val albumTabs = listOf(
                                SharedAlbumTab.Introduction to stringResource(Res.string.album_tab_introduction),
                                SharedAlbumTab.Episodes to stringResource(Res.string.album_tab_episodes),
                                SharedAlbumTab.Reviews to stringResource(Res.string.album_tab_reviews),
                            )
                            SharedScrollingTabs(
                                labels = albumTabs.map { it.second },
                                selected = albumTabs.indexOfFirst { it.first == tab }.coerceAtLeast(1),
                                onSelect = { tab = albumTabs[it].first },
                            )

                            when (tab) {
                                SharedAlbumTab.Episodes -> {
                                    SharedSearchFieldRow(
                                        query = searchKeyword,
                                        onQueryChange = {
                                            searchKeyword = it
                                            if (it.isBlank()) searchResults = null
                                        },
                                        placeholder = stringResource(Res.string.album_search_hint),
                                        onSubmit = { searchInsideAlbum(searchKeyword) },
                                        onClear = { searchResults = null },
                                    )

                                    val shown = searchResults ?: episodes
                                    if (shown.isEmpty()) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = stringResource(Res.string.album_episodes_empty),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    } else {
                                        LazyColumn(contentPadding = PaddingValues(bottom = 112.dp)) {
                                            itemsIndexed(shown, key = { _, t -> t.id }) { idx, track ->
                                                val label = (track.orderNo ?: track.episode ?: (idx + 1)).toString()
                                                val dlState = downloadStateByTrack[track.id]
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Box(Modifier.weight(1f)) {
                                                        SharedEpisodeRow(
                                                            track = track,
                                                            indexLabel = label,
                                                            isCurrent = track.id == currentTrackId,
                                                            onClick = { onPlayEpisode(album, track, shown) },
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            scope.launch {
                                                                graph.downloads.enqueue(
                                                                    albumId = album.id,
                                                                    albumTitle = album.title,
                                                                    coverUrl = album.coverUrl,
                                                                    albumTotal = album.trackCount.coerceAtLeast(episodes.size),
                                                                    requests = listOf(DownloadRequest(track, confirmedSeconds = null)),
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier.size(34.dp),
                                                    ) {
                                                        val dlIcon = when (dlState) {
                                                            DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
                                                            DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
                                                            else -> SharedIcons.Outlined.Download
                                                        }
                                                        Icon(
                                                            imageVector = dlIcon,
                                                            contentDescription = stringResource(Res.string.player_download),
                                                            tint = if (dlState == DownloadState.Completed) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            if (searchResults == null && hasMorePages) {
                                                item {
                                                    Box(
                                                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (loadingMore) {
                                                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                                        } else {
                                                            TextButton(onClick = ::loadNextPage) {
                                                                Text(stringResource(Res.string.search_more))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                SharedAlbumTab.Introduction -> {
                                    val paragraphs = remember(introText) { cleanHtmlToParagraphs(introText) }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(bottom = 112.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (paragraphs.isEmpty()) {
                                            Text(
                                                text = stringResource(Res.string.album_intro_empty),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        } else {
                                            paragraphs.forEach { para ->
                                                Text(
                                                    text = para,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }

                                        val sim = similar
                                        if (sim != null && sim.anchorAlbums.isNotEmpty()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = stringResource(Res.string.album_more_from_anchor),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                items(sim.anchorAlbums, key = { it.id }) { item ->
                                                    SharedAlbumCard(
                                                        album = item,
                                                        onClick = { onOpenAlbum?.invoke(item.id) },
                                                        modifier = Modifier.width(128.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (sim != null && sim.recommendations.isNotEmpty()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = stringResource(Res.string.album_listeners_also),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                items(sim.recommendations, key = { it.id }) { item ->
                                                    SharedAlbumCard(
                                                        album = item,
                                                        onClick = { onOpenAlbum?.invoke(item.id) },
                                                        modifier = Modifier.width(128.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                SharedAlbumTab.Reviews -> {
                                    SharedSlidingSegments(
                                        labels = listOf(
                                            stringResource(Res.string.album_review_top),
                                            stringResource(Res.string.album_review_newest),
                                        ),
                                        selected = if (reviewsNewest) 1 else 0,
                                        onSelect = { reviewsNewest = it == 1 },
                                        modifier = Modifier.width(200.dp),
                                    )
                                    if (reviews.isEmpty()) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = stringResource(Res.string.album_reviews_empty),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    } else {
                                        LazyColumn(contentPadding = PaddingValues(bottom = 112.dp)) {
                                            items(reviews, key = { it.id }) { review ->
                                                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                                                    Text(
                                                        text = review.author,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = review.content,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                    )
                                                }
                                                SharedMediaHairlineDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (spec.isDualPane) {
                        SharedDualPaneContent(listPane = headerPane, detailPane = contentPane)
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
                                    url = album.coverUrl,
                                    shape = RoundedCornerShape(14.dp),
                                    fallbackIconSize = 32.dp,
                                    modifier = Modifier.size(88.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (album.artist.isNotBlank()) {
                                        Text(
                                            text = album.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.sharedQuietClickable(
                                                enabled = !album.anchorUid.isNullOrBlank(),
                                                onClick = { album.anchorUid?.takeIf { it.isNotBlank() }?.let(onOpenAnchor) },
                                            ),
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { primaryPlay(album) },
                                            enabled = episodes.isNotEmpty() || listenRecord != null,
                                        ) {
                                            Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                stringResource(
                                                    if (listenRecord != null) Res.string.album_continue_play else Res.string.album_play_all,
                                                ),
                                            )
                                        }
                                        if (subscribed != null) {
                                            SharedSettingsPillButton(
                                                label = stringResource(
                                                    if (subscribed == true) Res.string.album_subscribed else Res.string.album_subscribe,
                                                ),
                                                onClick = ::toggleSubscribe,
                                                enabled = !subscribeBusy,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                ascending = !ascending
                                                loadAlbum(ascending)
                                            },
                                        ) {
                                            Text(
                                                stringResource(
                                                    if (ascending) Res.string.album_order_short_asc else Res.string.album_order_short_desc,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                            Box(Modifier.weight(1f)) { contentPane() }
                        }
                    }

                    if (showRangeDownloadDialog) {
                        val pickedNumbers = remember(rangeExpr, episodes.size) {
                            parseEpisodeRangeExpr(rangeExpr, episodes.size)
                        }
                        XmAlertDialog(
                            onDismissRequest = { showRangeDownloadDialog = false },
                            title = { Text(stringResource(Res.string.album_range_title)) },
                            text = {
                                SharedXmTextField(
                                    value = rangeExpr,
                                    onValueChange = { rangeExpr = it },
                                    placeholder = stringResource(Res.string.album_range_hint),
                                    imeAction = ImeAction.Done,
                                    onImeAction = {
                                        if (pickedNumbers.isNotEmpty()) {
                                            val chosen = pickedNumbers.mapNotNull { episodes.getOrNull(it - 1) }
                                            scope.launch {
                                                graph.downloads.enqueue(
                                                    albumId = album.id,
                                                    albumTitle = album.title,
                                                    coverUrl = album.coverUrl,
                                                    albumTotal = album.trackCount.coerceAtLeast(episodes.size),
                                                    requests = chosen.map { DownloadRequest(it, confirmedSeconds = null) },
                                                )
                                            }
                                            showRangeDownloadDialog = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            },
                            confirmButton = {
                                Button(
                                    enabled = pickedNumbers.isNotEmpty(),
                                    onClick = {
                                        val chosen = pickedNumbers.mapNotNull { episodes.getOrNull(it - 1) }
                                        scope.launch {
                                            graph.downloads.enqueue(
                                                albumId = album.id,
                                                albumTitle = album.title,
                                                coverUrl = album.coverUrl,
                                                albumTotal = album.trackCount.coerceAtLeast(episodes.size),
                                                requests = chosen.map { DownloadRequest(it, confirmedSeconds = null) },
                                            )
                                        }
                                        showRangeDownloadDialog = false
                                    },
                                ) {
                                    Text(stringResource(Res.string.album_download_selected))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRangeDownloadDialog = false }) {
                                    Text(stringResource(Res.string.action_cancel))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
