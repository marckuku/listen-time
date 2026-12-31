package io.github.marckuku.listentime.shared.music

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import io.github.marckuku.listentime.shared.listen.SharedModePill
import io.github.marckuku.listentime.shared.listen.SharedRetryCard
import io.github.marckuku.listentime.shared.listen.formatTrackDuration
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
    val scope = rememberCoroutineScope()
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
        // Unified compact top bar: Recommend / Charts + Source capsule + Search + Plugins
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spec.pagePadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedModePill(
                label = stringResource(Res.string.music_mode_recommend),
                selected = mode == SharedMusicMode.Recommend,
                onClick = { mode = SharedMusicMode.Recommend },
            )
            SharedModePill(
                label = stringResource(Res.string.music_mode_ranking),
                selected = mode == SharedMusicMode.Charts,
                onClick = { mode = SharedMusicMode.Charts },
            )
            Spacer(Modifier.weight(1f))

            if (activePlugin != null) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .widthIn(max = 156.dp)
                            .clickable(
                                enabled = eligiblePlugins.size > 1,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { sourceMenuExpanded = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = activePlugin.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (eligiblePlugins.size > 1) {
                                Icon(
                                    SharedIcons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    DropdownMenu(
                        expanded = sourceMenuExpanded,
                        onDismissRequest = { sourceMenuExpanded = false },
                    ) {
                        for (plugin in eligiblePlugins) {
                            DropdownMenuItem(
                                text = { Text(plugin.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
                Surface(
                    shape = CircleShape,
                    color = if (mode == SharedMusicMode.Search) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ) {
                    IconButton(
                        onClick = {
                            mode = if (mode == SharedMusicMode.Search) SharedMusicMode.Recommend else SharedMusicMode.Search
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            SharedIcons.Outlined.Search,
                            contentDescription = stringResource(Res.string.search_submit),
                            tint = if (mode == SharedMusicMode.Search) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                IconButton(onClick = onOpenPlugins, modifier = Modifier.size(38.dp)) {
                    Icon(
                        SharedIcons.Outlined.Extension,
                        contentDescription = stringResource(Res.string.plugins_title),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Empty states when no catalog plugins are installed
        if (pluginsState == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        if (catalogPlugins.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(spec.pagePadding), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                            contentPadding = PaddingValues(horizontal = spec.pagePadding, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                SharedModePill(
                                    label = stringResource(Res.string.music_tag_default),
                                    selected = selectedTag == null,
                                    onClick = {
                                        selectedTag = null
                                        loadRecommend(currentPlugin.platform, null)
                                    },
                                )
                            }
                            items(tags, key = { "${it.id}:${it.title}" }) { tag ->
                                SharedModePill(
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
                        recommendLoading && recommendSheets.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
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
                        chartsLoading && topLists.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(stringResource(Res.string.music_search_hint)) },
                                singleLine = true,
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = ""; searchResults = emptyList(); searchPerformed = false }) {
                                            Icon(SharedIcons.Outlined.Close, contentDescription = stringResource(Res.string.search_clear))
                                        }
                                    }
                                } else null,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { runSearch(currentPlugin.platform, searchQuery, searchType) }) {
                                Text(stringResource(Res.string.search_submit))
                            }
                        }

                        val types = listOf(
                            SearchType.Music to Res.string.music_tab_songs,
                            SearchType.Album to Res.string.music_tab_albums,
                            SearchType.Artist to Res.string.music_type_artist,
                            SearchType.Sheet to Res.string.music_type_sheet,
                            SearchType.Lyric to Res.string.music_type_lyric,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(types) { (type, labelRes) ->
                                SharedModePill(
                                    label = stringResource(labelRes),
                                    selected = searchType == type,
                                    onClick = {
                                        searchType = type
                                        if (searchQuery.isNotBlank()) runSearch(currentPlugin.platform, searchQuery, type)
                                    },
                                )
                            }
                        }

                        when {
                            searchLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(2.dp),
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
                .padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = indexLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = if (isCurrent) colors.primary else colors.onSurfaceVariant,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.width(34.dp),
            )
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
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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
        HorizontalDivider(
            modifier = Modifier.padding(start = 88.dp),
            color = colors.outlineVariant.copy(alpha = 0.24f),
        )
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                )
                .padding(vertical = 8.dp),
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
        HorizontalDivider(
            modifier = Modifier.padding(start = 60.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
        )
    }
}
