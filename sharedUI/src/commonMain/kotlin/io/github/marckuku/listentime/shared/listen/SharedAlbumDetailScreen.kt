package io.github.marckuku.listentime.shared.listen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.download.DownloadRequest
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.download.DownloadTask
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumDetail
import io.github.marckuku.listentime.core.model.AlbumReply
import io.github.marckuku.listentime.core.model.AlbumReview
import io.github.marckuku.listentime.core.model.AlbumScore
import io.github.marckuku.listentime.core.model.AlbumSimilar
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedTopChromeInsets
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
import io.github.marckuku.listentime.shared.generated.resources.album_order_to_newest
import io.github.marckuku.listentime.shared.generated.resources.album_order_to_oldest
import io.github.marckuku.listentime.shared.generated.resources.album_paid
import io.github.marckuku.listentime.shared.generated.resources.album_play_all
import io.github.marckuku.listentime.shared.generated.resources.album_range_hint
import io.github.marckuku.listentime.shared.generated.resources.album_range_title
import io.github.marckuku.listentime.shared.generated.resources.album_reviews_empty
import io.github.marckuku.listentime.shared.generated.resources.album_search_hint
import io.github.marckuku.listentime.shared.generated.resources.album_select_download
import io.github.marckuku.listentime.shared.generated.resources.album_select_none
import io.github.marckuku.listentime.shared.generated.resources.album_select_range
import io.github.marckuku.listentime.shared.generated.resources.album_selected
import io.github.marckuku.listentime.shared.generated.resources.album_status_finished
import io.github.marckuku.listentime.shared.generated.resources.album_status_ongoing
import io.github.marckuku.listentime.shared.generated.resources.album_subscribe
import io.github.marckuku.listentime.shared.generated.resources.album_subscribed
import io.github.marckuku.listentime.shared.generated.resources.album_tab_episodes
import io.github.marckuku.listentime.shared.generated.resources.album_tab_introduction
import io.github.marckuku.listentime.shared.generated.resources.album_tab_reviews
import io.github.marckuku.listentime.shared.generated.resources.album_total
import io.github.marckuku.listentime.shared.generated.resources.anchor_verified
import io.github.marckuku.listentime.shared.generated.resources.download_error_range
import io.github.marckuku.listentime.shared.generated.resources.episode_count
import io.github.marckuku.listentime.shared.generated.resources.history_select_all
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.rank_plays
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import io.github.marckuku.listentime.shared.ui.sharedXmTextFieldLabelTopOffset
import io.github.marckuku.listentime.shared.ui.sharedXmTextFieldSingleLineContainerHeight
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class SharedAlbumTab { Introduction, Episodes, Reviews }
private enum class SharedEpisodeToolbarMode { Browse, Search, Select }

private const val MaxEpisodeRangeNumber = 5_000
private const val MaxEpisodeRangeLength = 40_000

/** Strict range parser matching Android `DownloadRange.parse` (`1,3,5-8`), returning null on malformed input. */
private fun parseStrictEpisodeRange(text: String): List<Int>? {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length > MaxEpisodeRangeLength) return null
    val numbers = mutableSetOf<Int>()
    for (part in trimmed.split(',', '\uFF0C').map { it.trim() }) {
        val bounds = part.split('-').map { it.trim() }
        if (bounds.size !in 1..2) return null
        val first = parsePositiveEpisodeNumber(bounds.first()) ?: return null
        val last = if (bounds.size == 1) first else (parsePositiveEpisodeNumber(bounds[1]) ?: return null)
        if (first > last) return null
        for (n in first..last) numbers += n
    }
    return numbers.sorted().takeIf { it.isNotEmpty() }
}

private fun parsePositiveEpisodeNumber(token: String): Int? {
    if (token.isEmpty() || token.length > 9 || token.any { it !in '0'..'9' }) return null
    return token.toIntOrNull()?.takeIf { it in 1..MaxEpisodeRangeNumber }
}

private fun DownloadTask?.isPickableForDownload(): Boolean = this == null || state == DownloadState.Failed

/**
 * 1:1 Cross-platform Album Detail view aligned with Android `AlbumScreen` + `AlbumHeader` + `IntroHtml` + `ReviewViews`:
 * - Clean Hero header (cover shadow, title, anchor avatar + verified badge, full stats line, Play/Continue + Subscribe)
 * - Accurate `简介` / `节目 N` / `评价` tabs with independent scroll memory and smooth motionScheme transitions
 * - Rich HTML introduction (text + embedded images), top tags strip, anchor albums & recommendations carousels
 * - Three-mode in-place Episode toolbar (Browse: total/sort/search/select; Search: inline `SharedSearchFieldRow` + pagination;
 *   Select: multi-select + strict `1,3,5-8` range dialog + batch download) and full episode metadata/download states
 * - Reviews with `SharedScoreSummary` (score + 3 ratio bars), count + Top/Newest + Refresh, rich review rows, and
 *   Bilibili-style threaded replies sheet (`XmSideSheet` on desktop / `XmSheet` on compact).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val scope = rememberCoroutineScope()
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme

    val listenRecord by graph.listens.albumRecord(albumId).collectAsState(initial = null)
    val downloadTasks by graph.downloads.list.collectAsState()
    val downloadByTrack = remember(downloadTasks) { downloadTasks.associateBy { it.trackId } }

    var detail by remember(albumId) { mutableStateOf<AlbumDetail?>(null) }
    var headerLoading by remember(albumId) { mutableStateOf(true) }
    var headerErrorCode by remember(albumId) { mutableStateOf<String?>(null) }

    var introHtml by remember(albumId) { mutableStateOf<String?>(null) }
    var introErrorCode by remember(albumId) { mutableStateOf<String?>(null) }
    var similar by remember(albumId) { mutableStateOf<AlbumSimilar?>(null) }
    var subscribed by remember(albumId) { mutableStateOf<Boolean?>(null) }
    var subscribeBusy by remember(albumId) { mutableStateOf(false) }

    var episodes by remember(albumId) { mutableStateOf<List<Track>>(emptyList()) }
    var episodePage by remember(albumId) { mutableStateOf(0) }
    var episodesHasMore by remember(albumId) { mutableStateOf(false) }
    var episodesLoading by remember(albumId) { mutableStateOf(false) }
    var episodesErrorCode by remember(albumId) { mutableStateOf<String?>(null) }
    var ascending by rememberSaveable(albumId) { mutableStateOf(true) }

    var searchOpen by rememberSaveable(albumId) { mutableStateOf(false) }
    var searchKeyword by rememberSaveable(albumId) { mutableStateOf("") }
    var searchHits by remember(albumId) { mutableStateOf<List<Track>>(emptyList()) }
    var searchPage by remember(albumId) { mutableStateOf(0) }
    var searchHasMore by remember(albumId) { mutableStateOf(false) }
    var searchLoading by remember(albumId) { mutableStateOf(false) }
    var searchErrorCode by remember(albumId) { mutableStateOf<String?>(null) }

    var selecting by rememberSaveable(albumId) { mutableStateOf(false) }
    var selectedIds by remember(albumId) { mutableStateOf<Set<String>>(emptySet()) }
    var showRangeDialog by remember(albumId) { mutableStateOf(false) }

    var reviewScore by remember(albumId) { mutableStateOf<AlbumScore?>(null) }
    var reviewTotal by remember(albumId) { mutableStateOf<Int?>(null) }
    var reviews by remember(albumId) { mutableStateOf<List<AlbumReview>>(emptyList()) }
    var reviewPage by remember(albumId) { mutableStateOf(0) }
    var reviewsHasMore by remember(albumId) { mutableStateOf(false) }
    var reviewsLoading by remember(albumId) { mutableStateOf(false) }
    var reviewsErrorCode by remember(albumId) { mutableStateOf<String?>(null) }
    var reviewsNewest by rememberSaveable(albumId) { mutableStateOf(false) }

    var activeReplyRoot by remember(albumId) { mutableStateOf<AlbumReview?>(null) }
    var replies by remember(albumId) { mutableStateOf<List<AlbumReply>>(emptyList()) }
    var replyTotal by remember(albumId) { mutableStateOf<Int?>(null) }
    var replyPage by remember(albumId) { mutableStateOf(0) }
    var repliesHasMore by remember(albumId) { mutableStateOf(false) }
    var repliesLoading by remember(albumId) { mutableStateOf(false) }
    var repliesErrorCode by remember(albumId) { mutableStateOf<String?>(null) }

    var tab by rememberSaveable(albumId) { mutableStateOf(SharedAlbumTab.Introduction) }

    // Hoisted per-tab scroll states so switching tabs preserves scroll position.
    val introListState = rememberLazyListState()
    val episodesListState = rememberLazyListState()
    val reviewsListState = rememberLazyListState()

    fun loadIntroduction(loadedDetail: AlbumDetail) {
        scope.launch {
            introErrorCode = null
            try {
                val creds = graph.accounts.primaryCredentials()
                introHtml = graph.album.introduction(albumId, creds)
            } catch (e: XmlyException) {
                if (loadedDetail.album.intro.isNotBlank()) {
                    introHtml = loadedDetail.album.intro
                } else {
                    introErrorCode = e.code
                }
            } catch (_: Throwable) {
                if (loadedDetail.album.intro.isNotBlank()) {
                    introHtml = loadedDetail.album.intro
                } else {
                    introErrorCode = "network"
                }
            }
        }
    }

    fun loadEpisodes(orderAsc: Boolean, page: Int, append: Boolean) {
        val loadedDetail = detail ?: return
        if (episodesLoading) return
        scope.launch {
            episodesLoading = true
            episodesErrorCode = null
            try {
                val creds = graph.accounts.primaryCredentials()
                val res = graph.album.episodePage(
                    albumId = albumId,
                    page = page,
                    ascending = orderAsc,
                    recordDescending = loadedDetail.recordDescending,
                    credentials = creds,
                )
                episodes = if (append) (episodes + res.items).distinctBy { it.id } else res.items
                episodePage = res.page
                episodesHasMore = res.hasMore
            } catch (e: XmlyException) {
                episodesErrorCode = e.code
            } catch (_: Throwable) {
                episodesErrorCode = "network"
            } finally {
                episodesLoading = false
            }
        }
    }

    fun loadAlbum(orderAsc: Boolean) {
        scope.launch {
            headerLoading = detail == null
            headerErrorCode = null
            try {
                val creds = graph.accounts.primaryCredentials()
                val loadedDetail = detail ?: graph.album.detail(albumId)
                detail = loadedDetail
                headerLoading = false
                loadEpisodes(orderAsc = orderAsc, page = 1, append = false)
                if (introHtml == null) loadIntroduction(loadedDetail)
                if (similar == null) {
                    launch { runCatching { similar = graph.album.similar(albumId) } }
                }
                if (creds != null && subscribed == null) {
                    launch {
                        runCatching {
                            val firstPage = graph.library.subscriptionIdPage(creds, 1)
                            subscribed = albumId in firstPage.ids
                        }
                    }
                }
            } catch (e: XmlyException) {
                headerErrorCode = e.code
                headerLoading = false
            } catch (_: Throwable) {
                headerErrorCode = "network"
                headerLoading = false
            }
        }
    }

    fun runAlbumSearch(keyword: String, page: Int = 1, append: Boolean = false) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            searchHits = emptyList()
            searchPage = 0
            searchHasMore = false
            searchErrorCode = null
            return
        }
        if (searchLoading) return
        scope.launch {
            searchLoading = true
            searchErrorCode = null
            try {
                val res = graph.album.searchEpisodes(albumId, trimmed, page = page, pageSize = 20)
                searchHits = if (append) (searchHits + res.items).distinctBy { it.id } else res.items
                searchPage = res.page
                searchHasMore = res.hasMore
            } catch (e: XmlyException) {
                searchErrorCode = e.code
            } catch (_: Throwable) {
                searchErrorCode = "network"
            } finally {
                searchLoading = false
            }
        }
    }

    fun loadReviews(newest: Boolean, page: Int = 1, append: Boolean = false) {
        if (reviewsLoading) return
        scope.launch {
            reviewsLoading = true
            reviewsErrorCode = null
            try {
                val res = graph.album.reviews(albumId, page = page, newest = newest)
                if (page == 1) reviewScore = res.score
                if (res.total != null) reviewTotal = res.total
                reviews = if (append) (reviews + res.items).distinctBy { it.id } else res.items
                reviewPage = res.page
                reviewsHasMore = res.hasMore
            } catch (e: XmlyException) {
                reviewsErrorCode = e.code
            } catch (_: Throwable) {
                reviewsErrorCode = "network"
            } finally {
                reviewsLoading = false
            }
        }
    }

    fun loadReplies(root: AlbumReview, page: Int = 1, append: Boolean = false) {
        if (repliesLoading) return
        scope.launch {
            repliesLoading = true
            repliesErrorCode = null
            try {
                val res = graph.album.replies(albumId, root.id, page = page)
                if (res.total != null) replyTotal = res.total
                replies = if (append) (replies + res.items).distinctBy { it.id } else res.items
                replyPage = res.page
                repliesHasMore = res.hasMore
            } catch (e: XmlyException) {
                repliesErrorCode = e.code
            } catch (_: Throwable) {
                repliesErrorCode = "network"
            } finally {
                repliesLoading = false
            }
        }
    }

    fun openReplies(root: AlbumReview) {
        activeReplyRoot = root
        replies = emptyList()
        replyTotal = root.replyCount.takeIf { it > 0 }
        replyPage = 0
        repliesHasMore = false
        repliesErrorCode = null
        loadReplies(root, page = 1, append = false)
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

    fun enqueueTracks(album: Album, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        scope.launch {
            graph.downloads.enqueue(
                albumId = album.id,
                albumTitle = album.title,
                coverUrl = album.coverUrl,
                albumTotal = album.trackCount.coerceAtLeast(episodes.size),
                requests = tracks.map { DownloadRequest(it, confirmedSeconds = null) },
            )
        }
    }

    fun enqueueRangeNumbers(loadedDetail: AlbumDetail, numbers: List<Int>) {
        scope.launch {
            val byPosition = mutableMapOf<Int, Track>()
            episodes.forEachIndexed { idx, track ->
                val pos = track.officialPosition ?: track.orderNo ?: track.episode ?: (idx + 1)
                if (pos !in byPosition) byPosition[pos] = track
            }
            val missing = numbers.filter { it !in byPosition }
            if (missing.isNotEmpty()) {
                val creds = graph.accounts.primaryCredentials()
                val pagesNeeded = missing.map { ((it - 1) / 200) + 1 }.distinct().sorted()
                for (pg in pagesNeeded) {
                    runCatching {
                        val fetched = graph.album.episodePage(
                            albumId = albumId,
                            page = pg,
                            ascending = true,
                            recordDescending = loadedDetail.recordDescending,
                            credentials = creds,
                        )
                        fetched.items.forEachIndexed { idx, track ->
                            val pos = track.officialPosition ?: track.orderNo ?: track.episode ?: ((pg - 1) * 200 + idx + 1)
                            if (pos !in byPosition) byPosition[pos] = track
                        }
                    }
                }
            }
            val chosen = numbers.mapNotNull { byPosition[it] }
            if (chosen.isNotEmpty()) {
                enqueueTracks(loadedDetail.album, chosen)
            }
        }
    }

    fun primaryPlay(album: Album) {
        val active = currentTrackId?.let { id -> episodes.firstOrNull { it.id == id } }
        val rec = listenRecord
        when {
            active != null -> onPlayEpisode(album, active, episodes)
            rec != null -> {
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
            }
            else -> episodes.firstOrNull()?.let { onPlayEpisode(album, it, episodes) }
        }
    }

    LaunchedEffect(albumId) { loadAlbum(ascending) }
    LaunchedEffect(tab) {
        if (tab != SharedAlbumTab.Episodes) {
            selecting = false
            selectedIds = emptySet()
        }
        if (tab == SharedAlbumTab.Reviews && reviewPage == 0 && !reviewsLoading) {
            loadReviews(newest = reviewsNewest, page = 1, append = false)
        }
    }

    val topChrome = LocalSharedTopChromeInsets.current
    Box(modifier = modifier.fillMaxSize()) {
        SharedDetailArtworkBackdrop(
            artworkUrl = detail?.album?.coverUrl,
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
                    onClick = {
                        if (selecting) {
                            selecting = false
                            selectedIds = emptySet()
                        } else if (searchOpen) {
                            searchOpen = false
                            searchKeyword = ""
                            searchHits = emptyList()
                            searchPage = 0
                            searchErrorCode = null
                        } else {
                            onBack()
                        }
                    },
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
                headerLoading && detail == null -> SharedListSkeleton(
                    modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 12.dp),
                    rows = 6,
                )
                headerErrorCode != null && detail == null -> Box(Modifier.padding(spec.pagePadding)) {
                    SharedRetryCard(
                        message = stringResource(listenErrorRes(headerErrorCode)),
                        onRetry = { loadAlbum(ascending) },
                    )
                }
                else -> {
                    val loaded = detail ?: return@Column
                    val album = loaded.album
                    val totalEpisodes = album.trackCount.coerceAtLeast(episodes.size)
                    val hasHistory = listenRecord != null || episodes.any { it.id == currentTrackId }
                    val canPlay = hasHistory || episodes.isNotEmpty()
                    val statsText = buildAlbumStatsLine(loaded)

                    val headerPane: @Composable () -> Unit = {
                        val coverShape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .xmVerticalScroll(rememberScrollState())
                                .padding(horizontal = spec.pagePadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SharedArtworkImage(
                                url = album.coverUrl,
                                shape = coverShape,
                                fallbackIconSize = 40.dp,
                                modifier = Modifier
                                    .size(180.dp)
                                    .xmShadow(XmShadowLevel.Hero, coverShape),
                            )
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 27.sp),
                                fontWeight = FontWeight.SemiBold,
                            )
                            SharedAlbumAnchorLine(
                                name = album.artist,
                                avatarUrl = album.anchorAvatarUrl,
                                verified = loaded.anchorVerified,
                                onOpen = album.anchorUid?.takeIf { it.isNotBlank() }?.let { uid -> { onOpenAnchor(uid) } },
                            )
                            if (statsText.isNotEmpty()) {
                                Text(
                                    text = statsText,
                                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SharedAlbumHeroActions(
                                playingHere = hasHistory,
                                canPlay = canPlay,
                                onPlayAll = { primaryPlay(album) },
                                subscribed = subscribed,
                                subscribeBusy = subscribeBusy,
                                onToggleSubscribe = ::toggleSubscribe,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }

                    val contentPane: @Composable () -> Unit = {
                        val albumTabs = listOf(
                            SharedAlbumTab.Introduction to stringResource(Res.string.album_tab_introduction),
                            SharedAlbumTab.Episodes to if (album.trackCount > 0) {
                                "${stringResource(Res.string.album_tab_episodes)} ${album.trackCount}"
                            } else {
                                stringResource(Res.string.album_tab_episodes)
                            },
                            SharedAlbumTab.Reviews to stringResource(Res.string.album_tab_reviews),
                        )

                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                        ) {
                            SharedScrollingTabs(
                                labels = albumTabs.map { it.second },
                                selected = albumTabs.indexOfFirst { it.first == tab }.coerceAtLeast(0),
                                onSelect = { tab = albumTabs[it].first },
                            )

                            AnimatedContent(
                                targetState = tab,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                transitionSpec = {
                                    if (animated) {
                                        fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                                    } else {
                                        fadeIn(snap()) togetherWith fadeOut(snap())
                                    }
                                },
                                label = "sharedAlbumTabContent",
                            ) { activeTab ->
                                when (activeTab) {
                                    SharedAlbumTab.Introduction -> {
                                        val blocks = remember(introHtml) { introHtml?.let(::parseSharedIntroBlocks).orEmpty() }
                                        LazyColumn(
                                            state = introListState,
                                            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(introListState, bottomPadding = 96.dp),
                                            contentPadding = PaddingValues(top = 10.dp, end = 10.dp, bottom = 112.dp),
                                        ) {
                                            if (loaded.tags.isNotEmpty()) {
                                                item(key = "album-tags") {
                                                    SharedAlbumTagsRow(
                                                        tags = loaded.tags,
                                                        modifier = Modifier.padding(bottom = 12.dp),
                                                    )
                                                }
                                            }
                                            when {
                                                introHtml != null -> item(key = "intro-body") {
                                                    if (blocks.isEmpty()) {
                                                        Text(
                                                            text = stringResource(Res.string.album_intro_empty),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            textAlign = TextAlign.Center,
                                                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                                                        )
                                                    } else {
                                                        SharedRichIntroduction(blocks = blocks)
                                                    }
                                                }
                                                introErrorCode != null -> item(key = "intro-error") {
                                                    SharedRetryCard(
                                                        message = stringResource(listenErrorRes(introErrorCode)),
                                                        onRetry = { loadIntroduction(loaded) },
                                                    )
                                                }
                                                else -> item(key = "intro-loading") {
                                                    SharedListSkeleton(rows = 4)
                                                }
                                            }
                                            val sim = similar
                                            if (sim != null && sim.anchorAlbums.isNotEmpty()) {
                                                item(key = "anchor-albums-head") {
                                                    Text(
                                                        text = stringResource(Res.string.album_more_from_anchor),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(top = 20.dp, bottom = 10.dp),
                                                    )
                                                }
                                                item(key = "anchor-albums") {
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
                                            }
                                            if (sim != null && sim.recommendations.isNotEmpty()) {
                                                item(key = "recommend-head") {
                                                    Text(
                                                        text = stringResource(Res.string.album_listeners_also),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
                                                    )
                                                }
                                                item(key = "recommend-albums") {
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
                                    }

                                    SharedAlbumTab.Episodes -> {
                                        val pickableIds = remember(episodes, downloadByTrack) {
                                            episodes.filter { downloadByTrack[it.id].isPickableForDownload() }
                                                .mapTo(HashSet()) { it.id }
                                        }
                                        val allPicked = pickableIds.isNotEmpty() && selectedIds.containsAll(pickableIds)
                                        val showSearchResults = searchOpen && (searchPage > 0 || searchLoading || searchErrorCode != null)

                                        Column(Modifier.fillMaxSize()) {
                                            SharedEpisodeToolbar(
                                                mode = when {
                                                    selecting -> SharedEpisodeToolbarMode.Select
                                                    searchOpen -> SharedEpisodeToolbarMode.Search
                                                    else -> SharedEpisodeToolbarMode.Browse
                                                },
                                                total = totalEpisodes,
                                                ascending = ascending,
                                                searchKeyword = searchKeyword,
                                                selectedCount = selectedIds.size,
                                                allPicked = allPicked,
                                                canPickAll = pickableIds.isNotEmpty(),
                                                onToggleOrder = {
                                                    ascending = !ascending
                                                    loadEpisodes(orderAsc = ascending, page = 1, append = false)
                                                },
                                                onOpenSearch = { searchOpen = true },
                                                onQueryChange = { q ->
                                                    searchKeyword = q
                                                    if (q.isBlank()) {
                                                        searchHits = emptyList()
                                                        searchPage = 0
                                                        searchHasMore = false
                                                        searchErrorCode = null
                                                    }
                                                },
                                                onSubmitSearch = { runAlbumSearch(searchKeyword, page = 1, append = false) },
                                                onClearSearch = {
                                                    searchHits = emptyList()
                                                    searchPage = 0
                                                    searchHasMore = false
                                                    searchErrorCode = null
                                                },
                                                onCloseSearch = {
                                                    searchOpen = false
                                                    searchKeyword = ""
                                                    searchHits = emptyList()
                                                    searchPage = 0
                                                    searchHasMore = false
                                                    searchErrorCode = null
                                                },
                                                onStartSelect = {
                                                    selecting = true
                                                    selectedIds = emptySet()
                                                },
                                                onCloseSelect = {
                                                    selecting = false
                                                    selectedIds = emptySet()
                                                },
                                                onOpenRange = { showRangeDialog = true },
                                                onTogglePickAll = {
                                                    selectedIds = if (allPicked) emptySet() else pickableIds
                                                },
                                                onDownloadSelected = {
                                                    val chosen = episodes
                                                        .filter { it.id in selectedIds }
                                                        .sortedBy { it.officialPosition ?: it.orderNo ?: it.episode ?: Int.MAX_VALUE }
                                                    enqueueTracks(album, chosen)
                                                    selecting = false
                                                    selectedIds = emptySet()
                                                },
                                            )

                                            if (showSearchResults) {
                                                val searchListState = rememberLazyListState()
                                                val loadMoreHits by remember(searchHasMore, searchLoading, searchPage) {
                                                    derivedStateOf {
                                                        if (!searchHasMore || searchLoading || searchPage <= 0) return@derivedStateOf false
                                                        val totalItems = searchListState.layoutInfo.totalItemsCount
                                                        val last = searchListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                                                        totalItems > 0 && last >= totalItems - 4
                                                    }
                                                }
                                                LaunchedEffect(loadMoreHits) {
                                                    if (loadMoreHits) runAlbumSearch(searchKeyword, page = searchPage + 1, append = true)
                                                }

                                                LazyColumn(
                                                    state = searchListState,
                                                    modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(searchListState, bottomPadding = 96.dp),
                                                    contentPadding = PaddingValues(bottom = 112.dp),
                                                ) {
                                                    when {
                                                        searchHits.isEmpty() && searchLoading -> item(key = "hits-loading") {
                                                            SharedListSkeleton(rows = 5)
                                                        }
                                                        searchHits.isEmpty() && searchErrorCode != null -> item(key = "hits-error") {
                                                            SharedRetryCard(
                                                                message = stringResource(listenErrorRes(searchErrorCode)),
                                                                onRetry = { runAlbumSearch(searchKeyword, page = 1, append = false) },
                                                            )
                                                        }
                                                        searchHits.isEmpty() -> item(key = "hits-empty") {
                                                            Text(
                                                                text = stringResource(Res.string.search_empty),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                textAlign = TextAlign.Center,
                                                                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                                            )
                                                        }
                                                        else -> {
                                                            itemsIndexed(searchHits, key = { _, t -> "hit:${t.id}" }) { idx, track ->
                                                                val task = downloadByTrack[track.id]
                                                                SharedAlbumEpisodeRow(
                                                                    track = track,
                                                                    fallbackIndex = idx + 1,
                                                                    task = task,
                                                                    playing = track.id == currentTrackId,
                                                                    selecting = false,
                                                                    selected = false,
                                                                    onClick = { onPlayEpisode(album, track, searchHits) },
                                                                    onDownload = { enqueueTracks(album, listOf(track)) },
                                                                    onPause = { scope.launch { graph.downloads.pause(track.id) } },
                                                                    onResume = { scope.launch { graph.downloads.resume(track.id) } },
                                                                )
                                                                if (idx < searchHits.lastIndex) {
                                                                    SharedMediaHairlineDivider(startIndent = 44.dp)
                                                                }
                                                            }
                                                            if (searchHasMore || searchLoading) {
                                                                item(key = "hits-footer") {
                                                                    SharedPagingFooter(
                                                                        loading = searchLoading,
                                                                        onLoadMore = {
                                                                            runAlbumSearch(searchKeyword, page = searchPage + 1, append = true)
                                                                        },
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                val loadMoreEpisodes by remember(episodesHasMore, episodesLoading, episodePage) {
                                                    derivedStateOf {
                                                        if (!episodesHasMore || episodesLoading || episodePage <= 0) return@derivedStateOf false
                                                        val totalItems = episodesListState.layoutInfo.totalItemsCount
                                                        val last = episodesListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                                                        totalItems > 0 && last >= totalItems - 6
                                                    }
                                                }
                                                LaunchedEffect(loadMoreEpisodes) {
                                                    if (loadMoreEpisodes) {
                                                        loadEpisodes(orderAsc = ascending, page = episodePage + 1, append = true)
                                                    }
                                                }

                                                LazyColumn(
                                                    state = episodesListState,
                                                    modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(episodesListState, bottomPadding = 96.dp),
                                                    contentPadding = PaddingValues(bottom = 112.dp),
                                                ) {
                                                    when {
                                                        episodes.isEmpty() && episodesLoading -> item(key = "ep-loading") {
                                                            SharedListSkeleton(rows = 6)
                                                        }
                                                        episodes.isEmpty() && episodesErrorCode != null -> item(key = "ep-error") {
                                                            SharedRetryCard(
                                                                message = stringResource(listenErrorRes(episodesErrorCode)),
                                                                onRetry = { loadEpisodes(orderAsc = ascending, page = 1, append = false) },
                                                            )
                                                        }
                                                        episodes.isEmpty() -> item(key = "ep-empty") {
                                                            Text(
                                                                text = stringResource(Res.string.album_episodes_empty),
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                textAlign = TextAlign.Center,
                                                                modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                                            )
                                                        }
                                                        else -> {
                                                            itemsIndexed(episodes, key = { _, t -> t.id }) { idx, track ->
                                                                val task = downloadByTrack[track.id]
                                                                SharedAlbumEpisodeRow(
                                                                    track = track,
                                                                    fallbackIndex = idx + 1,
                                                                    task = task,
                                                                    playing = track.id == currentTrackId,
                                                                    selecting = selecting,
                                                                    selected = track.id in selectedIds,
                                                                    onClick = {
                                                                        if (!selecting) {
                                                                            onPlayEpisode(album, track, episodes)
                                                                        } else if (task.isPickableForDownload()) {
                                                                            selectedIds = if (track.id in selectedIds) {
                                                                                selectedIds - track.id
                                                                            } else {
                                                                                selectedIds + track.id
                                                                            }
                                                                        }
                                                                    },
                                                                    onDownload = { enqueueTracks(album, listOf(track)) },
                                                                    onPause = { scope.launch { graph.downloads.pause(track.id) } },
                                                                    onResume = { scope.launch { graph.downloads.resume(track.id) } },
                                                                )
                                                                if (idx < episodes.lastIndex) {
                                                                    SharedMediaHairlineDivider(startIndent = 44.dp)
                                                                }
                                                            }
                                                            if (episodesHasMore || episodesLoading) {
                                                                item(key = "ep-footer") {
                                                                    SharedPagingFooter(
                                                                        loading = episodesLoading,
                                                                        onLoadMore = {
                                                                            loadEpisodes(orderAsc = ascending, page = episodePage + 1, append = true)
                                                                        },
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    SharedAlbumTab.Reviews -> {
                                        val loadMoreReviews by remember(reviewsHasMore, reviewsLoading, reviewPage) {
                                            derivedStateOf {
                                                if (!reviewsHasMore || reviewsLoading || reviewPage <= 0) return@derivedStateOf false
                                                val totalItems = reviewsListState.layoutInfo.totalItemsCount
                                                val last = reviewsListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                                                totalItems > 0 && last >= totalItems - 4
                                            }
                                        }
                                        LaunchedEffect(loadMoreReviews) {
                                            if (loadMoreReviews) {
                                                loadReviews(newest = reviewsNewest, page = reviewPage + 1, append = true)
                                            }
                                        }

                                        LazyColumn(
                                            state = reviewsListState,
                                            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(reviewsListState, bottomPadding = 96.dp),
                                            contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                                        ) {
                                            item(key = "score-summary") {
                                                reviewScore?.let { SharedScoreSummary(it) }
                                            }
                                            item(key = "review-sort") {
                                                SharedReviewSortBar(
                                                    total = reviewScore?.commentCount ?: reviewTotal,
                                                    newest = reviewsNewest,
                                                    loading = reviewsLoading,
                                                    onSelect = { newest ->
                                                        if (reviewsNewest != newest) {
                                                            reviewsNewest = newest
                                                            loadReviews(newest = newest, page = 1, append = false)
                                                        }
                                                    },
                                                    onRefresh = {
                                                        loadReviews(newest = reviewsNewest, page = 1, append = false)
                                                    },
                                                )
                                            }
                                            when {
                                                reviewPage == 0 && reviewsErrorCode != null -> item(key = "rev-error") {
                                                    SharedRetryCard(
                                                        message = stringResource(listenErrorRes(reviewsErrorCode)),
                                                        onRetry = { loadReviews(newest = reviewsNewest, page = 1, append = false) },
                                                    )
                                                }
                                                reviewPage == 0 && reviewsLoading -> item(key = "rev-loading") {
                                                    SharedListSkeleton(rows = 5)
                                                }
                                                reviews.isEmpty() -> item(key = "rev-empty") {
                                                    Text(
                                                        text = stringResource(Res.string.album_reviews_empty),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                                    )
                                                }
                                                else -> {
                                                    itemsIndexed(reviews, key = { _, it -> it.id }) { idx, review ->
                                                        SharedReviewRow(
                                                            review = review,
                                                            onReplies = ::openReplies,
                                                            onOpenAuthor = onOpenAnchor,
                                                        )
                                                        if (idx < reviews.lastIndex) {
                                                            SharedMediaHairlineDivider(startIndent = 48.dp)
                                                        }
                                                    }
                                                    if (reviewsHasMore || reviewsLoading) {
                                                        item(key = "rev-footer") {
                                                            SharedPagingFooter(
                                                                loading = reviewsLoading,
                                                                onLoadMore = {
                                                                    loadReviews(newest = reviewsNewest, page = reviewPage + 1, append = true)
                                                                },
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
                    }

                    if (spec.isDualPane) {
                        SharedDualPaneContent(listPane = headerPane, detailPane = contentPane)
                    } else {
                        val compactShape = RoundedCornerShape(14.dp)
                        Column(Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spec.pagePadding, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SharedArtworkImage(
                                        url = album.coverUrl,
                                        shape = compactShape,
                                        fallbackIconSize = 32.dp,
                                        modifier = Modifier
                                            .size(110.dp)
                                            .xmShadow(XmShadowLevel.Hero, compactShape),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = album.title,
                                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 25.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        SharedAlbumAnchorLine(
                                            name = album.artist,
                                            avatarUrl = album.anchorAvatarUrl,
                                            verified = loaded.anchorVerified,
                                            onOpen = album.anchorUid?.takeIf { it.isNotBlank() }?.let { uid -> { onOpenAnchor(uid) } },
                                        )
                                        if (statsText.isNotEmpty()) {
                                            Text(
                                                text = statsText,
                                                style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                SharedAlbumHeroActions(
                                    playingHere = hasHistory,
                                    canPlay = canPlay,
                                    onPlayAll = { primaryPlay(album) },
                                    subscribed = subscribed,
                                    subscribeBusy = subscribeBusy,
                                    onToggleSubscribe = ::toggleSubscribe,
                                )
                            }
                            Box(Modifier.weight(1f)) { contentPane() }
                        }
                    }

                    if (showRangeDialog) {
                        SharedEpisodeRangeDialog(
                            total = totalEpisodes,
                            onDismiss = { showRangeDialog = false },
                            onConfirm = { numbers ->
                                showRangeDialog = false
                                selecting = false
                                selectedIds = emptySet()
                                enqueueRangeNumbers(loaded, numbers)
                            },
                        )
                    }

                    activeReplyRoot?.let { root ->
                        SharedRepliesSheet(
                            root = root,
                            replies = replies,
                            total = replyTotal,
                            loading = repliesLoading,
                            hasMore = repliesHasMore,
                            errorCode = repliesErrorCode,
                            onDismiss = { activeReplyRoot = null },
                            onRefresh = { loadReplies(root, page = 1, append = false) },
                            onLoadMore = { loadReplies(root, page = replyPage + 1, append = true) },
                            onRetry = { loadReplies(root, page = (replyPage + 1).coerceAtLeast(1), append = replyPage > 0) },
                            onOpenAuthor = onOpenAnchor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun buildAlbumStatsLine(detail: AlbumDetail): String {
    val count = detail.album.trackCount
    return listOfNotNull(
        detail.stats.playCount?.takeIf { it > 0L }?.let { stringResource(Res.string.rank_plays, formatSharedCount(it)) },
        if (count > 0) pluralStringResource(Res.plurals.episode_count, count, count) else null,
        stringResource(if (detail.stats.finished) Res.string.album_status_finished else Res.string.album_status_ongoing),
        if (detail.paid) stringResource(Res.string.album_paid) else null,
    ).joinToString(" · ")
}

@Composable
private fun SharedAlbumAnchorLine(
    name: String,
    avatarUrl: String?,
    verified: Boolean,
    onOpen: (() -> Unit)?,
) {
    if (name.isBlank()) return
    val clickModifier = if (onOpen != null) {
        Modifier.sharedQuietClickable(role = Role.Button, onClick = onOpen)
    } else {
        Modifier
    }
    Row(
        modifier = clickModifier.height(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SharedAvatar(
            url = avatarUrl,
            fallbackIconSize = 12.dp,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (verified) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = SharedIcons.Filled.Verified,
                contentDescription = stringResource(Res.string.anchor_verified),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** Balanced M3E hero primary actions matching Android `AlbumHeroActions` (`Play all / Continue` + `Subscribe`). */
@Composable
private fun SharedAlbumHeroActions(
    playingHere: Boolean,
    canPlay: Boolean,
    onPlayAll: () -> Unit,
    subscribed: Boolean?,
    subscribeBusy: Boolean,
    onToggleSubscribe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val showSubscribe = subscribed != null
    val playBg = animateSharedColor(
        if (canPlay) scheme.primary else scheme.onSurface.copy(alpha = 0.12f),
        "sharedAlbumPlayBg",
    )
    val playFg = animateSharedColor(
        if (canPlay) scheme.onPrimary else scheme.onSurface.copy(alpha = 0.38f),
        "sharedAlbumPlayFg",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(if (showSubscribe) 1.15f else 1f)
                .heightIn(min = 44.dp)
                .clip(CircleShape)
                .background(playBg)
                .sharedPressable(enabled = canPlay, hoverShape = CircleShape, role = Role.Button, onClick = onPlayAll)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(SharedIcons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp), tint = playFg)
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(if (playingHere) Res.string.album_continue_play else Res.string.album_play_all),
                color = playFg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showSubscribe) {
            val isSub = subscribed == true
            val enabled = !subscribeBusy
            val bg = animateSharedColor(
                when {
                    !enabled -> palette.cardSurface.copy(alpha = 0.65f)
                    isSub -> palette.cardSurface
                    else -> scheme.secondaryContainer
                },
                "sharedAlbumSubBg",
            )
            val fg = animateSharedColor(
                when {
                    !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
                    isSub -> scheme.onSurfaceVariant
                    else -> scheme.onSecondaryContainer
                },
                "sharedAlbumSubFg",
            )
            val iconTint = animateSharedColor(if (isSub && enabled) scheme.primary else fg, "sharedAlbumSubIcon")
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .sharedPressable(enabled = enabled, hoverShape = CircleShape, role = Role.Button, onClick = onToggleSubscribe)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (subscribeBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = fg)
                } else {
                    Icon(
                        imageVector = if (isSub) SharedIcons.Filled.CollectionsBookmark else SharedIcons.Outlined.CollectionsBookmark,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = iconTint,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(if (isSub) Res.string.album_subscribed else Res.string.album_subscribe),
                    color = fg,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Three-mode in-place episode toolbar matching Android `EpisodeToolbar` (Browse / Search / Select). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedEpisodeToolbar(
    mode: SharedEpisodeToolbarMode,
    total: Int,
    ascending: Boolean,
    searchKeyword: String,
    selectedCount: Int,
    allPicked: Boolean,
    canPickAll: Boolean,
    onToggleOrder: () -> Unit,
    onOpenSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onStartSelect: () -> Unit,
    onCloseSelect: () -> Unit,
    onOpenRange: () -> Unit,
    onTogglePickAll: () -> Unit,
    onDownloadSelected: () -> Unit,
) {
    val animated = rememberPlatformAnimationsEnabled()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme

    AnimatedContent(
        targetState = mode,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        transitionSpec = {
            if (animated) fadeIn(effects) togetherWith fadeOut(effects)
            else fadeIn(snap()) togetherWith fadeOut(snap())
        },
        label = "sharedEpisodeToolbar",
    ) { shown ->
        when (shown) {
            SharedEpisodeToolbarMode.Browse -> {
                val sortTint = animateSharedColor(
                    if (ascending) scheme.onSurfaceVariant else scheme.primary,
                    "sharedAlbumSortTint",
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.album_total, total),
                        style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(CircleShape)
                            .background(palette.cardSurface)
                            .sharedQuietClickable(role = Role.Button, onClick = onToggleOrder)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Sort,
                            contentDescription = stringResource(
                                if (ascending) Res.string.album_order_to_newest else Res.string.album_order_to_oldest,
                            ),
                            modifier = Modifier.size(16.dp),
                            tint = sortTint,
                        )
                        Text(
                            text = stringResource(
                                if (ascending) Res.string.album_order_short_asc else Res.string.album_order_short_desc,
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                            fontWeight = FontWeight.Medium,
                            color = sortTint,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .sharedQuietClickable(role = Role.Button, onClick = onOpenSearch),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Search,
                            contentDescription = stringResource(Res.string.album_search_hint),
                            modifier = Modifier.size(20.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .sharedQuietClickable(enabled = total > 0, role = Role.Button, onClick = onStartSelect),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Download,
                            contentDescription = stringResource(Res.string.album_select_download),
                            modifier = Modifier.size(20.dp),
                            tint = scheme.onSurfaceVariant.copy(alpha = if (total > 0) 1f else 0.4f),
                        )
                    }
                }
            }

            SharedEpisodeToolbarMode.Search -> {
                val searchFocus = remember { FocusRequester() }
                val topOffset = sharedXmTextFieldLabelTopOffset(SharedFieldSize.Compact)
                val fieldHeight = sharedXmTextFieldSingleLineContainerHeight(SharedFieldSize.Compact)
                LaunchedEffect(Unit) { runCatching { searchFocus.requestFocus() } }
                SharedSearchFieldRow(
                    query = searchKeyword,
                    onQueryChange = onQueryChange,
                    placeholder = stringResource(Res.string.album_search_hint),
                    onSubmit = onSubmitSearch,
                    onClear = onClearSearch,
                    focusRequester = searchFocus,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    trailing = {
                        Box(
                            modifier = Modifier
                                .padding(top = topOffset)
                                .height(fieldHeight),
                            contentAlignment = Alignment.Center,
                        ) {
                            TextButton(onClick = onCloseSearch) {
                                Text(stringResource(Res.string.action_cancel))
                            }
                        }
                    },
                )
            }

            SharedEpisodeToolbarMode.Select -> {
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onCloseSelect) {
                        Icon(SharedIcons.Outlined.Close, stringResource(Res.string.action_cancel))
                    }
                    Text(
                        text = pluralStringResource(Res.plurals.album_selected, selectedCount, selectedCount),
                        style = MaterialTheme.typography.titleSmall.sharedTabular(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onOpenRange) {
                        Icon(SharedIcons.Outlined.FormatListNumbered, stringResource(Res.string.album_select_range))
                    }
                    IconButton(onClick = onTogglePickAll, enabled = canPickAll) {
                        Icon(
                            imageVector = SharedIcons.Outlined.DoneAll,
                            contentDescription = stringResource(
                                if (allPicked) Res.string.album_select_none else Res.string.history_select_all,
                            ),
                            tint = if (allPicked) scheme.primary else LocalContentColor.current,
                        )
                    }
                    FilledTonalIconButton(onClick = onDownloadSelected, enabled = selectedCount > 0) {
                        Icon(SharedIcons.Outlined.Download, stringResource(Res.string.album_download_selected))
                    }
                }
            }
        }
    }
}

/** Episode row aligned 1:1 with Android `EpisodeRow` (index, title, duration · date · plays, waveform, download/checkbox). */
@Composable
private fun SharedAlbumEpisodeRow(
    track: Track,
    fallbackIndex: Int,
    task: DownloadTask?,
    playing: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val indexLabel = (track.officialPosition ?: track.orderNo ?: track.episode ?: fallbackIndex).toString()
    val indexColor = animateSharedColor(if (playing) scheme.primary else scheme.onSurfaceVariant, "sharedEpIdx")
    val titleColor = animateSharedColor(if (playing) scheme.primary else scheme.onSurface, "sharedEpTitle")
    val meta = listOfNotNull(
        formatTrackDuration(track.durationSeconds).ifBlank { null },
        track.publishedAtMillis?.let(::formatSharedDate)?.ifBlank { null },
        track.playCount?.takeIf { it > 0L }?.let { stringResource(Res.string.rank_plays, formatSharedCount(it)) },
    ).joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), role = Role.Button, onClick = onClick)
            .padding(start = 4.dp, end = 2.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = indexLabel,
            modifier = Modifier.width(36.dp),
            style = MaterialTheme.typography.labelLarge.sharedTabular(),
            fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Normal,
            color = indexColor,
            textAlign = TextAlign.Start,
            maxLines = 1,
        )
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                color = titleColor,
                fontWeight = if (playing) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium.sharedTabular().copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (playing && !selecting) {
            SharedPlayingBars(
                modifier = Modifier.padding(start = 6.dp, end = 4.dp).size(SharedPlayingMarkSize),
                color = scheme.primary,
            )
        }
        when {
            selecting && task.isPickableForDownload() -> Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Checkbox(checked = selected, onCheckedChange = null)
            }
            selecting -> Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                SharedDownloadStateIcon(task?.state)
            }
            else -> IconButton(
                onClick = {
                    when (task?.state) {
                        DownloadState.Running, DownloadState.Queued -> onPause()
                        DownloadState.Paused, DownloadState.Failed -> onResume()
                        DownloadState.Completed -> Unit
                        null -> onDownload()
                    }
                },
                enabled = task?.state != DownloadState.Completed,
                modifier = Modifier.size(38.dp),
            ) {
                SharedDownloadStateIcon(task?.state)
            }
        }
    }
}

@Composable
private fun SharedDownloadStateIcon(state: DownloadState?) {
    val scheme = MaterialTheme.colorScheme
    val icon = when (state) {
        DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
        DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
        DownloadState.Paused -> SharedIcons.Outlined.PlayCircle
        DownloadState.Failed -> SharedIcons.Outlined.Refresh
        null -> SharedIcons.Outlined.Download
    }
    val tint = when (state) {
        DownloadState.Completed -> scheme.primary
        DownloadState.Running, DownloadState.Queued -> scheme.primary
        DownloadState.Failed -> scheme.error
        else -> scheme.onSurfaceVariant
    }
    Icon(
        imageVector = icon,
        contentDescription = stringResource(Res.string.player_download),
        tint = tint,
        modifier = Modifier.size(19.dp),
    )
}

@Composable
internal fun SharedPagingFooter(
    loading: Boolean,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            TextButton(onClick = onLoadMore) {
                Text(stringResource(Res.string.search_more))
            }
        }
    }
}

@Composable
private fun SharedEpisodeRangeDialog(
    total: Int,
    onDismiss: () -> Unit,
    onConfirm: (List<Int>) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    fun submit() {
        val numbers = parseStrictEpisodeRange(text)
        if (numbers == null) {
            invalid = true
        } else {
            onConfirm(numbers)
        }
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(SharedIcons.Outlined.FormatListNumbered, contentDescription = null) },
        title = { Text(stringResource(Res.string.album_range_title)) },
        text = {
            SharedXmTextField(
                value = text,
                onValueChange = {
                    text = it
                    invalid = false
                },
                placeholder = stringResource(Res.string.album_range_hint),
                isError = invalid,
                supportingText = if (invalid) {
                    stringResource(Res.string.download_error_range)
                } else {
                    stringResource(Res.string.album_total, total)
                },
                imeAction = ImeAction.Done,
                onImeAction = ::submit,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = ::submit, enabled = text.isNotBlank()) {
                Text(stringResource(Res.string.player_download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    )
}
