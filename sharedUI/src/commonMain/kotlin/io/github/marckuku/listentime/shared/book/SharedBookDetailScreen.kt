package io.github.marckuku.listentime.shared.book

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedTopGlassActionCapsule
import io.github.marckuku.listentime.shared.ui.SharedTopGlassCapsuleAction
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.book_detail_add_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_continue_reading
import io.github.marckuku.listentime.shared.generated.resources.book_detail_in_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_intro_empty
import io.github.marckuku.listentime.shared.generated.resources.book_detail_source_label
import io.github.marckuku.listentime.shared.generated.resources.book_detail_start_reading
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_empty
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_loading
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_origin_epub
import io.github.marckuku.listentime.shared.generated.resources.book_local_origin_txt
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_current
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_empty
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_failed
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_searching
import io.github.marckuku.listentime.shared.generated.resources.book_toc_cached
import io.github.marckuku.listentime.shared.generated.resources.book_toc_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_toc_reverse
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Shared Book Detail screen with responsive dual-pane layout (`≥840dp`):
 * left pane displays 3:4 portrait cover, metadata, single primary Read CTA, `CollectionsBookmark`
 * shelf toggle, `ChangeCircle` source switching, and synopsis; right pane renders the searchable TOC.
 */
@Composable
fun SharedBookDetailScreen(
    initialBook: Book,
    graph: AppGraph,
    onBack: () -> Unit,
    onStartReading: (Book, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val scope = rememberCoroutineScope()
    val shelf by graph.books.shelf.collectAsState()
    val cacheVersion by graph.books.chapterCacheVersion.collectAsState()

    var book by remember(initialBook.bookUrl) {
        mutableStateOf(shelf.firstOrNull { it.bookUrl == initialBook.bookUrl } ?: initialBook)
    }
    val onShelf = shelf.any { it.bookUrl == book.bookUrl }

    var chapters by remember(book.bookUrl) { mutableStateOf<List<BookChapter>>(emptyList()) }
    var loadingChapters by remember(book.bookUrl) { mutableStateOf(true) }
    var reversedOrder by remember { mutableStateOf(false) }
    var showSwitchDialog by remember { mutableStateOf(false) }

    val cachedIndices = remember(book.bookUrl, chapters, cacheVersion) {
        graph.books.cachedChapterIndices(book.bookUrl, chapters)
    }

    LaunchedEffect(book.bookUrl) {
        loadingChapters = true
        graph.books.loadBookInfo(book).onSuccess { updated ->
            book = updated
        }
        graph.books.loadChapters(book, forceRefresh = false).onSuccess { loaded ->
            chapters = loaded
            if (loaded.isNotEmpty() && book.totalChapterNum != loaded.size) {
                book = book.copy(
                    totalChapterNum = loaded.size,
                    latestChapterTitle = loaded.lastOrNull()?.title ?: book.latestChapterTitle,
                )
            }
        }
        loadingChapters = false
    }

    val displayedChapters = remember(chapters, reversedOrder) {
        if (reversedOrder) chapters.asReversed() else chapters
    }

    val originDisplay = when {
        book.isLocal && book.localFormat == Book.LOCAL_FORMAT_EPUB -> stringResource(Res.string.book_local_origin_epub)
        book.isLocal -> stringResource(Res.string.book_local_origin_txt)
        else -> book.originName
    }

    val palette = rememberSharedSettingsPalette()
    val infoPane: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            SharedDetailArtworkBackdrop(
                artworkUrl = book.displayCoverUrl,
                modifier = Modifier.fillMaxWidth().height(240.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spec.pagePadding, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Outlined.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                        onClick = onBack,
                    )
                    Spacer(Modifier.weight(1f))
                    SharedTopGlassActionCapsule {
                        if (!book.isLocal) {
                            SharedTopGlassCapsuleAction(
                                icon = SharedIcons.Outlined.ChangeCircle,
                                contentDescription = stringResource(Res.string.book_switch_source),
                                onClick = { showSwitchDialog = true },
                            )
                        }
                        SharedTopGlassCapsuleAction(
                            icon = SharedIcons.Outlined.Refresh,
                            contentDescription = stringResource(Res.string.book_toc_refresh),
                            onClick = {
                                loadingChapters = true
                                scope.launch {
                                    graph.books.loadChapters(book, forceRefresh = true).onSuccess { loaded ->
                                        chapters = loaded
                                    }
                                    loadingChapters = false
                                }
                            },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                    BookCoverTile(
                        book = book,
                        modifier = Modifier.width(116.dp).aspectRatio(3f / 4f),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = book.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (book.author.isNotBlank()) {
                            Text(
                                text = book.author,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (originDisplay.isNotBlank()) {
                            Text(
                                text = stringResource(Res.string.book_detail_source_label, originDisplay),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val targetIndex = book.durChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                            onStartReading(book, targetIndex)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(
                                if (book.durChapterIndex > 0 || book.durChapterPos > 0) {
                                    Res.string.book_detail_continue_reading
                                } else {
                                    Res.string.book_detail_start_reading
                                },
                            ),
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (onShelf) {
                                graph.books.removeFromShelf(book.bookUrl)
                            } else {
                                graph.books.addToShelf(book)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (onShelf) {
                                SharedIcons.Filled.CollectionsBookmark
                            } else {
                                SharedIcons.Outlined.CollectionsBookmark
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (onShelf) Res.string.book_detail_in_shelf else Res.string.book_detail_add_shelf,
                            ),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = book.intro?.trim()?.takeIf { it.isNotBlank() }
                            ?: stringResource(Res.string.book_detail_intro_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }

    val tocPane: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spec.pagePadding, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.book_detail_toc_title, chapters.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { reversedOrder = !reversedOrder }) {
                    Icon(
                        imageVector = SharedIcons.Outlined.SwapVert,
                        contentDescription = stringResource(Res.string.book_toc_reverse),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            when {
                loadingChapters -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 16.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(Res.string.book_detail_toc_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                displayedChapters.isEmpty() -> {
                    Text(
                        text = stringResource(Res.string.book_detail_toc_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 84.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(displayedChapters, key = { "${it.index}:${it.url}" }) { chapter ->
                            val isCurrent = chapter.index == book.durChapterIndex
                            val isCached = chapter.index in cachedIndices
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable(
                                        enabled = !chapter.isVolume,
                                        hoverShape = RoundedCornerShape(8.dp),
                                        onClick = { onStartReading(book, chapter.index) },
                                    )
                                    .padding(vertical = 11.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = chapter.title,
                                    style = if (chapter.isVolume) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent || chapter.isVolume) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        chapter.isVolume -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isCached && !chapter.isVolume && !book.isLocal) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(Res.string.book_toc_cached),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            SharedMediaHairlineDivider()
                        }
                    }
                }
            }
        }
    }

    if (spec.isDualPane) {
        SharedDualPaneContent(listPane = infoPane, detailPane = tocPane, modifier = modifier)
    } else {
        Column(modifier.fillMaxSize()) {
            Box(Modifier.weight(0.52f)) { infoPane() }
            SharedMediaHairlineDivider()
            Box(Modifier.weight(0.48f)) { tocPane() }
        }
    }

    if (showSwitchDialog) {
        SharedBookSwitchSourceDialog(
            book = book,
            currentChapterTitle = chapters.getOrNull(book.durChapterIndex)?.title ?: book.durChapterTitle,
            graph = graph,
            onDismiss = { showSwitchDialog = false },
            onSwitched = { switchedBook, switchedChapters ->
                book = switchedBook
                chapters = switchedChapters
                showSwitchDialog = false
            },
        )
    }
}

/** Shared source-switching dialog reused by both Book Detail and Book Reader. */
@Composable
fun SharedBookSwitchSourceDialog(
    book: Book,
    currentChapterTitle: String?,
    graph: AppGraph,
    onDismiss: () -> Unit,
    onSwitched: (Book, List<BookChapter>) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var candidates by remember(book.bookUrl) { mutableStateOf(graph.books.getSavedSwitchSources(book)) }
    var searching by remember { mutableStateOf(false) }
    var switching by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableStateOf(0) }

    LaunchedEffect(book.bookUrl, refreshNonce) {
        if (candidates.isEmpty() || refreshNonce > 0) {
            searching = true
            errorText = null
            graph.books.findSwitchSources(book).collect { found ->
                candidates = found
            }
            if (candidates.isNotEmpty()) {
                graph.books.saveSwitchSources(book, candidates)
            }
            searching = false
        }
    }

    XmAlertDialog(
        onDismissRequest = { if (!switching) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.book_switch_source),
                    modifier = Modifier.weight(1f),
                )
                IconButton(enabled = !searching && !switching, onClick = { refreshNonce++ }) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Refresh,
                        contentDescription = stringResource(Res.string.book_switch_source_refresh),
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (searching) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(Res.string.book_switch_source_searching),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (!searching && candidates.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_switch_source_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn {
                        items(candidates, key = { "${it.origin}:${it.bookUrl}" }) { item ->
                            val isCurrent = item.origin == book.origin && item.bookUrl == book.bookUrl
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        enabled = !switching && !isCurrent,
                                        onClick = {
                                            switching = true
                                            errorText = null
                                            scope.launch {
                                                val result = graph.books.switchSource(book, item, currentChapterTitle)
                                                switching = false
                                                result.onSuccess { (nextBook, nextChapters) ->
                                                    onSwitched(nextBook, nextChapters)
                                                }.onFailure {
                                                    errorText = null
                                                }
                                                if (result.isFailure) {
                                                    errorText = item.originName
                                                }
                                            }
                                        },
                                    )
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.originName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                    item.latestChapterTitle?.takeIf { it.isNotBlank() }?.let { latest ->
                                        Text(
                                            text = latest,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (isCurrent) {
                                    Text(
                                        text = stringResource(Res.string.book_switch_source_current),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            SharedMediaHairlineDivider()
                        }
                    }
                }
                if (errorText != null) {
                    Text(
                        text = stringResource(Res.string.book_switch_source_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !switching, onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}
