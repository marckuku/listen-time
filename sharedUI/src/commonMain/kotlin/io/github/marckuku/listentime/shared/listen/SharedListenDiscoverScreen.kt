package io.github.marckuku.listentime.shared.listen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumSection
import io.github.marckuku.listentime.core.model.AlbumStats
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.CategoryChannel
import io.github.marckuku.listentime.core.model.CategoryChannelInfo
import io.github.marckuku.listentime.core.model.CategoryGroup
import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.HomeChannel
import io.github.marckuku.listentime.core.model.HomeContent
import io.github.marckuku.listentime.core.model.HomeTab
import io.github.marckuku.listentime.core.model.HotRanking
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
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.browse_all_albums
import io.github.marckuku.listentime.shared.generated.resources.browse_empty
import io.github.marckuku.listentime.shared.generated.resources.category_featured
import io.github.marckuku.listentime.shared.generated.resources.discover_empty
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_categories
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_rankings
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_recommend
import io.github.marckuku.listentime.shared.generated.resources.discover_ranking_default
import io.github.marckuku.listentime.shared.generated.resources.discover_ranking_whole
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
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuChoice
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSearchSectionHeader
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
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

/** Per-channel cache mirroring Android `DiscoverViewModel.ChannelState`. */
private data class DiscoverChannelCache(
    val tabs: List<HomeTab> = emptyList(),
    val tabId: Int? = null,
    val contents: Map<Int?, HomeContent> = emptyMap(),
    val loading: Boolean = false,
    val errorCode: String? = null,
    val ranking: HotRanking? = null,
    val rankingLoading: Boolean = false,
    val rankingFailed: Boolean = false,
) {
    val content: HomeContent? get() = contents[tabId]
}

/** Per-group channel list cache mirroring Android `CategoriesViewModel.ChannelList`. */
private data class CategoryGroupChannelsState(
    val items: List<CategoryChannel> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val errorCode: String? = null,
)

private const val ListenHistoryKvName = "listen-search-history"
private const val ListenHistoryKey = "items"
private const val MaxHistoryItems = 15

/**
 * 1:1 Cross-platform Audiobook Discover hub (`推荐 / 分类 / 排行 / 搜索`) aligned with Android
 * `DiscoverScreen` / `DiscoverViewModel` / `CategoriesView` / `RankingsView` and `harness/rules/ui.md`:
 * - Recommend: per-channel cache, automatic first sub-tab selection (e.g. 小说 -> 男生听),
 *   parallel channel HotRanking 5-item card + wide-screen Hero Split layout, multi-column album shelves;
 * - Categories: top group chips + featured group entry + cover channel grid + multi-dimension metadata filters;
 * - Rankings: anchored liquid-glass category dropdown + chart sub-tabs + album/anchor charts;
 * - Search: persistent history, hot words, 4 result kinds, and pagination.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val accountsState by graph.accounts.state.collectAsState()
    val primaryAccountId = (accountsState as? AccountsState.Ready)?.accounts?.firstOrNull { it.primary }?.identity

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

    // Recommend state (mirrors Android DiscoverViewModel)
    var channels by remember { mutableStateOf<List<HomeChannel>>(emptyList()) }
    var channelsLoading by remember { mutableStateOf(false) }
    var channelsError by remember { mutableStateOf<String?>(null) }
    var selectedPageId by rememberSaveable { mutableStateOf<Int?>(null) }
    var channelPages by remember { mutableStateOf<Map<Int, DiscoverChannelCache>>(emptyMap()) }

    // Full ranking / All albums sub-view state
    var fullRankingSection by remember { mutableStateOf<AlbumSection?>(null) }
    var fullRankingLoading by remember { mutableStateOf(false) }
    var fullRankingError by remember { mutableStateOf<String?>(null) }

    var allAlbumsList by remember { mutableStateOf<List<Album>>(emptyList()) }
    var allAlbumsStats by remember { mutableStateOf<Map<String, AlbumStats>>(emptyMap()) }
    var allAlbumsSort by remember { mutableIntStateOf(1) }
    var allAlbumsPage by remember { mutableIntStateOf(1) }
    var allAlbumsHasMore by remember { mutableStateOf(false) }
    var allAlbumsLoading by remember { mutableStateOf(false) }
    var allAlbumsLoadingMore by remember { mutableStateOf(false) }
    var allAlbumsError by remember { mutableStateOf<String?>(null) }

    // Categories state (1:1 Android CategoriesViewModel + CategoryAlbumsScreen)
    var categoryGroups by remember { mutableStateOf<List<CategoryGroup>>(emptyList()) }
    var selectedGroupId by rememberSaveable { mutableStateOf<Int?>(null) }
    var groupChannels by remember { mutableStateOf<Map<Int, CategoryGroupChannelsState>>(emptyMap()) }
    var groupsLoading by remember { mutableStateOf(false) }
    var groupsError by remember { mutableStateOf<String?>(null) }

    var openedCategory by remember { mutableStateOf<Pair<CategoryGroup, CategoryChannel?>?>(null) }
    var categoryInfo by remember { mutableStateOf<CategoryChannelInfo?>(null) }
    var categoryFilters by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var categorySort by remember { mutableIntStateOf(1) }
    var categoryPage by remember { mutableIntStateOf(1) }
    var categoryHasMore by remember { mutableStateOf(false) }
    var categoryAlbums by remember { mutableStateOf<List<Album>>(emptyList()) }
    var categoryAlbumsLoading by remember { mutableStateOf(false) }
    var categoryAlbumsLoadingMore by remember { mutableStateOf(false) }
    var categoryAlbumsError by remember { mutableStateOf<String?>(null) }

    // Rankings state (1:1 Android RankingsViewModel)
    var rankCategories by remember { mutableStateOf<List<RankCategory>>(emptyList()) }
    var selectedRankCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedRankingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var rankChartsCache by remember { mutableStateOf<Map<Int, List<RankBlock>>>(emptyMap()) }
    var rankLoading by remember { mutableStateOf(false) }
    var rankError by remember { mutableStateOf<String?>(null) }
    var rankCategoryMenuOpen by remember { mutableStateOf(false) }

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

    suspend fun <T> withOptionalAccount(block: suspend (Credentials?) -> T): T {
        val creds = graph.accounts.primaryCredentials()
        return try {
            block(creds)
        } catch (failure: XmlyException) {
            if (creds != null && failure.code == "login_expired") block(null) else throw failure
        }
    }

    fun updateChannelCache(pageId: Int, transform: (DiscoverChannelCache) -> DiscoverChannelCache) {
        val current = channelPages[pageId] ?: DiscoverChannelCache()
        channelPages = channelPages + (pageId to transform(current))
    }

    fun fetchChannelRanking(pageId: Int, categoryId: Int) {
        updateChannelCache(pageId) { it.copy(rankingLoading = true, rankingFailed = false) }
        scope.launch {
            try {
                val hot = graph.browse.hotRanking(categoryId)
                updateChannelCache(pageId) { it.copy(ranking = hot, rankingLoading = false, rankingFailed = false) }
            } catch (_: Throwable) {
                updateChannelCache(pageId) { it.copy(rankingLoading = false, rankingFailed = true) }
            }
        }
    }

    fun fetchChannelContent(pageId: Int, requestedTab: Int?, loadRankingIfMissing: Boolean = true) {
        updateChannelCache(pageId) { it.copy(loading = true, errorCode = null, tabId = requestedTab ?: it.tabId) }
        scope.launch {
            try {
                var tab = requestedTab
                var content = withOptionalAccount { graph.home.home(it, pageId, tab) }
                // 1:1 Android DiscoverViewModel: a channel with sub-tabs (e.g. 小说 -> 男生听 / 女生听)
                // automatically opens on its first sub-tab instead of leaving the page blank.
                val discoveredTabs = content.tabs
                if (discoveredTabs.isNotEmpty() && tab == null) {
                    tab = discoveredTabs.first().tabId
                    content = withOptionalAccount { graph.home.home(it, pageId, tab) }
                }
                updateChannelCache(pageId) { prev ->
                    val mergedTabs = discoveredTabs.ifEmpty {
                        content.tabs.ifEmpty { if (tab != null) prev.tabs else emptyList() }
                    }
                    prev.copy(
                        tabs = mergedTabs,
                        tabId = tab,
                        contents = prev.contents + (tab to content),
                        loading = false,
                        errorCode = null,
                    )
                }
            } catch (e: XmlyException) {
                updateChannelCache(pageId) { it.copy(loading = false, errorCode = e.code) }
            } catch (_: Throwable) {
                updateChannelCache(pageId) { it.copy(loading = false, errorCode = "network") }
            }
        }
        if (loadRankingIfMissing) {
            val prev = channelPages[pageId]
            if (prev?.ranking == null && prev?.rankingLoading != true) {
                val catId = channels.firstOrNull { it.pageId == pageId }?.categoryId ?: 0
                fetchChannelRanking(pageId, catId)
            }
        }
    }

    fun loadChannels(refresh: Boolean = false) {
        if (channelsLoading && !refresh) return
        scope.launch {
            channelsLoading = true
            channelsError = null
            try {
                val loaded = withOptionalAccount { graph.home.channels(it) }
                if (loaded.isEmpty()) throw XmlyException("empty_channels")
                channels = loaded
                val target = selectedPageId?.takeIf { id -> loaded.any { it.pageId == id } }
                    ?: loaded.first().pageId
                selectedPageId = target
                val existing = channelPages[target]
                if (refresh || existing?.content == null) {
                    fetchChannelContent(target, existing?.tabId, loadRankingIfMissing = true)
                } else if (existing.ranking == null && !existing.rankingLoading) {
                    val catId = loaded.firstOrNull { it.pageId == target }?.categoryId ?: 0
                    fetchChannelRanking(target, catId)
                }
            } catch (e: XmlyException) {
                channelsError = e.code
            } catch (_: Throwable) {
                channelsError = "network"
            } finally {
                channelsLoading = false
            }
        }
    }

    fun selectChannel(channel: HomeChannel) {
        selectedPageId = channel.pageId
        val existing = channelPages[channel.pageId]
        if (existing?.content == null && existing?.loading != true) {
            fetchChannelContent(channel.pageId, existing?.tabId, loadRankingIfMissing = true)
        } else if (existing?.ranking == null && existing?.rankingLoading != true) {
            fetchChannelRanking(channel.pageId, channel.categoryId ?: 0)
        }
    }

    fun selectSubTab(pageId: Int, tabId: Int) {
        val prev = channelPages[pageId] ?: DiscoverChannelCache()
        if (prev.tabId == tabId && prev.contents[tabId] != null) return
        updateChannelCache(pageId) { it.copy(tabId = tabId, errorCode = null) }
        if (prev.contents[tabId] == null) {
            fetchChannelContent(pageId, tabId, loadRankingIfMissing = false)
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
                allAlbumsStats = if (append) allAlbumsStats + listing.stats else listing.stats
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
        allAlbumsStats = emptyMap()
        loadAllAlbums(categoryId, 1, 1, append = false)
    }

    fun loadGroupChannels(groupId: Int, page: Int) {
        val prev = groupChannels[groupId] ?: CategoryGroupChannelsState()
        groupChannels = groupChannels + (groupId to prev.copy(loading = true, errorCode = null))
        scope.launch {
            try {
                val result = graph.discovery.categoryChannels(groupId, page)
                val existing = groupChannels[groupId] ?: CategoryGroupChannelsState()
                val merged = if (page == 1) result.items else (existing.items + result.items).distinctBy { it.channelId }
                groupChannels = groupChannels + (
                    groupId to existing.copy(
                        items = merged,
                        page = result.page,
                        hasMore = result.hasMore && result.items.isNotEmpty(),
                        loading = false,
                        errorCode = null,
                    )
                    )
            } catch (e: XmlyException) {
                val existing = groupChannels[groupId] ?: CategoryGroupChannelsState()
                groupChannels = groupChannels + (groupId to existing.copy(loading = false, errorCode = e.code))
            } catch (_: Throwable) {
                val existing = groupChannels[groupId] ?: CategoryGroupChannelsState()
                groupChannels = groupChannels + (groupId to existing.copy(loading = false, errorCode = "network"))
            }
        }
    }

    fun loadCategories() {
        scope.launch {
            groupsLoading = true
            groupsError = null
            try {
                val groups = graph.discovery.categoryGroups()
                categoryGroups = groups
                val activeId = selectedGroupId?.takeIf { id -> groups.any { it.id == id } } ?: groups.firstOrNull()?.id
                selectedGroupId = activeId
                if (activeId != null && groupChannels[activeId] == null) {
                    loadGroupChannels(activeId, 1)
                }
            } catch (e: XmlyException) {
                groupsError = e.code
            } catch (_: Throwable) {
                groupsError = "network"
            } finally {
                groupsLoading = false
            }
        }
    }

    fun fetchCategoryAlbums(
        group: CategoryGroup,
        channel: CategoryChannel?,
        sort: Int,
        filters: Map<Int, Int>,
        page: Int,
        append: Boolean,
    ) {
        scope.launch {
            if (append) categoryAlbumsLoadingMore = true else {
                categoryAlbumsLoading = true
                categoryAlbumsError = null
            }
            try {
                val listing = graph.discovery.categoryAlbums(
                    groupId = group.id,
                    metadataValueId = channel?.relationMetadataValueId,
                    page = page,
                    sort = sort,
                    metadata = filters,
                )
                categoryAlbums = if (append) (categoryAlbums + listing.items).distinctBy { it.id } else listing.items
                categoryPage = listing.page
                categoryHasMore = listing.hasMore
            } catch (e: XmlyException) {
                if (!append) categoryAlbumsError = e.code
            } catch (_: Throwable) {
                if (!append) categoryAlbumsError = "network"
            } finally {
                categoryAlbumsLoading = false
                categoryAlbumsLoadingMore = false
            }
        }
    }

    fun openCategoryAlbums(group: CategoryGroup, channel: CategoryChannel?) {
        openedCategory = group to channel
        categoryFilters = emptyMap()
        categorySort = 1
        categoryInfo = null
        categoryAlbums = emptyList()
        if (channel != null) {
            scope.launch {
                runCatching { categoryInfo = graph.discovery.categoryInfo(channel.relationMetadataValueId) }
            }
        }
        fetchCategoryAlbums(group, channel, sort = 1, filters = emptyMap(), page = 1, append = false)
    }

    fun loadRankings(rankingId: Int? = null, force: Boolean = false) {
        scope.launch {
            rankLoading = true
            rankError = null
            try {
                val tabs = if (rankCategories.isEmpty() || force) {
                    graph.discovery.rankTabs().filter { it.tabs.isNotEmpty() }
                } else {
                    rankCategories
                }
                rankCategories = tabs
                val activeCat = tabs.firstOrNull { it.id == selectedRankCategoryId } ?: tabs.firstOrNull()
                selectedRankCategoryId = activeCat?.id
                val targetRankingId = rankingId ?: activeCat?.tabs?.firstOrNull()?.rankingId
                selectedRankingId = targetRankingId
                if (targetRankingId != null && (force || rankChartsCache[targetRankingId] == null)) {
                    val blocks = graph.discovery.rankElements(targetRankingId)
                    rankChartsCache = rankChartsCache + (targetRankingId to blocks)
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

    // Reload personalized recommendations when the primary account changes
    LaunchedEffect(primaryAccountId) {
        if (channels.isNotEmpty()) {
            channelPages = emptyMap()
            loadChannels(refresh = true)
        }
    }

    LaunchedEffect(mode) {
        when (mode) {
            SharedDiscoverMode.Recommend -> if (channels.isEmpty() && !channelsLoading) loadChannels()
            SharedDiscoverMode.Categories -> if (categoryGroups.isEmpty() && !groupsLoading) loadCategories()
            SharedDiscoverMode.Rankings -> if (rankCategories.isEmpty() && !rankLoading) loadRankings(selectedRankingId)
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
                        else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                            val sec = fullRankingSection
                            val rankListState = rememberLazyListState()
                            val extraSide = ((maxWidth - 960.dp) / 2).coerceAtLeast(0.dp)
                            LazyColumn(
                                state = rankListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(rankListState, bottomPadding = 108.dp),
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding + extraSide,
                                    end = spec.pagePadding + extraSide,
                                    bottom = 108.dp,
                                ),
                            ) {
                                itemsIndexed(sec?.albums.orEmpty(), key = { _, a -> a.id }) { idx, album ->
                                    RankedAlbumRow(
                                        rank = idx + 1,
                                        album = album,
                                        stats = sec?.stats?.get(album.id),
                                        onClick = { onOpenAlbum(album.id) },
                                    )
                                }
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
                            val columns = if (spec.widthDp >= 1160.dp) 5 else if (spec.isDualPane) 4 else 3
                            val allAlbumsListState = rememberLazyListState()
                            LazyColumn(
                                state = allAlbumsListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(allAlbumsListState, bottomPadding = 108.dp),
                                contentPadding = PaddingValues(start = spec.pagePadding, end = spec.pagePadding, top = 8.dp, bottom = 108.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(allAlbumsList.chunked(columns)) { rowAlbums ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        for (album in rowAlbums) {
                                            SharedAlbumCard(
                                                album = album,
                                                stats = allAlbumsStats[album.id],
                                                onClick = { onOpenAlbum(album.id) },
                                                modifier = Modifier.weight(1f),
                                            )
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
                            selectChannel(ch)
                        },
                        contentPadding = PaddingValues(horizontal = spec.pagePadding),
                    )
                    SharedMediaHairlineDivider(startIndent = 0.dp, endIndent = 0.dp)
                }

                val activePageId = selectedPageId
                val activeChannelIdx = channels.indexOfFirst { it.pageId == activePageId }
                val activeChannel = channels.getOrNull(activeChannelIdx)
                val channelState = activePageId?.let { channelPages[it] }

                val subTabs = channelState?.tabs.orEmpty()
                if (subTabs.isNotEmpty() && activePageId != null) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(subTabs, key = { it.tabId }) { tab ->
                            SharedBrowseChip(
                                label = tab.title,
                                selected = tab.tabId == channelState?.tabId,
                                onClick = { selectSubTab(activePageId, tab.tabId) },
                            )
                        }
                    }
                }

                when {
                    channelsError != null && channels.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                        SharedRetryCard(
                            message = stringResource(listenErrorRes(channelsError)),
                            onRetry = { loadChannels(refresh = true) },
                        )
                    }
                    channelsLoading && channels.isEmpty() -> SharedListSkeleton(
                        modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                        rows = 6,
                    )
                    channelState == null || (channelState.loading && channelState.content == null) -> SharedListSkeleton(
                        modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                        rows = 6,
                    )
                    channelState.errorCode != null && channelState.content == null -> Box(Modifier.padding(spec.pagePadding)) {
                        SharedRetryCard(
                            message = stringResource(listenErrorRes(channelState.errorCode)),
                            onRetry = {
                                if (activePageId != null) fetchChannelContent(activePageId, channelState.tabId, loadRankingIfMissing = true)
                            },
                        )
                    }
                    else -> {
                        val content = channelState.content
                        val sections = content?.sections.orEmpty().filter { !it.ranking && it.albums.isNotEmpty() }
                        val inlineRankingSection = content?.sections.orEmpty().firstOrNull { it.ranking && it.albums.isNotEmpty() }
                        val ranking = channelState.ranking
                            ?: inlineRankingSection?.let { HotRanking(it, wholeSite = false) }
                        val hasRanking = ranking != null && ranking.section.albums.isNotEmpty()
                        val isRecommendedChannel = activeChannelIdx == 0
                        val activeCatId = activeChannel?.categoryId ?: 0

                        val featured = sections.firstOrNull()
                        val shelves = if (featured != null) sections.drop(1) else sections
                        val gridColumns = if (spec.widthDp >= 1200.dp) 5 else if (spec.isDualPane) 4 else 3
                        val visualColumns = if (spec.widthDp >= 1160.dp) 4 else if (spec.isDualPane) 3 else 2

                        if (sections.isEmpty() && !hasRanking) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(Res.string.discover_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            // Full-width editorial flow: 2 balanced rows of featured picks (or 1 visual hero row
                            // on genre channels), followed directly by a borderless 2-column Top 6 hot ranking
                            // and any remaining overflow shelves — zero title collisions and zero uneven voids.
                            val heroCount = if (isRecommendedChannel) gridColumns * 2 else visualColumns
                            val featuredOverflow = if (featured != null && shelves.isEmpty() && featured.albums.size > heroCount) {
                                featured.albums.drop(heroCount)
                            } else {
                                emptyList()
                            }

                            val discoverListState = rememberLazyListState()
                            LazyColumn(
                                state = discoverListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(discoverListState, bottomPadding = 112.dp),
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding,
                                    end = spec.pagePadding,
                                    top = 10.dp,
                                    bottom = 112.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
                                if (featured != null) {
                                    item(key = "featured-${activePageId}-${channelState.tabId}") {
                                        FeaturedHeroBlock(
                                            section = featured,
                                            limit = heroCount,
                                            compactCards = isRecommendedChannel,
                                            columns = if (isRecommendedChannel) gridColumns else visualColumns,
                                            onAllAlbums = { catId, title -> openAllAlbums(catId, title) },
                                            onOpenAlbum = onOpenAlbum,
                                        )
                                    }
                                }
                                if (hasRanking) {
                                    item(key = "ranking-${activePageId}") {
                                        HotRankingCardBlock(
                                            ranking = ranking!!,
                                            twoColumn = spec.isDualPane,
                                            onFullRanking = {
                                                val fallback = ranking.section.title.ifBlank { activeChannel?.title.orEmpty() }
                                                openFullRanking(activeCatId, fallback)
                                            },
                                            onOpenAlbum = onOpenAlbum,
                                        )
                                    }
                                } else if (channelState.rankingFailed && activePageId != null) {
                                    item(key = "ranking-retry-${activePageId}") {
                                        SharedBrowseChip(
                                            label = stringResource(Res.string.action_retry),
                                            selected = false,
                                            onClick = { fetchChannelRanking(activePageId, activeCatId) },
                                        )
                                    }
                                }

                                if (featuredOverflow.isNotEmpty() && featured != null) {
                                    item(key = "featured-overflow-${activePageId}-${channelState.tabId}") {
                                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                            featuredOverflow.chunked(gridColumns).forEach { rowAlbums ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                ) {
                                                    for (album in rowAlbums) {
                                                        SharedAlbumCard(
                                                            album = album,
                                                            stats = featured.stats[album.id],
                                                            compactTitle = isRecommendedChannel,
                                                            onClick = { onOpenAlbum(album.id) },
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                    repeat(gridColumns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                                                }
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(shelves, key = { idx, s -> "shelf-$idx-${s.title}-${s.albums.firstOrNull()?.id}" }) { _, section ->
                                    val sectionTitle = section.title.ifBlank { stringResource(Res.string.discover_section_default) }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        DiscoverSectionHeaderRow(
                                            title = sectionTitle,
                                            actionLabel = section.moreCategoryId?.let { stringResource(Res.string.browse_all_albums) },
                                            onAction = section.moreCategoryId?.let { catId ->
                                                { openAllAlbums(catId, sectionTitle) }
                                            },
                                        )
                                        section.albums.chunked(gridColumns).forEach { rowAlbums ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                for (album in rowAlbums) {
                                                    SharedAlbumCard(
                                                        album = album,
                                                        stats = section.stats[album.id],
                                                        onClick = { onOpenAlbum(album.id) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                repeat(gridColumns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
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
                val opened = openedCategory
                if (opened != null) {
                    val (activeGroup, activeChannel) = opened
                    val headerTitle = activeChannel?.title ?: stringResource(Res.string.category_featured, activeGroup.title)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = spec.pagePadding, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SharedTopGlassIconButton(
                            icon = SharedIcons.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                            onClick = { openedCategory = null; categoryAlbums = emptyList(); categoryInfo = null },
                        )
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        if (categoryFilters.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    categoryFilters = emptyMap()
                                    fetchCategoryAlbums(activeGroup, activeChannel, categorySort, emptyMap(), 1, false)
                                },
                            ) {
                                Text(stringResource(Res.string.filter_reset))
                            }
                        }
                    }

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
                            fetchCategoryAlbums(activeGroup, activeChannel, nextSort, categoryFilters, 1, false)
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
                                                fetchCategoryAlbums(activeGroup, activeChannel, categorySort, next, 1, false)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when {
                        categoryAlbumsLoading -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        categoryAlbumsError != null -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(categoryAlbumsError)),
                                onRetry = { fetchCategoryAlbums(activeGroup, activeChannel, categorySort, categoryFilters, 1, false) },
                            )
                        }
                        categoryAlbums.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.browse_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            val columns = if (spec.widthDp >= 1160.dp) 5 else if (spec.isDualPane) 4 else 3
                            val discoverListState = rememberLazyListState()
                            LazyColumn(
                                state = discoverListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(discoverListState, bottomPadding = 112.dp),
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding,
                                    end = spec.pagePadding,
                                    top = 8.dp,
                                    bottom = 112.dp,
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
                                            if (categoryAlbumsLoadingMore) {
                                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                            } else {
                                                TextButton(
                                                    onClick = {
                                                        fetchCategoryAlbums(
                                                            activeGroup,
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
                    }
                } else {
                    // 1:1 Android CategoriesView: horizontal group chips + featured card + cover channel grid
                    if (categoryGroups.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(categoryGroups, key = { it.id }) { group ->
                                SharedBrowseChip(
                                    label = group.title,
                                    selected = group.id == selectedGroupId,
                                    onClick = {
                                        selectedGroupId = group.id
                                        if (groupChannels[group.id] == null) {
                                            loadGroupChannels(group.id, 1)
                                        }
                                    },
                                )
                            }
                        }
                    }

                    val activeGroup = categoryGroups.firstOrNull { it.id == selectedGroupId }
                    val chState = activeGroup?.let { groupChannels[it.id] }
                    val displayChannels = chState?.items?.takeIf { it.isNotEmpty() } ?: activeGroup?.channels.orEmpty()

                    when {
                        groupsLoading && categoryGroups.isEmpty() -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        groupsError != null && categoryGroups.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(groupsError)),
                                onRetry = { loadCategories() },
                            )
                        }
                        activeGroup == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.discover_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        chState?.errorCode != null && displayChannels.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(chState.errorCode)),
                                onRetry = { loadGroupChannels(activeGroup.id, 1) },
                            )
                        }
                        chState?.loading == true && displayChannels.isEmpty() -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        else -> {
                            val cols = if (spec.widthDp >= 1120.dp) 4 else if (spec.isDualPane) 3 else 2
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                val catsListState = rememberLazyListState()
                                val extraSide = ((maxWidth - 1040.dp) / 2).coerceAtLeast(0.dp)
                                LazyColumn(
                                    state = catsListState,
                                    modifier = Modifier.fillMaxSize().xmVerticalScrollbar(catsListState, bottomPadding = 112.dp),
                                    contentPadding = PaddingValues(
                                        start = spec.pagePadding + extraSide,
                                        end = spec.pagePadding + extraSide,
                                        top = 10.dp,
                                        bottom = 112.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    item(key = "cat-featured-${activeGroup.id}") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(palette.cardSurface)
                                                .sharedPressable(
                                                    hoverShape = RoundedCornerShape(16.dp),
                                                    onClick = { openCategoryAlbums(activeGroup, null) },
                                                )
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            SharedSettingsToneBadge(
                                                icon = SharedIcons.Outlined.AutoAwesome,
                                                tone = SharedSettingsTone.Listen,
                                            )
                                            Text(
                                                text = stringResource(Res.string.category_featured, activeGroup.title),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                imageVector = SharedIcons.Outlined.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }

                                    items(displayChannels.chunked(cols)) { rowChannels ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            for (ch in rowChannels) {
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 56.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(palette.cardSurface)
                                                        .sharedPressable(
                                                            hoverShape = RoundedCornerShape(14.dp),
                                                            onClick = { openCategoryAlbums(activeGroup, ch) },
                                                        )
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    if (!ch.coverUrl.isNullOrBlank()) {
                                                        SharedArtworkImage(
                                                            url = ch.coverUrl,
                                                            shape = RoundedCornerShape(9.dp),
                                                            fallbackIcon = SharedIcons.Outlined.Headphones,
                                                            fallbackIconSize = 18.dp,
                                                            modifier = Modifier.size(36.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = ch.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                            repeat(cols - rowChannels.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }

                                    if (chState?.hasMore == true) {
                                        item(key = "group-channels-more-${activeGroup.id}") {
                                            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                                if (chState.loading) {
                                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                                } else {
                                                    TextButton(onClick = { loadGroupChannels(activeGroup.id, chState.page + 1) }) {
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

            SharedDiscoverMode.Rankings -> {
                // 1:1 Android RankingsView: single row with category dropdown pill + chart sub-tabs
                val activeCat = rankCategories.firstOrNull { it.id == selectedRankCategoryId } ?: rankCategories.firstOrNull()
                if (rankCategories.isNotEmpty() && activeCat != null) {
                    val arrowDeg by animateFloatAsState(
                        targetValue = if (rankCategoryMenuOpen) 180f else 0f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "rankCatArrow",
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "rank-category-dropdown") {
                            Box {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 34.dp)
                                        .clip(CircleShape)
                                        .background(palette.softSurface)
                                        .sharedQuietClickable(hoverShape = CircleShape) { rankCategoryMenuOpen = true }
                                        .padding(start = 13.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = activeCat.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = SharedIcons.Filled.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = arrowDeg },
                                    )
                                }
                                SharedMenu(
                                    expanded = rankCategoryMenuOpen,
                                    onDismissRequest = { rankCategoryMenuOpen = false },
                                ) {
                                    rankCategories.forEach { cat ->
                                        SharedMenuChoice(
                                            text = cat.title,
                                            selected = cat.id == activeCat.id,
                                            onClick = {
                                                rankCategoryMenuOpen = false
                                                selectedRankCategoryId = cat.id
                                                loadRankings(cat.tabs.firstOrNull()?.rankingId)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        items(activeCat.tabs, key = { it.rankingId }) { tab ->
                            SharedBrowseChip(
                                label = tab.title,
                                selected = tab.rankingId == selectedRankingId,
                                onClick = { loadRankings(tab.rankingId) },
                            )
                        }
                    }
                }

                val currentBlocks = selectedRankingId?.let { rankChartsCache[it] }.orEmpty()
                val visibleBlocks = remember(currentBlocks) {
                    currentBlocks.filter { (it.contentType == 2 && it.albums.isNotEmpty()) || (it.contentType == 3 && it.anchors.isNotEmpty()) }
                }

                when {
                    rankLoading && visibleBlocks.isEmpty() -> SharedListSkeleton(
                        modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                        rows = 6,
                    )
                    rankError != null && visibleBlocks.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                        SharedRetryCard(
                            message = stringResource(listenErrorRes(rankError)),
                            onRetry = { loadRankings(selectedRankingId, force = rankCategories.isEmpty()) },
                        )
                    }
                    visibleBlocks.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(Res.string.discover_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {
                        val activeTab = activeCat?.tabs?.firstOrNull { it.rankingId == selectedRankingId }
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            val rankingsListState = rememberLazyListState()
                            val extraSide = ((maxWidth - 960.dp) / 2).coerceAtLeast(0.dp)
                            LazyColumn(
                                state = rankingsListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(rankingsListState, bottomPadding = 112.dp),
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding + extraSide,
                                    end = spec.pagePadding + extraSide,
                                    top = 8.dp,
                                    bottom = 112.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                visibleBlocks.forEachIndexed { blockIdx, block ->
                                    val blockTitle = block.title.ifBlank { if (blockIdx == 0) activeTab?.title.orEmpty() else "" }
                                    if (blockTitle.isNotBlank()) {
                                        item(key = "rank-title-${block.rankingId}-$blockIdx") {
                                            Text(
                                                text = blockTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(top = if (blockIdx == 0) 4.dp else 16.dp, bottom = 4.dp),
                                            )
                                        }
                                    }
                                    if (block.contentType == 2) {
                                        itemsIndexed(block.albums, key = { _, a -> "rank-a-${block.rankingId}-$blockIdx-${a.id}" }) { idx, album ->
                                            RankedAlbumRow(
                                                rank = block.positions[album.id] ?: (idx + 1),
                                                album = album,
                                                stats = block.stats[album.id],
                                                onClick = { onOpenAlbum(album.id) },
                                            )
                                        }
                                    } else {
                                        itemsIndexed(block.anchors, key = { _, a -> "rank-u-${block.rankingId}-$blockIdx-${a.uid}" }) { idx, anchor ->
                                            RankedAnchorRow(
                                                rank = block.positions[anchor.uid] ?: (idx + 1),
                                                anchor = anchor,
                                                onClick = { onOpenAnchor(anchor.uid) },
                                            )
                                        }
                                    }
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
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            if (searchHistory.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SharedSearchSectionHeader(
                                        title = stringResource(Res.string.search_history),
                                        actionLabel = stringResource(Res.string.search_history_clear),
                                        onAction = { saveHistory(emptyList()) },
                                    )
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
                            }
                            if (hotWords.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SharedSearchSectionHeader(
                                        title = stringResource(Res.string.search_hot),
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
                            val listenSearchListState = rememberLazyListState()
                            LazyColumn(
                                state = listenSearchListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(listenSearchListState, bottomPadding = 112.dp),
                                contentPadding = PaddingValues(end = 10.dp, bottom = 112.dp),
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
private fun DiscoverSectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun FeaturedHeroBlock(
    section: AlbumSection,
    limit: Int,
    compactCards: Boolean,
    columns: Int,
    onAllAlbums: (Int, String) -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val title = section.title.ifBlank { stringResource(Res.string.discover_section_default) }
    val itemsToShow = section.albums.take(limit)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DiscoverSectionHeaderRow(
            title = title,
            actionLabel = section.moreCategoryId?.let { stringResource(Res.string.browse_all_albums) },
            onAction = section.moreCategoryId?.let { catId -> { onAllAlbums(catId, title) } },
        )
        if (compactCards) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                itemsToShow.chunked(columns).forEach { rowAlbums ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        for (album in rowAlbums) {
                            SharedAlbumCard(
                                album = album,
                                stats = section.stats[album.id],
                                compactTitle = true,
                                onClick = { onOpenAlbum(album.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        } else {
            // Visual hero cards with subtle bottom gradient scrim (mirrors Android FeaturedCarousel feel)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                itemsToShow.chunked(columns).forEach { rowAlbums ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        for (album in rowAlbums) {
                            FeaturedVisualCard(
                                album = album,
                                stats = section.stats[album.id],
                                onClick = { onOpenAlbum(album.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedVisualCard(
    album: Album,
    stats: AlbumStats?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1.22f)
            .clip(RoundedCornerShape(18.dp))
            .sharedPressable(hoverShape = RoundedCornerShape(18.dp), onClick = onClick),
    ) {
        SharedArtworkImage(
            url = album.coverUrl,
            shape = RoundedCornerShape(18.dp),
            fallbackIcon = SharedIcons.Outlined.Headphones,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.72f),
                        ),
                    ),
                ),
        )
        stats?.playCount?.takeIf { it > 0L }?.let { plays ->
            SharedPlayCountBadge(
                count = plays,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (album.artist.isNotBlank()) {
                Text(
                    text = album.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Borderless editorial HotRanking section matching `ui.md` §2.1 & §4.3:
 * wide screens display a balanced 2-column Top 6 (left #1–#3, right #4–#6) directly on the page canvas
 * with text-aligned hairlines; compact screens display a single-column Top 5.
 */
@Composable
private fun HotRankingCardBlock(
    ranking: HotRanking,
    twoColumn: Boolean,
    onFullRanking: () -> Unit,
    onOpenAlbum: (String) -> Unit,
) {
    val section = ranking.section
    val useTwoColumns = twoColumn && section.albums.size >= 4
    val items = section.albums.take(if (useTwoColumns) 6 else 5)
    val heading = if (ranking.wholeSite) {
        stringResource(Res.string.discover_ranking_whole)
    } else {
        section.title.ifBlank { stringResource(Res.string.discover_ranking_default) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DiscoverSectionHeaderRow(
            title = heading,
            actionLabel = stringResource(Res.string.ranking_full),
            onAction = onFullRanking,
        )
        if (useTwoColumns) {
            val leftItems = items.take(3)
            val rightItems = items.drop(3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    leftItems.forEachIndexed { idx, album ->
                        RankedAlbumRow(
                            rank = idx + 1,
                            album = album,
                            stats = section.stats[album.id],
                            showDivider = idx < leftItems.lastIndex,
                            onClick = { onOpenAlbum(album.id) },
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    rightItems.forEachIndexed { idx, album ->
                        RankedAlbumRow(
                            rank = leftItems.size + idx + 1,
                            album = album,
                            stats = section.stats[album.id],
                            showDivider = idx < rightItems.lastIndex,
                            onClick = { onOpenAlbum(album.id) },
                        )
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEachIndexed { idx, album ->
                    RankedAlbumRow(
                        rank = idx + 1,
                        album = album,
                        stats = section.stats[album.id],
                        showDivider = idx < items.lastIndex,
                        onClick = { onOpenAlbum(album.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RankedAlbumRow(
    rank: Int?,
    album: Album,
    stats: AlbumStats? = null,
    showDivider: Boolean = true,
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
                    fontWeight = FontWeight.Bold,
                    color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(30.dp),
                )
            }
            SharedArtworkImage(
                url = album.coverUrl,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(50.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val playLabel = stats?.playCount?.takeIf { it > 0L }?.let { formatSharedCount(it) }
                val sub = listOfNotNull(
                    album.artist.ifBlank { album.intro }.takeIf { it.isNotBlank() },
                    playLabel,
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (showDivider) {
            SharedMediaHairlineDivider(startIndent = if (rank != null) 92.dp else 62.dp)
        }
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
                    fontWeight = FontWeight.Bold,
                    color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(30.dp),
                )
            }
            SharedArtworkImage(
                url = anchor.avatarUrl,
                shape = CircleShape,
                fallbackIcon = SharedIcons.Filled.Person,
                modifier = Modifier.size(46.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = anchor.nickname,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val fansLabel = anchor.fans?.toLong()?.takeIf { it > 0L }?.let { formatSharedCount(it) }
                val sub = listOfNotNull(
                    anchor.intro.takeIf { it.isNotBlank() },
                    fansLabel,
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        SharedMediaHairlineDivider(startIndent = if (rank != null) 88.dp else 58.dp)
    }
}
