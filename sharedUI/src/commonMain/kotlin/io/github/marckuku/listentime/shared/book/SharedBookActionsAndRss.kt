package io.github.marckuku.listentime.shared.book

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.RssArticle
import io.github.marckuku.listentime.core.book.model.RssSource
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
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
import io.github.marckuku.listentime.shared.generated.resources.book_cover_change
import io.github.marckuku.listentime.shared.generated.resources.book_cover_original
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
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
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

/** 1:1 Cover image URL editor dialog for a shelf book. */
@Composable
fun SharedBookCoverDialog(
    book: Book,
    graph: AppGraph,
    onDismiss: () -> Unit,
) {
    var coverUrl by remember(book.bookUrl) { mutableStateOf(book.customCoverUrl ?: book.coverUrl.orEmpty()) }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.book_cover_change)) },
        text = {
            SharedXmTextField(
                value = coverUrl,
                onValueChange = { coverUrl = it },
                placeholder = "https://...", // ui-text: data
                imeAction = ImeAction.Done,
                onImeAction = {
                    graph.books.setBookCover(book.bookUrl, coverUrl.trim())
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    graph.books.setBookCover(book.bookUrl, coverUrl.trim())
                    onDismiss()
                },
            ) {
                Text(stringResource(Res.string.action_confirm))
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        graph.books.setBookCover(book.bookUrl, null)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(Res.string.book_cover_original))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        },
    )
}
