package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.RssArticle
import io.github.marckuku.listentime.core.book.model.RssSource
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedImageFilePicker
import io.github.marckuku.listentime.shared.LocalSharedMultiImageFilePicker
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.normalizeSharedMediaImageUri
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_more
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_resume
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.book_sources_all_groups
import io.github.marckuku.listentime.shared.generated.resources.book_sources_delete
import io.github.marckuku.listentime.shared.generated.resources.book_sources_edit_group
import io.github.marckuku.listentime.shared.generated.resources.book_sources_edit_name
import io.github.marckuku.listentime.shared.generated.resources.bookmark_save
import io.github.marckuku.listentime.shared.generated.resources.book_cache_already_done
import io.github.marckuku.listentime.shared.generated.resources.book_cache_done_with_failures
import io.github.marckuku.listentime.shared.generated.resources.book_cache_failed
import io.github.marckuku.listentime.shared.generated.resources.book_cache_paused
import io.github.marckuku.listentime.shared.generated.resources.book_cache_range_all
import io.github.marckuku.listentime.shared.generated.resources.book_cache_range_custom
import io.github.marckuku.listentime.shared.generated.resources.book_cache_range_end
import io.github.marckuku.listentime.shared.generated.resources.book_cache_range_from_current
import io.github.marckuku.listentime.shared.generated.resources.book_cache_range_start
import io.github.marckuku.listentime.shared.generated.resources.book_cache_retry_failed
import io.github.marckuku.listentime.shared.generated.resources.book_cache_running
import io.github.marckuku.listentime.shared.generated.resources.book_cache_start_count
import io.github.marckuku.listentime.shared.generated.resources.book_cache_status_summary
import io.github.marckuku.listentime.shared.generated.resources.book_cache_title
import io.github.marckuku.listentime.shared.generated.resources.book_cover_add
import io.github.marckuku.listentime.shared.generated.resources.book_cover_album_empty
import io.github.marckuku.listentime.shared.generated.resources.book_cover_album_name
import io.github.marckuku.listentime.shared.generated.resources.book_cover_change
import io.github.marckuku.listentime.shared.generated.resources.book_cover_create
import io.github.marckuku.listentime.shared.generated.resources.book_cover_current
import io.github.marckuku.listentime.shared.generated.resources.book_cover_default
import io.github.marckuku.listentime.shared.generated.resources.book_cover_delete_album
import io.github.marckuku.listentime.shared.generated.resources.book_cover_delete_image
import io.github.marckuku.listentime.shared.generated.resources.book_cover_empty
import io.github.marckuku.listentime.shared.generated.resources.book_cover_error
import io.github.marckuku.listentime.shared.generated.resources.book_cover_filter
import io.github.marckuku.listentime.shared.generated.resources.book_cover_online
import io.github.marckuku.listentime.shared.generated.resources.book_cover_original
import io.github.marckuku.listentime.shared.generated.resources.book_cover_pick
import io.github.marckuku.listentime.shared.generated.resources.book_cover_presets
import io.github.marckuku.listentime.shared.generated.resources.book_cover_range
import io.github.marckuku.listentime.shared.generated.resources.book_cover_remove_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_cover_rename
import io.github.marckuku.listentime.shared.generated.resources.book_cover_scope
import io.github.marckuku.listentime.shared.generated.resources.book_cover_search
import io.github.marckuku.listentime.shared.generated.resources.book_cover_stop
import io.github.marckuku.listentime.shared.generated.resources.book_cover_write_error
import io.github.marckuku.listentime.shared.generated.resources.book_sources_title
import io.github.marckuku.listentime.shared.generated.resources.settings_action_done
import io.github.marckuku.listentime.shared.generated.resources.book_export_action
import io.github.marckuku.listentime.shared.generated.resources.book_export_done
import io.github.marckuku.listentime.shared.generated.resources.book_export_epub_desc
import io.github.marckuku.listentime.shared.generated.resources.book_export_failed
import io.github.marckuku.listentime.shared.generated.resources.book_export_format_epub
import io.github.marckuku.listentime.shared.generated.resources.book_export_format_txt
import io.github.marckuku.listentime.shared.generated.resources.book_export_need_cache
import io.github.marckuku.listentime.shared.generated.resources.book_export_partial_hint
import io.github.marckuku.listentime.shared.generated.resources.book_export_title
import io.github.marckuku.listentime.shared.generated.resources.book_export_txt_desc
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_import
import io.github.marckuku.listentime.shared.generated.resources.player_favorite
import io.github.marckuku.listentime.shared.generated.resources.rss_detected_sources
import io.github.marckuku.listentime.shared.generated.resources.rss_empty
import io.github.marckuku.listentime.shared.generated.resources.rss_error
import io.github.marckuku.listentime.shared.generated.resources.rss_hint
import io.github.marckuku.listentime.shared.generated.resources.rss_import
import io.github.marckuku.listentime.shared.generated.resources.rss_import_link_done
import io.github.marckuku.listentime.shared.generated.resources.rss_invalid
import io.github.marckuku.listentime.shared.generated.resources.rss_more
import io.github.marckuku.listentime.shared.generated.resources.rss_no_sources
import io.github.marckuku.listentime.shared.generated.resources.rss_open_browser
import io.github.marckuku.listentime.shared.generated.resources.rss_open_webview
import io.github.marckuku.listentime.shared.generated.resources.rss_refresh
import io.github.marckuku.listentime.shared.generated.resources.rss_search
import io.github.marckuku.listentime.shared.generated.resources.rss_search_sources
import io.github.marckuku.listentime.shared.generated.resources.rss_sources
import io.github.marckuku.listentime.shared.generated.resources.rss_unstar
import io.github.marckuku.listentime.shared.generated.resources.rss_web_snapshot_view
import io.github.marckuku.listentime.shared.generated.resources.rss_web_source_hint
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedQuietToggleable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private fun stripRssHtml(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</(p|div|li|h[1-6]|blockquote)>"), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

private fun extractRssHost(url: String): String? {
    val afterScheme = url.substringAfter("://", "")
    if (afterScheme.isEmpty()) return null
    val host = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        .substringAfter('@').substringBefore(':')
        .removePrefix("www.")
    return host.takeIf { it.isNotBlank() }
}

private fun isDirectSourceImportUrl(url: String): Boolean {
    val lower = url.trim().lowercase()
    if (lower.startsWith("legado://") || lower.startsWith("yuedu://")) return true
    val path = lower.substringBefore('?').substringBefore('#')
    return (lower.startsWith("http://") || lower.startsWith("https://")) && path.endsWith(".json")
}

/**
 * 1:1 RSS Subscriptions panel inside the Book workspace (`书架 / 订阅`):
 * - Root source list with search, group filters, source management (edit/delete), and Favorites toggle;
 * - Direct single-URL / `startHtml` web sources (e.g. source hubs) open as an interactive desktop web-source
 *   stage with browser launch and one-click `.json` / `legado://` source link detection instead of throwing RSS parse errors;
 * - Standard RSS / rule feeds support categories, article search, pagination, favorites, and article reading.
 */
@Composable
fun SharedRssSubscriptionsPanel(
    graph: AppGraph,
    onOpenExternalUrl: ((String) -> Unit)? = null,
    onOpenRssWeb: ((SharedRssWebRequest) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val palette = rememberSharedSettingsPalette()
    val bottomInset = LocalSharedBottomInset.current
    val feeds by graph.books.rssFeeds.collectAsState()
    val favorites by graph.books.rssFavorites.collectAsState()

    var openedFeedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var sourceQuery by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var editingFeed by remember { mutableStateOf<RssSource?>(null) }

    var showImportDialog by remember { mutableStateOf(false) }
    var importInput by rememberSaveable { mutableStateOf("") }
    var importBusy by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    var openedArticle by remember { mutableStateOf<RssArticle?>(null) }
    var openedArticleBody by remember { mutableStateOf<String?>(null) }
    var openingArticle by remember { mutableStateOf(false) }

    val activeFeed = remember(feeds, openedFeedUrl) {
        openedFeedUrl?.let { url -> feeds.firstOrNull { it.sourceUrl == url } }
    }

    fun openArticleOrImport(article: RssArticle) {
        if (article.body.isBlank() && isDirectSourceImportUrl(article.link)) {
            scope.launch {
                statusNotice = null
                graph.books.importSourceLink(article.link)
                    .onSuccess { count -> statusNotice = getString(Res.string.rss_import_link_done, count) }
                    .onFailure { statusNotice = getString(Res.string.rss_invalid) }
            }
            return
        }
        val src = feeds.firstOrNull { it.sourceUrl == article.origin }
        val webOnlyArticle = article.body.isBlank() &&
            (src == null || src.ruleContent.isNullOrBlank()) &&
            article.link.startsWith("http", ignoreCase = true)
        if (webOnlyArticle && onOpenRssWeb != null) {
            val effectiveSrc = src ?: RssSource(article.origin, article.title, enableJs = false)
            onOpenRssWeb(SharedRssWebRequest(source = effectiveSrc, article = article))
            return
        }
        openedArticle = article
        if (src != null) {
            openingArticle = true
            scope.launch {
                openedArticleBody = graph.books.loadRssArticleContent(src, article).getOrDefault(article.body)
                openingArticle = false
            }
        } else {
            openedArticleBody = article.body
        }
    }

    // Level 3: Article reader view
    val currentArticle = openedArticle
    if (currentArticle != null) {
        val isFav = favorites.any { it.id == currentArticle.id }
        Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = { openedArticle = null; openedArticleBody = null },
                )
                Text(
                    text = currentArticle.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onOpenRssWeb != null) {
                    val originSource = feeds.firstOrNull { it.sourceUrl == currentArticle.origin }
                        ?: RssSource(currentArticle.origin, currentArticle.title, enableJs = false)
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.rss_open_webview),
                        primary = true,
                        onClick = {
                            onOpenRssWeb(SharedRssWebRequest(source = originSource, article = currentArticle))
                        },
                    )
                }
                if (onOpenExternalUrl != null && currentArticle.link.startsWith("http", ignoreCase = true)) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.rss_open_browser),
                        onClick = { onOpenExternalUrl(currentArticle.link) },
                    )
                }
                IconButton(onClick = { graph.books.toggleRssFavorite(currentArticle) }) {
                    Icon(
                        imageVector = if (isFav) SharedIcons.Filled.Star else SharedIcons.Outlined.Star,
                        contentDescription = stringResource(Res.string.rss_unstar),
                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (openingArticle) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                }
            } else {
                val paragraphs = remember(openedArticleBody, currentArticle.body) {
                    stripRssHtml(openedArticleBody ?: currentArticle.body)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .xmVerticalScroll(rememberScrollState(), bottomPadding = bottomInset, contentEndPadding = 10.dp)
                        .padding(bottom = bottomInset),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (currentArticle.date.isNotBlank()) {
                        Text(
                            text = currentArticle.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (paragraphs.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.rss_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        paragraphs.forEach { para ->
                            Text(text = para, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
        return
    }

    // Level 2: Opened feed detail (either direct web source or standard RSS/rule articles)
    if (activeFeed != null && !showFavoritesOnly) {
        val isDirectWeb = activeFeed.singleUrl || !activeFeed.startHtml.isNullOrBlank()
        if (isDirectWeb) {
            SharedRssWebSourceDetail(
                source = activeFeed,
                graph = graph,
                onBack = { openedFeedUrl = null },
                onOpenExternalUrl = onOpenExternalUrl,
                onOpenRssWeb = onOpenRssWeb?.let { open -> { open(SharedRssWebRequest(source = activeFeed)) } },
                modifier = modifier,
            )
        } else {
            SharedRssFeedArticlesDetail(
                source = activeFeed,
                graph = graph,
                favorites = favorites,
                onBack = { openedFeedUrl = null },
                onOpenArticle = ::openArticleOrImport,
                modifier = modifier,
            )
        }
        return
    }

    // Level 1: Subscriptions source list & Favorites
    val groups = remember(feeds) { feeds.flatMap { it.groups() }.distinct() }
    LaunchedEffect(groups) {
        if (selectedGroup != null && selectedGroup !in groups) selectedGroup = null
    }
    val filteredFeeds = remember(feeds, selectedGroup, sourceQuery) {
        val q = sourceQuery.trim()
        feeds.filter { feed ->
            (selectedGroup == null || selectedGroup in feed.groups()) &&
                (q.isEmpty() ||
                    feed.sourceName.contains(q, ignoreCase = true) ||
                    feed.sourceUrl.contains(q, ignoreCase = true) ||
                    feed.sourceGroup.orEmpty().contains(q, ignoreCase = true))
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedSettingsPillButton(
                label = stringResource(Res.string.rss_import),
                primary = true,
                onClick = { importInput = ""; importError = false; showImportDialog = true },
            )
            SharedBrowseChip(
                label = "${stringResource(Res.string.rss_sources)} ${feeds.size}",
                selected = !showFavoritesOnly,
                onClick = { showFavoritesOnly = false },
            )
            SharedBrowseChip(
                label = "${stringResource(Res.string.player_favorite)} ${favorites.size}",
                selected = showFavoritesOnly,
                onClick = { showFavoritesOnly = true },
            )
            Spacer(Modifier.weight(1f))
        }

        if (statusNotice != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusNotice!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { statusNotice = null }, modifier = Modifier.size(24.dp)) {
                        Icon(SharedIcons.Outlined.Close, contentDescription = stringResource(Res.string.action_close), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (showFavoritesOnly) {
            if (favorites.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.rss_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val favListState = rememberLazyListState()
                LazyColumn(
                    state = favListState,
                    modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(favListState, bottomPadding = bottomInset),
                    contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(favorites, key = { it.id }) { article ->
                        SharedRssArticleRow(
                            article = article,
                            isFavorite = true,
                            onClick = { openArticleOrImport(article) },
                            onToggleFavorite = { graph.books.toggleRssFavorite(article) },
                        )
                        SharedMediaHairlineDivider(startIndent = 8.dp)
                    }
                }
            }
        } else if (feeds.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.rss_no_sources),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = { importInput = ""; importError = false; showImportDialog = true }) {
                        Text(stringResource(Res.string.rss_import))
                    }
                }
            }
        } else {
            SharedSearchFieldRow(
                query = sourceQuery,
                onQueryChange = { sourceQuery = it },
                placeholder = stringResource(Res.string.rss_search_sources),
                onSubmit = {},
                onClear = { sourceQuery = "" },
                modifier = Modifier.fillMaxWidth(),
            )
            if (groups.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "all-groups") {
                        SharedBrowseChip(
                            label = stringResource(Res.string.book_sources_all_groups),
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                        )
                    }
                    items(groups, key = { it }) { g ->
                        SharedBrowseChip(
                            label = g,
                            selected = selectedGroup == g,
                            onClick = { selectedGroup = g },
                        )
                    }
                }
            }
            if (filteredFeeds.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.rss_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                val feedsListState = rememberLazyListState()
                LazyColumn(
                    state = feedsListState,
                    modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(feedsListState, bottomPadding = bottomInset),
                    contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                ) {
                    itemsIndexed(filteredFeeds, key = { _, feed -> feed.sourceUrl }) { index, feed ->
                        if (index > 0) SharedMediaHairlineDivider(startIndent = 56.dp)
                        val isWebFeed = feed.singleUrl || !feed.startHtml.isNullOrBlank()
                        SharedRssSourceListRow(
                            feed = feed,
                            onOpen = {
                                if (isWebFeed && onOpenRssWeb != null) {
                                    onOpenRssWeb(SharedRssWebRequest(source = feed))
                                } else {
                                    openedFeedUrl = feed.sourceUrl
                                }
                            },
                            onOpenWebView = if (isWebFeed && onOpenRssWeb != null) {
                                { onOpenRssWeb(SharedRssWebRequest(source = feed)) }
                            } else {
                                null
                            },
                            onInspectSnapshot = if (isWebFeed) {
                                { openedFeedUrl = feed.sourceUrl }
                            } else {
                                null
                            },
                            onOpenBrowser = onOpenExternalUrl?.takeIf { feed.sourceUrl.startsWith("http", ignoreCase = true) }?.let { open ->
                                { open(feed.sourceUrl) }
                            },
                            onEdit = { editingFeed = feed },
                            onDelete = { graph.books.removeRssFeed(feed.sourceUrl) },
                        )
                    }
                }
            }
        }
    }

    editingFeed?.let { feed ->
        var editName by remember(feed.sourceUrl) { mutableStateOf(feed.sourceName) }
        var editGroup by remember(feed.sourceUrl) { mutableStateOf(feed.sourceGroup.orEmpty()) }
        XmAlertDialog(
            onDismissRequest = { editingFeed = null },
            maxWidth = 480.dp,
            title = { Text(stringResource(Res.string.rss_sources)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SharedXmTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = stringResource(Res.string.book_sources_edit_name),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SharedXmTextField(
                        value = editGroup,
                        onValueChange = { editGroup = it },
                        label = stringResource(Res.string.book_sources_edit_group),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.bookmark_save),
                    primary = true,
                    enabled = editName.isNotBlank(),
                    onClick = {
                        graph.books.updateRssFeed(feed.sourceUrl, editName.trim(), editGroup.trim())
                        editingFeed = null
                    },
                )
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.book_sources_delete),
                        danger = true,
                        onClick = {
                            graph.books.removeRssFeed(feed.sourceUrl)
                            editingFeed = null
                        },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_cancel),
                        onClick = { editingFeed = null },
                    )
                }
            },
        )
    }

    if (showImportDialog) {
        fun submitImport() {
            if (importInput.isBlank() || importBusy) return
            importBusy = true
            importError = false
            scope.launch {
                val res = graph.books.importRssFeeds(importInput)
                importBusy = false
                res.onSuccess { count ->
                    showImportDialog = false
                    statusNotice = getString(Res.string.rss_import_link_done, count)
                }.onFailure {
                    importError = true
                }
            }
        }
        XmAlertDialog(
            onDismissRequest = { if (!importBusy) showImportDialog = false },
            maxWidth = 480.dp,
            title = { Text(stringResource(Res.string.rss_import)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SharedXmTextField(
                        value = importInput,
                        onValueChange = { importInput = it; importError = false },
                        placeholder = stringResource(Res.string.rss_hint),
                        enabled = !importBusy,
                        minLines = 2,
                        maxLines = 4,
                        imeAction = ImeAction.Done,
                        onImeAction = ::submitImport,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (importError) {
                        Text(
                            text = stringResource(Res.string.rss_invalid),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(enabled = !importBusy && importInput.isNotBlank(), onClick = ::submitImport) {
                    Text(stringResource(Res.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(enabled = !importBusy, onClick = { showImportDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SharedRssSourceListRow(
    feed: RssSource,
    onOpen: () -> Unit,
    onOpenWebView: (() -> Unit)? = null,
    onInspectSnapshot: (() -> Unit)? = null,
    onOpenBrowser: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val isWebsite = feed.singleUrl || !feed.startHtml.isNullOrBlank()
    val subtitle = remember(feed) {
        val host = extractRssHost(feed.sourceUrl)?.takeUnless { it.equals(feed.sourceName, ignoreCase = true) }
        (feed.groups() + listOfNotNull(host)).distinct().joinToString(" · ")
    }
    var menuOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.onSecondaryClick { menuOpen = true }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp), onClick = onOpen)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SharedSettingsToneBadge(
                icon = if (isWebsite) SharedIcons.Outlined.Language else SharedIcons.Outlined.MenuBook,
                tone = if (isWebsite) SharedSettingsTone.Listen else SharedSettingsTone.Book,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = feed.sourceName,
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
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = SharedIcons.Outlined.MoreHoriz,
                        contentDescription = stringResource(Res.string.action_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
                SharedMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (onOpenWebView != null) {
                        SharedMenuItem(
                            text = stringResource(Res.string.rss_open_webview),
                            icon = SharedIcons.Outlined.Language,
                            onClick = { menuOpen = false; onOpenWebView() },
                        )
                    }
                    if (onInspectSnapshot != null) {
                        SharedMenuItem(
                            text = stringResource(Res.string.rss_web_snapshot_view),
                            icon = SharedIcons.Outlined.Link,
                            onClick = { menuOpen = false; onInspectSnapshot() },
                        )
                    }
                    if (onOpenBrowser != null) {
                        SharedMenuItem(
                            text = stringResource(Res.string.rss_open_browser),
                            icon = SharedIcons.Outlined.Language,
                            onClick = { menuOpen = false; onOpenBrowser() },
                        )
                    }
                    SharedMenuItem(
                        text = stringResource(Res.string.book_sources_edit_name),
                        icon = SharedIcons.Outlined.Edit,
                        onClick = { menuOpen = false; onEdit() },
                    )
                    SharedMenuItem(
                        text = stringResource(Res.string.book_sources_delete),
                        icon = SharedIcons.Outlined.Delete,
                        destructive = true,
                        onClick = { menuOpen = false; onDelete() },
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedRssWebSourceDetail(
    source: RssSource,
    graph: AppGraph,
    onBack: () -> Unit,
    onOpenExternalUrl: ((String) -> Unit)?,
    onOpenRssWeb: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val palette = rememberSharedSettingsPalette()
    val bottomInset = LocalSharedBottomInset.current
    var loading by remember(source.sourceUrl) { mutableStateOf(true) }
    var snapshot by remember(source.sourceUrl) { mutableStateOf<SharedRssWebSnapshot?>(null) }
    var importingUrl by remember { mutableStateOf<String?>(null) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(source.sourceUrl, refreshNonce) {
        loading = true
        snapshot = graph.books.loadRssWebSnapshot(source).getOrNull()
        loading = false
    }

    val effectiveUrl = snapshot?.targetUrl?.takeIf { it.isNotBlank() } ?: source.sourceUrl

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
            Text(
                text = source.sourceName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.rss_refresh),
                onClick = { refreshNonce++ },
            )
            if (onOpenRssWeb != null) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.rss_open_webview),
                    primary = true,
                    onClick = onOpenRssWeb,
                )
            }
            if (onOpenExternalUrl != null && effectiveUrl.startsWith("http", ignoreCase = true)) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.rss_open_browser),
                    primary = onOpenRssWeb == null,
                    onClick = { onOpenExternalUrl(effectiveUrl) },
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .xmVerticalScroll(rememberScrollState(), bottomPadding = bottomInset, contentEndPadding = 10.dp)
                .padding(bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.rss_web_source_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = effectiveUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (importFeedback != null) {
                        Text(
                            text = importFeedback!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            if (loading) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                }
            } else {
                val detected = snapshot?.sourceLinks.orEmpty()
                if (detected.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.rss_detected_sources, detected.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            detected.forEachIndexed { idx, link ->
                                if (idx > 0) SharedMediaHairlineDivider(startIndent = 14.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = link.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = link.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.library_sheet_import),
                                        enabled = importingUrl == null,
                                        onClick = {
                                            importingUrl = link.url
                                            importFeedback = null
                                            scope.launch {
                                                graph.books.importSourceLink(link.url)
                                                    .onSuccess { count ->
                                                        importFeedback = getString(Res.string.rss_import_link_done, count)
                                                    }
                                                    .onFailure {
                                                        importFeedback = getString(Res.string.rss_invalid)
                                                    }
                                                importingUrl = null
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                val paragraphs = snapshot?.summaryParagraphs.orEmpty()
                if (paragraphs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            paragraphs.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedRssFeedArticlesDetail(
    source: RssSource,
    graph: AppGraph,
    favorites: List<RssArticle>,
    onBack: () -> Unit,
    onOpenArticle: (RssArticle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val bottomInset = LocalSharedBottomInset.current
    var categories by remember(source.sourceUrl) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var selectedCategoryIdx by remember(source.sourceUrl) { mutableIntStateOf(0) }
    var searchQuery by remember(source.sourceUrl) { mutableStateOf("") }
    var submittedSearch by remember(source.sourceUrl) { mutableStateOf("") }

    var articles by remember(source.sourceUrl) { mutableStateOf<List<RssArticle>>(emptyList()) }
    var nextUrl by remember(source.sourceUrl) { mutableStateOf<String?>(null) }
    var page by remember(source.sourceUrl) { mutableIntStateOf(1) }
    var loading by remember(source.sourceUrl) { mutableStateOf(false) }
    var loadError by remember(source.sourceUrl) { mutableStateOf(false) }

    fun loadPage(targetUrl: String, targetPage: Int, query: String, append: Boolean) {
        scope.launch {
            loading = true
            loadError = false
            graph.books.loadRssPage(source, targetUrl, targetPage, query).onSuccess { res ->
                articles = if (append) (articles + res.items).distinctBy { it.id } else res.items
                nextUrl = res.nextUrl
                page = targetPage
            }.onFailure {
                if (!append) loadError = true
            }
            loading = false
        }
    }

    LaunchedEffect(source.sourceUrl) {
        val loadedCats = graph.books.loadRssCategories(source).getOrDefault(listOf("" to source.sourceUrl))
        categories = loadedCats.ifEmpty { listOf("" to source.sourceUrl) }
        selectedCategoryIdx = 0
    }

    val currentCategoryUrl = categories.getOrNull(selectedCategoryIdx)?.second ?: source.sourceUrl
    val supportsRemoteSearch = currentCategoryUrl.contains("{{key") ||
        currentCategoryUrl.contains("searchKey") ||
        currentCategoryUrl.contains("@js:") ||
        currentCategoryUrl.contains("<js>")

    LaunchedEffect(currentCategoryUrl, if (supportsRemoteSearch) submittedSearch else "") {
        if (categories.isNotEmpty()) {
            loadPage(currentCategoryUrl, 1, if (supportsRemoteSearch) submittedSearch else "", append = false)
        }
    }

    val visibleArticles = remember(articles, searchQuery, supportsRemoteSearch) {
        val q = searchQuery.trim()
        if (supportsRemoteSearch || q.isEmpty()) articles
        else articles.filter { it.title.contains(q, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
            Text(
                text = source.sourceName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.rss_refresh),
                onClick = { loadPage(currentCategoryUrl, 1, if (supportsRemoteSearch) submittedSearch else "", append = false) },
            )
        }

        if (categories.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(categories) { idx, pair ->
                    SharedBrowseChip(
                        label = pair.first.ifBlank { source.sourceName },
                        selected = idx == selectedCategoryIdx,
                        onClick = {
                            selectedCategoryIdx = idx
                            searchQuery = ""
                            submittedSearch = ""
                        },
                    )
                }
            }
        }

        SharedSearchFieldRow(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(Res.string.rss_search),
            onSubmit = { submittedSearch = searchQuery.trim() },
            onClear = { searchQuery = ""; submittedSearch = "" },
            modifier = Modifier.fillMaxWidth(),
        )

        when {
            loading && visibleArticles.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            loadError && visibleArticles.isEmpty() -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(Res.string.rss_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { loadPage(currentCategoryUrl, 1, if (supportsRemoteSearch) submittedSearch else "", false) }) {
                    Text(stringResource(Res.string.action_retry))
                }
            }
            visibleArticles.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.rss_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> {
                val articlesListState = rememberLazyListState()
                LazyColumn(
                    state = articlesListState,
                    modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(articlesListState, bottomPadding = bottomInset),
                    contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                items(visibleArticles, key = { it.id }) { article ->
                    SharedRssArticleRow(
                        article = article,
                        isFavorite = favorites.any { it.id == article.id },
                        onClick = { onOpenArticle(article) },
                        onToggleFavorite = { graph.books.toggleRssFavorite(article) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
                if (nextUrl != null) {
                    item(key = "rss-more") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = {
                                    loadPage(nextUrl!!, page + 1, if (supportsRemoteSearch) submittedSearch else "", append = true)
                                },
                            ) {
                                Text(stringResource(Res.string.rss_more))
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
private fun SharedRssArticleRow(
    article: RssArticle,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (article.image.isNotBlank()) {
            SharedArtworkImage(
                url = article.image,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(56.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = remember(article) {
                listOfNotNull(
                    extractRssHost(article.link) ?: extractRssHost(article.origin),
                    article.date.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = if (isFavorite) SharedIcons.Filled.Star else SharedIcons.Outlined.Star,
                contentDescription = null,
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** 1:1 Chapter caching dialog for a book (All / From current / Custom range + live task progress). */
@Composable
fun SharedBookCacheDialog(
    book: Book,
    graph: AppGraph,
    onDismiss: () -> Unit,
) {
    val cacheTasks by graph.books.cacheTasks.collectAsState()
    val cacheVersion by graph.books.chapterCacheVersion.collectAsState()
    var chapters by remember(book.bookUrl) { mutableStateOf<List<BookChapter>>(emptyList()) }
    var loadingChapters by remember(book.bookUrl) { mutableStateOf(true) }
    var rangeMode by rememberSaveable(book.bookUrl) { mutableIntStateOf(0) } // 0=All, 1=FromCurrent, 2=Custom
    var customStart by rememberSaveable(book.bookUrl) { mutableStateOf("1") }
    var customEnd by rememberSaveable(book.bookUrl) { mutableStateOf("") }

    LaunchedEffect(book.bookUrl) {
        loadingChapters = true
        chapters = graph.books.loadChapters(book, forceRefresh = false).getOrDefault(emptyList())
        if (customEnd.isBlank() && chapters.isNotEmpty()) {
            customEnd = chapters.size.toString()
        }
        loadingChapters = false
    }

    val cached = remember(book.bookUrl, chapters, cacheVersion) {
        graph.books.cachedChapterIndices(book.bookUrl, chapters)
    }
    val readableTotal = remember(chapters) { chapters.count { !it.isVolume } }
    val activeTask = cacheTasks[book.bookUrl]

    val (startIdx, endIdx) = when (rangeMode) {
        1 -> book.durChapterIndex.coerceIn(0, (chapters.lastIndex).coerceAtLeast(0)) to (chapters.lastIndex).coerceAtLeast(0)
        2 -> {
            val s = ((customStart.toIntOrNull() ?: 1) - 1).coerceIn(0, (chapters.lastIndex).coerceAtLeast(0))
            val e = ((customEnd.toIntOrNull() ?: chapters.size) - 1).coerceIn(s, (chapters.lastIndex).coerceAtLeast(s))
            s to e
        }
        else -> 0 to (chapters.lastIndex).coerceAtLeast(0)
    }
    val missingCount = remember(chapters, cached, startIdx, endIdx) {
        if (chapters.isEmpty()) 0
        else chapters.subList(startIdx, endIdx + 1).count { !it.isVolume && it.index !in cached }
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.book_cache_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (loadingChapters) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    Text(
                        text = stringResource(Res.string.book_cache_status_summary, cached.size, readableTotal),
                        style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (activeTask != null && (activeTask.isActive || activeTask.failedCount > 0)) {
                        val statusText = when (activeTask.status) {
                            SharedBookCacheStatus.Running -> stringResource(Res.string.book_cache_running, activeTask.completed, activeTask.totalTarget)
                            SharedBookCacheStatus.Paused -> stringResource(Res.string.book_cache_paused, activeTask.completed, activeTask.totalTarget)
                            SharedBookCacheStatus.Failed -> stringResource(Res.string.book_cache_failed)
                            else -> stringResource(Res.string.book_cache_done_with_failures, activeTask.completed, activeTask.failedCount)
                        }
                        Text(statusText, style = MaterialTheme.typography.labelLarge.sharedTabular())
                        LinearProgressIndicator(progress = { activeTask.progress }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (activeTask.status == SharedBookCacheStatus.Running) {
                                OutlinedButton(onClick = { graph.books.pauseBookCache(book.bookUrl) }) {
                                    Text(stringResource(Res.string.action_pause))
                                }
                            } else if (activeTask.status == SharedBookCacheStatus.Paused) {
                                Button(onClick = { graph.books.resumeBookCache(book.bookUrl) }) {
                                    Text(stringResource(Res.string.action_resume))
                                }
                            }
                            if (activeTask.failedCount > 0 && !activeTask.isActive) {
                                Button(onClick = { graph.books.retryFailedBookCache(book, chapters) }) {
                                    Text(stringResource(Res.string.book_cache_retry_failed, activeTask.failedCount))
                                }
                            }
                            if (activeTask.isActive) {
                                TextButton(onClick = { graph.books.cancelBookCache(book.bookUrl) }) {
                                    Text(stringResource(Res.string.action_cancel), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    } else {
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.book_cache_range_all),
                                stringResource(Res.string.book_cache_range_from_current),
                                stringResource(Res.string.book_cache_range_custom),
                            ),
                            selected = rangeMode,
                            onSelect = { rangeMode = it },
                        )
                        if (rangeMode == 2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SharedXmTextField(
                                    value = customStart,
                                    onValueChange = { customStart = it.filter(Char::isDigit) },
                                    label = stringResource(Res.string.book_cache_range_start),
                                    modifier = Modifier.weight(1f),
                                )
                                SharedXmTextField(
                                    value = customEnd,
                                    onValueChange = { customEnd = it.filter(Char::isDigit) },
                                    label = stringResource(Res.string.book_cache_range_end),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (activeTask == null || !activeTask.isActive) {
                Button(
                    enabled = !loadingChapters && missingCount > 0,
                    onClick = {
                        graph.books.startBookCache(book, chapters, startIdx, endIdx)
                    },
                ) {
                    Text(
                        if (missingCount > 0) stringResource(Res.string.book_cache_start_count, missingCount)
                        else stringResource(Res.string.book_cache_already_done),
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}

/** 1:1 Book export dialog (EPUB or TXT written directly to downloads directory). */
@Composable
fun SharedBookExportDialog(
    book: Book,
    graph: AppGraph,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var chapters by remember(book.bookUrl) { mutableStateOf<List<BookChapter>>(emptyList()) }
    var loading by remember(book.bookUrl) { mutableStateOf(true) }
    var asEpub by rememberSaveable(book.bookUrl) { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var exportedCount by remember { mutableStateOf<Int?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(book.bookUrl) {
        loading = true
        chapters = graph.books.loadChapters(book, forceRefresh = false).getOrDefault(emptyList())
        loading = false
    }

    val cachedCount = remember(book.bookUrl, chapters) {
        if (book.isLocal) chapters.count { !it.isVolume }
        else graph.books.cachedChapterIndices(book.bookUrl, chapters).size
    }

    XmAlertDialog(
        onDismissRequest = { if (!exporting) onDismiss() },
        title = { Text(stringResource(Res.string.book_export_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                } else {
                    Text(
                        text = stringResource(
                            if (cachedCount == 0) Res.string.book_export_need_cache else Res.string.book_export_partial_hint,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.book_export_format_txt),
                            stringResource(Res.string.book_export_format_epub),
                        ),
                        selected = if (asEpub) 1 else 0,
                        onSelect = { asEpub = it == 1 },
                    )
                    Text(
                        text = stringResource(if (asEpub) Res.string.book_export_epub_desc else Res.string.book_export_txt_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (exportedCount != null) {
                        Text(
                            text = stringResource(Res.string.book_export_done, exportedCount ?: 0),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (failed) {
                        Text(
                            text = stringResource(Res.string.book_export_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !loading && !exporting && cachedCount > 0,
                onClick = {
                    exporting = true
                    failed = false
                    exportedCount = null
                    scope.launch {
                        val safeName = book.name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "book" }
                        val ext = if (asEpub) "epub" else "txt"
                        val outPath = PlatformFiles.join(graph.directories.downloadsDir, "$safeName.$ext")
                        graph.books.exportBookToFile(book, chapters, asEpub, outPath)
                            .onSuccess { count -> exportedCount = count }
                            .onFailure { failed = true }
                        exporting = false
                    }
                },
            ) {
                Text(stringResource(Res.string.book_export_action))
            }
        },
        dismissButton = {
            TextButton(enabled = !exporting, onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}

/** 1:1 Book cover picker & gallery manager aligned with Android `BookCoverSheet`. */
@Composable
fun SharedBookCoverDialog(
    book: Book,
    graph: AppGraph,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val imagePicker = LocalSharedImageFilePicker.current
    val multiImagePicker = LocalSharedMultiImageFilePicker.current
    val sources = remember(graph) { graph.books.coverSources() }
    var filter by remember { mutableStateOf<SharedCoverScope?>(null) }
    var candidates by remember { mutableStateOf(emptyList<SearchBook>()) }
    var search by remember { mutableStateOf<Job?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var albums by remember { mutableStateOf(emptyList<SharedCoverAlbum>()) }
    var albumId by rememberSaveable { mutableStateOf<String?>(null) }
    val album = albums.find { it.id == albumId }
    var busy by remember { mutableStateOf(false) }
    var errorRes by remember { mutableStateOf<StringResource?>(null) }
    var showScope by remember { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var rename by rememberSaveable { mutableStateOf(false) }
    var deletingImagePath by remember { mutableStateOf<String?>(null) }
    var deleteAlbum by remember { mutableStateOf(false) }

    fun startSearch(range: SharedCoverScope, refresh: Boolean) {
        search?.cancel()
        if (filter != range) candidates = emptyList()
        filter = range
        if (refresh) revision++
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                graph.books.coverOptions(book, range, refresh).collect { candidates = it }
            } finally {
                if (search == coroutineContext.job) search = null
            }
        }
        search = job
        job.start()
    }

    LaunchedEffect(book.bookUrl) {
        albums = graph.books.listCoverAlbums()
        val storedScope = graph.books.loadCoverScope()
        if (sources.isNotEmpty()) {
            startSearch(storedScope, refresh = false)
        } else {
            filter = storedScope
        }
    }

    fun applyCover(path: String?) {
        if (graph.books.setBookCover(book.bookUrl, path)) {
            onDismiss()
        } else {
            errorRes = Res.string.book_cover_write_error
        }
    }

    fun runAction(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        errorRes = null
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errorRes = Res.string.book_cover_write_error
            } finally {
                busy = false
            }
        }
    }

    fun editAlbums(change: suspend () -> String?) = runAction {
        val nextId = change()
        albums = graph.books.listCoverAlbums()
        albumId = nextId
    }

    SharedFloatingDialog(
        onDismissRequest = {
            search?.cancel()
            onDismiss()
        },
        maxWidth = 620.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(Res.string.book_cover_change),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = book.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (sources.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            if (search != null) {
                                search?.cancel()
                                search = null
                            } else {
                                filter?.let { startSearch(it, refresh = true) }
                            }
                        },
                        enabled = filter != null,
                    ) {
                        Icon(
                            imageVector = if (search != null) SharedIcons.Outlined.Cancel else SharedIcons.Outlined.Refresh,
                            contentDescription = stringResource(
                                if (search != null) Res.string.book_cover_stop else Res.string.book_cover_search,
                            ),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        search?.cancel()
                        onDismiss()
                    },
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.action_close),
                    )
                }
            }

            if (busy || search != null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            errorRes?.let { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            val coverGridState = rememberLazyGridState()
            LazyVerticalGrid(
                state = coverGridState,
                columns = GridCells.Adaptive(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 520.dp)
                    .xmVerticalScrollbar(coverGridState),
                contentPadding = PaddingValues(end = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Album switcher row
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val homeLabel = stringResource(Res.string.book_cover_presets)
                        if (albums.isEmpty()) {
                            Text(
                                text = homeLabel,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(
                                onClick = {
                                    rename = false
                                    naming = true
                                },
                                enabled = !busy,
                            ) {
                                Icon(SharedIcons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.book_cover_create))
                            }
                        } else {
                            if (albums.size <= 2) {
                                SharedSlidingSegments(
                                    labels = listOf(homeLabel) + albums.map { it.name },
                                    selected = albums.indexOf(album) + 1,
                                    onSelect = { albumId = albums.getOrNull(it - 1)?.id },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SharedBrowseChip(
                                        label = homeLabel,
                                        selected = album == null,
                                        onClick = { albumId = null },
                                    )
                                    albums.forEach { option ->
                                        SharedBrowseChip(
                                            label = option.name,
                                            selected = albumId == option.id,
                                            onClick = { albumId = option.id },
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    rename = false
                                    naming = true
                                },
                                enabled = !busy,
                            ) {
                                Icon(
                                    SharedIcons.Outlined.Add,
                                    contentDescription = stringResource(Res.string.book_cover_create),
                                )
                            }
                        }
                    }
                }

                // Local image pick / album management row
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (album == null) {
                            if (imagePicker != null) {
                                FilledTonalButton(
                                    onClick = {
                                        runAction {
                                            val picked = imagePicker.invoke() ?: return@runAction
                                            val pinned = graph.books.pinCoverImageBytes(picked.first, picked.second)
                                            if (pinned != null) {
                                                applyCover(pinned)
                                            } else {
                                                errorRes = Res.string.book_cover_error
                                            }
                                        }
                                    },
                                    enabled = !busy,
                                ) {
                                    Text(stringResource(Res.string.book_cover_pick))
                                }
                            }
                        } else {
                            if (multiImagePicker != null || imagePicker != null) {
                                FilledTonalButton(
                                    onClick = {
                                        val targetAlbumId = album.id
                                        runAction {
                                            val pickedList = when {
                                                multiImagePicker != null -> multiImagePicker.invoke()
                                                imagePicker != null -> listOfNotNull(imagePicker.invoke())
                                                else -> emptyList()
                                            }
                                            if (pickedList.isNotEmpty()) {
                                                val failures = graph.books.addCoverAlbumImages(targetAlbumId, pickedList)
                                                albums = graph.books.listCoverAlbums()
                                                albumId = targetAlbumId
                                                if (failures > 0) errorRes = Res.string.book_cover_error
                                            }
                                        }
                                    },
                                    enabled = !busy,
                                ) {
                                    Text(stringResource(Res.string.book_cover_add))
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    rename = true
                                    naming = true
                                },
                                enabled = !busy,
                            ) {
                                Icon(
                                    SharedIcons.Outlined.Edit,
                                    contentDescription = stringResource(Res.string.book_cover_rename),
                                )
                            }
                            IconButton(
                                onClick = { deleteAlbum = true },
                                enabled = !busy,
                            ) {
                                Icon(
                                    SharedIcons.Outlined.Delete,
                                    contentDescription = stringResource(Res.string.book_cover_delete_album),
                                )
                            }
                        }
                    }
                }

                val extra = candidates.filter { it.coverUrl != book.coverUrl }
                if (album == null) {
                    item(key = "original") {
                        SharedCoverOptionTile(
                            book = book,
                            url = book.coverUrl,
                            label = stringResource(Res.string.book_cover_original),
                            selected = book.customCoverUrl == null,
                            enabled = !busy,
                            onSelect = { applyCover(null) },
                        )
                    }
                    item(key = "default") {
                        SharedCoverOptionTile(
                            book = book,
                            url = null,
                            label = stringResource(Res.string.book_cover_default),
                            selected = book.customCoverUrl == Book.DEFAULT_COVER,
                            enabled = !busy,
                            onSelect = { applyCover(Book.DEFAULT_COVER) },
                        )
                    }
                    val custom = book.customCoverUrl
                    if (custom != null && custom != Book.DEFAULT_COVER && extra.none { it.coverUrl == custom }) {
                        item(key = "current") {
                            SharedCoverOptionTile(
                                book = book,
                                url = custom,
                                label = stringResource(Res.string.book_cover_current),
                                selected = true,
                                enabled = !busy,
                                onSelect = onDismiss,
                            )
                        }
                    }
                } else {
                    if (album.imagePaths.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(Res.string.book_cover_album_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                    items(album.imagePaths, key = { it }) { imagePath ->
                        SharedCoverOptionTile(
                            book = book,
                            url = imagePath,
                            label = null,
                            selected = false,
                            enabled = !busy,
                            onSelect = {
                                runAction {
                                    val pinned = graph.books.pinCoverAlbumImage(album.id, imagePath)
                                    if (pinned != null) {
                                        applyCover(pinned)
                                    } else {
                                        errorRes = Res.string.book_cover_write_error
                                    }
                                }
                            },
                            onRemove = { deletingImagePath = imagePath },
                            requireLoaded = true,
                        )
                    }
                }

                // Online book-source covers section
                if (sources.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.book_cover_online),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(
                                onClick = { showScope = true },
                                enabled = !busy && filter != null,
                            ) {
                                Icon(SharedIcons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(
                                        Res.string.book_cover_range,
                                        sources.count { filter?.includes(it) == true },
                                    ),
                                )
                            }
                        }
                    }
                    items(extra, key = { "web:${it.coverUrl}" }) { option ->
                        key(revision) {
                            SharedCoverOptionTile(
                                book = book,
                                url = option.coverUrl,
                                label = option.originName,
                                selected = book.customCoverUrl == option.coverUrl,
                                enabled = !busy,
                                onSelect = { applyCover(option.coverUrl) },
                                requireLoaded = true,
                            )
                        }
                    }
                    if (search == null && filter != null && extra.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(Res.string.book_cover_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showScope) {
        SharedCoverScopeDialog(
            sources = sources,
            initial = filter ?: SharedCoverScope(),
            onDismiss = { showScope = false },
            onApply = { nextScope ->
                showScope = false
                runAction {
                    graph.books.saveCoverScope(nextScope)
                    startSearch(nextScope, refresh = true)
                }
            },
        )
    }

    if (naming) {
        var name by rememberSaveable { mutableStateOf(if (rename) album?.name.orEmpty() else "") }
        XmAlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(if (rename) Res.string.book_cover_rename else Res.string.book_cover_create)) },
            text = {
                SharedXmTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(Res.string.book_cover_album_name),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { naming = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank() && albums.none { it.name == name.trim() },
                    onClick = {
                        naming = false
                        val targetId = if (rename) album?.id else null
                        editAlbums { graph.books.saveCoverAlbumName(targetId, name) }
                    },
                ) {
                    Text(stringResource(Res.string.settings_action_done))
                }
            },
        )
    }

    if (album != null && (deleteAlbum || deletingImagePath != null)) {
        val targetImage = deletingImagePath
        val closeConfirm = {
            deleteAlbum = false
            deletingImagePath = null
        }
        XmAlertDialog(
            onDismissRequest = closeConfirm,
            title = {
                Text(
                    stringResource(
                        if (targetImage == null) Res.string.book_cover_delete_album else Res.string.book_cover_delete_image,
                    ),
                )
            },
            text = { Text(stringResource(Res.string.book_cover_remove_confirm, album.name)) },
            dismissButton = {
                TextButton(onClick = closeConfirm) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        closeConfirm()
                        editAlbums {
                            if (targetImage == null) {
                                graph.books.removeCoverAlbum(album.id)
                                null
                            } else {
                                graph.books.removeCoverAlbumImage(album.id, targetImage)
                                album.id
                            }
                        }
                    },
                ) {
                    Text(stringResource(Res.string.book_sources_delete), color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun SharedCoverOptionTile(
    book: Book,
    url: String?,
    label: String?,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null,
    requireLoaded: Boolean = false,
) {
    val resolvedUri = remember(url) { normalizeSharedMediaImageUri(url) }
    var loaded by remember(resolvedUri) { mutableStateOf(false) }
    var failed by remember(resolvedUri) { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                .padding(3.dp)
                .sharedPressable(
                    onClick = onSelect,
                    enabled = enabled && (!requireLoaded || loaded),
                    onClickLabel = stringResource(Res.string.book_cover_change),
                    hoverShape = shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (requireLoaded) {
                Surface(
                    shape = shape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.matchParentSize(),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (resolvedUri != null) {
                            AsyncImage(
                                model = resolvedUri,
                                contentDescription = label ?: book.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(shape),
                                onSuccess = {
                                    loaded = true
                                    failed = false
                                },
                                onError = {
                                    failed = true
                                    loaded = false
                                },
                            )
                        }
                        if (failed || resolvedUri == null) {
                            Icon(
                                imageVector = SharedIcons.Outlined.ErrorOutline,
                                contentDescription = stringResource(Res.string.book_cover_error),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                BookCoverPreviewBox(
                    bookName = book.name,
                    coverUrl = url,
                    modifier = Modifier.matchParentSize(),
                )
            }
            if (selected) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Check,
                        contentDescription = stringResource(Res.string.book_cover_current),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(4.dp).size(14.dp),
                    )
                }
            }
            if (onRemove != null) {
                FilledTonalIconButton(
                    onClick = onRemove,
                    enabled = enabled,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp),
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Delete,
                        contentDescription = stringResource(Res.string.book_cover_delete_image),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (label != null) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun SharedCoverScopeDialog(
    sources: List<BookSource>,
    initial: SharedCoverScope,
    onDismiss: () -> Unit,
    onApply: (SharedCoverScope) -> Unit,
) {
    val groups = remember(sources) { sources.flatMap { it.groups() }.distinct().sorted() }
    var byGroup by rememberSaveable { mutableStateOf(initial.byGroup && groups.isNotEmpty()) }
    var selected by rememberSaveable {
        val available = if (byGroup) groups else sources.map { it.bookSourceUrl }
        mutableStateOf(initial.selected.filter { it in available })
    }
    var query by rememberSaveable { mutableStateOf("") }
    val options = remember(byGroup, query, sources) {
        val entries = if (byGroup) groups.map { it to it } else sources.map { it.bookSourceUrl to it.bookSourceName }
        val q = query.trim()
        if (q.isEmpty()) entries else entries.filter { it.second.contains(q, ignoreCase = true) }
    }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.book_cover_scope)) },
        text = {
            val scopeListState = rememberLazyListState()
            LazyColumn(
                state = scopeListState,
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).xmVerticalScrollbar(scopeListState),
                contentPadding = PaddingValues(end = 10.dp),
            ) {
                if (groups.isNotEmpty()) {
                    item {
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.book_sources_title),
                                stringResource(Res.string.book_sources_edit_group),
                            ),
                            selected = if (byGroup) 1 else 0,
                            onSelect = {
                                if (byGroup != (it == 1)) {
                                    byGroup = it == 1
                                    selected = emptyList()
                                    query = ""
                                }
                            },
                        )
                    }
                }
                item {
                    SharedXmTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(Res.string.book_cover_filter),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                    )
                    SharedCoverScopeRow(
                        label = stringResource(Res.string.book_sources_all_groups),
                        checked = selected.isEmpty(),
                        onClick = { selected = emptyList() },
                    )
                }
                items(options, key = { it.first }) { (id, name) ->
                    SharedCoverScopeRow(
                        label = name,
                        checked = id in selected,
                        onClick = {
                            selected = if (id in selected) selected - id else selected + id
                        },
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(SharedCoverScope(byGroup = byGroup, selected = selected.toSet())) }) {
                Text(stringResource(Res.string.book_cover_search))
            }
        },
    )
}

@Composable
private fun SharedCoverScopeRow(
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .sharedQuietToggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
