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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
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
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_plugins_hint
import io.github.marckuku.listentime.shared.generated.resources.error_plugin_source
import io.github.marckuku.listentime.shared.generated.resources.music_empty
import io.github.marckuku.listentime.shared.generated.resources.music_empty_resolvers_only
import io.github.marckuku.listentime.shared.generated.resources.music_import_plugin
import io.github.marckuku.listentime.shared.generated.resources.music_like
import io.github.marckuku.listentime.shared.generated.resources.music_mode_ranking
import io.github.marckuku.listentime.shared.generated.resources.music_mode_recommend
import io.github.marckuku.listentime.shared.generated.resources.music_nothing
import io.github.marckuku.listentime.shared.generated.resources.music_search_hint
import io.github.marckuku.listentime.shared.generated.resources.music_tab_albums
import io.github.marckuku.listentime.shared.generated.resources.music_tab_songs
import io.github.marckuku.listentime.shared.generated.resources.music_tag_default
import io.github.marckuku.listentime.shared.generated.resources.music_type_artist
import io.github.marckuku.listentime.shared.generated.resources.music_type_lyric
import io.github.marckuku.listentime.shared.generated.resources.music_type_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_unsupported
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.search_clear
import io.github.marckuku.listentime.shared.generated.resources.search_empty
import io.github.marckuku.listentime.shared.generated.resources.search_submit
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
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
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

/**
 * Shared cross-platform Music hub (`推荐 / 榜单 / 搜索`) compatible with MusicFree, LX, and Ceru plugins.
 * Follows `harness/rules/ui.md` §4.2: mode switcher, source capsule, search, and plugins share a single compact top bar.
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
    val pluginsState by graph.plugins.plugins.collectAsState()
    val likedSongs by graph.musicLibrary.liked.collectAsState()

    val allPlugins = pluginsState.orEmpty()
    val enabledPlugins = allPlugins.filter { it.enabled }
    val catalogPlugins = enabledPlugins.filter { it.isCatalog }

    var mode by rememberSaveable { mutableStateOf(SharedMusicMode.Recommend) }
    var selectedPlatform by rememberSaveable { mutableStateOf<String?>(null) }
    var sourceMenuExpanded by remember { mutableStateOf(false) }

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

    val eligiblePlugins = when (mode) {
        SharedMusicMode.Recommend -> catalogPlugins.filter { "getRecommendSheetsByTag" in it.info.methods }
        SharedMusicMode.Charts -> catalogPlugins.filter { "getTopLists" in it.info.methods }
        SharedMusicMode.Search -> catalogPlugins.filter { "search" in it.info.methods }
    }
    val activePlugin: InstalledPlugin? = eligiblePlugins.firstOrNull { it.platform == selectedPlatform }
        ?: eligiblePlugins.firstOrNull()
        ?: catalogPlugins.firstOrNull()

    // Recommend state
    var sheetTags by remember { mutableStateOf<SheetTags?>(null) }
    var selectedTag by remember { mutableStateOf<SheetTag?>(null) }
    var recommendSheets by remember { mutableStateOf<List<MusicSheet>>(emptyList()) }
    var recommendLoading by remember { mutableStateOf(false) }
    var recommendError by remember { mutableStateOf(false) }

    // Charts state
    var topLists by remember { mutableStateOf<List<SheetGroup>>(emptyList()) }
    var chartsLoading by remember { mutableStateOf(false) }
    var chartsError by remember { mutableStateOf(false) }

    // Search state
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchType by rememberSaveable { mutableStateOf(SearchType.Music) }
    var searchResults by remember { mutableStateOf<List<PluginMedia>>(emptyList()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf(false) }
    var searchPerformed by remember { mutableStateOf(false) }

    fun loadRecommend(platform: String, tag: SheetTag?) {
        scope.launch {
            recommendLoading = true
            recommendError = false
            try {
                if (sheetTags == null) {
                    sheetTags = runCatching { graph.musicCatalog.sheetTags(platform) }.getOrNull()
                }
                recommendSheets = graph.musicCatalog.sheets(platform, tag, page = 1).items
            } catch (_: Throwable) {
                recommendError = true
            } finally {
                recommendLoading = false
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

    fun runSearch(platform: String, query: String, type: SearchType) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        searchQuery = trimmed
        searchType = type
        searchPerformed = true
        scope.launch {
            searchLoading = true
            searchError = false
            try {
                searchResults = graph.musicCatalog.search(platform, trimmed, page = 1, type = type).items
            } catch (_: Throwable) {
                searchError = true
            } finally {
                searchLoading = false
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
                    loadRecommend(platform, null)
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
            SharedMusicMode.Search -> {
                if (searchQuery.isNotBlank() && "search" in activePlugin.info.methods) {
                    runSearch(platform, searchQuery, searchType)
                }
            }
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

            if (activePlugin != null) {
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

            if (catalogPlugins.any { "search" in it.info.methods }) {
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

        // Empty states when no catalog plugins are installed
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
                    if (tags.isNotEmpty()) {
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
                                        loadRecommend(currentPlugin.platform, null)
                                    },
                                )
                            }
                            items(tags, key = { "${it.id}:${it.title}" }) { tag ->
                                SharedBrowseChip(
                                    label = tag.title,
                                    selected = selectedTag?.id == tag.id && selectedTag?.title == tag.title,
                                    onClick = {
                                        selectedTag = tag
                                        loadRecommend(currentPlugin.platform, tag)
                                    },
                                )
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
                                onRetry = { loadRecommend(currentPlugin.platform, selectedTag) },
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
                if ("search" !in currentPlugin.info.methods) {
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
                            onSubmit = { runSearch(currentPlugin.platform, searchQuery, searchType) },
                            onClear = {
                                searchResults = emptyList()
                                searchPerformed = false
                            },
                            focusRequester = searchFocusRequester,
                        )

                        val types = listOf(
                            SearchType.Music to stringResource(Res.string.music_tab_songs),
                            SearchType.Album to stringResource(Res.string.music_tab_albums),
                            SearchType.Artist to stringResource(Res.string.music_type_artist),
                            SearchType.Sheet to stringResource(Res.string.music_type_sheet),
                            SearchType.Lyric to stringResource(Res.string.music_type_lyric),
                        )
                        SharedScrollingTabs(
                            labels = types.map { it.second },
                            selected = types.indexOfFirst { it.first == searchType }.coerceAtLeast(0),
                            onSelect = { idx ->
                                val type = types[idx].first
                                searchType = type
                                if (searchQuery.isNotBlank()) runSearch(currentPlugin.platform, searchQuery, type)
                            },
                        )

                        when {
                            searchLoading -> SharedListSkeleton(rows = 6)
                            searchError -> SharedRetryCard(
                                message = stringResource(Res.string.error_plugin_source),
                                onRetry = { runSearch(currentPlugin.platform, searchQuery, searchType) },
                            )
                            searchPerformed && searchResults.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCurrent) colors.primary else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
            IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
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
