@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.browse.AlbumState
import io.github.marckuku.listentime.browse.AlbumViewModel
import io.github.marckuku.listentime.browse.SubscriptionNotice
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.download.DownloadTask
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.download.DownloadRange
import io.github.marckuku.listentime.ui.components.rememberShowMessage
import io.github.marckuku.listentime.ui.components.*

/** The pages of an album, in the order of their tabs. */
private object AlbumTab {
    const val Episodes = 1
    const val Reviews = 2
}

private val AlbumTabs = listOf(R.string.album_tab_introduction, R.string.album_tab_episodes, R.string.album_tab_reviews)

/** The toolbar over the episodes, and the search field that takes its place. */
private val ToolbarHeight = 48.dp

/**
 * One album: a header that scrolls away over its blurred cover, then the tabs and their pages. The header comes back only
 * when its page is at the top, and the top bar stays clear until the header has gone.
 */
@Composable
internal fun AlbumScreen(
    viewModel: AlbumViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAnchor: (String?) -> Unit,
    onPlayEpisode: (AlbumDetail, Track) -> Unit,
    onPlaySaved: (albumId: String, trackId: String, positionMs: Long) -> Unit = { _, _, _ -> },
    playingTrackId: String? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.start() }
    val resources = LocalResources.current
    val showMessage = rememberShowMessage()
    val notice = state.subscriptionNotice
    LaunchedEffect(viewModel, notice) {
        val message = when (notice) {
            SubscriptionNotice.Subscribed -> R.string.album_subscribed
            SubscriptionNotice.Unsubscribed -> R.string.album_unsubscribed
            SubscriptionNotice.Failed -> R.string.library_action_failed
            null -> return@LaunchedEffect
        }
        showMessage(resources.getString(message))
        viewModel.clearSubscriptionNotice()
    }
    val prompt = rememberDownloadPrompt(viewModel.downloads)
    val tasks by viewModel.downloadTasks.collectAsStateWithLifecycle()
    val downloads = remember(tasks) { tasks.associateBy { it.trackId } }
    BackHandler(enabled = state.selecting) { viewModel.stopSelecting() }
    val pager = rememberPagerState { AlbumTabs.size }
    // The lists live here rather than in their pages, so each keeps its place while its tab is off screen or search is open.
    val introList = rememberLazyListState()
    val episodesList = rememberLazyListState()
    val reviewsList = rememberLazyListState()
    LaunchedEffect(pager.currentPage) { if (pager.currentPage == AlbumTab.Reviews) viewModel.ensureReviews() }
    val detail = state.detail
    if (detail == null) {
        if (state.headerLoading) {
            DetailPage(onBack, header = { AlbumHeroSkeleton() }) { ListSkeleton(Modifier.weight(1f)) }
        } else {
            DetailPage(onBack) { ErrorState(state.headerErrorCode.orEmpty(), viewModel::retryHeader) }
        }
    } else {
        val activeEpisode = remember(state.episodes, playingTrackId) {
            playingTrackId?.let { id -> state.episodes.firstOrNull { it.id == id } }
        }
        val savedRecord = state.savedRecord
        val hasHistory = savedRecord != null || activeEpisode != null
        val canPlay = activeEpisode != null || savedRecord != null || state.episodes.isNotEmpty() ||
            (state.episodesLoading && detail.album.trackCount > 0)
        val tabLabels = listOf(
            stringResource(R.string.album_tab_introduction),
            if (detail.album.trackCount > 0) "${stringResource(R.string.album_tab_episodes)} ${detail.album.trackCount}"
            else stringResource(R.string.album_tab_episodes),
            stringResource(R.string.album_tab_reviews),
        )
        DetailPage(
            onBack, detail.album.title,
            header = {
                AlbumHero(
                    detail = detail,
                    playingHere = hasHistory,
                    canPlay = canPlay,
                    onPlayAll = {
                        when {
                            activeEpisode != null -> onPlayEpisode(detail, activeEpisode)
                            savedRecord != null -> onPlaySaved(detail.album.id, savedRecord.trackId, savedRecord.positionMs)
                            else -> state.episodes.firstOrNull()?.let { onPlayEpisode(detail, it) }
                        }
                    },
                    subscription = state.subscription,
                    onToggleSubscribe = viewModel::toggleSubscription,
                    onOpenAnchor = { onOpenAnchor(detail.album.anchorUid) },
                )
            },
        ) {
            PagerTabs(pager, tabLabels, Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth())
            // Picking episodes belongs to the episode list; another tab, or back, ends it.
            LaunchedEffect(pager.currentPage) { if (pager.currentPage != AlbumTab.Episodes) viewModel.stopSelecting() }
            SettlingPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
                when (page) {
                    AlbumTab.Episodes -> EpisodesPage(
                        state, detail, viewModel, episodesList, downloads, prompt, playingTrackId,
                        onPlay = { onPlayEpisode(detail, it) },
                    )
                    AlbumTab.Reviews -> ReviewsPage(state, viewModel, reviewsList, onOpenAnchor)
                    else -> IntroductionPage(state, viewModel, onOpenAlbum, introList)
                }
            }
        }
    }
    if (state.replyTo != null) RepliesSheet(state, viewModel, onOpenAnchor)
    DownloadPromptHost(prompt)
}

/** An episode that can be picked for download: not in the download list, or failed there. */
private fun DownloadTask?.pickable(): Boolean = this == null || state == DownloadState.Failed

/** A page's list, filling the space under the tab row and kept to the content column on wide windows. */
@Composable
private fun ColumnScope.AlbumListPage(list: LazyListState, content: LazyListScope.() -> Unit) {
    // Overscroll would take the upward drag at the top before the header can come back, so the lists do without it.
    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize().softScrollEdges(list),
                list,
                contentPadding = PaddingValues(bottom = rememberBottomBarClearance()),
                content = content,
            )
        }
    }
}

@Composable
private fun IntroductionPage(state: AlbumState, viewModel: AlbumViewModel, onOpenAlbum: (String) -> Unit, list: LazyListState) {
    Column(Modifier.fillMaxSize()) {
        AlbumListPage(list) { introduction(state, viewModel, onOpenAlbum) }
    }
}

@Composable
private fun EpisodesPage(
    state: AlbumState,
    detail: AlbumDetail,
    viewModel: AlbumViewModel,
    list: LazyListState,
    downloads: Map<String, DownloadTask>,
    prompt: DownloadPrompt?,
    playingTrackId: String?,
    onPlay: (Track) -> Unit,
) {
    var pickingRange by rememberSaveable { mutableStateOf(false) }
    val total = detail.album.trackCount
    fun download(queued: () -> Unit = {}, tracks: suspend () -> List<Track>) {
        prompt?.request(detail.album, total, queued, tracks)
    }
    val pickable = state.episodes.filter { downloads[it.id].pickable() }.mapTo(HashSet()) { it.id }
    val allPicked = pickable.isNotEmpty() && state.selected.containsAll(pickable)
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The toolbar sits above the list rather than inside it. A field inside a list is scrolled into view when it takes
        // focus, which would pull the list back to its first row every time search opens.
        EpisodeToolbar(
            state, total, viewModel,
            selection = if (prompt == null) null else EpisodeSelection(
                allPicked = allPicked,
                canPickAll = pickable.isNotEmpty(),
                onPickAll = { viewModel.setSelected(if (allPicked) emptySet() else pickable) },
                onRange = { pickingRange = true },
                onDownload = {
                    val chosen = state.episodes.filter { it.id in state.selected }.sortedBy { it.officialPosition ?: Int.MAX_VALUE }
                    download(viewModel::stopSelecting) { chosen }
                },
            ),
        )
        if (searchResultsShown(state)) SearchResults(state, viewModel, playingTrackId, onPlay)
        else EpisodeList(state, viewModel, list, downloads, playingTrackId, onPlay, onDownload = if (prompt == null) null else { track -> download { listOf(track) } })
    }
    if (pickingRange) {
        RangeDialog(total, onDismiss = { pickingRange = false }) { numbers ->
            pickingRange = false
            download(viewModel::stopSelecting) { viewModel.downloads.episodesNumbered(detail, numbers) }
        }
    }
}

/** What the toolbar offers while episodes are being picked. */
private class EpisodeSelection(
    val allPicked: Boolean,
    val canPickAll: Boolean,
    val onPickAll: () -> Unit,
    val onRange: () -> Unit,
    val onDownload: () -> Unit,
)

@Composable
private fun ReviewsPage(state: AlbumState, viewModel: AlbumViewModel, list: LazyListState, onOpenAuthor: (String?) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        LoadMoreEffect(
            { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index }, { list.layoutInfo.totalItemsCount },
            state.reviewPage, state.reviewsLoading, state.newestReviews, onLoadMore = viewModel::loadMoreReviews,
        )
        AlbumListPage(list) { reviews(state, viewModel, onOpenAuthor) }
    }
}

private fun searchResultsShown(state: AlbumState): Boolean =
    state.searchOpen && (state.hitPage > 0 || state.hitsLoading || state.hitsErrorCode != null)

/**
 * The episodes loaded so far. The next page loads as the end comes into view. The list keeps its place while search
 * results take its space.
 */
@Composable
private fun ColumnScope.EpisodeList(
    state: AlbumState,
    viewModel: AlbumViewModel,
    list: LazyListState,
    downloads: Map<String, DownloadTask>,
    playingTrackId: String?,
    onPlay: (Track) -> Unit,
    onDownload: ((Track) -> Unit)?,
) {
    LoadMoreEffect(
        { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index }, { list.layoutInfo.totalItemsCount },
        state.episodePage, state.episodesLoading, state.ascending, onLoadMore = viewModel::loadMoreEpisodes,
    )
    AlbumListPage(list) {
        when {
            state.episodes.isEmpty() && state.episodesLoading -> item(key = "episodes-loading") { SkeletonRow() }
            state.episodes.isEmpty() && state.episodesErrorCode != null ->
                item(key = "episodes-error") { InlineError(state.episodesErrorCode.orEmpty(), viewModel::retryEpisodes) }
            state.episodes.isEmpty() -> item(key = "episodes-empty") { EmptyText(R.string.album_episodes_empty) }
            else -> {
                itemsIndexed(state.episodes, key = { _, it -> it.id }) { index, track ->
                    val task = downloads[track.id]
                    Column(Modifier.fillMaxWidth()) {
                        EpisodeRow(
                            track = track,
                            task = task,
                            playing = track.id == playingTrackId,
                            selecting = state.selecting,
                            selected = track.id in state.selected,
                            onClick = {
                                if (!state.selecting) onPlay(track)
                                else if (task.pickable()) viewModel.toggleSelected(track.id)
                            },
                            onLongClick = if (onDownload != null && !state.selecting && task.pickable()) ({ viewModel.startSelecting(track.id) }) else null,
                            onDownload = onDownload?.let { { it(track) } },
                            onPause = { viewModel.pauseDownload(track.id) },
                            onResume = { viewModel.resumeDownload(track.id) },
                        )
                        if (index < state.episodes.lastIndex) {
                            MediaHairlineDivider(startIndent = 60.dp)
                        }
                    }
                }
                item(key = "episodes-footer") {
                    PagingFooter(state.episodesLoading, state.episodesErrorCode != null, state.episodesHasMore, viewModel::retryEpisodes)
                }
            }
        }
    }
}

/** The search hits. A new search starts at its first hit; closing search returns to the episodes where they were. */
@Composable
private fun ColumnScope.SearchResults(state: AlbumState, viewModel: AlbumViewModel, playingTrackId: String?, onPlay: (Track) -> Unit) {
    val list = rememberLazyListState()
    LoadMoreEffect(
        { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index }, { list.layoutInfo.totalItemsCount },
        state.hitPage, state.hitsLoading, onLoadMore = viewModel::loadMoreHits,
    )
    AlbumListPage(list) {
        when {
            state.hits.isEmpty() && state.hitsLoading -> item(key = "hits-loading") { SkeletonRow() }
            state.hits.isEmpty() && state.hitsErrorCode != null ->
                item(key = "hits-error") { InlineError(state.hitsErrorCode.orEmpty(), viewModel::retryHits) }
            state.hits.isEmpty() -> item(key = "hits-empty") { EmptyText(R.string.search_empty) }
            else -> {
                itemsIndexed(state.hits, key = { _, it -> "hit-" + it.id }) { index, track ->
                    Column(Modifier.fillMaxWidth()) {
                        TrackRow(track, playing = track.id == playingTrackId, onClick = { onPlay(track) })
                        if (index < state.hits.lastIndex) {
                            MediaHairlineDivider(startIndent = TrackRowDividerIndent)
                        }
                    }
                }
                item(key = "hits-footer") {
                    PagingFooter(state.hitsLoading, state.hitsErrorCode != null, state.hitsHasMore, viewModel::retryHits)
                }
            }
        }
    }
}

private fun LazyListScope.introduction(state: AlbumState, viewModel: AlbumViewModel, onOpenAlbum: (String) -> Unit) {
    val tags = state.detail?.tags.orEmpty()
    if (tags.isNotEmpty()) {
        item(key = "album-tags") {
            AlbumTagsRow(tags, Modifier.padding(horizontal = XmLayout.PagePadding, vertical = 10.dp))
        }
    }
    val html = state.introduction
    when {
        html != null -> item(key = "introduction") {
            val blocks = remember(html) { introBlocks(html) }
            if (blocks.isEmpty()) EmptyText(R.string.album_intro_empty)
            else RichIntroduction(blocks, Modifier.padding(horizontal = XmLayout.PagePadding, vertical = 8.dp))
        }
        state.introductionErrorCode != null ->
            item(key = "introduction-error") { InlineError(state.introductionErrorCode.orEmpty(), viewModel::retryIntroduction) }
        else -> item(key = "introduction-loading") { SkeletonRow() }
    }
    state.similarErrorCode?.let { code -> item(key = "similar-error") { InlineError(code, viewModel::retrySimilar) } }
    val similar = state.similar ?: return
    if (similar.anchorAlbums.isNotEmpty()) {
        item(key = "anchor-albums-title") { SectionHeader(stringResource(R.string.album_more_from_anchor), Modifier.padding(top = 18.dp, bottom = 10.dp)) }
        item(key = "anchor-albums") { AlbumShelf(similar.anchorAlbums, onOpenAlbum) }
    }
    if (similar.recommendations.isNotEmpty()) {
        item(key = "recommend-title") { SectionHeader(stringResource(R.string.album_listeners_also), Modifier.padding(top = 20.dp, bottom = 10.dp)) }
        item(key = "recommend") { AlbumShelf(similar.recommendations, onOpenAlbum) }
    }
}

@Composable
private fun AlbumShelf(albums: List<Album>, onOpenAlbum: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = XmLayout.PagePadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(albums, key = { it.id }) { album -> AlbumCard(album, null) { onOpenAlbum(album.id) } }
    }
}

private fun LazyListScope.reviews(state: AlbumState, viewModel: AlbumViewModel, onOpenAuthor: (String?) -> Unit) {
    // Always the first item, empty until the score arrives. An item that appears above the first visible one is pushed out of view.
    item(key = "score") { state.score?.let { ScoreSummary(it) } }
    item(key = "review-sort") {
        ReviewSort(
            total = state.score?.commentCount ?: state.reviewTotal,
            newest = state.newestReviews,
            loading = state.reviewsLoading,
            onSelect = viewModel::setNewestReviews,
            onRefresh = viewModel::refreshReviews,
        )
    }
    when {
        state.reviewPage == 0 && state.reviewsErrorCode != null ->
            item(key = "reviews-error") { InlineError(state.reviewsErrorCode.orEmpty(), viewModel::retryReviews) }
        state.reviewPage == 0 -> item(key = "reviews-loading") { SkeletonRow() }
        state.reviews.isEmpty() -> item(key = "reviews-empty") { EmptyText(R.string.album_reviews_empty) }
        else -> itemsIndexed(state.reviews, key = { _, it -> it.id }) { index, review ->
            Column(Modifier.fillMaxWidth()) {
                ReviewRow(review, viewModel::openReplies, onOpenAuthor = { onOpenAuthor(it) })
                if (index < state.reviews.lastIndex) {
                    MediaHairlineDivider(startIndent = 64.dp)
                }
            }
        }
    }
    if (state.reviewPage > 0 && state.reviews.isNotEmpty()) {
        item(key = "reviews-footer") {
            PagingFooter(state.reviewsLoading, state.reviewsErrorCode != null, state.reviewsHasMore, viewModel::retryReviews)
        }
    }
}

private enum class ToolbarMode { Browse, Search, Select }

/**
 * The episode count and order, then icons to reverse the order, search, and pick episodes to download. Search and
 * picking each open in place of them, on the same strip.
 */
@Composable
private fun EpisodeToolbar(state: AlbumState, total: Int, viewModel: AlbumViewModel, selection: EpisodeSelection?) {
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val mode = when {
        state.selecting && selection != null -> ToolbarMode.Select
        state.searchOpen -> ToolbarMode.Search
        else -> ToolbarMode.Browse
    }
    AnimatedContent(
        targetState = mode,
        modifier = Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxWidth().background(MaterialTheme.colorScheme.surface),
        transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
        label = "episodeToolbar",
    ) { shown ->
        when (shown) {
            ToolbarMode.Search -> SearchRow(state.query, viewModel)
            ToolbarMode.Select -> if (selection != null) SelectionRow(state.selected.size, selection, viewModel::stopSelecting)
            ToolbarMode.Browse -> ToolbarRow(
                ascending = state.ascending,
                total = total,
                onOrder = { viewModel.selectOrder(!state.ascending) },
                onSearch = viewModel::openSearch,
                onSelect = if (selection != null) ({ viewModel.startSelecting() }) else null,
            )
        }
    }
}

@Composable
private fun ToolbarRow(ascending: Boolean, total: Int, onOrder: () -> Unit, onSearch: () -> Unit, onSelect: (() -> Unit)?) {
    val palette = rememberSettingsSplicedPalette()
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().height(ToolbarHeight).padding(start = XmLayout.PagePadding, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.album_total, total),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val sortTint = animateUiColor(if (ascending) scheme.onSurfaceVariant else scheme.primary, "albumSortTint")
        Row(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .clip(CircleShape)
                .background(palette.cardSurface)
                .quietClickable(role = Role.Button, onClick = onOrder)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                XmIcons.Outlined.Sort,
                contentDescription = stringResource(if (ascending) R.string.album_order_to_newest else R.string.album_order_to_oldest),
                modifier = Modifier.size(16.dp),
                tint = sortTint,
            )
            Text(
                stringResource(if (ascending) R.string.album_order_short_asc else R.string.album_order_short_desc),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.Medium,
                color = sortTint,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier.size(40.dp).clip(CircleShape).quietClickable(role = Role.Button, onClick = onSearch),
            contentAlignment = Alignment.Center,
        ) {
            Icon(XmIcons.Outlined.Search, stringResource(R.string.album_search_hint), Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
        }
        if (onSelect != null) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).quietClickable(role = Role.Button, onClick = onSelect),
                contentAlignment = Alignment.Center,
            ) {
                Icon(XmIcons.Outlined.Download, stringResource(R.string.album_select_download), Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
            }
        } else {
            Spacer(Modifier.width(10.dp))
        }
    }
}

/** While picking: close, how many are picked, pick by number, pick everything loaded, and download what is picked. */
@Composable
private fun SelectionRow(count: Int, selection: EpisodeSelection, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(ToolbarHeight).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(XmIcons.Outlined.Close, stringResource(R.string.action_cancel)) }
        Text(
            pluralStringResource(R.plurals.album_selected, count, count), Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall.tabular(), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = selection.onRange) { Icon(XmIcons.Outlined.FormatListNumbered, stringResource(R.string.album_select_range)) }
        IconButton(onClick = selection.onPickAll, enabled = selection.canPickAll) {
            Icon(
                XmIcons.Outlined.DoneAll,
                stringResource(if (selection.allPicked) R.string.album_select_none else R.string.history_select_all),
                tint = if (selection.allPicked) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        }
        FilledTonalIconButton(onClick = selection.onDownload, enabled = count > 0) {
            Icon(XmIcons.Outlined.Download, stringResource(R.string.album_download_selected))
        }
    }
}

/** Episode numbers typed as `1,3,5-8`; a malformed entry is reported under the field and nothing is read. */
@Composable
private fun RangeDialog(total: Int, onDismiss: () -> Unit, onConfirm: (List<Int>) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    fun submit() {
        val numbers = try {
            DownloadRange.parse(text)
        } catch (_: XmlyException) {
            null
        }
        if (numbers == null) invalid = true else onConfirm(numbers)
    }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(XmIcons.Outlined.FormatListNumbered, contentDescription = null) },
        title = { Text(stringResource(R.string.album_range_title)) },
        text = {
            io.github.marckuku.listentime.ui.components.XmTextField(
                text,
                {
                    text = it
                    invalid = false
                },
                placeholder = stringResource(R.string.album_range_hint),
                isError = invalid,
                supportingText = if (invalid) stringResource(R.string.download_error_range) else stringResource(R.string.album_total, total),
                imeAction = ImeAction.Done,
                onImeAction = { submit() },
            )
        },
        confirmButton = { TextButton(onClick = ::submit, enabled = text.isNotBlank()) { Text(stringResource(R.string.player_download)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun SearchRow(query: String, viewModel: AlbumViewModel) {
    Row(
        Modifier.fillMaxWidth().height(ToolbarHeight).padding(start = XmLayout.PagePadding, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SearchField(query, viewModel::setQuery, viewModel::submitSearch, Modifier.weight(1f))
        Spacer(Modifier.width(4.dp))
        TextButton(onClick = viewModel::closeSearch) { Text(stringResource(R.string.action_cancel)) }
    }
}

/** A filled pill with no outline, as the search bar on 发现 is: the query, a clear button, and the hint when empty. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onSubmit: () -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val colors = MaterialTheme.colorScheme
    val palette = rememberSettingsSplicedPalette()
    Row(
        modifier.height(42.dp).clip(CircleShape).background(palette.cardSurface).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(XmIcons.Outlined.Search, contentDescription = null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, fontSize = 15.sp),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(stringResource(R.string.album_search_hint), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                inner()
            },
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }, Modifier.size(44.dp)) {
                Icon(XmIcons.Outlined.Close, stringResource(R.string.search_clear), Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Number, title and details, then the episode's playing indicator and download state at the end.
 * While picking, a checkbox takes the state's place on episodes that can still be downloaded.
 */
@Composable
private fun EpisodeRow(
    track: Track,
    task: DownloadTask?,
    playing: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onDownload: (() -> Unit)?,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val scheme = MaterialTheme.colorScheme
    val indexColor = animateUiColor(if (playing) scheme.primary else scheme.onSurfaceVariant, "epIdxColor")
    val titleColor = animateUiColor(if (playing) scheme.primary else scheme.onSurface, "epTitleColor")
    Row(
        Modifier.fillMaxWidth()
            .quietClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
            .padding(start = XmLayout.PagePadding, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            track.officialPosition?.toString().orEmpty(),
            Modifier.width(36.dp),
            style = MaterialTheme.typography.labelLarge.tabular(),
            fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
            color = indexColor,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = titleColor,
                fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                track.durationSeconds.takeIf { it > 0 }?.let { formatDuration(it) },
                track.publishedAtMillis?.let { formatDate(it, locale) },
                track.playCount?.let { stringResource(R.string.rank_plays, formatCount(it)) },
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.labelMedium.tabular().copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        if (playing && !selecting) {
            PlayingBars(Modifier.padding(start = 6.dp, end = 4.dp).size(PlayingMarkSize))
        }
        when {
            selecting && task.pickable() -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Checkbox(checked = selected, onCheckedChange = null)
            }
            selecting -> Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { DownloadGlyph(task) }
            onDownload != null -> DownloadButton(task, onDownload, onPause, onResume)
            else -> Spacer(Modifier.width(12.dp))
        }
    }
}

@Composable
private fun ReviewSort(
    total: Int?,
    newest: Boolean,
    loading: Boolean,
    onSelect: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = XmLayout.PagePadding, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (total != null && total > 0) {
            Text(
                text = stringResource(R.string.album_review_all_count, total),
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        BrowsePillChip(stringResource(R.string.album_review_top), selected = !newest, onClick = { onSelect(false) }, role = Role.RadioButton)
        BrowsePillChip(stringResource(R.string.album_review_newest), selected = newest, onClick = { onSelect(true) }, role = Role.RadioButton)
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .quietClickable(enabled = !loading, role = Role.Button, onClick = onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                XmIcons.Outlined.Refresh,
                contentDescription = stringResource(R.string.comment_refresh),
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (loading) 0.45f else 1f),
            )
        }
    }
}

@Composable
private fun RepliesSheet(state: AlbumState, viewModel: AlbumViewModel, onOpenAuthor: (String?) -> Unit) {
    val root = state.replyTo ?: return
    val list = rememberLazyListState()
    val count = state.replyTotal ?: root.replyCount.takeIf { it > 0 }
    LaunchedEffect(state.oldestReplies) {
        if (list.firstVisibleItemIndex > 1) list.scrollToItem(1)
    }
    FloatingSheet(
        onDismiss = viewModel::closeReplies,
        contentPadding = PaddingValues(top = 16.dp, bottom = 18.dp),
        verticalSpacing = 8.dp,
    ) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.album_replies_title),
            modifier = Modifier.padding(horizontal = 18.dp),
            action = {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .quietClickable(enabled = !state.repliesLoading, role = Role.Button, onClick = viewModel::refreshReplies),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        XmIcons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.comment_refresh),
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (state.repliesLoading) 0.45f else 1f),
                    )
                }
            },
            onDismiss = dismiss,
        )
        LoadMoreEffect(
            { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index }, { list.layoutInfo.totalItemsCount },
            state.replyPage, state.repliesLoading, state.oldestReplies, onLoadMore = viewModel::loadMoreReplies,
        )
        val openAuthorAndClose: (String) -> Unit = { uid ->
            viewModel.closeReplies()
            onOpenAuthor(uid)
        }
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 560.dp).softPanelEdges(list),
            list,
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            item(key = "root-review") {
                ReviewRow(
                    review = root,
                    onReplies = null,
                    onOpenAuthor = openAuthorAndClose,
                    showPreviewAndReplyAction = false,
                )
            }
            item(key = "replies-header") {
                CommentThreadDividerHeader(
                    replyCount = count,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            BrowsePillChip(
                                label = stringResource(R.string.comment_sort_oldest),
                                selected = state.oldestReplies,
                                onClick = { viewModel.setOldestReplies(true) },
                                role = Role.RadioButton,
                            )
                            BrowsePillChip(
                                label = stringResource(R.string.comment_sort_newest),
                                selected = !state.oldestReplies,
                                onClick = { viewModel.setOldestReplies(false) },
                                role = Role.RadioButton,
                            )
                        }
                    },
                )
            }
            when {
                state.replyPage == 0 && state.repliesErrorCode != null ->
                    item(key = "replies-error") { InlineError(state.repliesErrorCode.orEmpty(), viewModel::retryReplies) }
                state.replyPage == 0 -> item(key = "replies-loading") { SkeletonRow() }
                state.replies.isEmpty() -> item(key = "replies-empty") { EmptyText(R.string.album_replies_empty) }
                else -> {
                    itemsIndexed(state.replies, key = { _, it -> it.id }) { index, reply ->
                        Column(Modifier.fillMaxWidth()) {
                            ReplyRow(
                                reply = reply,
                                rootUid = root.uid,
                                hotBadge = reply.id == root.preview?.id && state.replies.size > 1,
                                onOpenAuthor = openAuthorAndClose,
                            )
                            if (index < state.replies.lastIndex) {
                                MediaHairlineDivider(startIndent = XmLayout.PagePadding + 42.dp)
                            }
                        }
                    }
                    item(key = "replies-footer") {
                        PagingFooter(state.repliesLoading, state.repliesErrorCode != null, state.repliesHasMore, viewModel::retryReplies)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyText(text: Int) {
    Text(
        stringResource(text), Modifier.fillMaxWidth().padding(XmLayout.FormPadding),
        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
    )
}

@Composable
private fun SkeletonRow() {
    Box(Modifier.fillMaxWidth().padding(XmLayout.PagePadding).height(96.dp).skeleton())
}
