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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.AlbumReview
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.album_episodes_empty
import io.github.marckuku.listentime.shared.generated.resources.album_intro_empty
import io.github.marckuku.listentime.shared.generated.resources.album_order_short_asc
import io.github.marckuku.listentime.shared.generated.resources.album_order_short_desc
import io.github.marckuku.listentime.shared.generated.resources.album_play_all
import io.github.marckuku.listentime.shared.generated.resources.album_reviews_empty
import io.github.marckuku.listentime.shared.generated.resources.album_search_hint
import io.github.marckuku.listentime.shared.generated.resources.album_tab_episodes
import io.github.marckuku.listentime.shared.generated.resources.album_tab_introduction
import io.github.marckuku.listentime.shared.generated.resources.album_tab_reviews
import io.github.marckuku.listentime.shared.generated.resources.album_total
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class SharedAlbumTab { Introduction, Episodes, Reviews }

/**
 * Cross-platform Album Detail view: dual-pane (left header + right episodes/intro/reviews) on `≥840dp`
 * and single column on narrow windows.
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
) {
    val spec = LocalWindowSpec.current
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()

    var detail by remember(albumId) { mutableStateOf<AlbumDetail?>(null) }
    var introText by remember(albumId) { mutableStateOf("") }
    var episodes by remember(albumId) { mutableStateOf<List<Track>>(emptyList()) }
    var currentPage by remember(albumId) { mutableStateOf(1) }
    var hasMorePages by remember(albumId) { mutableStateOf(false) }
    var ascending by rememberSaveable(albumId) { mutableStateOf(true) }
    var reviews by remember(albumId) { mutableStateOf<List<AlbumReview>>(emptyList()) }
    var tab by rememberSaveable(albumId) { mutableStateOf(SharedAlbumTab.Episodes) }
    var searchKeyword by rememberSaveable(albumId) { mutableStateOf("") }
    var searchResults by remember(albumId) { mutableStateOf<List<Track>?>(null) }
    var loading by remember(albumId) { mutableStateOf(true) }
    var loadingMore by remember(albumId) { mutableStateOf(false) }
    var errorCode by remember(albumId) { mutableStateOf<String?>(null) }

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

    LaunchedEffect(albumId) { loadAlbum(ascending) }
    LaunchedEffect(tab) {
        if (tab == SharedAlbumTab.Reviews && reviews.isEmpty()) {
            runCatching { reviews = graph.album.reviews(albumId, page = 1).items }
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
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val first = episodes.firstOrNull() ?: return@Button
                                        onPlayEpisode(album, first, episodes)
                                    },
                                    enabled = episodes.isNotEmpty(),
                                ) {
                                    Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(Res.string.album_play_all))
                                }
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
                                                SharedEpisodeRow(
                                                    track = track,
                                                    indexLabel = label,
                                                    isCurrent = track.id == currentTrackId,
                                                    onClick = { onPlayEpisode(album, track, shown) },
                                                )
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
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(bottom = 112.dp),
                                    ) {
                                        Text(
                                            text = introText.ifBlank { stringResource(Res.string.album_intro_empty) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                SharedAlbumTab.Reviews -> {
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
                                            onClick = {
                                                val first = episodes.firstOrNull() ?: return@Button
                                                onPlayEpisode(album, first, episodes)
                                            },
                                            enabled = episodes.isNotEmpty(),
                                        ) {
                                            Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(Res.string.album_play_all))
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
                }
            }
        }
    }
}
