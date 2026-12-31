package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AnchorProfile
import io.github.marckuku.listentime.core.model.CategoryChannel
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
import io.github.marckuku.listentime.shared.generated.resources.discover_empty
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_categories
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_rankings
import io.github.marckuku.listentime.shared.generated.resources.discover_mode_recommend
import io.github.marckuku.listentime.shared.generated.resources.discover_section_default
import io.github.marckuku.listentime.shared.generated.resources.search_clear
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.search_hint
import io.github.marckuku.listentime.shared.generated.resources.search_hot
import io.github.marckuku.listentime.shared.generated.resources.search_kind_album
import io.github.marckuku.listentime.shared.generated.resources.search_kind_all
import io.github.marckuku.listentime.shared.generated.resources.search_kind_anchor
import io.github.marckuku.listentime.shared.generated.resources.search_kind_track
import io.github.marckuku.listentime.shared.generated.resources.search_submit
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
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

/**
 * Cross-platform Audiobook Discover hub (`推荐 / 分类 / 排行 / 搜索`) wired directly to [AppGraph] protocol clients.
 * Adapts grid columns and horizontal density via [LocalWindowSpec].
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
    var mode by rememberSaveable { mutableStateOf(SharedDiscoverMode.Recommend) }

    LaunchedEffect(searchTriggerNonce) {
        if (searchTriggerNonce > 0) {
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

    // Categories state
    var categoryGroups by remember { mutableStateOf<List<CategoryGroup>>(emptyList()) }
    var selectedChannel by remember { mutableStateOf<Pair<Int, CategoryChannel>?>(null) }
    var categoryAlbums by remember { mutableStateOf<List<Album>>(emptyList()) }
    var categoryLoading by remember { mutableStateOf(false) }
    var categoryError by remember { mutableStateOf<String?>(null) }

    // Rankings state
    var rankCategories by remember { mutableStateOf<List<RankCategory>>(emptyList()) }
    var selectedRankCategoryId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedRankingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var rankBlocks by remember { mutableStateOf<List<RankBlock>>(emptyList()) }
    var rankLoading by remember { mutableStateOf(false) }
    var rankError by remember { mutableStateOf<String?>(null) }

    // Search state
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchKind by rememberSaveable { mutableStateOf(SearchKind.All) }
    var hotWords by remember { mutableStateOf<List<HotWord>>(emptyList()) }
    var searchPage by remember { mutableStateOf<SearchPage?>(null) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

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

    fun loadCategoryChannel(groupId: Int, channel: CategoryChannel) {
        selectedChannel = groupId to channel
        scope.launch {
            categoryLoading = true
            categoryError = null
            try {
                val listing = graph.discovery.categoryAlbums(
                    groupId = groupId,
                    metadataValueId = channel.relationMetadataValueId,
                    page = 1,
                )
                categoryAlbums = listing.items
            } catch (e: XmlyException) {
                categoryError = e.code
            } catch (_: Throwable) {
                categoryError = "network"
            } finally {
                categoryLoading = false
            }
        }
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

    fun runSearch(keyword: String, kind: SearchKind) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        searchQuery = trimmed
        searchKind = kind
        scope.launch {
            searchLoading = true
            searchError = null
            try {
                searchPage = graph.search.search(trimmed, kind = kind, page = 1)
            } catch (e: XmlyException) {
                searchError = e.code
            } catch (_: Throwable) {
                searchError = "network"
            } finally {
                searchLoading = false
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
                            val columns = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding,
                                    end = spec.pagePadding,
                                    top = 8.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                items(sections) { section ->
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = section.title.ifBlank { stringResource(Res.string.discover_section_default) },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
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
                            onClick = { selectedChannel = null; categoryAlbums = emptyList() },
                        )
                        Text(
                            text = activeChannel.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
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
                                onRetry = { loadCategoryChannel(activeGroupId, activeChannel) },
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
                                                            onClick = { loadCategoryChannel(group.id, ch) },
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
