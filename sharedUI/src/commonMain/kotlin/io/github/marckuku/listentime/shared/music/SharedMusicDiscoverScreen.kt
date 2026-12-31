package io.github.marckuku.listentime.shared.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.model.MusicAlbum
import io.github.marckuku.listentime.core.model.MusicArtist
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.MusicSheet
import io.github.marckuku.listentime.core.model.PluginMedia
import io.github.marckuku.listentime.core.plugin.InstalledPlugin
import io.github.marckuku.listentime.core.plugin.SearchType
import io.github.marckuku.listentime.core.plugin.SheetGroup
import io.github.marckuku.listentime.core.plugin.SheetTag
import io.github.marckuku.listentime.core.plugin.SheetTags
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_plugins_hint
import io.github.marckuku.listentime.shared.generated.resources.error_plugin_source
import io.github.marckuku.listentime.shared.generated.resources.music_add_to_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_empty
import io.github.marckuku.listentime.shared.generated.resources.music_empty_resolvers_only
import io.github.marckuku.listentime.shared.generated.resources.music_import_plugin
import io.github.marckuku.listentime.shared.generated.resources.music_like
import io.github.marckuku.listentime.shared.generated.resources.music_mode_ranking
import io.github.marckuku.listentime.shared.generated.resources.music_mode_recommend
import io.github.marckuku.listentime.shared.generated.resources.music_nothing
import io.github.marckuku.listentime.shared.generated.resources.music_search_all_capsule
import io.github.marckuku.listentime.shared.generated.resources.music_search_all_title
import io.github.marckuku.listentime.shared.generated.resources.music_search_hint
import io.github.marckuku.listentime.shared.generated.resources.music_tab_albums
import io.github.marckuku.listentime.shared.generated.resources.music_tab_songs
import io.github.marckuku.listentime.shared.generated.resources.music_tag_all
import io.github.marckuku.listentime.shared.generated.resources.music_tag_default
import io.github.marckuku.listentime.shared.generated.resources.music_type_artist
import io.github.marckuku.listentime.shared.generated.resources.music_type_lyric
import io.github.marckuku.listentime.shared.generated.resources.music_type_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_unsupported
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.search_history
import io.github.marckuku.listentime.shared.generated.resources.search_history_clear
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.generated.resources.search_submit
import io.github.marckuku.listentime.shared.listen.SharedAddToSheetDialog
import io.github.marckuku.listentime.shared.listen.SharedRetryCard
import io.github.marckuku.listentime.shared.listen.formatTrackDuration
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedGlassPill
import io.github.marckuku.listentime.shared.ui.SharedListSkeleton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuChoice
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSearchSectionHeader
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jetbrains.compose.resources.stringResource

enum class SharedMusicMode {
    Recommend,
    Charts,
    Search,
}

sealed interface SharedMusicDetailTarget {
    data class Sheet(val sheet: MusicSheet, val isTopList: Boolean = false) : SharedMusicDetailTarget
    data class Album(val album: MusicAlbum) : SharedMusicDetailTarget
    data class Artist(val artist: MusicArtist) : SharedMusicDetailTarget
}

private const val MusicHistoryKvName = "music-search-history"
private const val MusicHistoryKey = "items"
private const val MaxMusicHistory = 15
private const val AggregateSearchSentinel = "__aggregate__"

private fun InstalledPlugin.declaredSearchTypes(): List<SearchType> {
    val declared = (info.declared["supportedSearchType"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.let(SearchType::fromKey) }
    return if (declared.isNullOrEmpty()) SearchType.entries else declared
}

/**
 * 1:1 Shared cross-platform Music hub (`推荐 / 榜单 / 搜索`) compatible with MusicFree, LX, and Ceru plugins:
 * - Recommend: full tag group picker dialog + paged sheet square (`isEnd` pagination)
 * - Charts: grouped plugin top lists
 * - Search: multi-source aggregate search + dynamic plugin `supportedSearchType`, persistent search history,
 *   pagination, and per-song Add-to-Sheet / Download actions.
 */
@Composable
fun SharedMusicDiscoverScreen(
    graph: AppGraph,
    searchTriggerNonce: Int,
    currentSongKey: String?,
    onOpenDetail: (SharedMusicDetailTarget) -> Unit,
    onOpenPlugins: () -> Unit,
    onPlaySong: (MusicItem, List<MusicItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    var historyStore by remember(graph) { mutableStateOf<KeyValueStore?>(null) }
    val pluginsState by graph.plugins.plugins.collectAsState()
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val downloadTasks by graph.downloads.list.collectAsState()
    val downloadStateByKey = remember(downloadTasks) {
        downloadTasks.associate { it.trackId to it.state }
    }

    val allPlugins = pluginsState.orEmpty()
    val enabledPlugins = allPlugins.filter { it.enabled }
    val catalogPlugins = enabledPlugins.filter { it.isCatalog }

    var mode by rememberSaveable { mutableStateOf(SharedMusicMode.Recommend) }
    var selectedPlatform by rememberSaveable { mutableStateOf<String?>(null) }
    var searchSourcePlatform by rememberSaveable { mutableStateOf<String?>(AggregateSearchSentinel) }
    var sourceMenuExpanded by remember { mutableStateOf(false) }
    var searchSourceMenuExpanded by remember { mutableStateOf(false) }
    var showAllTagsDialog by remember { mutableStateOf(false) }
    var addToSheetSong by remember { mutableStateOf<MusicItem?>(null) }

    LaunchedEffect(searchTriggerNonce) {
        if (searchTriggerNonce > 0) {
            mode = SharedMusicMode.Search
        }
    }

    LaunchedEffect(mode, searchTriggerNonce) {
        if (mode == SharedMusicMode.Search) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val searchCapablePlugins = remember(catalogPlugins) {
        catalogPlugins.filter { "search" in it.info.methods }
    }
    val eligiblePlugins = when (mode) {
        SharedMusicMode.Recommend -> catalogPlugins.filter { "getRecommendSheetsByTag" in it.info.methods }
        SharedMusicMode.Charts -> catalogPlugins.filter { "getTopLists" in it.info.methods }
        SharedMusicMode.Search -> searchCapablePlugins
    }
    val activePlugin: InstalledPlugin? = eligiblePlugins.firstOrNull { it.platform == selectedPlatform }
        ?: eligiblePlugins.firstOrNull()
        ?: catalogPlugins.firstOrNull()

    val isAggregateSearch = mode == SharedMusicMode.Search &&
        searchCapablePlugins.size > 1 &&
        (searchSourcePlatform == null || searchSourcePlatform == AggregateSearchSentinel)
    val activeSearchPlugin: InstalledPlugin? = if (isAggregateSearch) {
        null
    } else {
        searchCapablePlugins.firstOrNull { it.platform == searchSourcePlatform }
            ?: searchCapablePlugins.firstOrNull()
    }

    val availableSearchTypes = remember(isAggregateSearch, activeSearchPlugin, searchCapablePlugins) {
        if (isAggregateSearch) {
            val union = searchCapablePlugins.flatMap { it.declaredSearchTypes() }.toSet()
            SearchType.entries.filter { it in union }.ifEmpty { SearchType.entries }
        } else {
            activeSearchPlugin?.declaredSearchTypes().orEmpty().ifEmpty { SearchType.entries }
        }
    }

    // Recommend state (with pagination)
    var sheetTags by remember { mutableStateOf<SheetTags?>(null) }
    var selectedTag by remember { mutableStateOf<SheetTag?>(null) }
    var recommendSheets by remember { mutableStateOf<List<MusicSheet>>(emptyList()) }
    var recommendPage by remember { mutableIntStateOf(1) }
    var recommendIsEnd by remember { mutableStateOf(true) }
    var recommendLoading by remember { mutableStateOf(false) }
    var recommendLoadingMore by remember { mutableStateOf(false) }
    var recommendError by remember { mutableStateOf(false) }

    // Charts state
    var topLists by remember { mutableStateOf<List<SheetGroup>>(emptyList()) }
    var chartsLoading by remember { mutableStateOf(false) }
    var chartsError by remember { mutableStateOf(false) }

    // Search state + persistent history + pagination
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchType by rememberSaveable { mutableStateOf(SearchType.Music) }
    var searchHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(graph) {
        val (store, loaded) = withContext(Dispatchers.IO) {
            val s = graph.kvFactory.open(MusicHistoryKvName)
            val items = s.getString(MusicHistoryKey, null)
                ?.split('\u001F')
                ?.filter { it.isNotBlank() }
                .orEmpty()
            s to items
        }
        historyStore = store
        searchHistory = loaded
    }
    var searchResults by remember { mutableStateOf<List<PluginMedia>>(emptyList()) }
    var searchPageNum by remember { mutableIntStateOf(1) }
    var searchIsEnd by remember { mutableStateOf(true) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchLoadingMore by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    var searchPerformed by remember { mutableStateOf(false) }

    LaunchedEffect(availableSearchTypes) {
        if (searchType !in availableSearchTypes) {
            searchType = availableSearchTypes.first()
        }
    }

    fun saveHistory(next: List<String>) {
        searchHistory = next
        val store = historyStore
        scope.launch(Dispatchers.IO) {
            val target = store ?: graph.kvFactory.open(MusicHistoryKvName).also { historyStore = it }
            target.edit {
                if (next.isEmpty()) remove(MusicHistoryKey)
                else putString(MusicHistoryKey, next.joinToString("\u001F"))
            }
        }
    }

    fun recordHistory(term: String) {
        val cleaned = term.trim()
        if (cleaned.isEmpty()) return
        saveHistory((listOf(cleaned) + searchHistory.filterNot { it == cleaned }).take(MaxMusicHistory))
    }

    fun loadRecommend(platform: String, tag: SheetTag?, page: Int = 1, append: Boolean = false) {
        scope.launch {
            if (append) recommendLoadingMore = true else {
                recommendLoading = true
                recommendError = false
            }
            try {
                val shouldLoadTags = !append && sheetTags == null
                val (loadedTags, res) = coroutineScope {
                    val tagsJob = if (shouldLoadTags) {
                        async { runCatching { graph.musicCatalog.sheetTags(platform) }.getOrNull() }
                    } else null
                    val sheetsJob = async { graph.musicCatalog.sheets(platform, tag, page = page) }
                    tagsJob?.await() to sheetsJob.await()
                }
                if (shouldLoadTags && loadedTags != null) {
                    sheetTags = loadedTags
                }
                recommendSheets = if (append) (recommendSheets + res.items).distinctBy { "${it.platform}:${it.id}" } else res.items
                recommendPage = page
                recommendIsEnd = res.isEnd
            } catch (_: Throwable) {
                if (!append) recommendError = true
            } finally {
                recommendLoading = false
                recommendLoadingMore = false
            }
        }
    }

    fun loadCharts(platform: String) {
        scope.launch {
            chartsLoading = true
            chartsError = false
            try {
                topLists = graph.musicCatalog.topLists(platform)
            } catch (_: Throwable) {
                chartsError = true
            } finally {
                chartsLoading = false
            }
        }
    }

    fun runSearch(query: String, type: SearchType, page: Int = 1, append: Boolean = false) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        searchQuery = trimmed
        searchType = type
        searchPerformed = true
        if (!append) recordHistory(trimmed)
        scope.launch {
            if (append) searchLoadingMore = true else {
                searchLoading = true
                searchError = false
            }
            try {
                if (isAggregateSearch) {
                    val targets = searchCapablePlugins.filter { type in it.declaredSearchTypes() }
                    val batches = coroutineScope {
                        targets.map { plugin ->
                            async {
                                try {
                                    graph.musicCatalog.search(plugin.platform, trimmed, page = page, type = type)
                                } catch (c: CancellationException) {
                                    throw c
                                } catch (_: Throwable) {
                                    null
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                    // Round-robin interleave across sources for balanced multi-source ranking
                    val interleaved = buildList<PluginMedia> {
                        val maxLen = batches.maxOfOrNull { it.items.size } ?: 0
                        for (i in 0 until maxLen) {
                            for (b in batches) {
                                b.items.getOrNull(i)?.let(::add)
                            }
                        }
                    }
                    searchResults = if (append) searchResults + interleaved else interleaved
                    searchPageNum = page
                    searchIsEnd = batches.isEmpty() || batches.all { it.isEnd }
                } else {
                    val platform = activeSearchPlugin?.platform ?: return@launch
                    val res = graph.musicCatalog.search(platform, trimmed, page = page, type = type)
                    searchResults = if (append) searchResults + res.items else res.items
                    searchPageNum = page
                    searchIsEnd = res.isEnd
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                if (!append) searchError = true
            } finally {
                searchLoading = false
                searchLoadingMore = false
            }
        }
    }

    LaunchedEffect(activePlugin?.platform, mode) {
        val platform = activePlugin?.platform ?: return@LaunchedEffect
        when (mode) {
            SharedMusicMode.Recommend -> {
                sheetTags = null
                selectedTag = null
                if ("getRecommendSheetsByTag" in activePlugin.info.methods) {
                    loadRecommend(platform, null, page = 1, append = false)
                } else {
                    recommendSheets = emptyList()
                }
            }
            SharedMusicMode.Charts -> {
                if ("getTopLists" in activePlugin.info.methods) {
                    loadCharts(platform)
                } else {
                    topLists = emptyList()
                }
            }
            SharedMusicMode.Search -> Unit
        }
    }

    LaunchedEffect(searchSourcePlatform, mode) {
        if (mode == SharedMusicMode.Search && searchQuery.isNotBlank() && searchPerformed) {
            runSearch(searchQuery, searchType, page = 1, append = false)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Unified compact top bar: Recommend / Charts + Source glass pill + Search + Plugins
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spec.pagePadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedModeSwitch(
                items = listOf(SharedMusicMode.Recommend, SharedMusicMode.Charts),
                selected = mode,
                label = { item ->
                    when (item) {
                        SharedMusicMode.Recommend -> stringResource(Res.string.music_mode_recommend)
                        SharedMusicMode.Charts -> stringResource(Res.string.music_mode_ranking)
                        SharedMusicMode.Search -> stringResource(Res.string.search_submit)
                    }
                },
                onSelect = { mode = it },
            )
            Spacer(Modifier.weight(1f))

            if (mode != SharedMusicMode.Search && activePlugin != null) {
                Box {
                    SharedGlassPill(
                        label = activePlugin.displayName,
                        enabled = eligiblePlugins.size > 1,
                        trailingIcon = if (eligiblePlugins.size > 1) SharedIcons.Filled.ArrowDropDown else null,
                        onClick = { if (eligiblePlugins.size > 1) sourceMenuExpanded = true },
                    )
                    SharedMenu(
                        expanded = sourceMenuExpanded,
                        onDismissRequest = { sourceMenuExpanded = false },
                    ) {
                        for (plugin in eligiblePlugins) {
                            SharedMenuChoice(
                                text = plugin.displayName,
                                selected = plugin.platform == activePlugin.platform,
                                onClick = {
                                    sourceMenuExpanded = false
                                    selectedPlatform = plugin.platform
                                },
                            )
                        }
                    }
                }
            }

            if (searchCapablePlugins.isNotEmpty()) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.Search,
                    contentDescription = stringResource(Res.string.search_submit),
                    active = mode == SharedMusicMode.Search,
                    onClick = {
                        mode = if (mode == SharedMusicMode.Search) SharedMusicMode.Recommend else SharedMusicMode.Search
                    },
                )
            }

            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.Extension,
                contentDescription = stringResource(Res.string.plugins_title),
                onClick = onOpenPlugins,
            )
        }

        if (pluginsState == null) {
            SharedListSkeleton(
                modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 12.dp),
                rows = 6,
            )
            return@Column
        }

        if (catalogPlugins.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(spec.pagePadding), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            SharedIcons.Outlined.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = stringResource(
                                if (enabledPlugins.isNotEmpty()) Res.string.music_empty_resolvers_only else Res.string.music_empty,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(Res.string.desktop_empty_plugins_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onOpenPlugins) {
                            Text(stringResource(Res.string.music_import_plugin))
                        }
                    }
                }
            }
            return@Column
        }

        val currentPlugin = activePlugin ?: return@Column

        when (mode) {
            SharedMusicMode.Recommend -> {
                if ("getRecommendSheetsByTag" !in currentPlugin.info.methods) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.music_unsupported),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val tags = sheetTags?.pinned.orEmpty()
                    val hasTagGroups = sheetTags?.groups.orEmpty().isNotEmpty()
                    if (tags.isNotEmpty() || hasTagGroups) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                SharedBrowseChip(
                                    label = stringResource(Res.string.music_tag_default),
                                    selected = selectedTag == null,
                                    onClick = {
                                        selectedTag = null
                                        loadRecommend(currentPlugin.platform, null, page = 1, append = false)
                                    },
                                )
                            }
                            items(tags, key = { "${it.id}:${it.title}" }) { tag ->
                                SharedBrowseChip(
                                    label = tag.title,
                                    selected = selectedTag?.id == tag.id && selectedTag?.title == tag.title,
                                    onClick = {
                                        selectedTag = tag
                                        loadRecommend(currentPlugin.platform, tag, page = 1, append = false)
                                    },
                                )
                            }
                            if (hasTagGroups) {
                                item(key = "all-tags-btn") {
                                    SharedBrowseChip(
                                        label = stringResource(Res.string.music_tag_all),
                                        selected = selectedTag != null && tags.none { it.id == selectedTag?.id && it.title == selectedTag?.title },
                                        onClick = { showAllTagsDialog = true },
                                    )
                                }
                            }
                        }
                    }

                    when {
                        recommendLoading && recommendSheets.isEmpty() -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        recommendError && recommendSheets.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(Res.string.error_plugin_source),
                                onRetry = { loadRecommend(currentPlugin.platform, selectedTag, page = 1, append = false) },
                            )
                        }
                        recommendSheets.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.music_nothing), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            val cols = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding,
                                    end = spec.pagePadding,
                                    top = 8.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(recommendSheets.chunked(cols)) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        for (sheet in row) {
                                            MusicSheetCard(
                                                sheet = sheet,
                                                onClick = { onOpenDetail(SharedMusicDetailTarget.Sheet(sheet, isTopList = false)) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                                if (!recommendIsEnd) {
                                    item(key = "recommend-load-more") {
                                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                            if (recommendLoadingMore) {
                                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                            } else {
                                                TextButton(
                                                    onClick = {
                                                        loadRecommend(
                                                            currentPlugin.platform,
                                                            selectedTag,
                                                            page = recommendPage + 1,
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
                }
            }

            SharedMusicMode.Charts -> {
                if ("getTopLists" !in currentPlugin.info.methods) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.music_unsupported),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    when {
                        chartsLoading && topLists.isEmpty() -> SharedListSkeleton(
                            modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 8.dp),
                            rows = 6,
                        )
                        chartsError && topLists.isEmpty() -> Box(Modifier.padding(spec.pagePadding)) {
                            SharedRetryCard(
                                message = stringResource(Res.string.error_plugin_source),
                                onRetry = { loadCharts(currentPlugin.platform) },
                            )
                        }
                        topLists.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.music_nothing), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            val cols = if (spec.widthDp >= 1100.dp) 5 else if (spec.isDualPane) 4 else 3
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = spec.pagePadding,
                                    end = spec.pagePadding,
                                    top = 8.dp,
                                    bottom = 96.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                items(topLists) { group ->
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (group.title.isNotBlank()) {
                                            Text(
                                                text = group.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        group.sheets.chunked(cols).forEach { row ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                for (sheet in row) {
                                                    MusicSheetCard(
                                                        sheet = sheet,
                                                        onClick = { onOpenDetail(SharedMusicDetailTarget.Sheet(sheet, isTopList = true)) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SharedMusicMode.Search -> {
                if (searchCapablePlugins.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.music_unsupported),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SharedSearchFieldRow(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(Res.string.music_search_hint),
                            onSubmit = { runSearch(searchQuery, searchType, page = 1, append = false) },
                            onClear = {
                                searchResults = emptyList()
                                searchPerformed = false
                            },
                            focusRequester = searchFocusRequester,
                        )

                        // Row 2: Dynamic supportedSearchType tabs (ui.md §4.2)
                        val typeLabels = availableSearchTypes.map { t ->
                            when (t) {
                                SearchType.Music -> stringResource(Res.string.music_tab_songs)
                                SearchType.Album -> stringResource(Res.string.music_tab_albums)
                                SearchType.Artist -> stringResource(Res.string.music_type_artist)
                                SearchType.Sheet -> stringResource(Res.string.music_type_sheet)
                                SearchType.Lyric -> stringResource(Res.string.music_type_lyric)
                            }
                        }
                        SharedScrollingTabs(
                            labels = typeLabels,
                            selected = availableSearchTypes.indexOf(searchType).coerceAtLeast(0),
                            onSelect = { idx ->
                                val type = availableSearchTypes[idx]
                                searchType = type
                                if (searchQuery.isNotBlank()) runSearch(searchQuery, type, page = 1, append = false)
                            },
                        )

                        // Row 3: Lightweight source context row (Aggregate All or Single Plugin + result count)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box {
                                val sourceLabel = if (isAggregateSearch) {
                                    stringResource(Res.string.music_search_all_capsule, searchCapablePlugins.size)
                                } else {
                                    activeSearchPlugin?.displayName.orEmpty()
                                }
                                SharedGlassPill(
                                    label = sourceLabel,
                                    enabled = searchCapablePlugins.size > 1,
                                    trailingIcon = if (searchCapablePlugins.size > 1) SharedIcons.Filled.ArrowDropDown else null,
                                    onClick = { if (searchCapablePlugins.size > 1) searchSourceMenuExpanded = true },
                                )
                                SharedMenu(
                                    expanded = searchSourceMenuExpanded,
                                    onDismissRequest = { searchSourceMenuExpanded = false },
                                ) {
                                    if (searchCapablePlugins.size > 1) {
                                        SharedMenuChoice(
                                            text = stringResource(Res.string.music_search_all_title),
                                            selected = isAggregateSearch,
                                            onClick = {
                                                searchSourceMenuExpanded = false
                                                searchSourcePlatform = AggregateSearchSentinel
                                            },
                                        )
                                    }
                                    for (plugin in searchCapablePlugins) {
                                        SharedMenuChoice(
                                            text = plugin.displayName,
                                            selected = !isAggregateSearch && plugin.platform == activeSearchPlugin?.platform,
                                            onClick = {
                                                searchSourceMenuExpanded = false
                                                searchSourcePlatform = plugin.platform
                                            },
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (searchPerformed && !searchLoading && searchResults.isNotEmpty()) {
                                Text(
                                    text = searchResults.size.toString(),
                                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (!searchPerformed && !searchLoading && !searchError) {
                            if (searchHistory.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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
                                                onClick = { runSearch(term, searchType, page = 1, append = false) },
                                            )
                                        }
                                    }
                                }
                            }
                        } else when {
                            searchLoading -> SharedListSkeleton(rows = 6)
                            searchError -> SharedRetryCard(
                                message = stringResource(Res.string.error_plugin_source),
                                onRetry = { runSearch(searchQuery, searchType, page = 1, append = false) },
                            )
                            searchResults.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(stringResource(Res.string.search_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            else -> {
                                val songsInResults = searchResults.filterIsInstance<MusicItem>()
                                LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                                    itemsIndexed(searchResults) { idx, item ->
                                        when (item) {
                                            is MusicItem -> SharedSongRow(
                                                song = item,
                                                indexLabel = (idx + 1).toString(),
                                                isCurrent = item.key == currentSongKey,
                                                isLiked = likedSongs.any { it.isSame(item) },
                                                onToggleLike = { graph.musicLibrary.toggleLike(item) },
                                                onClick = { onPlaySong(item, songsInResults.ifEmpty { listOf(item) }) },
                                                platformBadge = if (isAggregateSearch) item.platform else null,
                                                downloadState = downloadStateByKey[item.key],
                                                onAddToSheet = { addToSheetSong = item },
                                                onDownload = { scope.launch { graph.downloads.enqueueSong(item) } },
                                            )
                                            is MusicAlbum -> MusicMediaRow(
                                                artwork = item.artwork,
                                                title = item.title,
                                                subtitle = item.artist,
                                                onClick = { onOpenDetail(SharedMusicDetailTarget.Album(item)) },
                                            )
                                            is MusicArtist -> MusicMediaRow(
                                                artwork = item.avatar,
                                                title = item.name,
                                                subtitle = item.description,
                                                circular = true,
                                                onClick = { onOpenDetail(SharedMusicDetailTarget.Artist(item)) },
                                            )
                                            is MusicSheet -> MusicMediaRow(
                                                artwork = item.coverUrl,
                                                title = item.title,
                                                subtitle = item.artist.ifBlank { item.description },
                                                onClick = { onOpenDetail(SharedMusicDetailTarget.Sheet(item, isTopList = false)) },
                                            )
                                        }
                                    }
                                    if (!searchIsEnd) {
                                        item(key = "music-search-more") {
                                            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                if (searchLoadingMore) {
                                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                                } else {
                                                    TextButton(onClick = { runSearch(searchQuery, searchType, searchPageNum + 1, append = true) }) {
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

    if (showAllTagsDialog) {
        val groups = sheetTags?.groups.orEmpty()
        XmAlertDialog(
            onDismissRequest = { showAllTagsDialog = false },
            title = { Text(stringResource(Res.string.music_tag_all)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    groups.forEach { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (group.title.isNotBlank()) {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            group.tags.chunked(3).forEach { rowTags ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    rowTags.forEach { tag ->
                                        SharedBrowseChip(
                                            label = tag.title,
                                            selected = selectedTag?.id == tag.id && selectedTag?.title == tag.title,
                                            onClick = {
                                                selectedTag = tag
                                                showAllTagsDialog = false
                                                activePlugin?.platform?.let { p ->
                                                    loadRecommend(p, tag, page = 1, append = false)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllTagsDialog = false }) {
                    Text(stringResource(Res.string.action_close))
                }
            },
        )
    }

    val targetSong = addToSheetSong
    if (targetSong != null) {
        SharedAddToSheetDialog(
            songs = listOf(targetSong),
            graph = graph,
            onDismiss = { addToSheetSong = null },
        )
    }
}

@Composable
internal fun MusicSheetCard(
    sheet: MusicSheet,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .sharedPressable(onClick = onClick, hoverShape = RoundedCornerShape(14.dp))
            .padding(4.dp),
    ) {
        SharedArtworkImage(
            url = sheet.coverUrl,
            shape = RoundedCornerShape(14.dp),
            fallbackIcon = SharedIcons.Outlined.MusicNote,
            fallbackIconSize = 28.dp,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = sheet.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (sheet.artist.isNotBlank()) {
            Text(
                text = sheet.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SharedSongRow(
    song: MusicItem,
    indexLabel: String,
    isCurrent: Boolean,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    platformBadge: String? = null,
    downloadState: DownloadState? = null,
    onAddToSheet: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
                .padding(vertical = 10.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(34.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (isCurrent) {
                    SharedPlayingBars(
                        modifier = Modifier.size(SharedPlayingMarkSize),
                        color = colors.primary,
                    )
                } else {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelMedium.sharedTabular(),
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            SharedArtworkImage(
                url = song.artwork,
                shape = RoundedCornerShape(8.dp),
                fallbackIcon = SharedIcons.Outlined.MusicNote,
                fallbackIconSize = 18.dp,
                modifier = Modifier.size(42.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isCurrent) colors.primary else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!platformBadge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.surfaceContainerHighest,
                        ) {
                            Text(
                                text = platformBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                val duration = formatTrackDuration(song.durationSeconds)
                val meta = buildString {
                    if (song.artist.isNotBlank()) append(song.artist)
                    if (song.album.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(song.album)
                    }
                    if (duration.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(duration)
                    }
                }
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall.sharedTabular(),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onAddToSheet != null) {
                IconButton(onClick = onAddToSheet, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = SharedIcons.Outlined.PlaylistAdd,
                        contentDescription = stringResource(Res.string.music_add_to_sheet),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (onDownload != null) {
                IconButton(onClick = onDownload, modifier = Modifier.size(34.dp)) {
                    val dlIcon = when (downloadState) {
                        DownloadState.Completed -> SharedIcons.Outlined.DownloadDone
                        DownloadState.Running, DownloadState.Queued -> SharedIcons.Outlined.Downloading
                        else -> SharedIcons.Outlined.Download
                    }
                    Icon(
                        imageVector = dlIcon,
                        contentDescription = stringResource(Res.string.player_download),
                        tint = if (downloadState == DownloadState.Completed) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            IconButton(onClick = onToggleLike, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = if (isLiked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(Res.string.music_like),
                    tint = if (isLiked) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        SharedMediaHairlineDivider(startIndent = 88.dp)
    }
}

@Composable
private fun MusicMediaRow(
    artwork: String?,
    title: String,
    subtitle: String,
    circular: Boolean = false,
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
            SharedArtworkImage(
                url = artwork,
                shape = if (circular) CircleShape else RoundedCornerShape(10.dp),
                fallbackIcon = if (circular) SharedIcons.Filled.Person else SharedIcons.Outlined.MusicNote,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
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
        SharedMediaHairlineDivider(startIndent = 60.dp)
    }
}
