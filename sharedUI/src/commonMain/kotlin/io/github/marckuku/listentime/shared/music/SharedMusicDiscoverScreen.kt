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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.data.KeyValueStore
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.model.MusicAlbum
import io.github.marckuku.listentime.core.model.MusicArtist
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.MusicSheet
import io.github.marckuku.listentime.core.model.PluginMedia
import io.github.marckuku.listentime.core.platform.PlatformLock
import io.github.marckuku.listentime.core.platform.withPlatformLock
import io.github.marckuku.listentime.core.plugin.InstalledPlugin
import io.github.marckuku.listentime.core.plugin.PluginProtocol
import io.github.marckuku.listentime.core.plugin.SearchType
import io.github.marckuku.listentime.core.plugin.SheetGroup
import io.github.marckuku.listentime.core.plugin.SheetTag
import io.github.marckuku.listentime.core.plugin.SheetTags
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_plugins_hint
import io.github.marckuku.listentime.shared.generated.resources.error_network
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
import io.github.marckuku.listentime.shared.generated.resources.music_search_result_count
import io.github.marckuku.listentime.shared.generated.resources.music_search_scope
import io.github.marckuku.listentime.shared.generated.resources.music_search_scope_all
import io.github.marckuku.listentime.shared.generated.resources.music_search_scope_apply
import io.github.marckuku.listentime.shared.generated.resources.music_search_scope_selected
import io.github.marckuku.listentime.shared.generated.resources.music_search_scope_title
import io.github.marckuku.listentime.shared.generated.resources.music_search_scope_top5
import io.github.marckuku.listentime.shared.generated.resources.music_tab_albums
import io.github.marckuku.listentime.shared.generated.resources.music_tab_songs
import io.github.marckuku.listentime.shared.generated.resources.music_tag_all
import io.github.marckuku.listentime.shared.generated.resources.music_tag_default
import io.github.marckuku.listentime.shared.generated.resources.music_type_artist
import io.github.marckuku.listentime.shared.generated.resources.music_type_lyric
import io.github.marckuku.listentime.shared.generated.resources.music_type_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_unsupported
import io.github.marckuku.listentime.shared.generated.resources.player_download
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_ceru
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_lx
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_musicfree
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.search_history
import io.github.marckuku.listentime.shared.generated.resources.search_history_clear
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.generated.resources.search_submit
import io.github.marckuku.listentime.shared.listen.SharedAddToSheetDialog
import io.github.marckuku.listentime.shared.listen.SharedRetryCard
import io.github.marckuku.listentime.shared.listen.formatTrackDuration
import io.github.marckuku.listentime.shared.settings.SharedAggregateSearchSource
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
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jetbrains.compose.resources.pluralStringResource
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
private const val DefaultAggregateLimit = 5
private const val AggregateConcurrency = 4

private data class SharedSearchPaged(
    val items: List<PluginMedia> = emptyList(),
    val page: Int = 0,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val failed: Boolean = false,
    val errorCode: String? = null,
    val isEnd: Boolean = true,
)

private fun InstalledPlugin.declaredSearchTypes(): List<SearchType> {
    val declared = (info.declared["supportedSearchType"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.let(SearchType::fromKey) }
        ?.distinct()
        ?.takeIf { it.isNotEmpty() } ?: SearchType.entries
    val first = SearchType.fromKey((info.declared["defaultSearchType"] as? JsonPrimitive)?.contentOrNull)
    return if (first != null && first in declared) listOf(first) + (declared - first) else declared
}

/** Resolves the active aggregate platforms: user's saved selection if still active, otherwise the first 5 enabled sources. */
private fun resolveAggregatePlatforms(
    sources: List<InstalledPlugin>,
    savedScope: Set<String>?,
): List<InstalledPlugin> {
    if (savedScope != null) {
        val matched = sources.filter { it.platform in savedScope }
        if (matched.isNotEmpty()) return matched
    }
    return sources.take(DefaultAggregateLimit)
}

private fun interleaveAggregateBuckets(
    order: List<String>,
    buckets: Map<String, List<PluginMedia>>,
): List<PluginMedia> {
    val maxLen = order.maxOfOrNull { buckets[it]?.size ?: 0 } ?: 0
    val out = ArrayList<PluginMedia>()
    val seen = HashSet<String>()
    for (rank in 0 until maxLen) {
        for (platform in order) {
            val item = buckets[platform]?.getOrNull(rank) ?: continue
            val dedupeKey = "${item.platform}:${item.id}"
            if (seen.add(dedupeKey)) out += item
        }
    }
    return out
}

private fun classifyMusicSearchError(e: Throwable): String {
    val msg = e.message.orEmpty().lowercase()
    return if ("timeout" in msg || "network" in msg || "econnaborted" in msg || "err_network" in msg) {
        "network"
    } else {
        "plugin_source"
    }
}

@Composable
private fun PluginProtocol.sharedBadgeLabel(): String = when (this) {
    PluginProtocol.MusicFree -> stringResource(Res.string.plugin_protocol_musicfree)
    PluginProtocol.Lx -> stringResource(Res.string.plugin_protocol_lx)
    PluginProtocol.Ceru -> stringResource(Res.string.plugin_protocol_ceru)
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

    val savedBrowseSource by graph.musicBrowsePrefs.source.collectAsState()
    val savedSearchSource by graph.musicBrowsePrefs.searchSource.collectAsState()
    val savedAggregateScope by graph.musicBrowsePrefs.aggregateScope.collectAsState()

    var mode by rememberSaveable { mutableStateOf(SharedMusicMode.Recommend) }
    var sourceMenuExpanded by remember { mutableStateOf(false) }
    var searchSourceMenuExpanded by remember { mutableStateOf(false) }
    var showAllTagsDialog by remember { mutableStateOf(false) }
    var showScopeDialog by remember { mutableStateOf(false) }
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

    val searchCapablePlugins = remember(catalogPlugins, enabledPlugins) {
        val catalogs = catalogPlugins.filter { "search" in it.info.methods }
        if (catalogs.isNotEmpty()) catalogs else enabledPlugins.filter { "search" in it.info.methods }
    }
    val eligiblePlugins = when (mode) {
        SharedMusicMode.Recommend -> catalogPlugins.filter { "getRecommendSheetsByTag" in it.info.methods }
        SharedMusicMode.Charts -> catalogPlugins.filter { "getTopLists" in it.info.methods }
        SharedMusicMode.Search -> searchCapablePlugins
    }
    val activePlugin: InstalledPlugin? = eligiblePlugins.firstOrNull { it.platform == savedBrowseSource }
        ?: eligiblePlugins.firstOrNull()
        ?: catalogPlugins.firstOrNull()

    val effectiveSearchSource = when {
        savedSearchSource == SharedAggregateSearchSource && searchCapablePlugins.size > 1 -> SharedAggregateSearchSource
        searchCapablePlugins.any { it.platform == savedSearchSource } -> savedSearchSource
        searchCapablePlugins.size > 1 -> SharedAggregateSearchSource
        else -> searchCapablePlugins.firstOrNull()?.platform ?: SharedAggregateSearchSource
    }
    val isAggregateSearch = mode == SharedMusicMode.Search &&
        searchCapablePlugins.size > 1 &&
        effectiveSearchSource == SharedAggregateSearchSource
    val activeAggPlugins = remember(searchCapablePlugins, savedAggregateScope) {
        resolveAggregatePlatforms(searchCapablePlugins, savedAggregateScope)
    }
    val activeSearchPlugin: InstalledPlugin? = if (isAggregateSearch) {
        null
    } else {
        searchCapablePlugins.firstOrNull { it.platform == effectiveSearchSource }
            ?: searchCapablePlugins.firstOrNull()
    }

    val duplicateBrowseNames = remember(eligiblePlugins) {
        eligiblePlugins.groupingBy { it.displayName }.eachCount().filterValues { it > 1 }.keys
    }
    val duplicateSearchNames = remember(searchCapablePlugins) {
        searchCapablePlugins.groupingBy { it.displayName }.eachCount().filterValues { it > 1 }.keys
    }
    val protocolLabels = mapOf(
        PluginProtocol.MusicFree to stringResource(Res.string.plugin_protocol_musicfree),
        PluginProtocol.Lx to stringResource(Res.string.plugin_protocol_lx),
        PluginProtocol.Ceru to stringResource(Res.string.plugin_protocol_ceru),
    )
    val searchSourceLabels = remember(searchCapablePlugins, duplicateSearchNames, protocolLabels) {
        searchCapablePlugins.associate { plugin ->
            val label = if (plugin.displayName in duplicateSearchNames) {
                "${plugin.displayName} · ${protocolLabels[plugin.protocol].orEmpty()}"
            } else plugin.displayName
            plugin.platform to label
        }
    }

    val availableSearchTypes = remember(isAggregateSearch, activeSearchPlugin, searchCapablePlugins) {
        if (isAggregateSearch) {
            val union = searchCapablePlugins.flatMap { it.declaredSearchTypes() }.distinct()
            if (union.isEmpty()) listOf(SearchType.Music) else {
                if (SearchType.Music in union) listOf(SearchType.Music) + (union - SearchType.Music) else union
            }
        } else {
            activeSearchPlugin?.declaredSearchTypes()?.takeIf { it.isNotEmpty() } ?: listOf(SearchType.Music)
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

    // Search state: Android-aligned per-(source, type) cache, streaming aggregate concurrency, persistent history
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeKeyword by rememberSaveable { mutableStateOf<String?>(null) }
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
    var searchCache by remember { mutableStateOf<Map<Pair<String, SearchType>, SharedSearchPaged>>(emptyMap()) }
    var aggregateActive by remember { mutableStateOf<Set<SearchType>>(emptySet()) }
    var aggregateScopes by remember { mutableStateOf<Map<SearchType, List<String>>>(emptyMap()) }
    val searchJobs = remember { HashMap<Pair<String, SearchType>, Job>() }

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

    fun editSearchEntry(key: Pair<String, SearchType>, transform: (SharedSearchPaged) -> SharedSearchPaged) {
        searchCache = searchCache + (key to transform(searchCache[key] ?: SharedSearchPaged()))
    }

    fun clearSearchSession() {
        searchJobs.values.forEach { it.cancel() }
        searchJobs.clear()
        activeKeyword = null
        searchCache = emptyMap()
        aggregateActive = emptySet()
        aggregateScopes = emptyMap()
    }

    fun submitSearch(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        searchQuery = trimmed
        searchJobs.values.forEach { it.cancel() }
        searchJobs.clear()
        activeKeyword = trimmed
        searchCache = emptyMap()
        aggregateActive = emptySet()
        aggregateScopes = emptyMap()
        recordHistory(trimmed)
    }

    fun loadSingleSourcePage(platform: String, type: SearchType, append: Boolean) {
        val keyword = activeKeyword ?: return
        val key = platform to type
        val existing = searchCache[key]
        if (!append && existing != null && (existing.page > 0 || existing.loading)) return
        if (append && (existing == null || existing.page <= 0 || existing.loading || existing.loadingMore || existing.failed || existing.isEnd)) return
        val nextPage = if (append) (existing?.page ?: 0) + 1 else 1
        searchJobs.remove(key)?.cancel()
        editSearchEntry(key) {
            if (append) it.copy(loadingMore = true, failed = false, errorCode = null)
            else it.copy(loading = true, loadingMore = false, failed = false, errorCode = null)
        }
        searchJobs[key] = scope.launch {
            try {
                val res = graph.musicCatalog.search(platform, keyword, page = nextPage, type = type)
                if (activeKeyword != keyword) return@launch
                editSearchEntry(key) { cur ->
                    val merged = if (append) (cur.items + res.items).distinctBy { it.id } else res.items.distinctBy { it.id }
                    val added = if (append) merged.size > cur.items.size else true
                    cur.copy(
                        items = merged,
                        page = nextPage,
                        loading = false,
                        loadingMore = false,
                        failed = false,
                        errorCode = null,
                        isEnd = res.isEnd || !added,
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Throwable) {
                if (activeKeyword != keyword) return@launch
                val code = classifyMusicSearchError(e)
                editSearchEntry(key) {
                    it.copy(loading = false, loadingMore = false, failed = !append, errorCode = code)
                }
            }
        }
    }

    fun openAggregateSearch(platforms: List<String>, type: SearchType, force: Boolean = false) {
        val keyword = activeKeyword ?: return
        val key = SharedAggregateSearchSource to type
        val sameScope = aggregateScopes[type] == platforms
        val existing = searchCache[key]
        if (!force && sameScope && existing != null && (existing.page > 0 || existing.loading)) return

        searchJobs.remove(key)?.cancel()
        if (platforms.isEmpty()) {
            searchCache = searchCache + (key to SharedSearchPaged(items = emptyList(), page = 1, loading = false, isEnd = true))
            aggregateActive = aggregateActive - type
            aggregateScopes = aggregateScopes + (type to emptyList())
            return
        }

        searchCache = searchCache + (key to SharedSearchPaged(loading = true, isEnd = true))
        aggregateActive = aggregateActive + type
        aggregateScopes = aggregateScopes + (type to platforms)

        searchJobs[key] = scope.launch {
            val semaphore = Semaphore(AggregateConcurrency)
            val buckets = LinkedHashMap<String, List<PluginMedia>>()
            platforms.forEach { buckets[it] = emptyList() }
            val bucketLock = PlatformLock()
            var anySucceeded = false
            var anyNetworkError = false
            try {
                coroutineScope {
                    platforms.map { platform ->
                        async {
                            val pageResult = semaphore.withPermit {
                                try {
                                    graph.musicCatalog.search(platform, keyword, page = 1, type = type)
                                } catch (c: CancellationException) {
                                    throw c
                                } catch (e: Throwable) {
                                    if (classifyMusicSearchError(e) == "network") {
                                        withPlatformLock(bucketLock) { anyNetworkError = true }
                                    }
                                    null
                                }
                            }
                            if (activeKeyword != keyword) return@async
                            if (pageResult != null) {
                                val merged = withPlatformLock(bucketLock) {
                                    anySucceeded = true
                                    buckets[platform] = pageResult.items
                                    interleaveAggregateBuckets(platforms, buckets)
                                }
                                editSearchEntry(key) {
                                    it.copy(
                                        items = merged,
                                        page = 1,
                                        loading = false,
                                        loadingMore = false,
                                        failed = false,
                                        errorCode = null,
                                        isEnd = true,
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
                if (activeKeyword != keyword) return@launch
                editSearchEntry(key) { cur ->
                    cur.copy(
                        page = if (anySucceeded) 1 else 0,
                        loading = false,
                        loadingMore = false,
                        failed = !anySucceeded,
                        errorCode = if (anySucceeded) null else if (anyNetworkError) "network" else "plugin_source",
                        isEnd = true,
                    )
                }
            } finally {
                if (activeKeyword == keyword) {
                    aggregateActive = aggregateActive - type
                }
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

    val typeAggPlatforms = remember(activeAggPlugins, searchType) {
        activeAggPlugins.filter { searchType in it.declaredSearchTypes() }.map { it.platform }
    }
    LaunchedEffect(mode, activeKeyword, effectiveSearchSource, searchType, typeAggPlatforms) {
        if (mode != SharedMusicMode.Search || activeKeyword == null) return@LaunchedEffect
        if (isAggregateSearch) {
            openAggregateSearch(typeAggPlatforms, searchType, force = false)
        } else {
            val platform = activeSearchPlugin?.platform ?: return@LaunchedEffect
            loadSingleSourcePage(platform, searchType, append = false)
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
                val browseCapsuleLabel = if (activePlugin.displayName in duplicateBrowseNames) {
                    "${activePlugin.displayName} · ${activePlugin.protocol.sharedBadgeLabel()}"
                } else {
                    activePlugin.displayName
                }
                Box {
                    SharedGlassPill(
                        label = browseCapsuleLabel,
                        enabled = eligiblePlugins.size > 1,
                        trailingIcon = if (eligiblePlugins.size > 1) SharedIcons.Filled.ArrowDropDown else null,
                        onClick = { if (eligiblePlugins.size > 1) sourceMenuExpanded = true },
                    )
                    SharedMenu(
                        expanded = sourceMenuExpanded,
                        onDismissRequest = { sourceMenuExpanded = false },
                    ) {
                        for (plugin in eligiblePlugins) {
                            val badge = if (plugin.displayName in duplicateBrowseNames) {
                                plugin.protocol.sharedBadgeLabel()
                            } else null
                            SharedMenuChoice(
                                text = plugin.displayName,
                                selected = plugin.platform == activePlugin.platform,
                                badge = badge,
                                onClick = {
                                    sourceMenuExpanded = false
                                    graph.musicBrowsePrefs.selectSource(plugin.platform)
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
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.music_import_plugin),
                            primary = true,
                            onClick = onOpenPlugins,
                        )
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
                            val musicListState = rememberLazyListState()
                            LazyColumn(
                                state = musicListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(musicListState, bottomPadding = 112.dp),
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
                                                SharedSettingsPillButton(
                                                    label = stringResource(Res.string.search_more),
                                                    neutral = true,
                                                    onClick = {
                                                        loadRecommend(
                                                            currentPlugin.platform,
                                                            selectedTag,
                                                            page = recommendPage + 1,
                                                            append = true,
                                                        )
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
                            val musicListState = rememberLazyListState()
                            LazyColumn(
                                state = musicListState,
                                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(musicListState, bottomPadding = 112.dp),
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
                    val currentPaged = searchCache[effectiveSearchSource to searchType]
                    val aggregateRunning = isAggregateSearch && searchType in aggregateActive
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SharedSearchFieldRow(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(Res.string.music_search_hint),
                            onSubmit = { submitSearch(searchQuery) },
                            onClear = { clearSearchSession() },
                            focusRequester = searchFocusRequester,
                        )

                        if (activeKeyword == null) {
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
                                                onClick = { submitSearch(term) },
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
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
                                    searchType = availableSearchTypes[idx]
                                },
                            )

                            // Row 3: Android-aligned source context strip (Aggregate/Single + result count + Scope pill)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box {
                                    val sourceLabel = if (isAggregateSearch) {
                                        stringResource(Res.string.music_search_all_capsule, activeAggPlugins.size)
                                    } else {
                                        activeSearchPlugin?.let { searchSourceLabels[it.platform] ?: it.displayName }.orEmpty()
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
                                                badge = "${activeAggPlugins.size}", // ui-text: data
                                                onClick = {
                                                    searchSourceMenuExpanded = false
                                                    graph.musicBrowsePrefs.selectSearchSource(SharedAggregateSearchSource)
                                                },
                                            )
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                            )
                                        }
                                        for (plugin in searchCapablePlugins) {
                                            val badge = if (plugin.displayName in duplicateSearchNames) {
                                                plugin.protocol.sharedBadgeLabel()
                                            } else null
                                            SharedMenuChoice(
                                                text = plugin.displayName,
                                                selected = !isAggregateSearch && plugin.platform == activeSearchPlugin?.platform,
                                                badge = badge,
                                                onClick = {
                                                    searchSourceMenuExpanded = false
                                                    graph.musicBrowsePrefs.selectSearchSource(plugin.platform)
                                                },
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (currentPaged != null && currentPaged.page > 0) {
                                    Text(
                                        text = pluralStringResource(
                                            Res.plurals.music_search_result_count,
                                            currentPaged.items.size,
                                            currentPaged.items.size,
                                        ),
                                        style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isAggregateSearch) {
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.music_search_scope),
                                        neutral = true,
                                        onClick = { showScopeDialog = true },
                                    )
                                }
                            }

                            if (aggregateRunning) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().height(2.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                                )
                            }

                            val paged = currentPaged ?: SharedSearchPaged(loading = true)
                            when {
                                paged.loading && paged.items.isEmpty() -> SharedListSkeleton(rows = 6)
                                paged.failed && paged.items.isEmpty() -> SharedRetryCard(
                                    message = stringResource(
                                        if (paged.errorCode == "network") Res.string.error_network else Res.string.error_plugin_source,
                                    ),
                                    onRetry = {
                                        if (isAggregateSearch) {
                                            openAggregateSearch(typeAggPlatforms, searchType, force = true)
                                        } else {
                                            activeSearchPlugin?.platform?.let { p ->
                                                searchCache = searchCache - (p to searchType)
                                                loadSingleSourcePage(p, searchType, append = false)
                                            }
                                        }
                                    },
                                )
                                paged.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(stringResource(Res.string.search_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                else -> {
                                    val songsInResults = paged.items.filterIsInstance<MusicItem>()
                                    val searchListState = rememberLazyListState()
                                    LazyColumn(
                                        state = searchListState,
                                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(searchListState, bottomPadding = 96.dp),
                                        contentPadding = PaddingValues(end = 10.dp, bottom = 96.dp),
                                    ) {
                                        itemsIndexed(
                                            paged.items,
                                            key = { idx, item -> "${item.platform}:${item.id}:$idx" },
                                        ) { idx, item ->
                                            val sourceBadge = if (isAggregateSearch) {
                                                searchSourceLabels[item.platform] ?: item.platform
                                            } else null
                                            when (item) {
                                                is MusicItem -> SharedSongRow(
                                                    song = item,
                                                    indexLabel = (idx + 1).toString(),
                                                    isCurrent = item.key == currentSongKey,
                                                    isLiked = likedSongs.any { it.isSame(item) },
                                                    onToggleLike = { graph.musicLibrary.toggleLike(item) },
                                                    onClick = { onPlaySong(item, songsInResults.ifEmpty { listOf(item) }) },
                                                    platformBadge = sourceBadge,
                                                    downloadState = downloadStateByKey[item.key],
                                                    onAddToSheet = { addToSheetSong = item },
                                                    onDownload = { scope.launch { graph.downloads.enqueueSong(item) } },
                                                )
                                                is MusicAlbum -> MusicMediaRow(
                                                    artwork = item.artwork,
                                                    title = item.title,
                                                    subtitle = listOfNotNull(
                                                        item.artist.takeIf { it.isNotBlank() },
                                                        sourceBadge,
                                                    ).joinToString(" · "),
                                                    onClick = { onOpenDetail(SharedMusicDetailTarget.Album(item)) },
                                                )
                                                is MusicArtist -> MusicMediaRow(
                                                    artwork = item.avatar,
                                                    title = item.name,
                                                    subtitle = listOfNotNull(
                                                        item.description.takeIf { it.isNotBlank() },
                                                        sourceBadge,
                                                    ).joinToString(" · "),
                                                    circular = true,
                                                    onClick = { onOpenDetail(SharedMusicDetailTarget.Artist(item)) },
                                                )
                                                is MusicSheet -> MusicMediaRow(
                                                    artwork = item.coverUrl,
                                                    title = item.title,
                                                    subtitle = listOfNotNull(
                                                        item.artist.ifBlank { item.description }.takeIf { it.isNotBlank() },
                                                        sourceBadge,
                                                    ).joinToString(" · "),
                                                    onClick = { onOpenDetail(SharedMusicDetailTarget.Sheet(item, isTopList = false)) },
                                                )
                                            }
                                        }
                                        if (!isAggregateSearch && !paged.isEnd) {
                                            item(key = "music-search-more") {
                                                Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                                    if (paged.loadingMore) {
                                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                                    } else {
                                                        SharedSettingsPillButton(
                                                            label = stringResource(Res.string.search_more),
                                                            neutral = true,
                                                            onClick = {
                                                                activeSearchPlugin?.platform?.let { p ->
                                                                    loadSingleSourcePage(p, searchType, append = true)
                                                                }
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
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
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
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    neutral = true,
                    onClick = { showAllTagsDialog = false },
                )
            },
        )
    }

    if (showScopeDialog && searchCapablePlugins.size > 1) {
        val committed = remember(searchCapablePlugins, savedAggregateScope) {
            resolveAggregatePlatforms(searchCapablePlugins, savedAggregateScope).mapTo(linkedSetOf()) { it.platform }
        }
        SharedAggregateScopeDialog(
            sources = searchCapablePlugins,
            initialSelected = committed,
            onApply = { chosen ->
                showScopeDialog = false
                if (chosen != committed) {
                    graph.musicBrowsePrefs.setAggregateScope(chosen)
                }
            },
            onDismiss = { showScopeDialog = false },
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

/**
 * Aggregate search scope dialog aligned 1:1 with Android `AggregateScopeSheet`:
 * local draft state (zero reloads while toggling), spliced cards with tone badges and unified [SharedXmSwitch],
 * Top-5 / Select-all quick toggle, and single commit action.
 */
@Composable
private fun SharedAggregateScopeDialog(
    sources: List<InstalledPlugin>,
    initialSelected: Set<String>,
    onApply: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    var draft by remember(initialSelected) { mutableStateOf(initialSelected) }
    val allSelected = draft.size == sources.size
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(Res.string.music_search_scope_title))
                    Text(
                        text = stringResource(Res.string.music_search_scope_selected, draft.size, sources.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                SharedSettingsPillButton(
                    label = stringResource(
                        if (allSelected) Res.string.music_search_scope_top5 else Res.string.music_search_scope_all,
                    ),
                    neutral = true,
                    onClick = {
                        draft = if (allSelected) {
                            sources.take(DefaultAggregateLimit).mapTo(linkedSetOf()) { it.platform }
                        } else {
                            sources.mapTo(linkedSetOf()) { it.platform }
                        }
                    },
                )
            }
        },
        text = {
            val sourcePickerState = rememberLazyListState()
            LazyColumn(
                state = sourcePickerState,
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).xmVerticalScrollbar(sourcePickerState, endPadding = 1.dp),
                contentPadding = PaddingValues(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
            ) {
                itemsIndexed(sources, key = { _, plugin -> plugin.platform }) { index, plugin ->
                    val checked = plugin.platform in draft
                    val tone = if (plugin.protocol == PluginProtocol.Ceru) SharedSettingsTone.Book else SharedSettingsTone.Music
                    val icon = if (plugin.protocol == PluginProtocol.Ceru) SharedIcons.Outlined.AutoAwesome else SharedIcons.Outlined.Extension
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = sharedSplicedItemShape(index, sources.size),
                        color = palette.cardSurface,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(role = Role.Switch) {
                                    draft = if (checked) draft - plugin.platform else draft + plugin.platform
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            SharedSettingsToneBadge(
                                icon = icon,
                                tone = if (checked) tone else SharedSettingsTone.Neutral,
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = plugin.displayName,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = plugin.protocol.sharedBadgeLabel(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            SharedXmSwitch(checked = checked, onCheckedChange = null)
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.music_search_scope_apply, draft.size),
                primary = true,
                enabled = draft.isNotEmpty(),
                onClick = { onApply(draft) },
            )
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}
