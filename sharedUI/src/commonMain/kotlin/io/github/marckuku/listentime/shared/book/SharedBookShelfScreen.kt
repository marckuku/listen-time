package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.normalizeSharedMediaImageUri
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_more
import io.github.marckuku.listentime.shared.generated.resources.batch_clear_selection
import io.github.marckuku.listentime.shared.generated.resources.batch_invert_selection
import io.github.marckuku.listentime.shared.generated.resources.batch_remove_books
import io.github.marckuku.listentime.shared.generated.resources.batch_remove_books_body
import io.github.marckuku.listentime.shared.generated.resources.batch_remove_books_body_with_local
import io.github.marckuku.listentime.shared.generated.resources.book_action_cache
import io.github.marckuku.listentime.shared.generated.resources.book_action_export
import io.github.marckuku.listentime.shared.generated.resources.book_action_info
import io.github.marckuku.listentime.shared.generated.resources.book_action_pin
import io.github.marckuku.listentime.shared.generated.resources.book_action_source
import io.github.marckuku.listentime.shared.generated.resources.book_action_unpin
import io.github.marckuku.listentime.shared.generated.resources.book_cover_change
import io.github.marckuku.listentime.shared.generated.resources.book_detail_remove_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_empty_no_sources
import io.github.marckuku.listentime.shared.generated.resources.book_empty_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_go_search
import io.github.marckuku.listentime.shared.generated.resources.book_import_sources
import io.github.marckuku.listentime.shared.generated.resources.book_layout_grid
import io.github.marckuku.listentime.shared.generated.resources.book_layout_list
import io.github.marckuku.listentime.shared.generated.resources.book_local_import_action
import io.github.marckuku.listentime.shared.generated.resources.book_local_origin_epub
import io.github.marckuku.listentime.shared.generated.resources.book_local_origin_txt
import io.github.marckuku.listentime.shared.generated.resources.book_local_remove_body
import io.github.marckuku.listentime.shared.generated.resources.book_local_remove_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_resplit_title
import io.github.marckuku.listentime.shared.generated.resources.book_progress_percent
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_batch_remove
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_filter_all
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_filter_local
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_filter_online
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_manage
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_sort_added
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_sort_recent
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_sort_title
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_title
import io.github.marckuku.listentime.shared.generated.resources.book_unread
import io.github.marckuku.listentime.shared.generated.resources.history_selected
import io.github.marckuku.listentime.shared.generated.resources.purify_select_all
import io.github.marckuku.listentime.shared.generated.resources.rss_title
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuDivider
import io.github.marckuku.listentime.shared.ui.SharedMenuHeader
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedTopGlassActionCapsule
import io.github.marckuku.listentime.shared.ui.SharedTopGlassCapsuleAction
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

private enum class BookWorkspaceMode { Shelf, Rss }
private enum class ShelfFilter { All, Local, Online }
private enum class ShelfSort { Recent, Title, Added }

private const val ShelfPinsKvName = "book-shelf-pins"
private const val ShelfPinsKey = "pinned_urls"

/**
 * 1:1 Shared Bookshelf & RSS Subscriptions workspace (`harness/rules/ui.md` §4.2, §4.3 & §6.3):
 * - Top mode switch (`书架 / 订阅`) following `desktop.md` §1;
 * - Pin to top, batch select & remove, full context menu (Details, Pin, Cache, Export EPUB/TXT, Switch Source,
 *   Change Cover, Local TXT Re-split, Remove from Shelf);
 * - Integrated RSS subscriptions & article reader panel.
 */
@Composable
fun SharedBookShelfScreen(
    graph: AppGraph,
    onOpenReader: (Book) -> Unit,
    onOpenDetail: (Book) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSources: () -> Unit,
    onRequestImportLocal: (() -> Unit)? = null,
    onOpenExternalUrl: ((String) -> Unit)? = null,
    onOpenRssWeb: ((SharedRssWebRequest) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val scope = rememberCoroutineScope()
    val books by graph.books.shelf.collectAsState()
    val sources by graph.books.sources.collectAsState()
    val cacheTasks by graph.books.cacheTasks.collectAsState()
    val hasEnabledTextSources = remember(sources) { sources.any { it.enabled && it.isTextSource() } }

    var workspaceMode by rememberSaveable { mutableStateOf(BookWorkspaceMode.Shelf) }
    var gridView by rememberSaveable { mutableStateOf(true) }
    var filter by rememberSaveable { mutableStateOf(ShelfFilter.All) }
    var sortMode by rememberSaveable { mutableStateOf(ShelfSort.Recent) }
    var batchManaging by rememberSaveable { mutableStateOf(false) }
    var selectedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmBatchRemove by remember { mutableStateOf(false) }
    var pinnedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(graph) {
        pinnedUrls = withContext(Dispatchers.Default) {
            val store = graph.kvFactory.open(ShelfPinsKvName)
            store.getString(ShelfPinsKey, null)
                ?.split('\u001F')
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
        }
    }

    var removeCandidate by remember { mutableStateOf<Book?>(null) }
    var cacheTarget by remember { mutableStateOf<Book?>(null) }
    var exportTarget by remember { mutableStateOf<Book?>(null) }
    var coverTarget by remember { mutableStateOf<Book?>(null) }
    var switchTarget by remember { mutableStateOf<Book?>(null) }

    fun togglePin(bookUrl: String) {
        val next = if (bookUrl in pinnedUrls) pinnedUrls - bookUrl else pinnedUrls + bookUrl
        pinnedUrls = next
        scope.launch(Dispatchers.Default) {
            val store = graph.kvFactory.open(ShelfPinsKvName)
            store.edit {
                if (next.isEmpty()) remove(ShelfPinsKey)
                else putString(ShelfPinsKey, next.joinToString("\u001F"))
            }
        }
    }

    val localCount = remember(books) { books.count { it.isLocal } }
    val onlineCount = books.size - localCount
    val showFilters = localCount > 0 && onlineCount > 0
    val effectiveFilter = if (showFilters) filter else ShelfFilter.All

    val visibleBooks = remember(books, effectiveFilter, sortMode, pinnedUrls) {
        val filtered = when (effectiveFilter) {
            ShelfFilter.All -> books
            ShelfFilter.Local -> books.filter { it.isLocal }
            ShelfFilter.Online -> books.filterNot { it.isLocal }
        }
        val comparator: Comparator<Book> = when (sortMode) {
            ShelfSort.Recent -> compareByDescending<Book> { maxOf(it.lastOpenedAt, it.durChapterTime) }
                .thenByDescending { it.addedAt }
            ShelfSort.Title -> compareBy<Book> { it.name.lowercase() }
            ShelfSort.Added -> compareByDescending<Book> { it.addedAt }
        }
        val (pinned, rest) = filtered.partition { it.bookUrl in pinnedUrls }
        pinned.sortedWith(comparator) + rest.sortedWith(comparator)
    }
    val visibleUrlSet = remember(visibleBooks) { visibleBooks.mapTo(linkedSetOf()) { it.bookUrl } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spec.pagePadding, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (batchManaging && workspaceMode == BookWorkspaceMode.Shelf) {
                val allSelected = visibleUrlSet.isNotEmpty() && visibleUrlSet.all { it in selectedUrls }
                TextButton(
                    onClick = {
                        batchManaging = false
                        selectedUrls = emptySet()
                    },
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
                Text(
                    text = stringResource(Res.string.history_selected, selectedUrls.size),
                    style = MaterialTheme.typography.titleMedium.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    enabled = visibleUrlSet.isNotEmpty(),
                    onClick = {
                        selectedUrls = if (allSelected) emptySet() else visibleUrlSet
                    },
                ) {
                    Text(
                        stringResource(
                            if (allSelected) Res.string.batch_clear_selection else Res.string.purify_select_all,
                        ),
                    )
                }
                TextButton(
                    enabled = visibleUrlSet.isNotEmpty(),
                    onClick = {
                        selectedUrls = visibleUrlSet.filterNot { it in selectedUrls }.toSet()
                    },
                ) {
                    Text(stringResource(Res.string.batch_invert_selection))
                }
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_shelf_batch_remove, selectedUrls.size),
                    danger = true,
                    enabled = selectedUrls.isNotEmpty(),
                    onClick = { confirmBatchRemove = true },
                )
            } else {
                SharedModeSwitch(
                    items = listOf(BookWorkspaceMode.Shelf, BookWorkspaceMode.Rss),
                    selected = workspaceMode,
                    label = { item ->
                        when (item) {
                            BookWorkspaceMode.Shelf -> stringResource(Res.string.book_shelf_title)
                            BookWorkspaceMode.Rss -> stringResource(Res.string.rss_title)
                        }
                    },
                    onSelect = { workspaceMode = it },
                )
                Spacer(Modifier.weight(1f))
                if (workspaceMode == BookWorkspaceMode.Shelf) {
                    if (books.isNotEmpty()) {
                        TextButton(onClick = { batchManaging = true; selectedUrls = emptySet() }) {
                            Text(stringResource(Res.string.book_shelf_manage))
                        }
                    }
                    if (onRequestImportLocal != null) {
                        FilledTonalButton(
                            onClick = onRequestImportLocal,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = SharedIcons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.book_local_import_action),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    SharedTopGlassActionCapsule {
                        if (hasEnabledTextSources) {
                            SharedTopGlassCapsuleAction(
                                icon = SharedIcons.Outlined.Search,
                                contentDescription = stringResource(Res.string.book_go_search),
                                onClick = onOpenSearch,
                            )
                        }
                        if (books.isNotEmpty()) {
                            SharedTopGlassCapsuleAction(
                                icon = if (gridView) SharedIcons.Outlined.ViewList else SharedIcons.Outlined.GridView,
                                contentDescription = stringResource(
                                    if (gridView) Res.string.book_layout_list else Res.string.book_layout_grid,
                                ),
                                onClick = { gridView = !gridView },
                            )
                        }
                        SharedTopGlassCapsuleAction(
                            icon = SharedIcons.Outlined.LibraryBooks,
                            contentDescription = stringResource(Res.string.book_sources_title),
                            onClick = onOpenSources,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (workspaceMode == BookWorkspaceMode.Rss) {
            SharedRssSubscriptionsPanel(
                graph = graph,
                onOpenExternalUrl = onOpenExternalUrl,
                onOpenRssWeb = onOpenRssWeb,
                modifier = Modifier.weight(1f),
            )
            return@Column
        }

        if (books.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showFilters) {
                    BookFilterPill(
                        label = stringResource(Res.string.book_shelf_filter_all, books.size),
                        selected = effectiveFilter == ShelfFilter.All,
                        onClick = { filter = ShelfFilter.All },
                    )
                    BookFilterPill(
                        label = stringResource(Res.string.book_shelf_filter_local, localCount),
                        selected = effectiveFilter == ShelfFilter.Local,
                        onClick = { filter = ShelfFilter.Local },
                    )
                    BookFilterPill(
                        label = stringResource(Res.string.book_shelf_filter_online, onlineCount),
                        selected = effectiveFilter == ShelfFilter.Online,
                        onClick = { filter = ShelfFilter.Online },
                    )
                }
                Spacer(Modifier.weight(1f))
                BookFilterPill(
                    label = stringResource(
                        when (sortMode) {
                            ShelfSort.Recent -> Res.string.book_shelf_sort_recent
                            ShelfSort.Title -> Res.string.book_shelf_sort_title
                            ShelfSort.Added -> Res.string.book_shelf_sort_added
                        },
                    ),
                    selected = sortMode != ShelfSort.Recent,
                    onClick = {
                        sortMode = when (sortMode) {
                            ShelfSort.Recent -> ShelfSort.Title
                            ShelfSort.Title -> ShelfSort.Added
                            ShelfSort.Added -> ShelfSort.Recent
                        }
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        if (visibleBooks.isEmpty()) {
            BookShelfEmptyState(
                hasSources = hasEnabledTextSources,
                onOpenSources = onOpenSources,
                onOpenSearch = onOpenSearch,
                onRequestImportLocal = onRequestImportLocal,
            )
        } else if (gridView) {
            val columns = when {
                spec.isDualPane -> GridCells.Adaptive(minSize = 128.dp)
                else -> GridCells.Fixed(3)
            }
            val gridState = rememberLazyGridState()
            val bottomInset = LocalSharedBottomInset.current
            LazyVerticalGrid(
                state = gridState,
                columns = columns,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = bottomInset),
                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(gridState, bottomPadding = bottomInset),
            ) {
                items(visibleBooks, key = { it.bookUrl }) { book ->
                    val isPinned = book.bookUrl in pinnedUrls
                    val isSelected = book.bookUrl in selectedUrls
                    val activeCache = cacheTasks[book.bookUrl]?.takeIf { it.isActive }
                    BookGridCard(
                        book = book,
                        isPinned = isPinned,
                        batchManaging = batchManaging,
                        isSelected = isSelected,
                        cacheProgress = activeCache?.progress,
                        onOpenReader = {
                            if (batchManaging) {
                                selectedUrls = if (isSelected) selectedUrls - book.bookUrl else selectedUrls + book.bookUrl
                            } else {
                                onOpenReader(book)
                            }
                        },
                        onOpenDetail = { onOpenDetail(book) },
                        onTogglePin = { togglePin(book.bookUrl) },
                        onCache = { cacheTarget = book },
                        onExport = { exportTarget = book },
                        onSwitchSource = { switchTarget = book },
                        onChangeCover = { coverTarget = book },
                        onResplit = { scope.launch { graph.books.resplitLocalBook(book) } },
                        onRemove = { removeCandidate = book },
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
            val bottomInset = LocalSharedBottomInset.current
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = bottomInset),
                modifier = Modifier.fillMaxSize().xmVerticalScrollbar(listState, bottomPadding = bottomInset),
            ) {
                items(visibleBooks, key = { it.bookUrl }) { book ->
                    val isPinned = book.bookUrl in pinnedUrls
                    val isSelected = book.bookUrl in selectedUrls
                    BookListRow(
                        book = book,
                        isPinned = isPinned,
                        batchManaging = batchManaging,
                        isSelected = isSelected,
                        onOpenReader = {
                            if (batchManaging) {
                                selectedUrls = if (isSelected) selectedUrls - book.bookUrl else selectedUrls + book.bookUrl
                            } else {
                                onOpenReader(book)
                            }
                        },
                        onOpenDetail = { onOpenDetail(book) },
                        onTogglePin = { togglePin(book.bookUrl) },
                        onCache = { cacheTarget = book },
                        onExport = { exportTarget = book },
                        onSwitchSource = { switchTarget = book },
                        onChangeCover = { coverTarget = book },
                        onResplit = { scope.launch { graph.books.resplitLocalBook(book) } },
                        onRemove = { removeCandidate = book },
                    )
                    SharedMediaHairlineDivider(startIndent = 60.dp)
                }
            }
        }
    }

    if (confirmBatchRemove && selectedUrls.isNotEmpty()) {
        val hasLocalSelected = books.any { it.bookUrl in selectedUrls && it.isLocal }
        XmAlertDialog(
            onDismissRequest = { confirmBatchRemove = false },
            title = { Text(stringResource(Res.string.batch_remove_books, selectedUrls.size)) },
            text = {
                Text(
                    stringResource(
                        if (hasLocalSelected) Res.string.batch_remove_books_body_with_local
                        else Res.string.batch_remove_books_body,
                    ),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { confirmBatchRemove = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_detail_remove_shelf),
                    danger = true,
                    onClick = {
                        graph.books.removeBooksFromShelf(selectedUrls)
                        selectedUrls = emptySet()
                        batchManaging = false
                        confirmBatchRemove = false
                    },
                )
            },
        )
    }

    removeCandidate?.let { book ->
        XmAlertDialog(
            onDismissRequest = { removeCandidate = null },
            title = { Text(stringResource(Res.string.book_local_remove_title, book.name)) },
            text = {
                if (book.isLocal) {
                    Text(stringResource(Res.string.book_local_remove_body))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        graph.books.removeFromShelf(book.bookUrl)
                        removeCandidate = null
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.book_detail_remove_shelf),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { removeCandidate = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    cacheTarget?.let { book ->
        SharedBookCacheDialog(book = book, graph = graph, onDismiss = { cacheTarget = null })
    }
    exportTarget?.let { book ->
        SharedBookExportDialog(book = book, graph = graph, onDismiss = { exportTarget = null })
    }
    coverTarget?.let { book ->
        SharedBookCoverDialog(book = book, graph = graph, onDismiss = { coverTarget = null })
    }
    switchTarget?.let { book ->
        SharedBookSwitchSourceDialog(
            book = book,
            currentChapterTitle = book.durChapterTitle,
            graph = graph,
            onDismiss = { switchTarget = null },
            onSwitched = { _, _ -> switchTarget = null },
        )
    }
}

@Composable
private fun BookShelfEmptyState(
    hasSources: Boolean,
    onOpenSources: () -> Unit,
    onOpenSearch: () -> Unit,
    onRequestImportLocal: (() -> Unit)?,
) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(
                    if (hasSources) Res.string.book_empty_shelf else Res.string.book_empty_no_sources,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasSources) {
                    Button(onClick = onOpenSearch) {
                        Text(stringResource(Res.string.book_go_search))
                    }
                } else {
                    Button(onClick = onOpenSources) {
                        Text(stringResource(Res.string.book_import_sources))
                    }
                }
                if (onRequestImportLocal != null) {
                    FilledTonalButton(onClick = onRequestImportLocal) {
                        Text(stringResource(Res.string.book_local_import_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun BookGridCard(
    book: Book,
    isPinned: Boolean,
    batchManaging: Boolean,
    isSelected: Boolean,
    cacheProgress: Float?,
    onOpenReader: () -> Unit,
    onOpenDetail: () -> Unit,
    onTogglePin: () -> Unit,
    onCache: () -> Unit,
    onExport: () -> Unit,
    onSwitchSource: () -> Unit,
    onChangeCover: () -> Unit,
    onResplit: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var cardHovered by remember { mutableStateOf(false) }
    val percent = computeBookProgressPercent(book)
    val progressLabel = if (percent <= 0) {
        stringResource(Res.string.book_unread)
    } else {
        stringResource(Res.string.book_progress_percent, percent)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Main)
                        when (ev.type) {
                            PointerEventType.Enter -> cardHovered = true
                            PointerEventType.Exit -> cardHovered = false
                        }
                    }
                }
            }
            .onSecondaryClick { if (!batchManaging) menuExpanded = true }
            .sharedPressable(
                onClick = onOpenReader,
                onLongClick = { if (!batchManaging) menuExpanded = true },
                hoverShape = RoundedCornerShape(12.dp),
            )
            .padding(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
            BookCoverTile(
                book = book,
                modifier = Modifier.fillMaxSize(),
            )
            if (cacheProgress != null) {
                LinearProgressIndicator(
                    progress = { cacheProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)),
                )
            }
            if (isPinned && !batchManaging) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp).size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SharedIcons.Filled.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            if (batchManaging) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp),
                ) {
                    if (isSelected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = SharedIcons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .alpha(if (cardHovered || menuExpanded) 1f else 0.72f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val coverActionBorder = BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    )
                    if (cardHovered) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = coverActionBorder,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(26.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .sharedQuietClickable(
                                        onClickLabel = stringResource(Res.string.book_action_info),
                                        onClick = onOpenDetail,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Outlined.Info,
                                    contentDescription = stringResource(Res.string.book_action_info),
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = coverActionBorder,
                            shadowElevation = 2.dp,
                            modifier = Modifier.size(26.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .sharedQuietClickable(
                                        onClickLabel = stringResource(Res.string.action_more),
                                        onClick = { menuExpanded = true },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = SharedIcons.Outlined.MoreHoriz,
                                    contentDescription = stringResource(Res.string.action_more),
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        BookItemActionMenu(
                            book = book,
                            isPinned = isPinned,
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            onOpenDetail = onOpenDetail,
                            onTogglePin = onTogglePin,
                            onCache = onCache,
                            onExport = onExport,
                            onSwitchSource = onSwitchSource,
                            onChangeCover = onChangeCover,
                            onResplit = onResplit,
                            onRemove = onRemove,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = book.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = progressLabel,
            style = MaterialTheme.typography.labelSmall.sharedTabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun BookListRow(
    book: Book,
    isPinned: Boolean,
    batchManaging: Boolean,
    isSelected: Boolean,
    onOpenReader: () -> Unit,
    onOpenDetail: () -> Unit,
    onTogglePin: () -> Unit,
    onCache: () -> Unit,
    onExport: () -> Unit,
    onSwitchSource: () -> Unit,
    onChangeCover: () -> Unit,
    onResplit: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val percent = computeBookProgressPercent(book)
    val originLabel = when {
        book.isLocal && book.localFormat == Book.LOCAL_FORMAT_EPUB -> stringResource(Res.string.book_local_origin_epub)
        book.isLocal -> stringResource(Res.string.book_local_origin_txt)
        else -> book.originName
    }
    val progressLabel = if (percent <= 0) {
        stringResource(Res.string.book_unread)
    } else {
        stringResource(Res.string.book_progress_percent, percent)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onSecondaryClick { if (!batchManaging) menuExpanded = true }
            .sharedQuietClickable(
                onClick = onOpenReader,
                onLongClick = { if (!batchManaging) menuExpanded = true },
                hoverShape = RoundedCornerShape(10.dp),
            )
            .padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (batchManaging) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(end = 10.dp).size(22.dp),
            ) {
                if (isSelected) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
        BookCoverTile(
            book = book,
            modifier = Modifier.width(46.dp).aspectRatio(3f / 4f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isPinned) {
                    Icon(
                        imageVector = SharedIcons.Filled.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = book.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val meta = buildString {
                if (book.author.isNotBlank()) append(book.author)
                if (originLabel.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(originLabel)
                }
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = progressLabel,
            style = MaterialTheme.typography.labelMedium.sharedTabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!batchManaging) {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = SharedIcons.Outlined.MoreHoriz,
                        contentDescription = stringResource(Res.string.action_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BookItemActionMenu(
                    book = book,
                    isPinned = isPinned,
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onOpenDetail = onOpenDetail,
                    onTogglePin = onTogglePin,
                    onCache = onCache,
                    onExport = onExport,
                    onSwitchSource = onSwitchSource,
                    onChangeCover = onChangeCover,
                    onResplit = onResplit,
                    onRemove = onRemove,
                )
            }
        }
    }
}

@Composable
private fun BookItemActionMenu(
    book: Book,
    isPinned: Boolean,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpenDetail: () -> Unit,
    onTogglePin: () -> Unit,
    onCache: () -> Unit,
    onExport: () -> Unit,
    onSwitchSource: () -> Unit,
    onChangeCover: () -> Unit,
    onResplit: () -> Unit,
    onRemove: () -> Unit,
) {
    val percent = computeBookProgressPercent(book)
    val progressLabel = if (percent <= 0) {
        stringResource(Res.string.book_unread)
    } else {
        stringResource(Res.string.book_progress_percent, percent)
    }
    val subtitle = listOfNotNull(
        book.durChapterTitle?.takeIf { it.isNotBlank() },
        progressLabel,
    ).joinToString(" · ")
    SharedMenu(expanded = expanded, onDismissRequest = onDismiss) {
        SharedMenuHeader(
            title = book.name,
            subtitle = subtitle,
        )
        SharedMenuItem(
            text = stringResource(Res.string.book_action_info),
            icon = SharedIcons.Outlined.Info,
            onClick = { onDismiss(); onOpenDetail() },
        )
        SharedMenuItem(
            text = stringResource(if (isPinned) Res.string.book_action_unpin else Res.string.book_action_pin),
            icon = if (isPinned) SharedIcons.Filled.Star else SharedIcons.Outlined.Star,
            onClick = { onDismiss(); onTogglePin() },
        )
        if (!book.isLocal) {
            SharedMenuItem(
                text = stringResource(Res.string.book_action_cache),
                icon = SharedIcons.Outlined.Download,
                onClick = { onDismiss(); onCache() },
            )
        }
        SharedMenuItem(
            text = stringResource(Res.string.book_action_export),
            icon = SharedIcons.Outlined.FileOpen,
            onClick = { onDismiss(); onExport() },
        )
        if (!book.isLocal) {
            SharedMenuItem(
                text = stringResource(Res.string.book_action_source),
                icon = SharedIcons.Outlined.ChangeCircle,
                onClick = { onDismiss(); onSwitchSource() },
            )
        } else if (book.localFormat != Book.LOCAL_FORMAT_EPUB) {
            SharedMenuItem(
                text = stringResource(Res.string.book_local_resplit_title),
                icon = SharedIcons.Outlined.Toc,
                onClick = { onDismiss(); onResplit() },
            )
        }
        SharedMenuItem(
            text = stringResource(Res.string.book_cover_change),
            icon = SharedIcons.Outlined.Palette,
            onClick = { onDismiss(); onChangeCover() },
        )
        SharedMenuDivider()
        SharedMenuItem(
            text = stringResource(Res.string.book_detail_remove_shelf),
            icon = SharedIcons.Outlined.Delete,
            destructive = true,
            onClick = { onDismiss(); onRemove() },
        )
    }
}

/** Standard 3:4 portrait book cover with clean typographic fallback when no cover image is available. */
@Composable
fun BookCoverTile(
    book: Book,
    modifier: Modifier = Modifier,
) {
    BookCoverPreviewBox(
        bookName = book.name,
        coverUrl = book.displayCoverUrl,
        modifier = modifier,
    )
}

/** Shared 3:4 portrait book cover preview handling remote URLs, local pinned file paths, and typographic fallback. */
@Composable
internal fun BookCoverPreviewBox(
    bookName: String,
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    val resolvedUrl = normalizeSharedMediaImageUri(coverUrl)
    val shape = RoundedCornerShape(10.dp)
    if (resolvedUrl != null) {
        SharedArtworkImage(
            url = resolvedUrl,
            shape = shape,
            fallbackIcon = SharedIcons.Outlined.MenuBook,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = SharedIcons.Outlined.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = bookName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun BookFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SharedBrowseChip(
        label = label,
        selected = selected,
        onClick = onClick,
    )
}
