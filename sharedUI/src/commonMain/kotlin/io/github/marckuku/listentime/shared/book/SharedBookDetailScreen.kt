@file:OptIn(ExperimentalLayoutApi::class)

package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedTopChromeInsets
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_more
import io.github.marckuku.listentime.shared.generated.resources.book_cache_title
import io.github.marckuku.listentime.shared.generated.resources.book_cover_change
import io.github.marckuku.listentime.shared.generated.resources.book_detail_add_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_continue_reading
import io.github.marckuku.listentime.shared.generated.resources.book_detail_in_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_intro_empty
import io.github.marckuku.listentime.shared.generated.resources.book_detail_latest_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_detail_remove_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_source_label
import io.github.marckuku.listentime.shared.generated.resources.book_detail_start_reading
import io.github.marckuku.listentime.shared.generated.resources.book_detail_tab_intro
import io.github.marckuku.listentime.shared.generated.resources.book_detail_tab_toc
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_empty
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_loading
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_title
import io.github.marckuku.listentime.shared.generated.resources.book_export_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_origin_epub
import io.github.marckuku.listentime.shared.generated.resources.book_local_origin_txt
import io.github.marckuku.listentime.shared.generated.resources.book_local_remove_body
import io.github.marckuku.listentime.shared.generated.resources.book_local_remove_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_resplit_title
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_current
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_empty
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_failed
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source_searching
import io.github.marckuku.listentime.shared.generated.resources.book_toc_cached
import io.github.marckuku.listentime.shared.generated.resources.book_toc_locate_current
import io.github.marckuku.listentime.shared.generated.resources.book_toc_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_toc_reverse
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_count
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_hint
import io.github.marckuku.listentime.shared.generated.resources.book_toc_summary_cached
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedTopGlassActionCapsule
import io.github.marckuku.listentime.shared.ui.SharedTopGlassCapsuleAction
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Adaptive Book Detail screen aligned with Android `BookDetailScreen` and `desktop.md`:
 * - `>=840dp` dual-pane: left fixed info card (blurred cover backdrop, tap cover to change, tags,
 *   latest chapter quick-jump, cache/export/switch/resplit actions, synopsis) + right searchable TOC;
 * - `<840dp` single-pane: clean Intro / TOC tabbed layout (no awkward 50/50 vertical split).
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
    val cacheTasks by graph.books.cacheTasks.collectAsState()

    var book by remember(initialBook.bookUrl) {
        mutableStateOf(shelf.firstOrNull { it.bookUrl == initialBook.bookUrl } ?: initialBook)
    }
    val shelfSynced = shelf.firstOrNull { it.bookUrl == book.bookUrl }
    val displayBook = shelfSynced ?: book
    val onShelf = shelfSynced != null

    var chapters by remember(book.bookUrl) { mutableStateOf(graph.books.peekChapters(book.bookUrl)) }
    var loadingChapters by remember(book.bookUrl) { mutableStateOf(chapters.isEmpty()) }
    var reversedOrder by remember { mutableStateOf(false) }
    var tocQuery by remember { mutableStateOf("") }
    var compactTab by rememberSaveable(book.bookUrl) { mutableIntStateOf(0) } // 0=Intro, 1=TOC

    var showMoreMenu by remember { mutableStateOf(false) }
    var showSwitchDialog by remember { mutableStateOf(false) }
    var showCacheDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var showConfirmRemoveLocal by remember { mutableStateOf(false) }
    var resplitting by remember { mutableStateOf(false) }

    val tocListState = rememberLazyListState()

    val cachedIndices = remember(displayBook.bookUrl, chapters, cacheVersion) {
        graph.books.cachedChapterIndices(displayBook.bookUrl, chapters)
    }
    val isCaching = cacheTasks[displayBook.bookUrl]?.isActive == true

    fun refreshBook(force: Boolean) {
        scope.launch {
            loadingChapters = true
            graph.books.loadBookInfo(displayBook).onSuccess { updated ->
                book = updated
            }
            graph.books.loadChapters(displayBook, forceRefresh = force).onSuccess { loaded ->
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
    }

    LaunchedEffect(book.bookUrl) {
        refreshBook(force = false)
    }

    val displayedChapters = remember(chapters, tocQuery, reversedOrder) {
        val base = if (reversedOrder) chapters.asReversed() else chapters
        val q = tocQuery.trim().lowercase()
        if (q.isEmpty()) base else base.filter { it.title.lowercase().contains(q) }
    }
    val currentPosInDisplayed = remember(displayedChapters, displayBook.durChapterIndex) {
        displayedChapters.indexOfFirst { it.index == displayBook.durChapterIndex }.coerceAtLeast(0)
    }

    val originDisplay = when {
        displayBook.isLocal && displayBook.localFormat == Book.LOCAL_FORMAT_EPUB -> stringResource(Res.string.book_local_origin_epub)
        displayBook.isLocal -> stringResource(Res.string.book_local_origin_txt)
        else -> displayBook.originName
    }

    val kindTags = remember(displayBook.kind, displayBook.wordCount) {
        buildList {
            displayBook.kind?.split(',', '，', '/', '|', ' ')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.take(4)
                ?.forEach { add(it) }
            displayBook.wordCount?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        }
    }
    val latestChapter = remember(chapters) { chapters.lastOrNull { !it.isVolume } }
    val latestTitle = latestChapter?.title ?: displayBook.latestChapterTitle

    val palette = rememberSharedSettingsPalette()

    @Composable
    fun TopActionsBar() {
        val topChrome = LocalSharedTopChromeInsets.current
        Row(
            modifier = Modifier.padding(top = topChrome.topInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            Box {
                SharedTopGlassActionCapsule {
                    if (!displayBook.isLocal) {
                        SharedTopGlassCapsuleAction(
                            icon = if (isCaching) SharedIcons.Outlined.Downloading else SharedIcons.Outlined.Download,
                            contentDescription = stringResource(Res.string.book_cache_title),
                            onClick = { showCacheDialog = true },
                        )
                        SharedTopGlassCapsuleAction(
                            icon = SharedIcons.Outlined.ChangeCircle,
                            contentDescription = stringResource(Res.string.book_switch_source),
                            onClick = { showSwitchDialog = true },
                        )
                    }
                    SharedTopGlassCapsuleAction(
                        icon = SharedIcons.Outlined.Refresh,
                        contentDescription = stringResource(Res.string.book_toc_refresh),
                        onClick = { refreshBook(force = true) },
                    )
                    SharedTopGlassCapsuleAction(
                        icon = SharedIcons.Outlined.MoreHoriz,
                        contentDescription = stringResource(Res.string.action_more),
                        onClick = { showMoreMenu = true },
                    )
                }
                SharedMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                    SharedMenuItem(
                        text = stringResource(Res.string.book_export_title),
                        icon = SharedIcons.Outlined.FileOpen,
                        onClick = {
                            showMoreMenu = false
                            showExportDialog = true
                        },
                    )
                    SharedMenuItem(
                        text = stringResource(Res.string.book_cover_change),
                        icon = SharedIcons.Outlined.Palette,
                        onClick = {
                            showMoreMenu = false
                            showCoverDialog = true
                        },
                    )
                    if (displayBook.isLocal && displayBook.localFormat == Book.LOCAL_FORMAT_TXT) {
                        SharedMenuItem(
                            text = stringResource(Res.string.book_local_resplit_title),
                            icon = SharedIcons.Outlined.FormatListNumbered,
                            onClick = {
                                showMoreMenu = false
                                if (!resplitting) {
                                    resplitting = true
                                    scope.launch {
                                        graph.books.resplitLocalBook(displayBook).onSuccess { (updated, newChapters) ->
                                            book = updated
                                            chapters = newChapters
                                        }
                                        resplitting = false
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun HeroHeaderBlock() {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .width(116.dp)
                        .aspectRatio(3f / 4f)
                        .sharedPressable(
                            onClick = { showCoverDialog = true },
                            hoverShape = RoundedCornerShape(12.dp),
                        ),
                ) {
                    BookCoverTile(book = displayBook, modifier = Modifier.fillMaxSize())
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = displayBook.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (displayBook.author.isNotBlank()) {
                        Text(
                            text = displayBook.author,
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
                    if (kindTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            kindTags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val targetIndex = displayBook.durChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
                        onStartReading(displayBook, targetIndex)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(
                            if (displayBook.durChapterIndex > 0 || displayBook.durChapterPos > 0) {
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
                            if (displayBook.isLocal) {
                                showConfirmRemoveLocal = true
                            } else {
                                graph.books.removeFromShelf(displayBook.bookUrl)
                            }
                        } else {
                            graph.books.addToShelf(
                                displayBook.copy(
                                    totalChapterNum = maxOf(displayBook.totalChapterNum, chapters.size),
                                ),
                            )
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
        }
    }

    @Composable
    fun IntroDetailsBlock() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!latestTitle.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .sharedQuietClickable(enabled = latestChapter != null) {
                            latestChapter?.let { onStartReading(displayBook, it.index) }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.book_detail_latest_chapter, latestTitle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (latestChapter != null) {
                            Icon(
                                imageVector = SharedIcons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = displayBook.intro?.trim()?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.book_detail_intro_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
    }

    val infoPane: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize()) {
            SharedDetailArtworkBackdrop(
                artworkUrl = displayBook.displayCoverUrl,
                fadeStartEdge = spec.useSideNav,
                modifier = Modifier.fillMaxWidth().height(240.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
                    .padding(horizontal = spec.pagePadding, vertical = 14.dp)
                    .padding(bottom = LocalSharedBottomInset.current),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TopActionsBar()
                HeroHeaderBlock()
                IntroDetailsBlock()
            }
        }
    }

    val tocPane: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spec.pagePadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (!displayBook.isLocal && cachedIndices.isNotEmpty()) {
                            stringResource(Res.string.book_toc_summary_cached, chapters.size, cachedIndices.size)
                        } else {
                            stringResource(Res.string.book_detail_toc_title, chapters.size)
                        },
                        style = MaterialTheme.typography.titleMedium.sharedTabular(),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (displayedChapters.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                tocListState.animateScrollToItem((currentPosInDisplayed - 3).coerceAtLeast(0))
                            }
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.MyLocation,
                            contentDescription = stringResource(Res.string.book_toc_locate_current),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                IconButton(onClick = { reversedOrder = !reversedOrder }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Sort,
                        contentDescription = stringResource(Res.string.book_toc_reverse),
                        tint = if (reversedOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (chapters.size > 10) {
                SharedSearchFieldRow(
                    query = tocQuery,
                    onQueryChange = { tocQuery = it },
                    placeholder = stringResource(Res.string.book_toc_search_hint),
                    onSubmit = {},
                )
                if (tocQuery.isNotBlank()) {
                    Text(
                        text = stringResource(Res.string.book_toc_search_count, displayedChapters.size),
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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
                        text = stringResource(
                            if (tocQuery.isNotBlank()) Res.string.book_toc_search_empty else Res.string.book_detail_toc_empty,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
                else -> {
                    val bottomInset = LocalSharedBottomInset.current
                    LazyColumn(
                        state = tocListState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = bottomInset),
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(tocListState, bottomPadding = bottomInset),
                    ) {
                        items(displayedChapters, key = { "${it.index}:${it.url}" }) { chapter ->
                            val isCurrent = chapter.index == displayBook.durChapterIndex
                            val isCached = chapter.index in cachedIndices
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable(
                                        enabled = !chapter.isVolume,
                                        hoverShape = RoundedCornerShape(8.dp),
                                        onClick = { onStartReading(displayBook, chapter.index) },
                                    )
                                    .padding(vertical = 11.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isCurrent) MaterialTheme.colorScheme.primary else Color.Transparent),
                                )
                                Spacer(Modifier.width(10.dp))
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
                                if (isCached && !chapter.isVolume && !displayBook.isLocal) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(Res.string.book_toc_cached),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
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
        // `<840dp`: clean single-column tabbed flow (`desktop.md` §1 rule 4, no 50/50 split)
        Box(modifier.fillMaxSize()) {
            SharedDetailArtworkBackdrop(
                artworkUrl = displayBook.displayCoverUrl,
                fadeStartEdge = spec.useSideNav,
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.padding(horizontal = spec.pagePadding, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TopActionsBar()
                    HeroHeaderBlock()
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.book_detail_tab_intro),
                            stringResource(Res.string.book_detail_tab_toc),
                        ),
                        selected = compactTab,
                        onSelect = { compactTab = it },
                    )
                }
                if (compactTab == 0) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
                            .padding(horizontal = spec.pagePadding)
                            .padding(bottom = LocalSharedBottomInset.current),
                    ) {
                        IntroDetailsBlock()
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        tocPane()
                    }
                }
            }
        }
    }

    if (showSwitchDialog) {
        SharedBookSwitchSourceDialog(
            book = displayBook,
            currentChapterTitle = chapters.getOrNull(displayBook.durChapterIndex)?.title ?: displayBook.durChapterTitle,
            graph = graph,
            onDismiss = { showSwitchDialog = false },
            onSwitched = { switchedBook, switchedChapters ->
                book = switchedBook
                chapters = switchedChapters
                showSwitchDialog = false
            },
        )
    }

    if (showCacheDialog) {
        SharedBookCacheDialog(
            book = displayBook,
            graph = graph,
            onDismiss = { showCacheDialog = false },
        )
    }

    if (showExportDialog) {
        SharedBookExportDialog(
            book = displayBook,
            graph = graph,
            onDismiss = { showExportDialog = false },
        )
    }

    if (showCoverDialog) {
        SharedBookCoverDialog(
            book = displayBook,
            graph = graph,
            onDismiss = { showCoverDialog = false },
        )
    }

    if (showConfirmRemoveLocal) {
        XmAlertDialog(
            onDismissRequest = { showConfirmRemoveLocal = false },
            title = { Text(stringResource(Res.string.book_local_remove_title, displayBook.name)) },
            text = { Text(stringResource(Res.string.book_local_remove_body)) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { showConfirmRemoveLocal = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_detail_remove_shelf),
                    danger = true,
                    onClick = {
                        showConfirmRemoveLocal = false
                        graph.books.removeFromShelf(displayBook.bookUrl)
                    },
                )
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
