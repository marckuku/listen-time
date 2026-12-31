package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_more
import io.github.marckuku.listentime.shared.generated.resources.book_action_info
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
import io.github.marckuku.listentime.shared.generated.resources.book_progress_percent
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_filter_all
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_filter_local
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_filter_online
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_title
import io.github.marckuku.listentime.shared.generated.resources.book_unread
import org.jetbrains.compose.resources.stringResource

private enum class ShelfFilter { All, Local, Online }

/**
 * Shared Bookshelf screen following `harness/rules/ui.md` §4.2 & §4.3:
 * - High-density 3:4 portrait cover grid (or compact list) with 1-line title + minimal percentage/unread label;
 * - No bulky hero banner or thick progress bar;
 * - Search is enabled only when at least one text book source is enabled;
 * - Book sources entry (`LibraryBooks`) and local `.txt`/`.epub` import remain directly accessible.
 */
@Composable
fun SharedBookShelfScreen(
    graph: AppGraph,
    onOpenReader: (Book) -> Unit,
    onOpenDetail: (Book) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSources: () -> Unit,
    onRequestImportLocal: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val spec = LocalWindowSpec.current
    val books by graph.books.shelf.collectAsState()
    val sources by graph.books.sources.collectAsState()
    val hasEnabledTextSources = remember(sources) { sources.any { it.enabled && it.isTextSource() } }

    var gridView by rememberSaveable { mutableStateOf(true) }
    var filter by rememberSaveable { mutableStateOf(ShelfFilter.All) }
    var removeCandidate by remember { mutableStateOf<Book?>(null) }

    val localCount = remember(books) { books.count { it.isLocal } }
    val onlineCount = books.size - localCount
    val showFilters = localCount > 0 && onlineCount > 0
    val effectiveFilter = if (showFilters) filter else ShelfFilter.All

    val visibleBooks = remember(books, effectiveFilter) {
        when (effectiveFilter) {
            ShelfFilter.All -> books
            ShelfFilter.Local -> books.filter { it.isLocal }
            ShelfFilter.Online -> books.filterNot { it.isLocal }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spec.pagePadding, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.book_shelf_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hasEnabledTextSources) {
                IconButton(onClick = onOpenSearch) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Search,
                        contentDescription = stringResource(Res.string.book_go_search),
                    )
                }
            }
            if (books.isNotEmpty()) {
                IconButton(onClick = { gridView = !gridView }) {
                    Icon(
                        imageVector = if (gridView) SharedIcons.Outlined.ViewList else SharedIcons.Outlined.GridView,
                        contentDescription = stringResource(
                            if (gridView) Res.string.book_layout_list else Res.string.book_layout_grid,
                        ),
                    )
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
            IconButton(onClick = onOpenSources) {
                Icon(
                    imageVector = SharedIcons.Outlined.LibraryBooks,
                    contentDescription = stringResource(Res.string.book_sources_title),
                )
            }
        }

        if (showFilters) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        }

        Spacer(Modifier.height(12.dp))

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
            LazyVerticalGrid(
                columns = columns,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 92.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(visibleBooks, key = { it.bookUrl }) { book ->
                    BookGridCard(
                        book = book,
                        onOpenReader = { onOpenReader(book) },
                        onOpenDetail = { onOpenDetail(book) },
                        onRemove = { removeCandidate = book },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 92.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(visibleBooks, key = { it.bookUrl }) { book ->
                    BookListRow(
                        book = book,
                        onOpenReader = { onOpenReader(book) },
                        onOpenDetail = { onOpenDetail(book) },
                        onRemove = { removeCandidate = book },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                    )
                }
            }
        }
    }

    removeCandidate?.let { book ->
        AlertDialog(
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
}

@Composable
private fun BookShelfEmptyState(
    hasSources: Boolean,
    onOpenSources: () -> Unit,
    onOpenSearch: () -> Unit,
    onRequestImportLocal: (() -> Unit)?,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
    onOpenReader: () -> Unit,
    onOpenDetail: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val percent = computeBookProgressPercent(book)
    val progressLabel = if (percent <= 0) {
        stringResource(Res.string.book_unread)
    } else {
        stringResource(Res.string.book_progress_percent, percent)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenReader,
            ),
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
            BookCoverTile(
                book = book,
                modifier = Modifier.fillMaxSize(),
            )
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClickLabel = stringResource(Res.string.action_more),
                                onClick = { menuExpanded = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.MoreHoriz,
                            contentDescription = stringResource(Res.string.action_more),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                BookItemActionMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onOpenDetail = onOpenDetail,
                    onRemove = onRemove,
                )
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
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun BookListRow(
    book: Book,
    onOpenReader: () -> Unit,
    onOpenDetail: () -> Unit,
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onOpenReader,
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCoverTile(
            book = book,
            modifier = Modifier.width(46.dp).aspectRatio(3f / 4f),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = book.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = SharedIcons.Outlined.MoreHoriz,
                    contentDescription = stringResource(Res.string.action_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BookItemActionMenu(
                expanded = menuExpanded,
                onDismiss = { menuExpanded = false },
                onOpenDetail = onOpenDetail,
                onRemove = onRemove,
            )
        }
    }
}

@Composable
private fun BookItemActionMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onOpenDetail: () -> Unit,
    onRemove: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.book_action_info)) },
            onClick = {
                onDismiss()
                onOpenDetail()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(Res.string.book_detail_remove_shelf),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                onDismiss()
                onRemove()
            },
        )
    }
}

/** Standard 3:4 portrait book cover with clean typographic fallback when no cover image is available. */
@Composable
fun BookCoverTile(
    book: Book,
    modifier: Modifier = Modifier,
) {
    val coverUrl = book.displayCoverUrl?.takeIf { it.isNotBlank() }
    val shape = RoundedCornerShape(10.dp)
    if (coverUrl != null && (coverUrl.startsWith("http://") || coverUrl.startsWith("https://") || coverUrl.startsWith("file://"))) {
        SharedArtworkImage(
            url = coverUrl,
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
                    text = book.name,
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
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}
