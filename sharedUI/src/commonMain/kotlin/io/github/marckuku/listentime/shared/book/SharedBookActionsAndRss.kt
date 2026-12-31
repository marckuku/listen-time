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
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_sources_delete
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_resume
import io.github.marckuku.listentime.shared.generated.resources.action_retry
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
import io.github.marckuku.listentime.shared.generated.resources.rss_empty
import io.github.marckuku.listentime.shared.generated.resources.rss_error
import io.github.marckuku.listentime.shared.generated.resources.rss_hint
import io.github.marckuku.listentime.shared.generated.resources.rss_import
import io.github.marckuku.listentime.shared.generated.resources.rss_invalid
import io.github.marckuku.listentime.shared.generated.resources.rss_more
import io.github.marckuku.listentime.shared.generated.resources.rss_no_sources
import io.github.marckuku.listentime.shared.generated.resources.rss_refresh
import io.github.marckuku.listentime.shared.generated.resources.rss_sources
import io.github.marckuku.listentime.shared.generated.resources.rss_unstar
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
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

/** 1:1 RSS Subscriptions panel inside the Book workspace (`书架 / 订阅`). */
@Composable
fun SharedRssSubscriptionsPanel(
    graph: AppGraph,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val palette = rememberSharedSettingsPalette()
    val feeds by graph.books.rssFeeds.collectAsState()
    val favorites by graph.books.rssFavorites.collectAsState()

    var selectedFeedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importInput by rememberSaveable { mutableStateOf("") }
    var importBusy by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }

    var articles by remember { mutableStateOf<List<RssArticle>>(emptyList()) }
    var nextUrl by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf(false) }

    var openedArticle by remember { mutableStateOf<RssArticle?>(null) }
    var openedArticleBody by remember { mutableStateOf<String?>(null) }
    var openingArticle by remember { mutableStateOf(false) }

    val activeFeed = remember(feeds, selectedFeedUrl) {
        feeds.firstOrNull { it.sourceUrl == selectedFeedUrl } ?: feeds.firstOrNull { it.enabled } ?: feeds.firstOrNull()
    }

    fun loadFeed(source: RssSource, url: String? = null, targetPage: Int = 1, append: Boolean = false) {
        scope.launch {
            loading = true
            loadError = false
            graph.books.loadRssPage(source, url, targetPage).onSuccess { res ->
                articles = if (append) (articles + res.items).distinctBy { it.id } else res.items
                nextUrl = res.nextUrl
                page = targetPage
            }.onFailure {
                if (!append) loadError = true
            }
            loading = false
        }
    }

    LaunchedEffect(activeFeed?.sourceUrl, showFavoritesOnly) {
        if (!showFavoritesOnly && activeFeed != null) {
            loadFeed(activeFeed, null, 1, append = false)
        }
    }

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
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 84.dp),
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
                label = stringResource(Res.string.rss_sources),
                selected = !showFavoritesOnly,
                onClick = { showFavoritesOnly = false },
            )
            SharedBrowseChip(
                label = favorites.size.toString(),
                selected = showFavoritesOnly,
                onClick = { showFavoritesOnly = true },
            )
            Spacer(Modifier.weight(1f))
            if (!showFavoritesOnly && activeFeed != null) {
                IconButton(onClick = { loadFeed(activeFeed, null, 1, append = false) }) {
                    Icon(SharedIcons.Outlined.Refresh, contentDescription = stringResource(Res.string.rss_refresh))
                }
                IconButton(
                    onClick = {
                        graph.books.removeRssFeed(activeFeed.sourceUrl)
                        selectedFeedUrl = null
                    },
                ) {
                    Icon(
                        SharedIcons.Outlined.Delete,
                        contentDescription = stringResource(Res.string.book_sources_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        if (feeds.isEmpty() && !showFavoritesOnly) {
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
            if (!showFavoritesOnly && feeds.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(feeds, key = { it.sourceUrl }) { feed ->
                        SharedBrowseChip(
                            label = feed.sourceName,
                            selected = feed.sourceUrl == activeFeed?.sourceUrl,
                            onClick = { selectedFeedUrl = feed.sourceUrl },
                        )
                    }
                }
            }

            val displayed = if (showFavoritesOnly) favorites else articles
            when {
                !showFavoritesOnly && loading && displayed.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                }
                !showFavoritesOnly && loadError && displayed.isEmpty() -> Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    Text(stringResource(Res.string.rss_error), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (activeFeed != null) {
                        TextButton(onClick = { loadFeed(activeFeed, null, 1, false) }) {
                            Text(stringResource(Res.string.action_retry))
                        }
                    }
                }
                displayed.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.rss_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(displayed, key = { it.id }) { article ->
                        val isFav = favorites.any { it.id == article.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(hoverShape = RoundedCornerShape(10.dp)) {
                                    openedArticle = article
                                    val src = feeds.firstOrNull { it.sourceUrl == article.origin }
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
                                if (article.date.isNotBlank()) {
                                    Text(
                                        text = article.date,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(onClick = { graph.books.toggleRssFavorite(article) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (isFav) SharedIcons.Filled.Star else SharedIcons.Outlined.Star,
                                    contentDescription = null,
                                    tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                    if (!showFavoritesOnly && nextUrl != null && activeFeed != null) {
                        item(key = "rss-more") {
                            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                TextButton(onClick = { loadFeed(activeFeed, nextUrl, page + 1, append = true) }) {
                                    Text(stringResource(Res.string.rss_more))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        fun submitImport() {
            if (importInput.isBlank() || importBusy) return
            importBusy = true
            importError = false
            scope.launch {
                val res = graph.books.importRssFeeds(importInput)
                importBusy = false
                if (res.isSuccess) {
                    showImportDialog = false
                } else {
                    importError = true
                }
            }
        }
        XmAlertDialog(
            onDismissRequest = { if (!importBusy) showImportDialog = false },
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
