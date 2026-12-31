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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumSection
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.CategoryChannel
import io.github.marckuku.listentime.core.model.CategoryChannelInfo
import io.github.marckuku.listentime.core.model.CategoryGroup
import io.github.marckuku.listentime.core.model.HomeChannel
import io.github.marckuku.listentime.core.model.HomeContent
import io.github.marckuku.listentime.core.model.HotWord
import io.github.marckuku.listentime.core.model.RankBlock
import io.github.marckuku.listentime.core.model.RankCategory
import io.github.marckuku.listentime.core.model.SearchKind
import io.github.marckuku.listentime.core.model.SearchPage
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.browse_all_albums
import io.github.marckuku.listentime.shared.generated.resources.browse_empty
import io.github.marckuku.listentime.shared.generated.resources.discover_empty
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_categories
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_rankings
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_recommend
import io.github.marckuku.listentime.shared.generated.resources.discover_section_default
import io.github.marckuku.listentime.shared.generated.resources.filter_reset
import io.github.marckuku.listentime.shared.generated.resources.ranking_full
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.search_hint
import io.github.marckuku.listentime.shared.generated.resources.search_history
import io.github.marckuku.listentime.shared.generated.resources.search_history_clear
import io.github.marckuku.listentime.shared.generated.resources.search_hot
import io.github.marckuku.listentime.shared.generated.resources.search_kind_album
import io.github.marckuku.listentime.shared.generated.resources.search_kind_all
import io.github.marckuku.listentime.shared.generated.resources.search_kind_anchor
import io.github.marckuku.listentime.shared.generated.resources.search_kind_track
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.generated.resources.search_submit
import io.github.marckuku.listentime.shared.generated.resources.sort_default
import io.github.marckuku.listentime.shared.generated.resources.sort_plays
import io.github.marckuku.listentime.shared.generated.resources.sort_recent
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

enum class SharedDiscoverMode {
    Recommend,
    Categories,
    Rankings,
    Search,
}

private sealed interface DiscoverSubView {
    data class FullRanking(val categoryId: Int, val fallbackTitle: String) : DiscoverSubView
    data class AllAlbums(val categoryId: Int, val title: String) : DiscoverSubView
}

private const val ListenHistoryKvName = "listen-search-history"
private const val ListenHistoryKey = "items"
private const val MaxHistoryItems = 15

/**
 * 1:1 Cross-platform Audiobook Discover hub (`推荐 / 分类 / 排行 / 搜索`) wired to [AppGraph]:
 * - Recommend: channels, sub-tabs, featured carousel, 5-item hot ranking block + full chart drill-in, all-albums drill-in
 * - Categories: grouped channels + multi-dimensional metadata filters, sorting, and pagination
 * - Rankings: category tabs + chart sub-tabs + album/anchor rankings
 * - Search: persistent search history, hot words, 4 result kinds, and pagination
 */
@Composable
fun SharedListenDiscoverScreen(
    graph: AppGraph,
    searchTriggerNonce: Int,
    currentTrackId: String?,
    onOpenAlbum: (String) -> Unit,
    onOpenAnchor: (String) -> Unit,
    onPlayTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    val historyStore = remember(graph) { graph.kvFactory.open(ListenHistoryKvName) }
    var mode by rememberSaveable { mutableStateOf(SharedDiscoverMode.Recommend) }
    var subView by remember { mutableStateOf<DiscoverSubView?>(null) }

    LaunchedEffect(searchTriggerNonce) {
        if (searchTriggerNonce > 0) {
            subView = null
            mode = SharedDiscoverMode.Search
        }
    }

    LaunchedEffect(mode, searchTriggerNonce) {
        if (mode == SharedDiscoverMode.Search) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    // Recommend state
    var channels by remember { mutableStateOf<List<HomeChannel>>(emptyList()) }
    var selectedPageId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedTabId by rememberSaveable { mutableStateOf<Int?>(null) }
    var homeContent by remember { mutableStateOf<HomeContent?>(null) }
    var homeLoading by remember { mutableStateOf(false) }
    var homeError by remember { mutableStateOf<String?>(null) }

    // Full ranking / All albums sub-view state
    var fullRankingSection by remember { mutableStateOf<AlbumSection?>(null) }
    var fullRankingLoading by remember { mutableStateOf(false) }
    var fullRankingError by remember { mutableStateOf<String?>(null) }

    var allAlbumsList by remember { mutableStateOf<List<Album>>(emptyList()) }
    var allAlbumsSort by remember { mutableIntStateOf(1) }
    var allAlbumsPage by remember { mutableIntStateOf(1) }
    var allAlbumsHasMore by remember { mutableStateOf(false) }
    var allAlbumsLoading by remember { mutableStateOf(false) }
    var allAlbumsLoadingMore by remember { mutableStateOf(false) }
    var allAlbumsError by remember { mutableStateOf<String?>(null) }

    // Categories state (with multi-dimension metadata filter + sort + pagination)
    var categoryGroups by remember { mutableStateOf<List<CategoryGroup>>(emptyList()) }
    var selectedChannel by remember { mutableStateOf<Pair<Int, CategoryChannel>?>(null) }
    var categoryInfo by remember { mutableStateOf<CategoryChannelInfo?>(null) }
    var categoryFilters by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var categorySort by remember { mutableIntStateOf(1) }
    var categoryPage by remember { mutableIntStateOf(1) }
    var categoryHasMore by remember { mutableStateOf(false) }
    var categoryAlbums by remember { mutableStateOf<List<Album>>(emptyList()) }
    var categoryLoading by remember { mutableStateOf(false) }
    var categoryLoadingMore by remember { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf<String?>(null) }

    // Rankings state
    var rankCategories by remember { mutableStateOf<List<RankCategory>>(emptyList()) }
    var selectedRankCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedRankingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var rankBlocks by remember { mutableStateOf<List<RankBlock>>(emptyList()) }
    var rankLoading by remember { mutableStateOf(false) }
    var rankError by remember { mutableStateOf<String?>(null) }

    // Search state + persistent history + pagination
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchKind by rememberSaveable { mutableStateOf(SearchKind.All) }
    var searchHistory by remember {
        mutableStateOf(
            historyStore.getString(ListenHistoryKey, null)
                ?.split('\u001F')
                ?.filter { it.isNotBlank() }
                .orEmpty(),
        )
    }
    var hotWords by remember { mutableStateOf<List<HotWord>>(emptyList()) }
    var searchPage by remember { mutableStateOf<SearchPage?>(null) }
    var searchPageNum by remember { mutableIntStateOf(1) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchLoadingMore by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    fun saveHistory(next: List<String>) {
        searchHistory = next
        historyStore.edit {
            if (next.isEmpty()) remove(ListenHistoryKey)
            else putString(ListenHistoryKey, next.joinToString("\u001F"))
        }
    }

    fun recordHistory(term: String) {
        val cleaned = term.trim()
        if (cleaned.isEmpty()) return
        val next = (listOf(cleaned) + searchHistory.filterNot { it == cleaned }).take(MaxHistoryItems)
        saveHistory(next)
    }

    fun loadHome(pageId: Int?, tabId: Int?) {
        scope.launch {
            homeLoading = true
            homeError = null
            try {
                val creds = graph.accounts.primaryCredentials()
                val loadedChannels = if (channels.isEmpty()) graph.home.channels(creds) else channels
                channels = loadedChannels
                val targetPage = pageId ?: loadedChannels.firstOrNull()?.pageId
                selectedPageId = targetPage
                if (targetPage != null) {
                    homeContent = graph.home.home(creds, targetPage, tabId)
                }
            } catch (e: XmlyException) {
                homeError = e.code
            } catch (_: Throwable) {
                homeError = "network"
            } finally {
                homeLoading = false
            }
        }
    }

    fun openFullRanking(categoryId: Int, fallbackTitle: String) {
        subView = DiscoverSubView.FullRanking(categoryId, fallbackTitle)
        scope.launch {
            fullRankingLoading = true
            fullRankingError = null
            fullRankingSection = null
            try {
                fullRankingSection = graph.browse.hotRanking(categoryId).section
            } catch (e: XmlyException) {
                fullRankingError = e.code
            } catch (_: Throwable) {
                fullRankingError = "network"
            } finally {
                fullRankingLoading = false
            }
        }
    }

    fun loadAllAlbums(categoryId: Int, sort: Int, page: Int, append: Boolean) {
        scope.launch {
            if (append) allAlbumsLoadingMore = true else {
                allAlbumsLoading = true
                allAlbumsError = null
            }
            try {
                val listing = graph.browse.albums(categoryId = categoryId, sort = sort, page = page)
                allAlbumsList = if (append) (allAlbumsList + listing.albums).distinctBy { it.id } else listing.albums
                allAlbumsPage = listing.page
                allAlbumsHasMore = listing.hasMore
            } catch (e: XmlyException) {
                if (!append) allAlbumsError = e.code
            } catch (_: Throwable) {
                if (!append) allAlbumsError = "network"
            } finally {
                allAlbumsLoading = false
                allAlbumsLoadingMore = false
            }
        }
    }

    fun openAllAlbums(categoryId: Int, title: String) {
        subView = DiscoverSubView.AllAlbums(categoryId, title)
        allAlbumsSort = 1
        allAlbumsList = emptyList()
        loadAllAlbums(categoryId, 1, 1, append = false)
    }

    fun loadCategories() {
        scope.launch {
            categoryLoading = true
            categoryError = null
            try {
                if (categoryGroups.isEmpty()) {
                    categoryGroups = graph.discovery.categoryGroups()
                }
            } catch (e: XmlyException) {
                categoryError = e.code
            } catch (_: Throwable) {
                categoryError = "network"
            } finally {
                categoryLoading = false
            }
        }
    }

    fun fetchCategoryAlbums(
        groupId: Int,
        channel: CategoryChannel,
        sort: Int,
        filters: Map<Int, Int>,
        page: Int,
        append: Boolean,
    ) {
        scope.launch {
            if (append) categoryLoadingMore = true else {
                categoryLoading = true
                categoryError = null
            }
            try {
                val listing = graph.discovery.categoryAlbums(
                    groupId = groupId,
                    metadataValueId = channel.relationMetadataValueId,
                    page = page,
                    sort = sort,
                    metadata = filters,
                )
                categoryAlbums = if (append) (categoryAlbums + listing.items).distinctBy { it.id } else listing.items
                categoryPage = listing.page
                categoryHasMore = listing.hasMore
            } catch (e: XmlyException) {
                if (!append) categoryError = e.code
            } catch (_: Throwable) {
                if (!append) categoryError = "network"
            } finally {
                categoryLoading = false
                categoryLoadingMore = false
            }
        }
    }

    fun openCategoryChannel(groupId: Int, channel: CategoryChannel) {
        selectedChannel = groupId to channel
        categoryFilters = emptyMap()
        categorySort = 1
        categoryInfo = null
        categoryAlbums = emptyList()
        scope.launch {
            runCatching { categoryInfo = graph.discovery.categoryInfo(channel.relationMetadataValueId) }
        }
        fetchCategoryAlbums(groupId, channel, sort = 1, filters = emptyMap(), page = 1, append = false)
    }

    fun loadRankings(rankingId: Int? = null) {
        scope.launch {
            rankLoading = true
            rankError = null
            try {
                val tabs = if (rankCategories.isEmpty()) graph.discovery.rankTabs() else rankCategories
                rankCategories = tabs
                val activeCat = tabs.firstOrNull { it.id == selectedRankCategoryId } ?: tabs.firstOrNull()
                selectedRankCategoryId = activeCat?.id
                val targetRankingId = rankingId ?: activeCat?.tabs?.firstOrNull()?.rankingId
                selectedRankingId = targetRankingId
                if (targetRankingId != null) {
                    rankBlocks = graph.discovery.rankElements(targetRankingId)
                }
            } catch (e: XmlyException) {
                rankError = e.code
            } catch (_: Throwable) {
                rankError = "network"
            } finally {
                rankLoading = false
            }
        }
    }

    fun runSearch(keyword: String, kind: SearchKind, page: Int = 1, append: Boolean = false) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        searchQuery = trimmed
        searchKind = kind
        if (!append) recordHistory(trimmed)
        scope.launch {
            if (append) searchLoadingMore = true else {
                searchLoading = true
                searchError = null
            }
            try {
                val res = graph.search.search(trimmed, kind = kind, page = page)
                searchPage = if (append && searchPage != null) {
                    val prev = searchPage!!
                    res.copy(
                        albums = (prev.albums + res.albums).distinctBy { it.id },
                        tracks = (prev.tracks + res.tracks).distinctBy { it.id },
                        anchors = (prev.anchors + res.anchors).distinctBy { it.uid },
                    )
                } else res
                searchPageNum = page
            } catch (e: XmlyException) {
                if (!append) searchError = e.code
            } catch (_: Throwable) {
                if (!append) searchError = "network"
            } finally {
                searchLoading = false
                searchLoadingMore = false
            }
        }
    }

    LaunchedEffect(mode) {
        when (mode) {
            SharedDiscoverMode.Recommend -> if (homeContent == null && !homeLoading) loadHome(selectedPageId, selectedTabId)
            SharedDiscoverMode.Categories -> if (categoryGroups.isEmpty() && !categoryLoading) loadCategories()
            SharedDiscoverMode.Rankings -> if (rankBlocks.isEmpty() && !rankLoading) loadRankings(selectedRankingId)
            SharedDiscoverMode.Search -> if (hotWords.isEmpty()) {
                runCatching { hotWords = graph.discovery.hotWords() }
            }
        }
    }

    val activeSub = subView
    if (activeSub != null) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = spec.pagePadding, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = { subView = null },
                )
                Text(
                    text = when (activeSub) {
                        is DiscoverSubView.FullRanking -> fullRankingSection?.title?.ifBlank { activeSub.fallbackTitle } ?: activeSub.fallbackTitle
                        is DiscoverSubView.AllAlbums -> activeSub.title.ifBlank { stringResource(Res.string.browse_all_albums) }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            when (activeSub) {
                is DiscoverSubView.FullRanking -> {
                    when {
                        fullRankingLoading -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 8,
                        )
                        fullRankingError != null -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(fullRankingError)),
                                onRetry = { openFullRanking(activeSub.categoryId, activeSub.fallbackTitle) },
                            )
                        }
                        else -> LazyColumn(
                            contentPadding = PaddingValues(start = spec.pagePadding, end = spec.pagePadding, bottom = 96.dp),
                        ) {
                            itemsIndexed(fullRankingSection?.albums.orEmpty(), key = { _, a -> a.id }) { idx, album ->
                                RankedAlbumRow(rank = idx + 1, album = album, onClick = { onOpenAlbum(album.id) })
                            }
                        }
                    }
                }
                is DiscoverSubView.AllAlbums -> {
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.sort_default),
                            stringResource(Res.string.sort_recent),
                            stringResource(Res.string.sort_plays),
                        ),
                        selected = (allAlbumsSort - 1).coerceIn(0, 2),
                        onSelect = { idx ->
                            val nextSort = idx + 1
                            allAlbumsSort = nextSort
                            loadAllAlbums(activeSub.categoryId, nextSort, 1, append = false)
                        },
                        modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 6.dp).width(320.dp),
                    )
                    when {
                        allAlbumsLoading -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        allAlbumsError != null -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(allAlbumsError)),
                                onRetry = { loadAllAlbums(activeSub.categoryId, allAlbumsSort, 1, append = false) },
                            )
                        }
                        allAlbumsList.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.browse_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            val columns = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                            LazyColumn(
                                contentPadding = PaddingValues(start = spec.pagePadding, end = spec.pagePadding, top = 8.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(allAlbumsList.chunked(columns)) { rowAlbums ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        for (album in rowAlbums) {
                                            SharedAlbumCard(album = album, onClick = { onOpenAlbum(album.id) }, modifier = Modifier.weight(1f))
                                        }
                                        repeat(columns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                                if (allAlbumsHasMore) {
                                    item(key = "all-albums-more") {
                                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            if (allAlbumsLoadingMore) {
                                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                            } else {
                                                TextButton(onClick = { loadAllAlbums(activeSub.categoryId, allAlbumsSort, allAlbumsPage + 1, append = true) }) {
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
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Mode header row: Recommend / Categories / Rankings + Search glass icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spec.pagePadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedModeSwitch(
                items = listOf(
                    SharedDiscoverMode.Recommend,
                    SharedDiscoverMode.Categories,
                    SharedDiscoverMode.Rankings,
                ),
                selected = mode,
                label = { item ->
                    when (item) {
                        SharedDiscoverMode.Recommend -> stringResource(Res.string.discover_mode_recommend)
                        SharedDiscoverMode.Categories -> stringResource(Res.string.discover_mode_categories)
                        SharedDiscoverMode.Rankings -> stringResource(Res.string.discover_mode_rankings)
                        SharedDiscoverMode.Search -> stringResource(Res.string.search_submit)
                    }
                },
                onSelect = { mode = it },
            )
            Spacer(Modifier.weight(1f))
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.Search,
                contentDescription = stringResource(Res.string.search_submit),
                active = mode == SharedDiscoverMode.Search,
                onClick = {
                    mode = if (mode == SharedDiscoverMode.Search) SharedDiscoverMode.Recommend else SharedDiscoverMode.Search
                },
            )
        }

        when (mode) {
            SharedDiscoverMode.Recommend -> {
                if (channels.isNotEmpty()) {
                    val selectedChannelIdx = channels.indexOfFirst { it.pageId == selectedPageId }.coerceAtLeast(0)
                    SharedScrollingTabs(
                        labels = channels.map { it.title },
                        selected = selectedChannelIdx,
                        onSelect = { idx ->
                            val ch = channels.getOrNull(idx) ?: return@SharedScrollingTabs
                            selectedTabId = null
                            loadHome(ch.pageId, null)
                        },
                        contentPadding = PaddingValues(horizontal = spec.pagePadding),
                    )
                }
                val subTabs = homeContent?.tabs.orEmpty()
                if (subTabs.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(subTabs, key = { it.tabId }) { tab ->
                            SharedBrowseChip(
                                label = tab.title,
                                selected = tab.tabId == selectedTabId,
                                onClick = {
                                    selectedTabId = tab.tabId
                                    loadHome(selectedPageId, tab.tabId)
                                },
                            )
                        }
                    }
                }

                when {
                    homeLoading && homeContent == null -> {
                        SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                    }
                    homeError != null && homeContent == null -> {
                        Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(homeError)),
                                onRetry = { loadHome(selectedPageId, selectedTabId) },
                            )
                        }
                    }
                    else -> {
                        val sections = homeContent?.sections.orEmpty()
                        if (sections.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(Res.string.discover_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            val activeChannelCatId = channels.firstOrNull { it.pageId == selectedPageId }?.categoryId ?: 0
                            val columns = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                            val firstFeatureIdx = sections.indexOfFirst { !it.ranking && it.albums.size >= 3 }
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding,
                                    end = spec.pagePadding,
                                    top = 8.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(22.dp),
                            ) {
                                itemsIndexed(sections) { secIdx, section ->
                                    val sectionTitle = section.title.ifBlank { stringResource(Res.string.discover_section_default) }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = sectionTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (section.ranking) {
                                                TextButton(onClick = { openFullRanking(activeChannelCatId, sectionTitle) }) {
                                                    Text(stringResource(Res.string.ranking_full))
                                                }
                                            } else if (section.moreCategoryId != null) {
                                                val catId = section.moreCategoryId ?: 0
                                                TextButton(onClick = { openAllAlbums(catId, sectionTitle) }) {
                                                    Text(stringResource(Res.string.browse_all_albums))
                                                }
                                            }
                                        }

                                        when {
                                            // 1:1 HotRanking 5-item block (ui.md §4.3)
                                            section.ranking -> {
                                                Column {
                                                    section.albums.take(5).forEachIndexed { idx, album ->
                                                        RankedAlbumRow(
                                                            rank = idx + 1,
                                                            album = album,
                                                            onClick = { onOpenAlbum(album.id) },
                                                        )
                                                    }
                                                }
                                            }
                                            // 1:1 FeaturedCarousel for primary highlight section
                                            secIdx == firstFeatureIdx -> {
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                                    items(section.albums.take(10), key = { it.id }) { album ->
                                                        Surface(
                                                            shape = RoundedCornerShape(18.dp),
                                                            color = palette.cardSurface,
                                                            modifier = Modifier
                                                                .width(284.dp)
                                                                .sharedPressable(
                                                                    hoverShape = RoundedCornerShape(18.dp),
                                                                    onClick = { onOpenAlbum(album.id) },
                                                                ),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(12.dp),
                                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                SharedArtworkImage(
                                                                    url = album.coverUrl,
                                                                    shape = RoundedCornerShape(12.dp),
                                                                    modifier = Modifier.size(84.dp),
                                                                )
                                                                Column(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    Text(
                                                                        text = album.title,
                                                                        style = MaterialTheme.typography.titleSmall,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        maxLines = 2,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                    if (album.artist.isNotBlank()) {
                                                                        Text(
                                                                            text = album.artist,
                                                                            style = MaterialTheme.typography.labelMedium,
                                                                            color = MaterialTheme.colorScheme.primary,
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                        )
                                                                    }
                                                                    if (album.intro.isNotBlank()) {
                                                                        Text(
                                                                            text = album.intro,
                                                                            style = MaterialTheme.typography.bodySmall,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                            maxLines = 2,
                                                                            overflow = TextOverflow.Ellipsis,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            else -> {
                                                section.albums.chunked(columns).forEach { rowAlbums ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                    ) {
                                                        for (album in rowAlbums) {
                                                            SharedAlbumCard(
                                                                album = album,
                                                                onClick = { onOpenAlbum(album.id) },
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                        }
                                                        repeat(columns - rowAlbums.size) {
                                                            Spacer(Modifier.weight(1f))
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
                }
            }

            SharedDiscoverMode.Categories -> {
                val activePair = selectedChannel
                if (activePair != null) {
                    val (activeGroupId, activeChannel) = activePair
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = spec.pagePadding, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SharedTopGlassIconButton(
                            icon = SharedIcons.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                            onClick = { selectedChannel = null; categoryAlbums = emptyList(); categoryInfo = null },
                        )
                        Text(
                            text = activeChannel.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        if (categoryFilters.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    categoryFilters = emptyMap()
                                    fetchCategoryAlbums(activeGroupId, activeChannel, categorySort, emptyMap(), 1, false)
                                },
                            ) {
                                Text(stringResource(Res.string.filter_reset))
                            }
                        }
                    }

                    // Sort bar + multi-dimensional metadata filters (1:1 CategoryAlbumsScreen)
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.sort_default),
                            stringResource(Res.string.sort_recent),
                            stringResource(Res.string.sort_plays),
                        ),
                        selected = (categorySort - 1).coerceIn(0, 2),
                        onSelect = { idx ->
                            val nextSort = idx + 1
                            categorySort = nextSort
                            fetchCategoryAlbums(activeGroupId, activeChannel, nextSort, categoryFilters, 1, false)
                        },
                        modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 6.dp).width(320.dp),
                    )

                    val dimensions = categoryInfo?.dimensions.orEmpty()
                    if (dimensions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dimensions.forEach { dim ->
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = spec.pagePadding),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    item(key = "dim-label-${dim.id}") {
                                        Text(
                                            text = dim.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 4.dp),
                                        )
                                    }
                                    items(dim.values, key = { "${dim.id}:${it.id}" }) { value ->
                                        val isSelected = categoryFilters[dim.id] == value.id
                                        SharedBrowseChip(
                                            label = value.title,
                                            selected = isSelected,
                                            onClick = {
                                                val next = categoryFilters.toMutableMap()
                                                if (isSelected) next.remove(dim.id) else next[dim.id] = value.id
                                                categoryFilters = next
                                                fetchCategoryAlbums(activeGroupId, activeChannel, categorySort, next, 1, false)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (categoryLoading) {
                        SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                    } else if (categoryError != null) {
                        Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(categoryError)),
                                onRetry = { fetchCategoryAlbums(activeGroupId, activeChannel, categorySort, categoryFilters, 1, false) },
                            )
                        }
                    } else {
                        val columns = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = spec.pagePadding,
                                end = spec.pagePadding,
                                top = 8.dp,
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(categoryAlbums.chunked(columns)) { rowAlbums ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    for (album in rowAlbums) {
                                        SharedAlbumCard(
                                            album = album,
                                            onClick = { onOpenAlbum(album.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(columns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            if (categoryHasMore) {
                                item(key = "cat-load-more") {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        if (categoryLoadingMore) {
                                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                        } else {
                                            TextButton(
                                                onClick = {
                                                    fetchCategoryAlbums(
                                                        activeGroupId,
                                                        activeChannel,
                                                        categorySort,
                                                        categoryFilters,
                                                        categoryPage + 1,
                                                        append = true,
                                                    )
                                                },
                                            ) {
                                                Text(stringResource(Res.string.search_more))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when {
                        categoryLoading -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        categoryError != null -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(categoryError)),
                                onRetry = { loadCategories() },
                            )
                        }
                        else -> LazyColumn(
                            contentPadding = PaddingValues(
                                start = spec.pagePadding,
                                end = spec.pagePadding,
                                top = 8.dp,
                                bottom = 96.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            items(categoryGroups, key = { it.id }) { group ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = group.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val cols = if (spec.isDualPane) 4 else 3
                                    group.channels.chunked(cols).forEach { rowChannels ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            for (ch in rowChannels) {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = palette.cardSurface,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .sharedPressable(
                                                            hoverShape = RoundedCornerShape(14.dp),
                                                            onClick = { openCategoryChannel(group.id, ch) },
                                                        ),
                                                ) {
                                                    Text(
                                                        text = ch.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                    )
                                                }
                                            }
                                            repeat(cols - rowChannels.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SharedDiscoverMode.Rankings -> {
                if (rankCategories.isNotEmpty()) {
                    val selectedRankCatIdx = rankCategories.indexOfFirst { it.id == selectedRankCategoryId }.coerceAtLeast(0)
                    SharedScrollingTabs(
                        labels = rankCategories.map { it.title },
                        selected = selectedRankCatIdx,
                        onSelect = { idx ->
                            val cat = rankCategories.getOrNull(idx) ?: return@SharedScrollingTabs
                            selectedRankCategoryId = cat.id
                            loadRankings(cat.tabs.firstOrNull()?.rankingId)
                        },
                        contentPadding = PaddingValues(horizontal = spec.pagePadding),
                    )
                    val activeTabs = rankCategories.firstOrNull { it.id == selectedRankCategoryId }?.tabs.orEmpty()
                    if (activeTabs.size > 1) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(activeTabs, key = { it.rankingId }) { tab ->
                                SharedBrowseChip(
                                    label = tab.title,
                                    selected = tab.rankingId == selectedRankingId,
                                    onClick = { loadRankings(tab.rankingId) },
                                )
                            }
                        }
                    }
                }

                when {
                    rankLoading && rankBlocks.isEmpty() -> SharedListSkeleton(
                        modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                        rows = 6,
                    )
                    rankError != null && rankBlocks.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                        SharedRetryCard(
                            message = stringResource(listenErrorRes(rankError)),
                            onRetry = { loadRankings(selectedRankingId) },
                        )
                    }
                    else -> LazyColumn(
                        contentPadding = PaddingValues(
                            start = spec.pagePadding,
                            end = spec.pagePadding,
                            top = 8.dp,
                            bottom = 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        for (block in rankBlocks) {
                            item {
                                Text(
                                    text = block.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                            if (block.albums.isNotEmpty()) {
                                itemsIndexed(block.albums) { index, album ->
                                    RankedAlbumRow(
                                        rank = block.positions[album.id] ?: (index + 1),
                                        album = album,
                                        onClick = { onOpenAlbum(album.id) },
                                    )
                                }
                            } else {
                                itemsIndexed(block.anchors) { index, anchor ->
                                    RankedAnchorRow(
                                        rank = block.positions[anchor.uid] ?: (index + 1),
                                        anchor = anchor,
                                        onClick = { onOpenAnchor(anchor.uid) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SharedDiscoverMode.Search -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SharedSearchFieldRow(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(Res.string.search_hint),
                        onSubmit = { runSearch(searchQuery, searchKind) },
                        onClear = { searchPage = null },
                        focusRequester = searchFocusRequester,
                    )

                    val kinds = listOf(
                        SearchKind.All to stringResource(Res.string.search_kind_all),
                        SearchKind.Album to stringResource(Res.string.search_kind_album),
                        SearchKind.Track to stringResource(Res.string.search_kind_track),
                        SearchKind.Anchor to stringResource(Res.string.search_kind_anchor),
                    )
                    SharedScrollingTabs(
                        labels = kinds.map { it.second },
                        selected = kinds.indexOfFirst { it.first == searchKind }.coerceAtLeast(0),
                        onSelect = { idx ->
                            val kind = kinds[idx].first
                            searchKind = kind
                            if (searchQuery.isNotBlank()) runSearch(searchQuery, kind)
                        },
                    )

                    if (searchPage == null && !searchLoading && searchError == null) {
                        if (searchHistory.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(Res.string.search_history),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { saveHistory(emptyList()) }) {
                                    Text(stringResource(Res.string.search_history_clear))
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(searchHistory, key = { it }) { term ->
                                    SharedBrowseChip(
                                        label = term,
                                        selected = false,
                                        onClick = { runSearch(term, searchKind) },
                                    )
                                }
                            }
                        }
                        if (hotWords.isNotEmpty()) {
                            Text(
                                text = stringResource(Res.string.search_hot),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(hotWords) { word ->
                                    SharedBrowseChip(
                                        label = word.display.ifBlank { word.word },
                                        selected = false,
                                        onClick = { runSearch(word.word, searchKind) },
                                    )
                                }
                            }
                        }
                    } else if (searchLoading) {
                        SharedListSkeleton(rows = 6)
                    } else if (searchError != null) {
                        SharedRetryCard(
                            message = stringResource(listenErrorRes(searchError)),
                            onRetry = { runSearch(searchQuery, searchKind) },
                        )
                    } else {
                        val page = searchPage
                        if (page == null || (page.albums.isEmpty() && page.tracks.isEmpty() && page.anchors.isEmpty())) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(Res.string.search_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (page.albums.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = stringResource(Res.string.search_kind_album),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                        )
                                    }
                                    items(page.albums, key = { "album:${it.id}" }) { album ->
                                        RankedAlbumRow(rank = null, album = album, onClick = { onOpenAlbum(album.id) })
                                    }
                                }
                                if (page.tracks.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = stringResource(Res.string.search_kind_track),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                        )
                                    }
                                    itemsIndexed(page.tracks, key = { _, t -> "track:${t.id}" }) { idx, track ->
                                        SharedEpisodeRow(
                                            track = track,
                                            indexLabel = (idx + 1).toString(),
                                            isCurrent = track.id == currentTrackId,
                                            onClick = { onPlayTrack(track) },
                                        )
                                    }
                                }
                                if (page.anchors.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = stringResource(Res.string.search_kind_anchor),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(vertical = 6.dp),
                                        )
                                    }
                                    items(page.anchors, key = { "anchor:${it.uid}" }) { anchor ->
                                        RankedAnchorRow(rank = null, anchor = anchor, onClick = { onOpenAnchor(anchor.uid) })
                                    }
                                }
                                if (page.total > 0 && page.page * page.pageSize < page.total) {
                                    item(key = "search-load-more") {
                                        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            if (searchLoadingMore) {
                                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                            } else {
                                                TextButton(
                                                    onClick = { runSearch(searchQuery, searchKind, searchPageNum + 1, append = true) },
                                                ) {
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
        }
    }
}

@Composable
private fun RankedAlbumRow(
    rank: Int?,
    album: Album,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (rank != null) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleSmall.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(32.dp),
                )
            }
            SharedArtworkImage(
                url = album.coverUrl,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(52.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (album.artist.isNotBlank() || album.intro.isNotBlank()) {
                    Text(
                        text = album.artist.ifBlank { album.intro },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SharedMediaHairlineDivider(startIndent = if (rank != null) 96.dp else 64.dp)
    }
}

@Composable
private fun RankedAnchorRow(
    rank: Int?,
    anchor: AnchorProfile,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (rank != null) {
                Text(
                    text = rank.toString(),
                    style = MaterialTheme.typography.titleSmall.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(32.dp),
                )
            }
            SharedArtworkImage(
                url = anchor.avatarUrl,
                shape = CircleShape,
                fallbackIcon = SharedIcons.Filled.Person,
                modifier = Modifier.size(46.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = anchor.nickname,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (anchor.intro.isNotBlank()) {
                    Text(
                        text = anchor.intro,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SharedMediaHairlineDivider(startIndent = if (rank != null) 90.dp else 58.dp)
    }
}
