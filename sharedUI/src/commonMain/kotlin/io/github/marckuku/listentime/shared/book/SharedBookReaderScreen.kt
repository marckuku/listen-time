@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)

package io.github.marckuku.listentime.shared.book

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.DefaultReaderPresets
import io.github.marckuku.listentime.core.book.model.PageAnimMode
import io.github.marckuku.listentime.core.book.model.ReadMode
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.ReaderTwoPageMode
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.SharedReaderPaperBackground
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_more
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.book_bookmark_added
import io.github.marckuku.listentime.shared.generated.resources.book_bookmark_removed
import io.github.marckuku.listentime.shared.generated.resources.book_bookmark_view
import io.github.marckuku.listentime.shared.generated.resources.book_cache_title
import io.github.marckuku.listentime.shared.generated.resources.book_reader_read_aloud
import io.github.marckuku.listentime.shared.generated.resources.book_detail_add_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_remove_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_export_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_remove_body
import io.github.marckuku.listentime.shared.generated.resources.book_local_remove_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_resplit_title
import io.github.marckuku.listentime.shared.generated.resources.book_read_aloud_back_to_pos
import io.github.marckuku.listentime.shared.generated.resources.book_read_aloud_from_page
import io.github.marckuku.listentime.shared.generated.resources.book_reader_day
import io.github.marckuku.listentime.shared.generated.resources.book_reader_exit_shelf_add
import io.github.marckuku.listentime.shared.generated.resources.book_reader_exit_shelf_body
import io.github.marckuku.listentime.shared.generated.resources.book_reader_exit_shelf_leave
import io.github.marckuku.listentime.shared.generated.resources.book_reader_exit_shelf_title
import io.github.marckuku.listentime.shared.generated.resources.book_reader_load_failed
import io.github.marckuku.listentime.shared.generated.resources.book_reader_loading
import io.github.marckuku.listentime.shared.generated.resources.book_reader_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_next_page
import io.github.marckuku.listentime.shared.generated.resources.book_reader_night
import io.github.marckuku.listentime.shared.generated.resources.book_reader_page_indicator
import io.github.marckuku.listentime.shared.generated.resources.book_reader_pin_bar
import io.github.marckuku.listentime.shared.generated.resources.book_reader_prev_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_prev_page
import io.github.marckuku.listentime.shared.generated.resources.book_reader_scroll_end
import io.github.marckuku.listentime.shared.generated.resources.book_reader_scroll_load_prev
import io.github.marckuku.listentime.shared.generated.resources.book_reader_scroll_loading_next
import io.github.marckuku.listentime.shared.generated.resources.book_reader_settings
import io.github.marckuku.listentime.shared.generated.resources.book_reader_toc
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_single
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_spread
import io.github.marckuku.listentime.shared.generated.resources.book_reader_unpin_bar
import io.github.marckuku.listentime.shared.generated.resources.book_selection_copy
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source
import io.github.marckuku.listentime.shared.generated.resources.book_toc_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_tts_error
import io.github.marckuku.listentime.shared.generated.resources.book_tts_pause
import io.github.marckuku.listentime.shared.generated.resources.book_tts_paused
import io.github.marckuku.listentime.shared.generated.resources.book_tts_resume
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.book_tts_title
import io.github.marckuku.listentime.shared.generated.resources.bookmark_add
import io.github.marckuku.listentime.shared.generated.resources.narration_expand
import io.github.marckuku.listentime.shared.generated.resources.player_open
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_scan_action
import io.github.marckuku.listentime.shared.generated.resources.purify_short
import io.github.marckuku.listentime.shared.generated.resources.purify_title
import io.github.marckuku.listentime.shared.ui.LocalSharedOpenAiSettings
import io.github.marckuku.listentime.shared.ui.SharedAiRequiredDialog
import io.github.marckuku.listentime.shared.ui.SharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.sharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource

/** Keyboard & shortcut commands routed from the desktop window into [SharedBookReaderScreen]. */
enum class SharedReaderCommand {
    PrevPage,
    NextPage,
    ToggleToc,
    ToggleSettings,
    ToggleReadAloud,
    ToggleDayNight,
    AddBookmark,
    ZoomInFont,
    ZoomOutFont,
    SearchToc,
    ToggleChrome,
    Escape,
}

private data class LoadedChapterContent(
    val index: Int,
    val title: String,
    val body: String,
    val paragraphs: List<String>,
    val paraOffsets: IntArray,
)

private data class ReaderSelectionPopupState(
    val rect: Rect,
    val onCopy: (() -> Unit)?,
)

private fun SharedChapterText.toLoadedChapter(index: Int, fallbackTitle: String): LoadedChapterContent {
    val paras = splitChapterParagraphs(body)
    return LoadedChapterContent(
        index = index,
        title = title.ifBlank { fallbackTitle },
        body = body,
        paragraphs = paras,
        paraOffsets = computeParagraphCharOffsets(paras),
    )
}

/**
 * Full-featured cross-platform novel reader with Desktop-native workspace UX:
 * - Instant cache peek + background chapter prefetching (0–20 chapters) + seamless cross-chapter transitions;
 * - Exact Compose [TextMeasurer] pagination with `durChapterPos` restoration, reflow paragraph anchoring & focus highlight;
 * - Seamless continuous scroll mode (auto-appending upcoming chapters at chapter end);
 * - Desktop workspace chrome: macOS traffic-light safe top bar (auto-reveal on hover or pinnable),
 *   pinnable left TOC/Bookmark sidebar, right-docked live-preview `Aa` & Read-Aloud inspectors,
 *   hover edge page arrows, mouse-wheel/trackpad page turns, and non-conflicting text selection toolbar;
 * - Graceful compact fallback (`<900dp`) to classic 4-action bottom overlay controls.
 */
@Composable
fun SharedBookReaderScreen(
    initialBook: Book,
    initialChapterIndex: Int?,
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    pageTurnEvent: Pair<Int, Int>? = null,
    readerCommandEvent: Pair<Int, SharedReaderCommand>? = null,
    topLeadingInset: Dp = 0.dp,
    topSafeInset: Dp = 0.dp,
    onOpenNarrationPlayer: (() -> Unit)? = null,
    onOpenAiSettings: (() -> Unit)? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val settings by graph.books.readerSettings.collectAsState()
    val shelf by graph.books.shelf.collectAsState()
    val purificationEnabled by graph.books.purificationEnabled.collectAsState()
    val cacheVersion by graph.books.chapterCacheVersion.collectAsState()
    val cacheTasks by graph.books.cacheTasks.collectAsState()
    val narrationState by narration.state.collectAsState()
    val voices by narration.availableVoices.collectAsState()

    var book by remember(initialBook.bookUrl) {
        mutableStateOf(shelf.firstOrNull { it.bookUrl == initialBook.bookUrl } ?: initialBook)
    }
    val onShelf = shelf.any { it.bookUrl == book.bookUrl }

    val initialTargetIndex = remember(initialBook.bookUrl, initialChapterIndex) {
        (initialChapterIndex ?: book.durChapterIndex).coerceAtLeast(0)
    }
    val initialSavedCharPos = remember(initialBook.bookUrl, initialChapterIndex) {
        if (initialChapterIndex == null || initialChapterIndex == book.durChapterIndex) {
            book.durChapterPos.coerceAtLeast(0)
        } else {
            0
        }
    }

    var chapters by remember(book.bookUrl) {
        mutableStateOf(graph.books.peekChapters(book.bookUrl))
    }
    var chapterIndex by remember(book.bookUrl) { mutableIntStateOf(initialTargetIndex) }
    var targetCharPos by remember(book.bookUrl) { mutableIntStateOf(initialSavedCharPos) }
    var jumpToLastPageOnLoad by remember(book.bookUrl) { mutableStateOf(false) }

    val initialPeekChapter = remember(book.bookUrl, chapters, initialTargetIndex) {
        val ch = chapters.getOrNull(initialTargetIndex)
        if (ch != null) graph.books.peekChapterText(book, ch)?.toLoadedChapter(ch.index, ch.title) else null
    }
    var displayedChapter by remember(book.bookUrl) { mutableStateOf(initialPeekChapter) }
    var prevChapterContent by remember(book.bookUrl) { mutableStateOf<LoadedChapterContent?>(null) }
    var nextChapterContent by remember(book.bookUrl) { mutableStateOf<LoadedChapterContent?>(null) }
    var loading by remember(book.bookUrl) { mutableStateOf(initialPeekChapter == null) }
    var chapterSwitching by remember(book.bookUrl) { mutableStateOf(false) }
    var loadError by remember(book.bookUrl) { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var lastRefresh by remember(book.bookUrl) { mutableIntStateOf(0) }
    var chaptersReloadNonce by remember(book.bookUrl) { mutableIntStateOf(0) }

    // Scroll-mode continuous chapter stream
    var scrollChapters by remember(book.bookUrl) {
        mutableStateOf(listOfNotNull(initialPeekChapter))
    }
    var loadingNextScrollChapter by remember { mutableStateOf(false) }
    var loadingPrevScrollChapter by remember { mutableStateOf(false) }

    // Chrome & workspace panels
    var menusVisible by remember { mutableStateOf(false) }
    var topBarPinned by remember { mutableStateOf(false) }
    var showTocDrawer by remember { mutableStateOf(false) }
    var tocPinned by remember { mutableStateOf(false) }
    var tocRequestedTab by remember { mutableIntStateOf(0) }
    var tocRequestedTabNonce by remember { mutableIntStateOf(0) }
    var tocFocusSearchNonce by remember { mutableIntStateOf(0) }
    var panelMode by remember { mutableStateOf(ReaderPanelMode.None) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var bookmarkToast by remember { mutableStateOf<Pair<Boolean, Int>?>(null) } // (added, nonce)

    LaunchedEffect(bookmarkToast) {
        if (bookmarkToast != null) {
            delay(2600L)
            bookmarkToast = null
        }
    }

    fun openTocAt(tab: Int) {
        tocRequestedTab = tab
        tocRequestedTabNonce++
        showTocDrawer = true
    }

    // Action dialogs
    var showSwitchDialog by remember { mutableStateOf(false) }
    var showCacheDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var purifyDraftPattern by remember { mutableStateOf<String?>(null) }
    var showSmartPurifyScan by remember { mutableStateOf(false) }
    var smartPurifyAiPrompt by remember { mutableStateOf<SharedAiRequirementReason?>(null) }
    var showExitAddShelfDialog by remember { mutableStateOf(false) }
    var showConfirmRemoveLocal by remember { mutableStateOf(false) }
    var resplittingLocal by remember { mutableStateOf(false) }

    // Track current visible position for bookmarks, read-aloud, and progress persistence
    var visibleFirstParagraph by remember(book.bookUrl) { mutableIntStateOf(0) }
    var visiblePageIndicator by remember(book.bookUrl) { mutableStateOf("") }
    var visibleProgressPct by remember(book.bookUrl) { mutableStateOf("0.0%") }
    var onSpeakingPosition by remember(book.bookUrl) { mutableStateOf(true) }
    var detachedFromNarration by remember(book.bookUrl) { mutableStateOf(false) }
    var returnToSpeakingNonce by remember { mutableIntStateOf(0) }

    // Bookmarks loaded asynchronously on IO
    var bookBookmarks by remember(book.bookUrl) { mutableStateOf<List<ReaderBookmarkItem>>(emptyList()) }
    LaunchedEffect(book.bookUrl) {
        val loaded = withContext(Dispatchers.Default) {
            val store = graph.kvFactory.open("book-bookmarks")
            val raw = store.getString(book.bookUrl, null).orEmpty()
            raw.lines().mapNotNull { line ->
                val parts = line.split('\u001F')
                if (parts.size >= 4) {
                    ReaderBookmarkItem(
                        id = parts[0],
                        chapterIndex = parts[1].toIntOrNull() ?: return@mapNotNull null,
                        chapterTitle = parts[2],
                        snippet = parts[3],
                    )
                } else null
            }
        }
        bookBookmarks = loaded
    }

    fun persistBookmarks(next: List<ReaderBookmarkItem>) {
        bookBookmarks = next
        scope.launch(Dispatchers.Default) {
            val store = graph.kvFactory.open("book-bookmarks")
            store.edit {
                if (next.isEmpty()) remove(book.bookUrl)
                else putString(
                    book.bookUrl,
                    next.joinToString("\n") { "${it.id}\u001F${it.chapterIndex}\u001F${it.chapterTitle}\u001F${it.snippet}" },
                )
            }
        }
    }

    fun toggleOrAddCurrentBookmark(customSnippet: String? = null) {
        val cur = displayedChapter ?: return
        val rawSnippet = customSnippet?.takeIf { it.isNotBlank() }
            ?: cur.paragraphs.getOrNull(visibleFirstParagraph.coerceIn(0, (cur.paragraphs.lastIndex).coerceAtLeast(0)))
                .orEmpty()
        val cleanSnippet = rawSnippet.take(72).replace('\u001F', ' ').replace('\n', ' ').trim()
        val existing = if (customSnippet.isNullOrBlank()) {
            bookBookmarks.firstOrNull { it.chapterIndex == cur.index && it.snippet == cleanSnippet }
        } else null
        if (existing != null) {
            persistBookmarks(bookBookmarks.filterNot { it.id == existing.id })
            bookmarkToast = false to ((bookmarkToast?.second ?: 0) + 1)
        } else {
            val item = ReaderBookmarkItem(
                id = "${currentTimeMillis()}-${cur.index}",
                chapterIndex = cur.index,
                chapterTitle = cur.title.replace('\u001F', ' '),
                snippet = cleanSnippet,
            )
            persistBookmarks(listOf(item) + bookBookmarks)
            bookmarkToast = true to ((bookmarkToast?.second ?: 0) + 1)
        }
    }

    val currentChapterBookmarked = remember(bookBookmarks, chapterIndex) {
        bookBookmarks.any { it.chapterIndex == chapterIndex }
    }

    val cachedIndices = remember(book.bookUrl, chapters, cacheVersion) {
        graph.books.cachedChapterIndices(book.bookUrl, chapters)
    }

    // Load chapter list once per book/source and warm local cache asynchronously.
    LaunchedEffect(book.bookUrl, chaptersReloadNonce) {
        if (chapters.isEmpty()) {
            loading = true
        }
        loadError = false
        graph.books.markBookOpened(book.bookUrl)
        graph.books.warmCache(book, chapterIndex)
        graph.books.loadChapters(book, forceRefresh = chaptersReloadNonce > 0).onSuccess { loaded ->
            if (loaded.isNotEmpty()) {
                chapters = loaded
                val safeIdx = chapterIndex.coerceIn(0, loaded.lastIndex)
                if (safeIdx != chapterIndex) chapterIndex = safeIdx
            } else if (chapters.isEmpty()) {
                loading = false
                loadError = true
            }
        }.onFailure {
            if (chapters.isEmpty()) {
                loading = false
                loadError = true
            }
        }
    }

    // Load active chapter content: sync memory peek -> disk cache -> network, aligning loading states with mobile.
    LaunchedEffect(book.bookUrl, chapters, chapterIndex, reloadNonce, purificationEnabled) {
        val current = chapters.getOrNull(chapterIndex) ?: return@LaunchedEffect
        val force = reloadNonce > 0 && reloadNonce != lastRefresh
        lastRefresh = reloadNonce
        loadError = false

        var resolved: LoadedChapterContent? = null
        if (!force) {
            resolved = graph.books.peekChapterText(book, current)?.toLoadedChapter(current.index, current.title)
        }
        if (resolved != null) {
            displayedChapter = resolved
            if (scrollChapters.none { it.index == resolved.index }) {
                scrollChapters = listOf(resolved)
            }
            loading = false
            chapterSwitching = false
        } else {
            val diskCached = if (!force) {
                graph.books.readCachedChapterText(book, current)?.toLoadedChapter(current.index, current.title)
            } else null

            val finalContent = if (diskCached != null) {
                diskCached
            } else {
                if (!force && displayedChapter?.index != current.index) {
                    // Uncached target chapter: immediately transition to the centered mobile-style loading screen.
                    displayedChapter = null
                    scrollChapters = emptyList()
                    loading = true
                } else if (displayedChapter == null) {
                    loading = true
                }
                chapterSwitching = true
                graph.books.loadChapterText(
                    book = book,
                    chapter = current,
                    chapters = chapters,
                    forceRefresh = force,
                ).getOrNull()?.toLoadedChapter(current.index, current.title)
            }

            if (finalContent != null) {
                displayedChapter = finalContent
                if (force || scrollChapters.none { it.index == finalContent.index }) {
                    scrollChapters = listOf(finalContent)
                }
                loadError = false
            } else if (displayedChapter == null) {
                loadError = true
            }
            loading = false
            chapterSwitching = false
        }

        // Trigger background prefetch (0..20 upcoming chapters) immediately after opening/turning.
        if (chapters.isNotEmpty()) {
            graph.books.triggerPrefetch(book, current.index, chapters)
        }
    }

    // Keep previous & next readable neighbor chapters hydrated so cross-chapter turns animate with zero spinner.
    val prevNeighbor = remember(chapters, chapterIndex) {
        findReadableNeighborChapter(chapters, chapterIndex, -1)
    }
    val nextNeighbor = remember(chapters, chapterIndex) {
        findReadableNeighborChapter(chapters, chapterIndex, +1)
    }
    LaunchedEffect(
        book.bookUrl,
        prevNeighbor?.index,
        nextNeighbor?.index,
        cacheVersion,
        purificationEnabled,
        settings.prefetchChapterCount,
    ) {
        if (chapters.isNotEmpty() && settings.prefetchChapterCount > 0) {
            graph.books.triggerPrefetch(book, chapterIndex, chapters)
        }
        prevChapterContent = prevNeighbor?.let { prev ->
            graph.books.peekChapterText(book, prev)?.toLoadedChapter(prev.index, prev.title)
                ?: graph.books.readCachedChapterText(book, prev)?.toLoadedChapter(prev.index, prev.title)
        }
        nextChapterContent = nextNeighbor?.let { next ->
            graph.books.peekChapterText(book, next)?.toLoadedChapter(next.index, next.title)
                ?: graph.books.readCachedChapterText(book, next)?.toLoadedChapter(next.index, next.title)
        }
    }

    // Persist reading progress with exact character offset.
    fun persistProgress(chIdx: Int, charOffset: Int, chTitle: String) {
        if (chapters.isEmpty()) return
        graph.books.updateReadingProgress(
            bookUrl = book.bookUrl,
            chapterIndex = chIdx,
            chapterPos = charOffset.coerceAtLeast(0),
            chapterTitle = chTitle,
            totalChapters = chapters.size,
        )
    }

    fun jumpToChapter(targetIdx: Int, endOfChapter: Boolean = false) {
        if (chapters.isEmpty()) return
        val safe = targetIdx.coerceIn(0, chapters.lastIndex)
        val step = if (safe >= chapterIndex) 1 else -1
        var resolved = safe
        while (resolved in chapters.indices && chapters[resolved].isVolume) {
            resolved += step
        }
        if (resolved !in chapters.indices) return
        if (displayedChapter?.index == resolved && !loadError && !endOfChapter) return
        jumpToLastPageOnLoad = endOfChapter
        targetCharPos = 0
        reloadNonce = 0
        lastRefresh = 0
        val targetCh = chapters[resolved]
        val peeked = graph.books.peekChapterText(book, targetCh)?.toLoadedChapter(resolved, targetCh.title)
        if (peeked != null) {
            displayedChapter = peeked
            scrollChapters = listOf(peeked)
            loading = false
            chapterSwitching = false
            loadError = false
            persistProgress(resolved, 0, peeked.title)
        } else if (resolved !in cachedIndices) {
            // Uncached chapter: jump immediately to the centered loading screen (matching Android BookReaderScreen).
            displayedChapter = null
            scrollChapters = emptyList()
            loading = true
            chapterSwitching = true
            loadError = false
        } else {
            // Cached on disk: let LaunchedEffect read disk quickly without flashing a loading screen.
            scrollChapters = emptyList()
            loadError = false
        }
        chapterIndex = resolved
    }

    fun goAdjacentChapter(delta: Int, endOfChapter: Boolean = false): Boolean {
        val neighbor = findReadableNeighborChapter(chapters, chapterIndex, delta) ?: return false
        jumpToChapter(neighbor.index, endOfChapter = endOfChapter)
        return true
    }

    fun requestExit() {
        val cur = displayedChapter
        if (cur != null) {
            persistProgress(cur.index, targetCharPos, cur.title)
        }
        if (!onShelf && !book.isLocal) {
            showExitAddShelfDialog = true
        } else {
            onExit()
        }
    }

    fun toggleDayNightTheme() {
        graph.books.updateReaderSettings { cur ->
            val presets = cur.resolvedPresets()
            val currentlyDark = cur.activePreset()?.isDark ?: false
            val target = if (currentlyDark) {
                presets.firstOrNull { !it.isDark }
            } else {
                presets.firstOrNull { it.isDark }
            }
            cur.copy(activePresetId = target?.id ?: DefaultReaderPresets.SYSTEM_ID)
        }
    }

    // Active narration tracking
    val isReadingThisBook = narrationState.active && narrationState.bookUrl == book.bookUrl
    val activeNarrationParagraph = if (isReadingThisBook && narrationState.chapterIndex == (displayedChapter?.index ?: chapterIndex)) {
        narrationState.paragraphIndex
    } else null

    fun triggerDirectReadAloud(openPlayerIfAlreadySpeaking: Boolean = false) {
        narration.refreshVoices()
        menusVisible = false
        panelMode = ReaderPanelMode.None
        if (isReadingThisBook) {
            if (!narrationState.speaking || narrationState.paused) {
                narration.resume()
            } else if (openPlayerIfAlreadySpeaking) {
                onOpenNarrationPlayer?.invoke()
            }
        } else {
            val cur = displayedChapter ?: return
            narration.start(
                book = book,
                chapters = chapters,
                chapterIndex = cur.index,
                paragraphs = cur.paragraphs,
                chapterTitle = cur.title,
                startParagraphIndex = visibleFirstParagraph,
            )
        }
    }

    LaunchedEffect(isReadingThisBook, narrationState.chapterIndex, detachedFromNarration) {
        if (isReadingThisBook &&
            settings.ttsFollowPage &&
            !detachedFromNarration &&
            narrationState.chapterIndex in chapters.indices &&
            narrationState.chapterIndex != chapterIndex
        ) {
            jumpToChapter(narrationState.chapterIndex, endOfChapter = false)
        }
    }

    // Resolve paper & chrome colors matching Android BookReaderScreen (`resolveActivePalette` / `paletteFromPreset`)
    val activePreset = settings.activePreset()
    val systemDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paperBg = activePreset?.let { Color(it.bgColor) } ?: MaterialTheme.colorScheme.surface
    val paperFg = activePreset?.let { Color(it.textColor) } ?: MaterialTheme.colorScheme.onSurface
    val isDarkPaper = activePreset?.isDark ?: systemDark
    val paperBgImagePath = activePreset?.bgImagePath?.takeIf { it.isNotBlank() }
    val paperBgDimAlpha = activePreset?.bgDimAlpha ?: 0.12f
    val chromeBg = when {
        activePreset == null -> MaterialTheme.colorScheme.surfaceContainerHigh
        paperBgImagePath != null && activePreset.isDark -> Color(0xFF1F2126)
        paperBgImagePath != null -> Color(0xFFF6F5F2)
        activePreset.isDark -> lerp(paperBg, Color.White, 0.08f)
        else -> lerp(paperBg, Color.Black, 0.05f)
    }
    val overlayBg = chromeBg.copy(alpha = if (isDarkPaper) 0.94f else 0.96f)
    val overlayFg = paperFg
    val overlaySub = if (activePreset == null) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        lerp(paperFg, chromeBg, 0.38f)
    }
    val overlayBorder = if (isDarkPaper) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val narrationAccent = settings.ttsHighlightColor?.let { Color(it) } ?: MaterialTheme.colorScheme.primary

    // Paper-harmonized palette for the left TOC sidebar (floating card & pinned pane) so warm/sepia/green/dark
    // reading themes never clash with a stark white drawer or blind the user in night reading mode.
    val baseScheme = MaterialTheme.colorScheme
    val tocSurfaceColor = remember(activePreset, paperBg, isDarkPaper, baseScheme) {
        when {
            activePreset == null -> baseScheme.surfaceContainerLow
            isDarkPaper -> lerp(paperBg, Color(0xFF21242A), 0.72f)
            else -> lerp(paperBg, Color.White, 0.56f)
        }
    }
    val tocColorScheme = remember(activePreset, paperBg, paperFg, isDarkPaper, tocSurfaceColor, baseScheme) {
        if (activePreset == null) {
            baseScheme
        } else {
            val tocOnSurface = if (isDarkPaper) {
                if (paperFg.luminance() > 0.45f) paperFg else Color(0xFFE7E9EE)
            } else {
                paperFg
            }
            val tocOnSurfaceVariant = lerp(tocOnSurface, tocSurfaceColor, 0.40f)
            val tocInputWell = if (isDarkPaper) {
                lerp(tocSurfaceColor, Color.White, 0.08f)
            } else {
                lerp(tocSurfaceColor, paperFg, 0.055f)
            }
            val tocPillHigh = if (isDarkPaper) {
                lerp(tocSurfaceColor, Color.White, 0.11f)
            } else {
                lerp(tocSurfaceColor, Color.White, 0.76f)
            }
            val tocPrimary = if (isDarkPaper && baseScheme.primary.luminance() < 0.35f) {
                lerp(baseScheme.primary, Color.White, 0.38f)
            } else {
                baseScheme.primary
            }
            val tocOutlineVariant = if (isDarkPaper) {
                Color.White.copy(alpha = 0.14f)
            } else {
                paperFg.copy(alpha = 0.13f)
            }
            baseScheme.copy(
                primary = tocPrimary,
                background = tocSurfaceColor,
                onBackground = tocOnSurface,
                surface = tocSurfaceColor,
                onSurface = tocOnSurface,
                onSurfaceVariant = tocOnSurfaceVariant,
                surfaceContainerLowest = tocSurfaceColor,
                surfaceContainerLow = tocSurfaceColor,
                surfaceContainer = tocInputWell,
                surfaceContainerHigh = tocPillHigh,
                surfaceContainerHighest = tocInputWell,
                outlineVariant = tocOutlineVariant,
            )
        }
    }
    val tocBorderColor = if (isDarkPaper) Color.White.copy(alpha = 0.13f) else paperFg.copy(alpha = 0.10f)

    // Page turn hook populated by active stage (Paged or Scroll)
    var turnPageHandler by remember { mutableStateOf<(Int) -> Unit>({}) }
    val latestTurnPage by rememberUpdatedState(turnPageHandler)

    // Backward-compatible pageTurnEvent support
    LaunchedEffect(pageTurnEvent) {
        val delta = pageTurnEvent?.second ?: return@LaunchedEffect
        if (delta != 0 && panelMode == ReaderPanelMode.None && (!showTocDrawer || tocPinned)) {
            latestTurnPage(delta)
        }
    }

    // Full desktop keyboard shortcut dispatch
    LaunchedEffect(readerCommandEvent) {
        val cmd = readerCommandEvent?.second ?: return@LaunchedEffect
        when (cmd) {
            SharedReaderCommand.PrevPage -> {
                if (!showSwitchDialog && !showCacheDialog && !showExportDialog && purifyDraftPattern == null) {
                    latestTurnPage(-1)
                }
            }
            SharedReaderCommand.NextPage -> {
                if (!showSwitchDialog && !showCacheDialog && !showExportDialog && purifyDraftPattern == null) {
                    latestTurnPage(+1)
                }
            }
            SharedReaderCommand.ToggleToc -> {
                if (showTocDrawer) {
                    showTocDrawer = false
                    tocPinned = false
                } else {
                    openTocAt(0)
                }
            }
            SharedReaderCommand.SearchToc -> {
                openTocAt(0)
                tocFocusSearchNonce++
            }
            SharedReaderCommand.ToggleSettings -> {
                panelMode = if (panelMode == ReaderPanelMode.Settings) ReaderPanelMode.None else ReaderPanelMode.Settings
            }
            SharedReaderCommand.ToggleReadAloud -> {
                if (isReadingThisBook) {
                    narration.togglePlayPause()
                } else {
                    triggerDirectReadAloud()
                }
            }
            SharedReaderCommand.ToggleDayNight -> toggleDayNightTheme()
            SharedReaderCommand.AddBookmark -> toggleOrAddCurrentBookmark()
            SharedReaderCommand.ZoomInFont -> {
                graph.books.updateReaderSettings { it.copy(fontSizeSp = (it.fontSizeSp + 1f).coerceIn(12f, 36f)) }
            }
            SharedReaderCommand.ZoomOutFont -> {
                graph.books.updateReaderSettings { it.copy(fontSizeSp = (it.fontSizeSp - 1f).coerceIn(12f, 36f)) }
            }
            SharedReaderCommand.ToggleChrome -> {
                menusVisible = !menusVisible
                if (!menusVisible) panelMode = ReaderPanelMode.None
            }
            SharedReaderCommand.Escape -> {
                when {
                    showExitAddShelfDialog -> showExitAddShelfDialog = false
                    showConfirmRemoveLocal -> showConfirmRemoveLocal = false
                    purifyDraftPattern != null -> purifyDraftPattern = null
                    showSwitchDialog -> showSwitchDialog = false
                    showCacheDialog -> showCacheDialog = false
                    showExportDialog -> showExportDialog = false
                    showMoreMenu -> showMoreMenu = false
                    panelMode != ReaderPanelMode.None -> panelMode = ReaderPanelMode.None
                    showTocDrawer && !tocPinned -> showTocDrawer = false
                    menusVisible && !topBarPinned -> menusVisible = false
                    else -> requestExit()
                }
            }
        }
    }

    // Custom TextToolbar intercepting native SelectionContainer so desktop drag-selection pops our liquid-glass action pill
    var selectionPopup by remember { mutableStateOf<ReaderSelectionPopupState?>(null) }
    val customTextToolbar = remember {
        object : TextToolbar {
            override var status: TextToolbarStatus = TextToolbarStatus.Hidden
                private set

            override fun showMenu(
                rect: Rect,
                onCopyRequested: (() -> Unit)?,
                onPasteRequested: (() -> Unit)?,
                onCutRequested: (() -> Unit)?,
                onSelectAllRequested: (() -> Unit)?,
            ) {
                status = TextToolbarStatus.Shown
                selectionPopup = ReaderSelectionPopupState(rect = rect, onCopy = onCopyRequested)
            }

            override fun hide() {
                status = TextToolbarStatus.Hidden
                selectionPopup = null
            }
        }
    }

    val currentTitle = displayedChapter?.title ?: chapters.getOrNull(chapterIndex)?.title ?: book.durChapterTitle.orEmpty()
    val isCachingBook = cacheTasks[book.bookUrl]?.isActive == true

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(paperBg),
    ) {
        SharedReaderPaperBackground(
            bgColor = paperBg,
            bgImagePath = paperBgImagePath,
            bgDimAlpha = paperBgDimAlpha,
            isDark = isDarkPaper,
            modifier = Modifier.fillMaxSize(),
        )
        val readerWindowWidth = maxWidth
        val isDesktopReader = readerWindowWidth >= 900.dp
        val desktopFloatingTocWidth = (readerWindowWidth * 0.27f).coerceIn(380.dp, 440.dp)
        val desktopPinnedTocWidth = (readerWindowWidth * 0.25f).coerceIn(360.dp, 410.dp)
        if (!isDesktopReader && tocPinned) {
            tocPinned = false
        }
        val showPinnedToc = isDesktopReader && showTocDrawer && tocPinned
        val showTopChrome = menusVisible || topBarPinned || panelMode != ReaderPanelMode.None
        val showBottomScrubber = menusVisible || topBarPinned || panelMode != ReaderPanelMode.None

        // Main horizontal split: optional pinned left TOC sidebar + reading stage
        Row(modifier = Modifier.fillMaxSize()) {
            if (showPinnedToc) {
                MaterialTheme(colorScheme = tocColorScheme) {
                    Surface(
                        color = tocSurfaceColor,
                        contentColor = tocColorScheme.onSurface,
                        modifier = Modifier
                            .width(desktopPinnedTocWidth)
                            .fillMaxHeight(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topSafeInset + if (topLeadingInset > 0.dp) 34.dp else 0.dp),
                        ) {
                            ReaderTocSidebarContent(
                                book = book,
                                chapters = chapters,
                                currentIndex = chapterIndex,
                                cachedIndices = cachedIndices,
                                isCaching = isCachingBook,
                                bookmarks = bookBookmarks,
                                canPin = true,
                                isPinned = true,
                                focusSearchNonce = tocFocusSearchNonce,
                                requestedTab = tocRequestedTab,
                                requestedTabNonce = tocRequestedTabNonce,
                                onRefreshChapters = {
                                    scope.launch {
                                        graph.books.loadChapters(book, forceRefresh = true).onSuccess { loaded ->
                                            if (loaded.isNotEmpty()) chapters = loaded
                                        }
                                    }
                                },
                                onTogglePin = { tocPinned = false },
                                onOpenCache = if (book.isLocal) null else ({ showCacheDialog = true }),
                                onDeleteBookmark = { id -> persistBookmarks(bookBookmarks.filterNot { it.id == id }) },
                                onSelectChapter = { idx ->
                                    jumpToChapter(idx, endOfChapter = false)
                                },
                                onClose = {
                                    tocPinned = false
                                    showTocDrawer = false
                                },
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(tocBorderColor),
                )
            }

            // Reading stage container (NEVER shifts vertically when top/bottom overlays open)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                CompositionLocalProvider(LocalTextToolbar provides customTextToolbar) {
                    val stageTopSafe = topSafeInset + if (topLeadingInset > 0.dp && !showPinnedToc) 26.dp else 0.dp
                    val curChapter = displayedChapter
                    val targetChapterTitle = chapters.getOrNull(chapterIndex)?.title
                    when {
                        loading && curChapter == null -> {
                            ReaderChapterLoadingView(
                                title = targetChapterTitle.orEmpty(),
                                paperFg = paperFg,
                                mutedFg = overlaySub,
                                onTap = {
                                    selectionPopup = null
                                    if (panelMode != ReaderPanelMode.None) {
                                        panelMode = ReaderPanelMode.None
                                    } else {
                                        menusVisible = !menusVisible
                                    }
                                },
                            )
                        }
                        loadError && curChapter == null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectTapGestures {
                                            selectionPopup = null
                                            if (panelMode != ReaderPanelMode.None) {
                                                panelMode = ReaderPanelMode.None
                                            } else {
                                                menusVisible = !menusVisible
                                            }
                                        }
                                    }
                                    .padding(horizontal = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    targetChapterTitle?.takeIf { it.isNotBlank() }?.let { title ->
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = paperFg,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = stringResource(Res.string.book_reader_load_failed),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = overlaySub,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (!book.isLocal) {
                                            FilledTonalButton(onClick = { showSwitchDialog = true }) {
                                                Text(stringResource(Res.string.book_switch_source))
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                loadError = false
                                                loading = true
                                                if (chapters.isEmpty()) {
                                                    chaptersReloadNonce++
                                                } else {
                                                    reloadNonce++
                                                }
                                            },
                                        ) {
                                            Text(stringResource(Res.string.action_retry))
                                        }
                                    }
                                }
                            }
                        }
                        curChapter != null && settings.readMode == ReadMode.Scroll -> {
                            ScrollReaderStage(
                                book = book,
                                chapters = chapters,
                                streamChapters = scrollChapters.ifEmpty { listOf(curChapter) },
                                currentChapterIndex = chapterIndex,
                                initialCharPos = targetCharPos,
                                settings = settings,
                                paperFg = paperFg,
                                paperBg = paperBg,
                                topSafePadding = stageTopSafe,
                                activeNarrationChapterIndex = if (isReadingThisBook) narrationState.chapterIndex else null,
                                activeNarrationParagraph = if (isReadingThisBook) narrationState.paragraphIndex else null,
                                narrationAccent = narrationAccent,
                                loadingNext = loadingNextScrollChapter,
                                loadingPrev = loadingPrevScrollChapter,
                                hasPrevChapter = findReadableNeighborChapter(
                                    chapters,
                                    (scrollChapters.firstOrNull()?.index ?: curChapter.index),
                                    -1,
                                ) != null,
                                hasNextChapter = findReadableNeighborChapter(
                                    chapters,
                                    (scrollChapters.lastOrNull()?.index ?: curChapter.index),
                                    +1,
                                ) != null,
                                onBindPageTurn = { handler -> turnPageHandler = handler },
                                onTapCenter = {
                                    selectionPopup = null
                                    if (panelMode != ReaderPanelMode.None) {
                                        panelMode = ReaderPanelMode.None
                                    } else {
                                        menusVisible = !menusVisible
                                    }
                                },
                                onPositionChanged = { chIdx, paraIdx, charOff, chTitle ->
                                    visibleFirstParagraph = paraIdx
                                    targetCharPos = charOff
                                    if (chIdx != chapterIndex) {
                                        chapterIndex = chIdx
                                        scrollChapters.firstOrNull { it.index == chIdx }?.let { displayedChapter = it }
                                        graph.books.triggerPrefetch(book, chIdx, chapters)
                                    }
                                    visibleProgressPct = formatBookReadingProgress(chIdx, 0, 1, chapters.size)
                                    visiblePageIndicator = if (chapters.isNotEmpty()) "${chIdx + 1}/${chapters.size}" else ""
                                    persistProgress(chIdx, charOff, chTitle)
                                },
                                onRequestAppendNext = {
                                    val tailIdx = scrollChapters.lastOrNull()?.index ?: curChapter.index
                                    val nextCh = findReadableNeighborChapter(chapters, tailIdx, +1)
                                    if (nextCh != null && !loadingNextScrollChapter && scrollChapters.none { it.index == nextCh.index }) {
                                        loadingNextScrollChapter = true
                                        scope.launch {
                                            val text = graph.books.peekChapterText(book, nextCh)
                                                ?: graph.books.readCachedChapterText(book, nextCh)
                                                ?: graph.books.loadChapterText(book, nextCh, chapters, forceRefresh = false).getOrNull()
                                            if (text != null) {
                                                val loaded = text.toLoadedChapter(nextCh.index, nextCh.title)
                                                if (scrollChapters.none { it.index == loaded.index }) {
                                                    scrollChapters = (scrollChapters + loaded).takeLast(6)
                                                }
                                                graph.books.triggerPrefetch(book, nextCh.index, chapters)
                                            }
                                            loadingNextScrollChapter = false
                                        }
                                    }
                                },
                                onRequestPrependPrev = {
                                    val headIdx = scrollChapters.firstOrNull()?.index ?: curChapter.index
                                    val prevCh = findReadableNeighborChapter(chapters, headIdx, -1)
                                    if (prevCh != null && !loadingPrevScrollChapter && scrollChapters.none { it.index == prevCh.index }) {
                                        loadingPrevScrollChapter = true
                                        scope.launch {
                                            val text = graph.books.peekChapterText(book, prevCh)
                                                ?: graph.books.readCachedChapterText(book, prevCh)
                                                ?: graph.books.loadChapterText(book, prevCh, chapters, forceRefresh = false).getOrNull()
                                            if (text != null) {
                                                val loaded = text.toLoadedChapter(prevCh.index, prevCh.title)
                                                if (scrollChapters.none { it.index == loaded.index }) {
                                                    scrollChapters = (listOf(loaded) + scrollChapters).take(6)
                                                }
                                            }
                                            loadingPrevScrollChapter = false
                                        }
                                    }
                                },
                                onSpeakingVisibleChanged = { visible -> onSpeakingPosition = visible },
                            )
                        }
                        curChapter != null -> {
                            PagedReaderStage(
                                chapter = curChapter,
                                prevChapter = prevChapterContent,
                                nextChapter = nextChapterContent,
                                hasPrevChapter = prevNeighbor != null,
                                hasNextChapter = nextNeighbor != null,
                                prevChapterFallbackTitle = prevNeighbor?.title,
                                nextChapterFallbackTitle = nextNeighbor?.title,
                                totalChapters = chapters.size,
                                initialCharPos = targetCharPos,
                                startAtLastPage = jumpToLastPageOnLoad,
                                settings = settings,
                                paperFg = paperFg,
                                paperBg = paperBg,
                                isDarkPaper = isDarkPaper,
                                overlayBg = overlayBg,
                                overlayFg = overlayFg,
                                overlaySub = overlaySub,
                                overlayBorder = overlayBorder,
                                topSafePadding = stageTopSafe,
                                isDesktopMode = isDesktopReader,
                                readerMenuVisible = menusVisible || topBarPinned,
                                chromeBlockingEdges = menusVisible || panelMode != ReaderPanelMode.None || (showTocDrawer && !tocPinned),
                                activeNarrationParagraph = activeNarrationParagraph,
                                narrationAccent = narrationAccent,
                                followSpeaking = isReadingThisBook && settings.ttsFollowPage && !detachedFromNarration,
                                returnToSpeakingNonce = returnToSpeakingNonce,
                                animate = animate,
                                onBindPageTurn = { handler -> turnPageHandler = handler },
                                onTapCenter = {
                                    selectionPopup = null
                                    if (panelMode != ReaderPanelMode.None) {
                                        panelMode = ReaderPanelMode.None
                                    } else {
                                        menusVisible = !menusVisible
                                    }
                                },
                                onPageSettled = { firstPara, charOff, pageIndicator, progressPct, speakingOnPage ->
                                    visibleFirstParagraph = firstPara
                                    targetCharPos = charOff
                                    jumpToLastPageOnLoad = false
                                    visiblePageIndicator = pageIndicator
                                    visibleProgressPct = progressPct
                                    onSpeakingPosition = speakingOnPage
                                    persistProgress(curChapter.index, charOff, curChapter.title)
                                },
                                onSpeakingPositionChanged = { onSpeakingPosition = it },
                                onUserManualTurn = {
                                    selectionPopup = null
                                    if (isReadingThisBook) detachedFromNarration = true
                                },
                                onCrossPrevChapter = { goAdjacentChapter(-1, endOfChapter = true) },
                                onCrossNextChapter = { goAdjacentChapter(+1, endOfChapter = false) },
                            )
                        }
                    }

                    // Selection floating liquid-glass toolbar (Copy / Purify / Bookmark)
                    val activeSel = selectionPopup
                    if (activeSel != null) {
                        ReaderSelectionFloatingBar(
                            rect = activeSel.rect,
                            overlayBg = overlayBg,
                            overlayFg = overlayFg,
                            overlayBorder = overlayBorder,
                            isDarkPaper = isDarkPaper,
                            onCopy = {
                                activeSel.onCopy?.invoke()
                                customTextToolbar.hide()
                            },
                            onPurify = {
                                activeSel.onCopy?.invoke()
                                val picked = clipboard.getText()?.text?.trim().orEmpty()
                                customTextToolbar.hide()
                                purifyDraftPattern = picked
                            },
                            onBookmark = {
                                activeSel.onCopy?.invoke()
                                val picked = clipboard.getText()?.text?.trim().orEmpty()
                                customTextToolbar.hide()
                                toggleOrAddCurrentBookmark(picked)
                            },
                        )
                    }
                }

                // Subtle corner spinner while fetching an uncached next/prev chapter (never blanks current text)
                if (chapterSwitching && displayedChapter != null) {
                    Surface(
                        shape = CircleShape,
                        color = overlayBg,
                        border = BorderStroke(0.5.dp, overlayBorder),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 36.dp)
                            .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = isDarkPaper),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(8.dp).size(16.dp),
                            strokeWidth = 2.dp,
                            color = overlaySub,
                        )
                    }
                }

                // Floating read-aloud detached capsules ("Back to reading position" / "Start from here")
                val sameSpeakingChapter = displayedChapter != null && narrationState.chapterIndex == displayedChapter?.index
                val awayFromSpeaking = !sameSpeakingChapter || !onSpeakingPosition
                val showDetachedCapsules = isReadingThisBook && displayedChapter != null && !chapterSwitching &&
                    !showTopChrome && !showBottomScrubber && awayFromSpeaking
                androidx.compose.animation.AnimatedVisibility(
                    visible = showDetachedCapsules,
                    enter = if (animate) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
                    exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 34.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReaderGlassPill(
                            bg = overlayBg,
                            fg = overlayFg,
                            border = overlayBorder,
                            isDark = isDarkPaper,
                            onClick = {
                                menusVisible = false
                                detachedFromNarration = false
                                if (narrationState.chapterIndex != chapterIndex && narrationState.chapterIndex in chapters.indices) {
                                    jumpToChapter(narrationState.chapterIndex, endOfChapter = false)
                                }
                                returnToSpeakingNonce++
                            },
                        ) {
                            Icon(
                                imageVector = SharedIcons.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = narrationAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(Res.string.book_read_aloud_back_to_pos),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                        ReaderGlassPill(
                            bg = overlayBg,
                            fg = overlayFg,
                            border = overlayBorder,
                            isDark = isDarkPaper,
                            onClick = {
                                val cur = displayedChapter ?: return@ReaderGlassPill
                                menusVisible = false
                                detachedFromNarration = false
                                narration.start(
                                    book = book,
                                    chapters = chapters,
                                    chapterIndex = cur.index,
                                    paragraphs = cur.paragraphs,
                                    chapterTitle = cur.title,
                                    startParagraphIndex = visibleFirstParagraph,
                                )
                            },
                        ) {
                            Icon(
                                imageVector = SharedIcons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = narrationAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(Res.string.book_read_aloud_from_page),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Compact corner narration bubble matching Android NarrationBubble.kt 1:1
                // Auto-collapses after 3s into a circular 48dp cover + 46dp progress ring; tap expands to [Toggle][Cover->Player][Stop].
                var bubbleExpanded by remember(isReadingThisBook) { mutableStateOf(true) }
                var bubbleTouchNonce by remember(isReadingThisBook) { mutableIntStateOf(0) }
                LaunchedEffect(isReadingThisBook, bubbleExpanded, bubbleTouchNonce) {
                    if (isReadingThisBook && bubbleExpanded) {
                        delay(3000L)
                        bubbleExpanded = false
                    }
                }
                val showNarrationBubble = isReadingThisBook && !chapterSwitching &&
                    (isDesktopReader || (!showTopChrome && !showBottomScrubber))
                val bubbleBottom by animateDpAsState(
                    targetValue = when {
                        isDesktopReader && showBottomScrubber && readerWindowWidth < 1040.dp -> 136.dp
                        showDetachedCapsules -> 84.dp
                        else -> 34.dp
                    },
                    animationSpec = if (animate) motion.fastSpatialSpec() else snap(),
                    label = "readerBubbleBottom",
                )
                val bubbleEnd by animateDpAsState(
                    targetValue = if (isDesktopReader && panelMode != ReaderPanelMode.None && showBottomScrubber && readerWindowWidth < 1040.dp) {
                        388.dp
                    } else {
                        18.dp
                    },
                    animationSpec = if (animate) motion.fastSpatialSpec() else snap(),
                    label = "readerBubbleEnd",
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = showNarrationBubble,
                    enter = if (animate) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
                    exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .zIndex(2f)
                        .padding(end = bubbleEnd, bottom = bubbleBottom),
                ) {
                    val isNarrationPlaying = narrationState.speaking && !narrationState.paused
                    val hasNarrationError = !narrationState.error.isNullOrBlank()
                    val coverActionDesc = stringResource(
                        if (bubbleExpanded) Res.string.player_open else Res.string.narration_expand,
                    )
                    Surface(
                        shape = CircleShape,
                        color = overlayBg,
                        contentColor = overlayFg,
                        border = BorderStroke(0.6.dp, overlayBorder),
                        modifier = Modifier.xmShadow(XmShadowLevel.Floating, CircleShape, darkOverride = isDarkPaper),
                    ) {
                        Row(
                            modifier = Modifier
                                .then(
                                    if (animate) {
                                        Modifier.animateContentSize(
                                            animationSpec = motion.fastSpatialSpec(),
                                            alignment = Alignment.TopEnd,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (bubbleExpanded) {
                                val toggleDesc = stringResource(
                                    when {
                                        hasNarrationError -> Res.string.action_retry
                                        isNarrationPlaying -> Res.string.book_tts_pause
                                        else -> Res.string.book_tts_resume
                                    },
                                )
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(
                                            hoverShape = CircleShape,
                                            role = Role.Button,
                                            onClickLabel = toggleDesc,
                                            onClick = {
                                                bubbleTouchNonce++
                                                if (hasNarrationError) narration.resume() else narration.togglePlayPause()
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = when {
                                            hasNarrationError -> SharedIcons.Outlined.Refresh
                                            isNarrationPlaying -> SharedIcons.Filled.Pause
                                            else -> SharedIcons.Filled.PlayArrow
                                        },
                                        contentDescription = toggleDesc,
                                        tint = overlayFg,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .sharedPressable(
                                        hoverShape = CircleShape,
                                        role = Role.Button,
                                        onClickLabel = coverActionDesc,
                                        onClick = {
                                            if (bubbleExpanded) {
                                                if (onOpenNarrationPlayer != null) {
                                                    onOpenNarrationPlayer()
                                                } else {
                                                    panelMode = ReaderPanelMode.ReadAloud
                                                }
                                            } else {
                                                bubbleExpanded = true
                                                bubbleTouchNonce++
                                            }
                                        },
                                    )
                                    .semantics { contentDescription = coverActionDesc },
                                contentAlignment = Alignment.Center,
                            ) {
                                SharedArtworkImage(
                                    url = narrationState.bookCoverUrl ?: book.displayCoverUrl,
                                    shape = CircleShape,
                                    fallbackIcon = SharedIcons.Outlined.MenuBook,
                                    modifier = Modifier.size(40.dp),
                                )
                                CircularProgressIndicator(
                                    progress = { narrationState.progress },
                                    modifier = Modifier.size(46.dp),
                                    color = narrationAccent,
                                    strokeWidth = 2.dp,
                                    trackColor = overlayFg.copy(alpha = 0.13f),
                                )
                                if (!bubbleExpanded && !isNarrationPlaying) {
                                    Icon(
                                        imageVector = if (hasNarrationError) SharedIcons.Outlined.Refresh else SharedIcons.Filled.PlayArrow,
                                        contentDescription = stringResource(
                                            if (hasNarrationError) Res.string.book_tts_error else Res.string.book_tts_paused,
                                        ),
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(Color.Black.copy(alpha = 0.64f), CircleShape)
                                            .padding(3.dp),
                                    )
                                }
                            }
                            if (bubbleExpanded) {
                                val stopDesc = stringResource(Res.string.book_tts_stop)
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .sharedPressable(
                                            hoverShape = CircleShape,
                                            role = Role.Button,
                                            onClickLabel = stopDesc,
                                            onClick = narration::stop,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = SharedIcons.Outlined.Close,
                                        contentDescription = stopDesc,
                                        tint = overlaySub,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Top Floating Liquid Glass Dual-Capsule Toolbar (1:1 visual match with Android ReaderTopMenuBar)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showTopChrome,
                    enter = if (animate) {
                        slideInVertically(motion.fastSpatialSpec()) { -it } + fadeIn(motion.fastEffectsSpec())
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animate) {
                        slideOutVertically(motion.fastSpatialSpec()) { -it } + fadeOut(motion.fastEffectsSpec())
                    } else {
                        fadeOut(snap())
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    val effectiveStartPad = if (!showPinnedToc && !isDesktopReader) maxOf(12.dp, topLeadingInset) else 12.dp
                    val topBarOffset = topSafeInset + if (topLeadingInset > 0.dp && !showPinnedToc && isDesktopReader) 10.dp else 10.dp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = effectiveStartPad, end = 12.dp, top = topBarOffset),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = if (isDesktopReader) 680.dp else 560.dp)
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Left Liquid Glass capsule: Back + Book title & current chapter subtitle
                            ReaderGlassCapsuleSurface(
                                chromeBg = chromeBg,
                                paperBg = paperBg,
                                isDark = isDarkPaper,
                                shape = CircleShape,
                                specularInset = 24.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 52.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    IconButton(onClick = ::requestExit, modifier = Modifier.size(40.dp)) {
                                        Icon(
                                            imageVector = SharedIcons.Outlined.ArrowBack,
                                            contentDescription = stringResource(Res.string.action_back),
                                            tint = overlayFg,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        Text(
                                            text = book.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = overlayFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = buildString {
                                            if (currentTitle.isNotBlank()) append(currentTitle)
                                            if (book.originName.isNotBlank()) {
                                                if (isNotEmpty()) append(" · ") // ui-text: data
                                                append(book.originName)
                                            }
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = overlaySub,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            // Right Liquid Glass capsule: Bookmark (with live feedback) / Two-Page / Switch Source / Refresh / More
                            ReaderGlassCapsuleSurface(
                                chromeBg = chromeBg,
                                paperBg = paperBg,
                                isDark = isDarkPaper,
                                shape = CircleShape,
                                specularInset = 24.dp,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .heightIn(min = 52.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = { toggleOrAddCurrentBookmark() },
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (currentChapterBookmarked) {
                                                SharedIcons.Filled.BookmarkAdded
                                            } else {
                                                SharedIcons.Outlined.BookmarkAdd
                                            },
                                            contentDescription = stringResource(Res.string.bookmark_add),
                                            tint = if (currentChapterBookmarked) MaterialTheme.colorScheme.primary else overlayFg,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    if (isDesktopReader && settings.readMode == ReadMode.Paged) {
                                        val twoPageActive = settings.twoPageMode != ReaderTwoPageMode.Single
                                        IconButton(
                                            onClick = {
                                                graph.books.updateReaderSettings { cur ->
                                                    cur.copy(
                                                        twoPageMode = if (cur.twoPageMode == ReaderTwoPageMode.Single) {
                                                            ReaderTwoPageMode.Always
                                                        } else {
                                                            ReaderTwoPageMode.Single
                                                        },
                                                    )
                                                }
                                            },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (twoPageActive) SharedIcons.Outlined.MenuBook else SharedIcons.Outlined.Description,
                                                contentDescription = stringResource(
                                                    if (twoPageActive) Res.string.book_reader_two_page_spread else Res.string.book_reader_two_page_single,
                                                ),
                                                tint = if (twoPageActive) MaterialTheme.colorScheme.primary else overlayFg,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    if (!book.isLocal) {
                                        IconButton(onClick = { showSwitchDialog = true }, modifier = Modifier.size(40.dp)) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.ChangeCircle,
                                                contentDescription = stringResource(Res.string.book_switch_source),
                                                tint = overlayFg,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    if (book.isLocal && book.localFormat == Book.LOCAL_FORMAT_TXT) {
                                        IconButton(
                                            onClick = {
                                                if (!resplittingLocal) {
                                                    resplittingLocal = true
                                                    scope.launch {
                                                        graph.books.resplitLocalBook(book).onSuccess { (updated, newChapters) ->
                                                            book = updated
                                                            chapters = newChapters
                                                            chapterIndex = updated.durChapterIndex.coerceIn(0, (newChapters.size - 1).coerceAtLeast(0))
                                                            targetCharPos = updated.durChapterPos
                                                            reloadNonce++
                                                        }
                                                        resplittingLocal = false
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.FormatListNumbered,
                                                contentDescription = stringResource(Res.string.book_local_resplit_title),
                                                tint = overlayFg,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    } else if (!book.isLocal) {
                                        IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(40.dp)) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.Refresh,
                                                contentDescription = stringResource(Res.string.book_toc_refresh),
                                                tint = overlayFg,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Box {
                                        IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(40.dp)) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.MoreHoriz,
                                                contentDescription = stringResource(Res.string.action_more),
                                                tint = overlayFg,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        SharedMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                            if (!book.isLocal) {
                                                SharedMenuItem(
                                                    text = stringResource(Res.string.book_cache_title),
                                                    icon = if (isCachingBook) SharedIcons.Outlined.Downloading else SharedIcons.Outlined.Download,
                                                    onClick = {
                                                        showMoreMenu = false
                                                        showCacheDialog = true
                                                    },
                                                )
                                            }
                                            SharedMenuItem(
                                                text = stringResource(Res.string.book_export_title),
                                                icon = SharedIcons.Outlined.FileOpen,
                                                onClick = {
                                                    showMoreMenu = false
                                                    showExportDialog = true
                                                },
                                            )
                                            SharedMenuItem(
                                                text = stringResource(Res.string.purify_title),
                                                icon = SharedIcons.Outlined.AutoAwesome,
                                                onClick = {
                                                    showMoreMenu = false
                                                    purifyDraftPattern = ""
                                                },
                                            )
                                            SharedMenuItem(
                                                text = stringResource(Res.string.ai_purify_scan_action),
                                                icon = SharedIcons.Outlined.AutoAwesome,
                                                onClick = {
                                                    showMoreMenu = false
                                                    val cfg = graph.aiSettings.config.value
                                                    val reason = sharedAiRequirementReason(cfg, featureEnabled = cfg.smartPurifyEnabled)
                                                    if (reason != null) {
                                                        smartPurifyAiPrompt = reason
                                                    } else if (displayedChapter != null) {
                                                        showSmartPurifyScan = true
                                                    }
                                                },
                                            )
                                            if (isDesktopReader) {
                                                SharedMenuItem(
                                                    text = stringResource(
                                                        if (topBarPinned) Res.string.book_reader_unpin_bar else Res.string.book_reader_pin_bar,
                                                    ),
                                                    icon = if (topBarPinned) SharedIcons.Outlined.VisibilityOff else SharedIcons.Outlined.Visibility,
                                                    onClick = {
                                                        showMoreMenu = false
                                                        topBarPinned = !topBarPinned
                                                    },
                                                )
                                            }
                                            SharedMenuItem(
                                                text = stringResource(
                                                    if (onShelf) Res.string.book_detail_remove_shelf else Res.string.book_detail_add_shelf,
                                                ),
                                                icon = if (onShelf) SharedIcons.Filled.CollectionsBookmark else SharedIcons.Outlined.CollectionsBookmark,
                                                destructive = onShelf,
                                                onClick = {
                                                    showMoreMenu = false
                                                    if (onShelf) {
                                                        if (book.isLocal) {
                                                            showConfirmRemoveLocal = true
                                                        } else {
                                                            graph.books.removeFromShelf(book.bookUrl)
                                                        }
                                                    } else {
                                                        graph.books.addToShelf(
                                                            book.copy(
                                                                durChapterIndex = chapterIndex,
                                                                durChapterPos = targetCharPos,
                                                                durChapterTitle = currentTitle,
                                                                totalChapterNum = maxOf(book.totalChapterNum, chapters.size),
                                                            ),
                                                        )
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

                // Bookmark saved/removed floating feedback pill with quick jump to Bookmarks tab
                androidx.compose.animation.AnimatedVisibility(
                    visible = bookmarkToast != null,
                    enter = if (animate) fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { -it / 2 } else fadeIn(snap()),
                    exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topSafeInset + if (showTopChrome) 72.dp else 22.dp),
                ) {
                    val added = bookmarkToast?.first ?: true
                    ReaderGlassCapsuleSurface(
                        chromeBg = chromeBg,
                        paperBg = paperBg,
                        isDark = isDarkPaper,
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = if (added) 8.dp else 14.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (added) SharedIcons.Filled.BookmarkAdded else SharedIcons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = if (added) MaterialTheme.colorScheme.primary else overlaySub,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (added) Res.string.book_bookmark_added else Res.string.book_bookmark_removed,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = overlayFg,
                                maxLines = 1,
                            )
                            if (added) {
                                Text(
                                    text = stringResource(Res.string.book_bookmark_view),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .sharedQuietClickable {
                                            bookmarkToast = null
                                            panelMode = ReaderPanelMode.None
                                            openTocAt(1)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                // 3. Right-Docked Live-Preview Inspector Panel on Desktop (`>=900dp`)
                if (isDesktopReader) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = panelMode != ReaderPanelMode.None,
                        enter = if (animate) {
                            slideInHorizontally(motion.defaultSpatialSpec()) { it / 2 } + fadeIn(motion.fastEffectsSpec())
                        } else {
                            fadeIn(snap())
                        },
                        exit = if (animate) {
                            slideOutHorizontally(motion.fastSpatialSpec()) { it / 2 } + fadeOut(motion.fastEffectsSpec())
                        } else {
                            fadeOut(snap())
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = topSafeInset + 74.dp, end = 14.dp, bottom = 128.dp),
                    ) {
                        val inspectorShape = RoundedCornerShape(26.dp)
                        Surface(
                            shape = inspectorShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .width(360.dp)
                                .xmShadow(XmShadowLevel.Modal, inspectorShape),
                        ) {
                            when (panelMode) {
                                ReaderPanelMode.Settings -> ReaderSettingsInspectorContent(
                                    graph = graph,
                                    settings = settings,
                                    purificationEnabled = purificationEnabled,
                                    isDesktopInspector = true,
                                    onOpenPurifyManager = {
                                        panelMode = ReaderPanelMode.None
                                        purifyDraftPattern = ""
                                    },
                                    onScanChapterPurify = {
                                        panelMode = ReaderPanelMode.None
                                        val cfg = graph.aiSettings.config.value
                                        val reason = sharedAiRequirementReason(cfg, featureEnabled = cfg.smartPurifyEnabled)
                                        if (reason != null) {
                                            smartPurifyAiPrompt = reason
                                        } else if (displayedChapter != null) {
                                            showSmartPurifyScan = true
                                        }
                                    },
                                    onClose = { panelMode = ReaderPanelMode.None },
                                )
                                ReaderPanelMode.ReadAloud -> ReaderReadAloudInspectorContent(
                                    graph = graph,
                                    narration = narration,
                                    state = narrationState,
                                    voices = voices,
                                    settings = settings,
                                    isDesktopInspector = true,
                                    onStartHere = {
                                        val cur = displayedChapter ?: return@ReaderReadAloudInspectorContent
                                        detachedFromNarration = false
                                        narration.start(
                                            book = book,
                                            chapters = chapters,
                                            chapterIndex = cur.index,
                                            paragraphs = cur.paragraphs,
                                            chapterTitle = cur.title,
                                            startParagraphIndex = visibleFirstParagraph,
                                        )
                                    },
                                    onClose = { panelMode = ReaderPanelMode.None },
                                    onOpenFullscreenPlayer = onOpenNarrationPlayer,
                                    onOpenAiSettings = onOpenAiSettings,
                                )
                                ReaderPanelMode.None -> Unit
                            }
                        }
                    }
                }

                // 4. Bottom Chrome: Floating Liquid Glass capsule (1:1 match with Android ReaderBottomBar:
                //    sleek 5dp chapter slider + classic 4 equal actions: 目录 / 日夜 / 朗读 / 设置)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showBottomScrubber,
                    enter = if (animate) {
                        slideInVertically(motion.fastSpatialSpec()) { it } + fadeIn(motion.fastEffectsSpec())
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animate) {
                        slideOutVertically(motion.fastSpatialSpec()) { it } + fadeOut(motion.fastEffectsSpec())
                    } else {
                        fadeOut(snap())
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!isDesktopReader && panelMode != ReaderPanelMode.None) {
                            val panelShape = RoundedCornerShape(26.dp)
                            Surface(
                                shape = panelShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .widthIn(max = 580.dp)
                                    .fillMaxWidth()
                                    .xmShadow(XmShadowLevel.Modal, panelShape),
                            ) {
                                when (panelMode) {
                                    ReaderPanelMode.Settings -> ReaderSettingsInspectorContent(
                                        graph = graph,
                                        settings = settings,
                                        purificationEnabled = purificationEnabled,
                                        isDesktopInspector = false,
                                        onOpenPurifyManager = {
                                            panelMode = ReaderPanelMode.None
                                            purifyDraftPattern = ""
                                        },
                                        onScanChapterPurify = {
                                            panelMode = ReaderPanelMode.None
                                            val cfg = graph.aiSettings.config.value
                                            val reason = sharedAiRequirementReason(cfg, featureEnabled = cfg.smartPurifyEnabled)
                                            if (reason != null) {
                                                smartPurifyAiPrompt = reason
                                            } else if (displayedChapter != null) {
                                                showSmartPurifyScan = true
                                            }
                                        },
                                        onClose = { panelMode = ReaderPanelMode.None },
                                    )
                                    ReaderPanelMode.ReadAloud -> ReaderReadAloudInspectorContent(
                                        graph = graph,
                                        narration = narration,
                                        state = narrationState,
                                        voices = voices,
                                        settings = settings,
                                        isDesktopInspector = false,
                                        onStartHere = {
                                            val cur = displayedChapter ?: return@ReaderReadAloudInspectorContent
                                            detachedFromNarration = false
                                            narration.start(
                                                book = book,
                                                chapters = chapters,
                                                chapterIndex = cur.index,
                                                paragraphs = cur.paragraphs,
                                                chapterTitle = cur.title,
                                                startParagraphIndex = visibleFirstParagraph,
                                            )
                                        },
                                        onClose = { panelMode = ReaderPanelMode.None },
                                        onOpenFullscreenPlayer = onOpenNarrationPlayer,
                                        onOpenAiSettings = onOpenAiSettings,
                                    )
                                    ReaderPanelMode.None -> Unit
                                }
                            }
                        }

                        var sliderDraft by remember(chapterIndex, chapters.size) {
                            mutableFloatStateOf(chapterIndex.toFloat())
                        }
                        var dragging by remember { mutableStateOf(false) }

                        if (dragging && chapters.isNotEmpty()) {
                            val previewIdx = sliderDraft.roundToInt().coerceIn(0, chapters.lastIndex)
                            val pct = formatBookReadingProgress(previewIdx, 0, 1, chapters.size)
                            val previewShape = RoundedCornerShape(18.dp)
                            Surface(
                                shape = previewShape,
                                color = overlayBg,
                                contentColor = overlayFg,
                                border = BorderStroke(0.5.dp, overlayBorder),
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .xmShadow(XmShadowLevel.Subtle, previewShape, darkOverride = isDarkPaper),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = chapters[previewIdx].title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${previewIdx + 1}/${chapters.size} · $pct", // ui-text: data
                                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                        color = overlaySub,
                                    )
                                }
                            }
                        }

                        ReaderGlassCapsuleSurface(
                            chromeBg = chromeBg,
                            paperBg = paperBg,
                            isDark = isDarkPaper,
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier
                                .widthIn(max = 580.dp)
                                .fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (chapters.size > 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.book_reader_prev_chapter),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = overlayFg.copy(alpha = if (prevNeighbor != null) 0.86f else 0.30f),
                                            maxLines = 1,
                                            modifier = Modifier
                                                .sharedQuietClickable(enabled = prevNeighbor != null) {
                                                    goAdjacentChapter(-1, endOfChapter = false)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                        )
                                        SharedThinSlider(
                                            value = (if (dragging) sliderDraft else chapterIndex.toFloat())
                                                .coerceIn(0f, chapters.lastIndex.toFloat()),
                                            onValueChange = {
                                                dragging = true
                                                sliderDraft = it
                                            },
                                            onValueChangeFinished = {
                                                dragging = false
                                                if (chapters.isNotEmpty()) {
                                                    val nextIdx = sliderDraft.roundToInt().coerceIn(0, chapters.lastIndex)
                                                    jumpToChapter(nextIdx, endOfChapter = false)
                                                }
                                            },
                                            valueRange = 0f..chapters.lastIndex.toFloat(),
                                            enabled = chapters.size > 1,
                                            tint = overlayFg,
                                            label = stringResource(Res.string.book_reader_toc),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = stringResource(Res.string.book_reader_next_chapter),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = overlayFg.copy(alpha = if (nextNeighbor != null) 0.86f else 0.30f),
                                            maxLines = 1,
                                            modifier = Modifier
                                                .sharedQuietClickable(enabled = nextNeighbor != null) {
                                                    goAdjacentChapter(+1, endOfChapter = false)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ReaderActionSlot(
                                        icon = SharedIcons.Outlined.Toc,
                                        label = stringResource(Res.string.book_reader_toc),
                                        fg = overlayFg,
                                        muted = overlaySub,
                                        active = showTocDrawer,
                                        onClick = {
                                            panelMode = ReaderPanelMode.None
                                            if (showTocDrawer && tocRequestedTab == 0) {
                                                showTocDrawer = false
                                                tocPinned = false
                                            } else {
                                                openTocAt(0)
                                            }
                                        },
                                    )
                                    ReaderActionSlot(
                                        icon = if (isDarkPaper) SharedIcons.Outlined.LightMode else SharedIcons.Outlined.DarkMode,
                                        label = stringResource(if (isDarkPaper) Res.string.book_reader_day else Res.string.book_reader_night),
                                        fg = overlayFg,
                                        muted = overlaySub,
                                        active = false,
                                        onClick = ::toggleDayNightTheme,
                                    )
                                    ReaderActionSlot(
                                        icon = if (isReadingThisBook) SharedIcons.Outlined.GraphicEq else SharedIcons.Outlined.VolumeUp,
                                        label = stringResource(Res.string.book_reader_read_aloud),
                                        fg = overlayFg,
                                        muted = overlaySub,
                                        active = isReadingThisBook,
                                        onClick = { triggerDirectReadAloud(openPlayerIfAlreadySpeaking = true) },
                                    )
                                    ReaderActionSlot(
                                        icon = SharedIcons.Outlined.Tune,
                                        label = stringResource(Res.string.book_reader_settings),
                                        fg = overlayFg,
                                        muted = overlaySub,
                                        active = panelMode == ReaderPanelMode.Settings,
                                        onClick = {
                                            panelMode = if (panelMode == ReaderPanelMode.Settings) {
                                                ReaderPanelMode.None
                                            } else {
                                                ReaderPanelMode.Settings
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

        // 5. Floating Left TOC Drawer (when open and NOT pinned)
        AnimatedVisibility(
            visible = showTocDrawer && !tocPinned,
            enter = if (animate) {
                slideInHorizontally(motion.defaultSpatialSpec()) { -it } + fadeIn(motion.fastEffectsSpec())
            } else {
                fadeIn(snap())
            },
            exit = if (animate) {
                slideOutHorizontally(motion.fastSpatialSpec()) { -it } + fadeOut(motion.fastEffectsSpec())
            } else {
                fadeOut(snap())
            },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color.Black.copy(
                            alpha = when {
                                !isDesktopReader -> 0.30f
                                isDarkPaper -> 0.26f
                                else -> 0.12f
                            },
                        ),
                    )
                    .sharedQuietClickable { showTocDrawer = false },
            ) {
                val drawerShape = if (isDesktopReader) {
                    RoundedCornerShape(24.dp)
                } else {
                    RoundedCornerShape(0.dp)
                }
                val drawerTopInset = topSafeInset + if (topLeadingInset > 0.dp) 40.dp else 16.dp
                val drawerSurfaceColor = if (isDesktopReader) {
                    tocSurfaceColor.copy(alpha = if (isDarkPaper) 0.96f else 0.97f)
                } else {
                    tocSurfaceColor
                }
                val specularTopColor = Color.White.copy(alpha = if (isDarkPaper) 0.14f else 0.58f)
                MaterialTheme(colorScheme = tocColorScheme) {
                    Surface(
                        shape = drawerShape,
                        color = drawerSurfaceColor,
                        contentColor = tocColorScheme.onSurface,
                        border = if (isDesktopReader) BorderStroke(0.5.dp, tocBorderColor) else null,
                        modifier = Modifier
                            .then(
                                if (isDesktopReader) {
                                    Modifier
                                        .padding(start = 16.dp, top = drawerTopInset, bottom = 16.dp)
                                        .width(desktopFloatingTocWidth)
                                        .fillMaxHeight()
                                } else {
                                    Modifier
                                        .fillMaxHeight()
                                        .widthIn(min = 290.dp, max = 360.dp)
                                        .fillMaxWidth(0.84f)
                                },
                            )
                            .xmShadow(XmShadowLevel.Modal, drawerShape, darkOverride = isDarkPaper)
                            .sharedQuietClickable {},
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (isDesktopReader) {
                                        Modifier.drawBehind {
                                            val inset = 22.dp.toPx()
                                            val endX = (size.width - inset).coerceAtLeast(inset)
                                            drawLine(
                                                color = specularTopColor,
                                                start = Offset(inset, 0.75f),
                                                end = Offset(endX, 0.75f),
                                                strokeWidth = 1.dp.toPx(),
                                            )
                                        }
                                    } else {
                                        Modifier.padding(top = topSafeInset + if (topLeadingInset > 0.dp) 32.dp else 0.dp)
                                    },
                                ),
                        ) {
                            ReaderTocSidebarContent(
                                book = book,
                                chapters = chapters,
                                currentIndex = chapterIndex,
                                cachedIndices = cachedIndices,
                                isCaching = isCachingBook,
                                bookmarks = bookBookmarks,
                                canPin = isDesktopReader,
                                isPinned = false,
                                focusSearchNonce = tocFocusSearchNonce,
                                requestedTab = tocRequestedTab,
                                requestedTabNonce = tocRequestedTabNonce,
                                onRefreshChapters = {
                                    scope.launch {
                                        graph.books.loadChapters(book, forceRefresh = true).onSuccess { loaded ->
                                            if (loaded.isNotEmpty()) chapters = loaded
                                        }
                                    }
                                },
                                onTogglePin = { tocPinned = true },
                                onOpenCache = if (book.isLocal) null else ({ showCacheDialog = true }),
                                onDeleteBookmark = { id -> persistBookmarks(bookBookmarks.filterNot { it.id == id }) },
                                onSelectChapter = { idx ->
                                    jumpToChapter(idx, endOfChapter = false)
                                    showTocDrawer = false
                                    menusVisible = false
                                },
                                onClose = { showTocDrawer = false },
                            )
                        }
                    }
                }
            }
        }
        // Software brightness dimming layer when user overrides system brightness in reader settings.
        if (!settings.followSystemBrightness && settings.brightness < 0.99f) {
            val dimAlpha = ((1f - settings.brightness.coerceIn(0.05f, 1f)) * 0.72f).coerceIn(0f, 0.72f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha)),
            )
        }
    }

    // Dialogs
    if (showSwitchDialog) {
        SharedBookSwitchSourceDialog(
            book = book,
            currentChapterTitle = currentTitle,
            graph = graph,
            onDismiss = { showSwitchDialog = false },
            onSwitched = { nextBook, nextChapters ->
                book = nextBook
                chapters = nextChapters
                displayedChapter = null
                scrollChapters = emptyList()
                loading = true
                loadError = false
                chapterIndex = nextBook.durChapterIndex.coerceIn(0, (nextChapters.size - 1).coerceAtLeast(0))
                targetCharPos = 0
                reloadNonce++
                showSwitchDialog = false
            },
        )
    }

    if (showCacheDialog) {
        SharedBookCacheDialog(
            book = book,
            graph = graph,
            onDismiss = { showCacheDialog = false },
        )
    }

    if (showExportDialog) {
        SharedBookExportDialog(
            book = book,
            graph = graph,
            onDismiss = { showExportDialog = false },
        )
    }

    purifyDraftPattern?.let { initialPat ->
        val activeChapterObj = displayedChapter?.let { chapters.getOrNull(it.index) }
        val activeChapterRaw = displayedChapter?.paragraphs?.joinToString("\n")
        ReaderQuickPurifyDialog(
            bookName = book.name,
            initialPattern = initialPat,
            graph = graph,
            book = book,
            chapter = activeChapterObj,
            rawChapterBody = activeChapterRaw,
            onOpenAiSettings = onOpenAiSettings,
            onSave = { rule ->
                graph.books.savePurifyRule(rule)
                graph.books.setPurificationEnabled(true)
                reloadNonce++
            },
            onDismiss = { purifyDraftPattern = null },
        )
    }

    if (showSmartPurifyScan) {
        val activeChapterObj = displayedChapter?.let { chapters.getOrNull(it.index) }
        val activeChapterRaw = displayedChapter?.paragraphs?.joinToString("\n").orEmpty()
        if (activeChapterObj != null && activeChapterRaw.isNotBlank()) {
            ReaderSmartPurifyScanDialog(
                graph = graph,
                book = book,
                chapter = activeChapterObj,
                rawChapterBody = activeChapterRaw,
                onImportRules = { rules ->
                    rules.forEach { graph.books.savePurifyRule(it) }
                    if (rules.isNotEmpty()) {
                        graph.books.setPurificationEnabled(true)
                        reloadNonce++
                    }
                },
                onDismiss = { showSmartPurifyScan = false },
            )
        } else {
            showSmartPurifyScan = false
        }
    }

    smartPurifyAiPrompt?.let { reason ->
        SharedAiRequiredDialog(
            reason = reason,
            featureName = stringResource(Res.string.ai_purify_scan_action),
            onDismiss = { smartPurifyAiPrompt = null },
            onOpenSettings = onOpenAiSettings ?: LocalSharedOpenAiSettings.current,
        )
    }

    if (showExitAddShelfDialog) {
        XmAlertDialog(
            onDismissRequest = { showExitAddShelfDialog = false },
            title = { Text(stringResource(Res.string.book_reader_exit_shelf_title)) },
            text = { Text(stringResource(Res.string.book_reader_exit_shelf_body, book.name)) },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_cancel),
                        onClick = { showExitAddShelfDialog = false },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.book_reader_exit_shelf_leave),
                        onClick = {
                            showExitAddShelfDialog = false
                            onExit()
                        },
                    )
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_reader_exit_shelf_add),
                    primary = true,
                    onClick = {
                        graph.books.addToShelf(
                            book.copy(
                                durChapterIndex = chapterIndex,
                                durChapterPos = targetCharPos,
                                durChapterTitle = currentTitle,
                                totalChapterNum = maxOf(book.totalChapterNum, chapters.size),
                            ),
                        )
                        showExitAddShelfDialog = false
                        onExit()
                    },
                )
            },
        )
    }

    if (showConfirmRemoveLocal) {
        XmAlertDialog(
            onDismissRequest = { showConfirmRemoveLocal = false },
            title = { Text(stringResource(Res.string.book_local_remove_title, book.name)) },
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
                        graph.books.removeFromShelf(book.bookUrl)
                        onExit()
                    },
                )
            },
        )
    }
}

/**
 * Exact [TextMeasurer]-paginated reading stage with:
 * - Seamless cross-chapter [HorizontalPager] sentinel pages (zero-flash turns);
 * - Cover / Slide / Fade / None turn transitions;
 * - Desktop menu-synced edge arrows (`<` / `>`), mouse-wheel/trackpad turns, and non-conflicting drag selection;
 * - Reflow paragraph anchor preservation + 1.2s soft focus highlight wash;
 * - Two-page paper spread with static center binding gutter.
 */
@Composable
private fun PagedReaderStage(
    chapter: LoadedChapterContent,
    prevChapter: LoadedChapterContent?,
    nextChapter: LoadedChapterContent?,
    hasPrevChapter: Boolean,
    hasNextChapter: Boolean,
    prevChapterFallbackTitle: String?,
    nextChapterFallbackTitle: String?,
    totalChapters: Int,
    initialCharPos: Int,
    startAtLastPage: Boolean,
    settings: ReaderSettings,
    paperFg: Color,
    paperBg: Color,
    isDarkPaper: Boolean,
    overlayBg: Color,
    overlayFg: Color,
    overlaySub: Color,
    overlayBorder: Color,
    topSafePadding: Dp,
    isDesktopMode: Boolean,
    readerMenuVisible: Boolean,
    chromeBlockingEdges: Boolean,
    activeNarrationParagraph: Int?,
    narrationAccent: Color,
    followSpeaking: Boolean,
    returnToSpeakingNonce: Int,
    animate: Boolean,
    onBindPageTurn: ((Int) -> Unit) -> Unit,
    onTapCenter: () -> Unit,
    onPageSettled: (firstPara: Int, charOff: Int, pageIndicator: String, progressPct: String, speakingOnPage: Boolean) -> Unit,
    onSpeakingPositionChanged: (Boolean) -> Unit,
    onUserManualTurn: () -> Unit,
    onCrossPrevChapter: () -> Unit,
    onCrossNextChapter: () -> Unit,
) {
    val windowSpec = LocalWindowSpec.current
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()

    val baseBodyStyle = MaterialTheme.typography.bodyLarge
    val baseTitleStyle = MaterialTheme.typography.titleLarge

    val bodyStyle = remember(
        baseBodyStyle,
        settings.fontSizeSp,
        settings.lineHeightMultiplier,
        settings.fontWeight,
        settings.letterSpacingEm,
        settings.justifyText,
        paperFg,
    ) {
        baseBodyStyle.copy(
            fontSize = settings.fontSizeSp.sp,
            lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
            fontWeight = settings.fontWeight.toComposeWeight(),
            letterSpacing = settings.letterSpacingEm.em,
            textAlign = if (settings.justifyText) TextAlign.Justify else TextAlign.Start,
            color = paperFg,
        )
    }

    val titleStyle = remember(
        baseTitleStyle,
        settings.fontSizeSp,
        settings.titleSizeOffsetSp,
        settings.titleCenter,
        paperFg,
    ) {
        val sz = settings.fontSizeSp + settings.titleSizeOffsetSp
        baseTitleStyle.copy(
            fontSize = sz.sp,
            lineHeight = (sz * 1.32f).sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = if (settings.titleCenter) TextAlign.Center else TextAlign.Start,
            color = paperFg,
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useTwoPage = when (settings.twoPageMode) {
            ReaderTwoPageMode.Auto -> maxWidth >= 960.dp && windowSpec.isTwoPageReaderEligible
            ReaderTwoPageMode.Single -> false
            ReaderTwoPageMode.Always -> maxWidth >= 760.dp
        }
        val hPad = settings.horizontalPaddingDp.coerceIn(12f, 48f).dp
        val topPad = settings.topPaddingDp.coerceIn(4f, 48f).dp
        val bottomPad = settings.bottomPaddingDp.coerceIn(4f, 48f).dp
        val headerH = if (settings.showHeaderInfo) 32.dp else 6.dp
        val footerH = if (settings.showFooterInfo) 32.dp else 6.dp
        val gutterW = if (useTwoPage) 36.dp else 0.dp
        val stageMaxW = if (useTwoPage) 1280.dp else 720.dp
        val effectiveW = minOf(maxWidth, stageMaxW)

        val colWidthPx = with(density) {
            val inner = effectiveW - hPad * 2 - gutterW
            (if (useTwoPage) inner / 2f else inner).toPx().roundToInt().coerceAtLeast(180)
        }
        val colHeightPx = with(density) {
            (maxHeight - topSafePadding - headerH - footerH - topPad - bottomPad)
                .toPx().roundToInt().coerceAtLeast(180)
        }
        val paraGapPx = with(density) { settings.paragraphSpacingDp.dp.toPx() }
        val titleBottomGapPx = with(density) { (settings.paragraphSpacingDp + 10f).dp.toPx() }

        var anchorCharOffset by remember(chapter.index, chapter.body) {
            mutableIntStateOf(if (startAtLastPage) -1 else initialCharPos)
        }
        var anchorFromLastPage by remember(chapter.index, chapter.body) {
            mutableStateOf(startAtLastPage)
        }

        val geometryKey = remember(
            colWidthPx,
            colHeightPx,
            useTwoPage,
            settings.fontSizeSp,
            settings.lineHeightMultiplier,
            settings.paragraphSpacingDp,
            settings.paragraphIndent,
            settings.letterSpacingEm,
            settings.fontWeight,
            settings.justifyText,
            settings.titleCenter,
        ) {
            listOf(
                colWidthPx,
                colHeightPx,
                useTwoPage,
                settings.fontSizeSp,
                settings.lineHeightMultiplier,
                settings.paragraphSpacingDp,
                settings.paragraphIndent,
                settings.letterSpacingEm,
                settings.fontWeight,
                settings.justifyText,
                settings.titleCenter,
            )
        }

        // Exact TextMeasurer pagination for current chapter + adjacent chapters
        val pages = remember(chapter.index, chapter.title, chapter.paragraphs, geometryKey) {
            paginateChapterExact(
                measurer = measurer,
                chapterTitle = chapter.title,
                paragraphs = chapter.paragraphs,
                titleStyle = titleStyle,
                bodyStyle = bodyStyle,
                widthPx = colWidthPx,
                heightPx = colHeightPx,
                paragraphGapPx = paraGapPx,
                titleBottomGapPx = titleBottomGapPx,
                paragraphIndent = settings.paragraphIndent,
            )
        }
        val prevPages = remember(prevChapter?.index, prevChapter?.body, geometryKey) {
            if (prevChapter != null) {
                paginateChapterExact(
                    measurer = measurer,
                    chapterTitle = prevChapter.title,
                    paragraphs = prevChapter.paragraphs,
                    titleStyle = titleStyle,
                    bodyStyle = bodyStyle,
                    widthPx = colWidthPx,
                    heightPx = colHeightPx,
                    paragraphGapPx = paraGapPx,
                    titleBottomGapPx = titleBottomGapPx,
                    paragraphIndent = settings.paragraphIndent,
                )
            } else emptyList()
        }
        val nextPages = remember(nextChapter?.index, nextChapter?.body, geometryKey) {
            if (nextChapter != null) {
                paginateChapterExact(
                    measurer = measurer,
                    chapterTitle = nextChapter.title,
                    paragraphs = nextChapter.paragraphs,
                    titleStyle = titleStyle,
                    bodyStyle = bodyStyle,
                    widthPx = colWidthPx,
                    heightPx = colHeightPx,
                    paragraphGapPx = paraGapPx,
                    titleBottomGapPx = titleBottomGapPx,
                    paragraphIndent = settings.paragraphIndent,
                )
            } else emptyList()
        }

        val spreads = remember(pages, useTwoPage) { buildReaderSpreads(pages, useTwoPage) }
        val prevLastSpread = remember(prevPages, useTwoPage) { buildReaderSpreads(prevPages, useTwoPage).lastOrNull() }
        val nextFirstSpread = remember(nextPages, useTwoPage) { buildReaderSpreads(nextPages, useTwoPage).firstOrNull() }

        // Soft 1.2s focus highlight wash on the anchored paragraph after typography/window reflow
        var lastGeoKey by remember(chapter.index, chapter.body) { mutableStateOf<Any?>(null) }
        var focusParaIndex by remember(chapter.index, chapter.body) { mutableIntStateOf(-1) }
        val focusAlpha = remember(chapter.index, chapter.body) { Animatable(0f) }

        LaunchedEffect(geometryKey) {
            val prev = lastGeoKey
            lastGeoKey = geometryKey
            if (prev != null && prev != geometryKey && !anchorFromLastPage && anchorCharOffset > 0) {
                val targetIdx = findSpreadIndexForCharOffset(pages, anchorCharOffset, useTwoPage)
                focusParaIndex = spreads.getOrNull(targetIdx)?.left?.firstParagraphIndex ?: -1
                if (focusParaIndex >= 0) {
                    if (animate) {
                        focusAlpha.snapTo(1f)
                        delay(420L)
                        focusAlpha.animateTo(0f, tween(780, easing = EaseOutCubic))
                    } else {
                        focusAlpha.snapTo(0.8f)
                        delay(850L)
                        focusAlpha.snapTo(0f)
                    }
                    focusParaIndex = -1
                }
            }
        }

        val prevOffset = if (hasPrevChapter) 1 else 0
        val totalPagerPages = spreads.size + prevOffset + (if (hasNextChapter) 1 else 0)
        val initialSpread = when {
            anchorFromLastPage -> spreads.lastIndex.coerceAtLeast(0)
            followSpeaking && activeNarrationParagraph != null ->
                findSpreadIndexForParagraph(pages, activeNarrationParagraph, useTwoPage)
            else -> findSpreadIndexForCharOffset(pages, anchorCharOffset, useTwoPage)
        }

        var lastWheelTurnMs by remember { mutableLongStateOf(0L) }

        key(chapter.index, chapter.body, geometryKey, prevOffset, hasNextChapter) {
            val initialPagerIndex = (initialSpread + prevOffset).coerceIn(0, (totalPagerPages - 1).coerceAtLeast(0))
            val pagerState = rememberPagerState(
                initialPage = initialPagerIndex,
                pageCount = { totalPagerPages.coerceAtLeast(1) },
            )
            var turnJob by remember { mutableStateOf<Job?>(null) }
            var targetPagerPage by remember { mutableIntStateOf(initialPagerIndex) }

            fun animateToPagerPage(dest: Int) {
                val clamped = dest.coerceIn(0, (totalPagerPages - 1).coerceAtLeast(0))
                targetPagerPage = clamped
                turnJob?.cancel()
                turnJob = scope.launch {
                    if (!animate || settings.pageAnim == PageAnimMode.None) {
                        pagerState.scrollToPage(clamped)
                    } else {
                        pagerState.animateScrollToPage(
                            page = clamped,
                            animationSpec = tween(durationMillis = 200, easing = EaseOutCubic),
                        )
                    }
                }
            }

            fun turnBy(delta: Int, manual: Boolean = true) {
                if (delta == 0) return
                if (manual) onUserManualTurn()
                val base = if (turnJob?.isActive == true) targetPagerPage else pagerState.currentPage
                val dest = base + if (delta > 0) 1 else -1
                if (dest in 0 until totalPagerPages) {
                    animateToPagerPage(dest)
                } else if (delta < 0 && hasPrevChapter) {
                    onCrossPrevChapter()
                } else if (delta > 0 && hasNextChapter) {
                    onCrossNextChapter()
                }
            }

            LaunchedEffect(pagerState, totalPagerPages) {
                onBindPageTurn { delta -> turnBy(delta, manual = true) }
            }

            // Narration can advance to another paragraph without changing pages. Keep the
            // detached read-aloud capsule in sync with the live highlighted paragraph.
            LaunchedEffect(pagerState.settledPage, activeNarrationParagraph, spreads.size, prevOffset) {
                val p = pagerState.settledPage
                val realIdx = (p - prevOffset).coerceIn(0, (spreads.size - 1).coerceAtLeast(0))
                val spread = spreads.getOrNull(realIdx)
                val speakingOnPage = activeNarrationParagraph == null || spread == null ||
                    spread.left.paragraphs.any { it.paragraphIndex == activeNarrationParagraph } ||
                    (spread.right?.paragraphs?.any { it.paragraphIndex == activeNarrationParagraph } == true)
                onSpeakingPositionChanged(speakingOnPage)
            }

            // Explicit return to speaking page
            LaunchedEffect(returnToSpeakingNonce) {
                if (returnToSpeakingNonce > 0 && activeNarrationParagraph != null) {
                    val spIdx = findSpreadIndexForParagraph(pages, activeNarrationParagraph, useTwoPage)
                    animateToPagerPage(spIdx + prevOffset)
                }
            }

            // Auto-follow speaking paragraph
            LaunchedEffect(activeNarrationParagraph, followSpeaking) {
                if (followSpeaking && activeNarrationParagraph != null && !pagerState.isScrollInProgress) {
                    val spIdx = findSpreadIndexForParagraph(pages, activeNarrationParagraph, useTwoPage)
                    val dest = spIdx + prevOffset
                    if (pagerState.currentPage != dest) {
                        animateToPagerPage(dest)
                    }
                }
            }

            // Settle handler: cross chapter sentinels seamlessly or record exact reading position
            LaunchedEffect(pagerState.settledPage, hasPrevChapter, hasNextChapter, spreads.size) {
                val p = pagerState.settledPage
                targetPagerPage = p
                when {
                    hasPrevChapter && p == 0 -> onCrossPrevChapter()
                    hasNextChapter && p == prevOffset + spreads.size -> onCrossNextChapter()
                    else -> {
                        val realIdx = (p - prevOffset).coerceIn(0, (spreads.size - 1).coerceAtLeast(0))
                        val spread = spreads.getOrNull(realIdx) ?: return@LaunchedEffect
                        anchorFromLastPage = false
                        anchorCharOffset = spread.startCharOffset
                        val leftNum = spread.left.pageIndex + 1
                        val rightNum = spread.right?.pageIndex?.plus(1)
                        val indicator = if (rightNum != null) "$leftNum-$rightNum/${pages.size}" else "$leftNum/${pages.size}"
                        val pct = formatBookReadingProgress(chapter.index, spread.left.pageIndex, pages.size, totalChapters)
                        val spOnPage = activeNarrationParagraph == null ||
                            spread.left.paragraphs.any { it.paragraphIndex == activeNarrationParagraph } ||
                            (spread.right?.paragraphs?.any { it.paragraphIndex == activeNarrationParagraph } == true)
                        onPageSettled(spread.firstParagraphIndex, spread.startCharOffset, indicator, pct, spOnPage)
                    }
                }
            }

            val currentRealIdx = (pagerState.currentPage - prevOffset).coerceIn(0, (spreads.size - 1).coerceAtLeast(0))
            val currentSpread = spreads.getOrNull(currentRealIdx)
            val footerLeftIdx = currentSpread?.left?.pageIndex ?: 0
            val footerRightIdx = currentSpread?.right?.pageIndex
            val livePageText = if (pages.isNotEmpty()) {
                if (footerRightIdx != null) "${footerLeftIdx + 1}-${footerRightIdx + 1}/${pages.size}"
                else stringResource(Res.string.book_reader_page_indicator, footerLeftIdx + 1, pages.size)
            } else ""
            val livePctText = formatBookReadingProgress(chapter.index, footerLeftIdx, pages.size, totalChapters)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topSafePadding)
                    // Mouse wheel & trackpad turns + edge hover detection (100% commonMain PointerInput)
                    .pointerInput(isDesktopMode, pagerState, totalPagerPages) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                when (event.type) {
                                    PointerEventType.Scroll -> {
                                        val delta = event.changes.firstOrNull()?.scrollDelta ?: continue
                                        val primary = if (abs(delta.x) > abs(delta.y)) delta.x else delta.y
                                        if (abs(primary) >= 0.35f) {
                                            val now = currentTimeMillis()
                                            if (now - lastWheelTurnMs >= 230L) {
                                                lastWheelTurnMs = now
                                                turnBy(if (primary > 0f) +1 else -1, manual = true)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Lightweight tap detection that NEVER steals drag-to-select gestures:
                    // - When menus/panels are open, tapping anywhere dismisses chrome first;
                    // - Otherwise left 30% turns prev, right 30% turns next, middle 40% toggles menus (desktop & compact).
                    .pointerInput(chromeBlockingEdges, pagerState) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.pressed && !it.previousPressed }
                                ?: return@awaitEachGesture
                            val startPos = down.position
                            var moved = false
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Final)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if ((ch.position - startPos).getDistance() > slop) moved = true
                                if (!ch.pressed) {
                                    if (!moved && !ch.isConsumed) {
                                        if (chromeBlockingEdges) {
                                            onTapCenter()
                                        } else {
                                            val relX = startPos.x / size.width.coerceAtLeast(1)
                                            when {
                                                relX < 0.30f -> turnBy(-1, manual = true)
                                                relX > 0.70f -> turnBy(+1, manual = true)
                                                else -> onTapCenter()
                                            }
                                        }
                                    }
                                    break
                                }
                            }
                        }
                    },
            ) {
                if (settings.showHeaderInfo) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerH)
                            .padding(horizontal = hPad),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = paperFg.copy(alpha = 0.50f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = stageMaxW),
                        )
                    }
                } else {
                    Spacer(Modifier.height(headerH))
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        beyondViewportPageCount = 1,
                    ) { pageIdx ->
                        // relOffset: -1 = prev page (left of viewport), 0 = active page, +1 = next page (right of viewport)
                        val relOffset = (pageIdx - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                        val pageZIndex = when {
                            !animate || settings.pageAnim == PageAnimMode.None || settings.pageAnim == PageAnimMode.Slide -> 0f
                            settings.pageAnim == PageAnimMode.Cover -> if (relOffset <= 0f) 2f else 1f
                            settings.pageAnim == PageAnimMode.Fade -> 1f - abs(relOffset).coerceIn(0f, 1f)
                            else -> 0f
                        }
                        val transitionMod = when {
                            !animate || settings.pageAnim == PageAnimMode.None || settings.pageAnim == PageAnimMode.Slide -> Modifier
                            settings.pageAnim == PageAnimMode.Fade -> Modifier.graphicsLayer {
                                if (abs(relOffset) >= 1f) {
                                    alpha = 0f
                                    translationX = 0f
                                } else {
                                    translationX = -size.width * relOffset
                                    alpha = (1f - abs(relOffset)).coerceIn(0f, 1f)
                                }
                            }
                            settings.pageAnim == PageAnimMode.Cover -> Modifier.graphicsLayer {
                                when {
                                    relOffset <= -1f || relOffset >= 1f -> {
                                        alpha = 0f
                                        translationX = 0f
                                        shadowElevation = 0f
                                    }
                                    relOffset <= 0f -> {
                                        // Top sheet sliding out left (or incoming prev sheet sliding in from left)
                                        alpha = 1f
                                        translationX = 0f
                                        shadowElevation = if (relOffset < -0.001f) 18f else 0f
                                    }
                                    else -> {
                                        // Underlying next sheet held stationary beneath the opaque top sheet
                                        translationX = -size.width * relOffset
                                        alpha = (0.94f + 0.06f * (1f - relOffset)).coerceIn(0.94f, 1f)
                                        shadowElevation = 0f
                                    }
                                }
                            }
                            else -> Modifier
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(pageZIndex)
                                .then(transitionMod)
                                .background(paperBg)
                                .clipToBounds(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            when {
                                hasPrevChapter && pageIdx == 0 -> {
                                    if (prevLastSpread != null && prevChapter != null) {
                                        ReaderSpreadView(
                                            spread = prevLastSpread,
                                            chapterTitle = prevChapter.title,
                                            useTwoPage = useTwoPage,
                                            stageMaxW = stageMaxW,
                                            hPad = hPad,
                                            topPad = topPad,
                                            bottomPad = bottomPad,
                                            settings = settings,
                                            titleStyle = titleStyle,
                                            bodyStyle = bodyStyle,
                                            paperFg = paperFg,
                                            isDarkPaper = isDarkPaper,
                                            activeNarrationParagraph = null,
                                            narrationAccent = narrationAccent,
                                            focusParaIndex = -1,
                                            focusAlpha = 0f,
                                        )
                                    } else {
                                        ChapterTransitionPlaceholder(
                                            title = prevChapterFallbackTitle.orEmpty(),
                                            paperFg = paperFg,
                                            mutedFg = overlaySub,
                                        )
                                    }
                                }
                                hasNextChapter && pageIdx == prevOffset + spreads.size -> {
                                    if (nextFirstSpread != null && nextChapter != null) {
                                        ReaderSpreadView(
                                            spread = nextFirstSpread,
                                            chapterTitle = nextChapter.title,
                                            useTwoPage = useTwoPage,
                                            stageMaxW = stageMaxW,
                                            hPad = hPad,
                                            topPad = topPad,
                                            bottomPad = bottomPad,
                                            settings = settings,
                                            titleStyle = titleStyle,
                                            bodyStyle = bodyStyle,
                                            paperFg = paperFg,
                                            isDarkPaper = isDarkPaper,
                                            activeNarrationParagraph = null,
                                            narrationAccent = narrationAccent,
                                            focusParaIndex = -1,
                                            focusAlpha = 0f,
                                        )
                                    } else {
                                        ChapterTransitionPlaceholder(
                                            title = nextChapterFallbackTitle.orEmpty(),
                                            paperFg = paperFg,
                                            mutedFg = overlaySub,
                                        )
                                    }
                                }
                                else -> {
                                    val spread = spreads.getOrNull(pageIdx - prevOffset)
                                    if (spread != null) {
                                        ReaderSpreadView(
                                            spread = spread,
                                            chapterTitle = chapter.title,
                                            useTwoPage = useTwoPage,
                                            stageMaxW = stageMaxW,
                                            hPad = hPad,
                                            topPad = topPad,
                                            bottomPad = bottomPad,
                                            settings = settings,
                                            titleStyle = titleStyle,
                                            bodyStyle = bodyStyle,
                                            paperFg = paperFg,
                                            isDarkPaper = isDarkPaper,
                                            activeNarrationParagraph = activeNarrationParagraph,
                                            narrationAccent = narrationAccent,
                                            focusParaIndex = focusParaIndex,
                                            focusAlpha = focusAlpha.value,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Desktop symmetric left/right page-turn arrows (< / >) while the reader menu is visible
                    if (isDesktopMode && readerMenuVisible) {
                        val canGoPrev = pagerState.currentPage > 0 || hasPrevChapter
                        val canGoNext = pagerState.currentPage < totalPagerPages - 1 || hasNextChapter
                        androidx.compose.animation.AnimatedVisibility(
                            visible = readerMenuVisible,
                            enter = fadeIn(tween(140)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp),
                        ) {
                            ReaderEdgeArrowButton(
                                isNext = false,
                                enabled = canGoPrev,
                                overlayBg = overlayBg,
                                overlayFg = overlayFg,
                                overlayBorder = overlayBorder,
                                isDark = isDarkPaper,
                                onClick = { turnBy(-1, manual = true) },
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = readerMenuVisible,
                            enter = fadeIn(tween(140)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp),
                        ) {
                            ReaderEdgeArrowButton(
                                isNext = true,
                                enabled = canGoNext,
                                overlayBg = overlayBg,
                                overlayFg = overlayFg,
                                overlayBorder = overlayBorder,
                                isDark = isDarkPaper,
                                onClick = { turnBy(+1, manual = true) },
                            )
                        }
                    }
                }

                if (settings.showFooterInfo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(footerH)
                            .padding(horizontal = hPad),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (totalChapters > 0) "${chapter.index + 1}/$totalChapters" else "", // ui-text: data
                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                            color = paperFg.copy(alpha = 0.50f),
                        )
                        Spacer(Modifier.weight(1f))
                        val rightFooter = buildString {
                            if (livePageText.isNotBlank()) append(livePageText)
                            if (livePctText.isNotBlank()) {
                                if (isNotEmpty()) append(" · ") // ui-text: data
                                append(livePctText)
                            }
                        }
                        Text(
                            text = rightFooter,
                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                            color = paperFg.copy(alpha = 0.50f),
                        )
                    }
                } else {
                    Spacer(Modifier.height(footerH))
                }
            }
        }
    }
}

@Composable
private fun ReaderSpreadView(
    spread: ReaderSpread,
    chapterTitle: String,
    useTwoPage: Boolean,
    stageMaxW: Dp,
    hPad: Dp,
    topPad: Dp,
    bottomPad: Dp,
    settings: ReaderSettings,
    titleStyle: TextStyle,
    bodyStyle: TextStyle,
    paperFg: Color,
    isDarkPaper: Boolean,
    activeNarrationParagraph: Int?,
    narrationAccent: Color,
    focusParaIndex: Int,
    focusAlpha: Float,
) {
    if (useTwoPage) {
        Row(
            modifier = Modifier
                .widthIn(max = stageMaxW)
                .fillMaxSize()
                .padding(start = hPad, end = hPad, top = topPad, bottom = bottomPad),
            verticalAlignment = Alignment.Top,
        ) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                ReaderPageColumn(
                    page = spread.left,
                    chapterTitle = chapterTitle,
                    settings = settings,
                    titleStyle = titleStyle,
                    bodyStyle = bodyStyle,
                    activeNarrationParagraph = activeNarrationParagraph,
                    narrationAccent = narrationAccent,
                    focusParaIndex = focusParaIndex,
                    focusAlpha = focusAlpha,
                )
            }
            // Subtle static center binding spine shadow (zero real-time blur)
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 9.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                (if (isDarkPaper) Color.Black else paperFg).copy(alpha = if (isDarkPaper) 0.22f else 0.055f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (spread.right != null) {
                    ReaderPageColumn(
                        page = spread.right,
                        chapterTitle = chapterTitle,
                        settings = settings,
                        titleStyle = titleStyle,
                        bodyStyle = bodyStyle,
                        activeNarrationParagraph = activeNarrationParagraph,
                        narrationAccent = narrationAccent,
                        focusParaIndex = focusParaIndex,
                        focusAlpha = focusAlpha,
                    )
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .widthIn(max = stageMaxW)
                .fillMaxSize()
                .padding(start = hPad, end = hPad, top = topPad, bottom = bottomPad),
        ) {
            ReaderPageColumn(
                page = spread.left,
                chapterTitle = chapterTitle,
                settings = settings,
                titleStyle = titleStyle,
                bodyStyle = bodyStyle,
                activeNarrationParagraph = activeNarrationParagraph,
                narrationAccent = narrationAccent,
                focusParaIndex = focusParaIndex,
                focusAlpha = focusAlpha,
            )
        }
    }
}

@Composable
private fun ReaderPageColumn(
    page: ReaderTextPage,
    chapterTitle: String,
    settings: ReaderSettings,
    titleStyle: TextStyle,
    bodyStyle: TextStyle,
    activeNarrationParagraph: Int?,
    narrationAccent: Color,
    focusParaIndex: Int,
    focusAlpha: Float,
) {
    val indent = "\u3000".repeat(settings.paragraphIndent.coerceIn(0, 4))
    SelectionContainer {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp),
        ) {
            if (page.showChapterTitle && chapterTitle.isNotBlank()) {
                val titleSpeaking = activeNarrationParagraph == -1
                Text(
                    text = chapterTitle,
                    style = if (titleSpeaking) titleStyle.copy(color = narrationAccent) else titleStyle,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                )
            }
            page.paragraphs.forEach { item ->
                val isSpeaking = activeNarrationParagraph == item.paragraphIndex
                val isFocused = focusAlpha > 0.01f && focusParaIndex == item.paragraphIndex
                val bg = if (isFocused) narrationAccent.copy(alpha = 0.14f * focusAlpha) else Color.Transparent
                Text(
                    text = if (item.isParagraphStart) indent + item.text else item.text,
                    style = if (isSpeaking) bodyStyle.copy(color = narrationAccent) else bodyStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(bg),
                )
            }
        }
    }
}

@Composable
private fun ReaderChapterLoadingView(
    title: String,
    paperFg: Color,
    mutedFg: Color,
    onTap: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (onTap != null) {
                    Modifier.pointerInput(Unit) { detectTapGestures { onTap() } }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = paperFg,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = mutedFg,
            )
            Text(
                text = stringResource(Res.string.book_reader_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = mutedFg,
            )
        }
    }
}

@Composable
private fun ChapterTransitionPlaceholder(
    title: String,
    paperFg: Color,
    mutedFg: Color,
) {
    ReaderChapterLoadingView(
        title = title,
        paperFg = paperFg,
        mutedFg = mutedFg,
    )
}

/**
 * Seamless continuous vertical scroll reader stage:
 * - Auto-appends next readable chapter as the reader approaches chapter end;
 * - Tracks exact chapter boundary & `durChapterPos`;
 * - Supports keyboard Space/PageDown/PageUp smooth viewport scrolling.
 */
@Composable
private fun ScrollReaderStage(
    book: Book,
    chapters: List<BookChapter>,
    streamChapters: List<LoadedChapterContent>,
    currentChapterIndex: Int,
    initialCharPos: Int,
    settings: ReaderSettings,
    paperFg: Color,
    paperBg: Color,
    topSafePadding: Dp,
    activeNarrationChapterIndex: Int?,
    activeNarrationParagraph: Int?,
    narrationAccent: Color,
    loadingNext: Boolean,
    loadingPrev: Boolean,
    hasPrevChapter: Boolean,
    hasNextChapter: Boolean,
    onBindPageTurn: ((Int) -> Unit) -> Unit,
    onTapCenter: () -> Unit,
    onPositionChanged: (chapterIndex: Int, paraIndex: Int, charOffset: Int, chapterTitle: String) -> Unit,
    onRequestAppendNext: () -> Unit,
    onRequestPrependPrev: () -> Unit,
    onSpeakingVisibleChanged: (Boolean) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Flatten chapters into renderable items for O(1) index & progress tracking
    data class ScrollItem(
        val chapterIndex: Int,
        val chapterTitle: String,
        val paraIndex: Int, // -1 for chapter title
        val text: String,
        val charOffset: Int,
    )

    val flatItems = remember(streamChapters) {
        buildList {
            streamChapters.forEach { ch ->
                add(ScrollItem(ch.index, ch.title, -1, ch.title, 0))
                ch.paragraphs.forEachIndexed { idx, para ->
                    add(ScrollItem(ch.index, ch.title, idx, para, ch.paraOffsets.getOrElse(idx) { 0 }))
                }
            }
        }
    }

    // Restore exact character offset on initial chapter open
    val firstChapterKey = streamChapters.firstOrNull()?.index ?: -1
    var restoredInitial by remember(book.bookUrl, firstChapterKey) { mutableStateOf(false) }
    LaunchedEffect(flatItems.size, firstChapterKey) {
        if (!restoredInitial && flatItems.isNotEmpty() && initialCharPos > 0) {
            val idx = flatItems.indexOfLast { it.chapterIndex == currentChapterIndex && it.charOffset <= initialCharPos }
            if (idx > 0) {
                listState.scrollToItem(idx)
            }
            restoredInitial = true
        }
    }

    // Track visible item -> update chapterIndex / durChapterPos & trigger seamless next-chapter append
    val nearEnd by remember(flatItems.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            flatItems.isNotEmpty() && lastVisible >= flatItems.lastIndex - 3
        }
    }
    LaunchedEffect(nearEnd, hasNextChapter, loadingNext) {
        if (nearEnd && hasNextChapter && !loadingNext) {
            onRequestAppendNext()
        }
    }

    LaunchedEffect(listState.firstVisibleItemIndex, flatItems) {
        val item = flatItems.getOrNull(listState.firstVisibleItemIndex) ?: return@LaunchedEffect
        delay(180L)
        onPositionChanged(item.chapterIndex, item.paraIndex.coerceAtLeast(0), item.charOffset, item.chapterTitle)
    }

    LaunchedEffect(listState.firstVisibleItemIndex, activeNarrationChapterIndex, activeNarrationParagraph, flatItems) {
        if (activeNarrationChapterIndex == null || activeNarrationParagraph == null) {
            onSpeakingVisibleChanged(true)
        } else {
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }.toSet()
            val targetIdx = flatItems.indexOfFirst {
                it.chapterIndex == activeNarrationChapterIndex && it.paraIndex == activeNarrationParagraph
            }
            onSpeakingVisibleChanged(targetIdx < 0 || targetIdx in visibleIndices)
        }
    }

    val hPad = settings.horizontalPaddingDp.coerceIn(12f, 48f).dp
    val indent = "\u3000".repeat(settings.paragraphIndent.coerceIn(0, 4))

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportScrollPx = with(density) { (maxHeight * 0.82f).toPx() }
        LaunchedEffect(listState, viewportScrollPx) {
            onBindPageTurn { delta ->
                scope.launch {
                    listState.animateScrollBy(if (delta > 0) viewportScrollPx else -viewportScrollPx)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topSafePadding)
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.pressed && !it.previousPressed }
                            ?: return@awaitEachGesture
                        val startPos = down.position
                        var moved = false
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Final)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if ((ch.position - startPos).getDistance() > slop) moved = true
                            if (!ch.pressed) {
                                if (!moved && !ch.isConsumed) onTapCenter()
                                break
                            }
                        }
                    }
                },
        ) {
            if (settings.showHeaderInfo) {
                val activeTitle = flatItems.getOrNull(listState.firstVisibleItemIndex)?.chapterTitle
                    ?: chapters.getOrNull(currentChapterIndex)?.title.orEmpty()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .padding(horizontal = hPad),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = paperFg.copy(alpha = 0.50f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                val extraSide = ((maxWidth - 720.dp) / 2).coerceAtLeast(0.dp)
                SelectionContainer {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = hPad + extraSide,
                            end = hPad + extraSide,
                            top = settings.topPaddingDp.dp,
                            bottom = settings.bottomPaddingDp.dp + 40.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .xmVerticalScrollbar(listState),
                    ) {
                        if (hasPrevChapter) {
                            item(key = "load_prev_chapter") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FilledTonalButton(
                                        onClick = onRequestPrependPrev,
                                        enabled = !loadingPrev,
                                    ) {
                                        if (loadingPrev) {
                                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(stringResource(Res.string.book_reader_scroll_load_prev))
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            items = flatItems,
                            key = { _, item -> "${item.chapterIndex}:${item.paraIndex}" },
                        ) { idx, item ->
                            if (item.paraIndex == -1) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = if (idx > 0) 28.dp else 0.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (idx > 0) {
                                        HorizontalDivider(color = paperFg.copy(alpha = 0.12f))
                                    }
                                    val titleHighlighted = activeNarrationChapterIndex == item.chapterIndex &&
                                        activeNarrationParagraph == -1
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = (settings.fontSizeSp + settings.titleSizeOffsetSp).sp,
                                            lineHeight = ((settings.fontSizeSp + settings.titleSizeOffsetSp) * 1.35f).sp,
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (titleHighlighted) narrationAccent else paperFg,
                                        textAlign = if (settings.titleCenter) TextAlign.Center else TextAlign.Start,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else {
                                val highlighted = activeNarrationChapterIndex == item.chapterIndex &&
                                    activeNarrationParagraph == item.paraIndex
                                Text(
                                    text = indent + item.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = settings.fontSizeSp.sp,
                                        lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                                        fontWeight = settings.fontWeight.toComposeWeight(),
                                        letterSpacing = settings.letterSpacingEm.em,
                                    ),
                                    textAlign = if (settings.justifyText) TextAlign.Justify else TextAlign.Start,
                                    color = if (highlighted) narrationAccent else paperFg,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        item(key = "stream_footer") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (loadingNext) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = stringResource(Res.string.book_reader_scroll_loading_next),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = paperFg.copy(alpha = 0.62f),
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        FilledTonalButton(
                                            onClick = onRequestPrependPrev,
                                            enabled = hasPrevChapter && !loadingPrev,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(stringResource(Res.string.book_reader_prev_chapter))
                                        }
                                        Button(
                                            onClick = onRequestAppendNext,
                                            enabled = hasNextChapter && !loadingNext,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(stringResource(Res.string.book_reader_next_chapter))
                                        }
                                    }
                                    if (!hasNextChapter) {
                                        Text(
                                            text = stringResource(Res.string.book_reader_scroll_end),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = paperFg.copy(alpha = 0.50f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (settings.showFooterInfo) {
                val activeCh = flatItems.getOrNull(listState.firstVisibleItemIndex)?.chapterIndex ?: currentChapterIndex
                val pct = formatBookReadingProgress(activeCh, 0, 1, chapters.size)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(paperBg.copy(alpha = 0.92f))
                        .padding(horizontal = hPad),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (chapters.isNotEmpty()) "${activeCh + 1}/${chapters.size}" else "", // ui-text: data
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = paperFg.copy(alpha = 0.50f),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = pct,
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = paperFg.copy(alpha = 0.50f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderEdgeArrowButton(
    isNext: Boolean,
    enabled: Boolean = true,
    overlayBg: Color,
    overlayFg: Color,
    overlayBorder: Color,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = overlayBg.copy(alpha = if (enabled) 0.88f else 0.42f),
        contentColor = overlayFg.copy(alpha = if (enabled) 1f else 0.34f),
        border = BorderStroke(0.5.dp, overlayBorder.copy(alpha = if (enabled) 1f else 0.4f)),
        modifier = Modifier
            .size(44.dp)
            .xmShadow(XmShadowLevel.Floating, CircleShape, darkOverride = isDark)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .sharedPressable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = SharedIcons.Outlined.ChevronRight,
                contentDescription = stringResource(
                    if (isNext) Res.string.book_reader_next_page else Res.string.book_reader_prev_page,
                ),
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { scaleX = if (isNext) 1f else -1f },
            )
        }
    }
}

@Composable
private fun ReaderSelectionFloatingBar(
    rect: Rect,
    overlayBg: Color,
    overlayFg: Color,
    overlayBorder: Color,
    isDarkPaper: Boolean,
    onCopy: () -> Unit,
    onPurify: () -> Unit,
    onBookmark: () -> Unit,
) {
    val density = LocalDensity.current
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val gapPx = with(density) { 10.dp.toPx() }
        val padPx = with(density) { 12.dp.toPx() }
        val w = barSize.width.toFloat().coerceAtLeast(with(density) { 180.dp.toPx() })
        val h = barSize.height.toFloat().coerceAtLeast(with(density) { 40.dp.toPx() })
        val preferredY = rect.top - h - gapPx
        val y = (if (preferredY >= padPx) preferredY else rect.bottom + gapPx).coerceIn(padPx, (screenH - h - padPx).coerceAtLeast(padPx))
        val x = ((rect.left + rect.right) * 0.5f - w * 0.5f).coerceIn(padPx, (screenW - w - padPx).coerceAtLeast(padPx))

        val pillShape = CircleShape
        Surface(
            shape = pillShape,
            color = overlayBg,
            contentColor = overlayFg,
            border = BorderStroke(0.5.dp, overlayBorder),
            modifier = Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .onSizeChanged { barSize = it }
                .xmShadow(XmShadowLevel.Floating, pillShape, darkOverride = isDarkPaper),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCopy) {
                    Text(stringResource(Res.string.book_selection_copy), color = overlayFg)
                }
                Box(Modifier.width(0.5.dp).height(16.dp).background(overlayBorder))
                TextButton(onClick = onPurify) {
                    Text(stringResource(Res.string.purify_short), color = overlayFg)
                }
                Box(Modifier.width(0.5.dp).height(16.dp).background(overlayBorder))
                TextButton(onClick = onBookmark) {
                    Text(stringResource(Res.string.bookmark_add), color = overlayFg)
                }
            }
        }
    }
}

@Composable
private fun ReaderGlassPill(
    bg: Color,
    fg: Color,
    border: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = bg,
        contentColor = fg,
        border = BorderStroke(0.5.dp, border),
        modifier = Modifier
            .xmShadow(XmShadowLevel.Floating, CircleShape, darkOverride = isDark)
            .sharedPressable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 38.dp).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ReaderGlassCapsuleSurface(
    chromeBg: Color,
    paperBg: Color,
    isDark: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    specularInset: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
    val glassTop = chromeBg.copy(alpha = if (isDark) 0.94f else 0.96f)
    val glassBottom = lerp(chromeBg, paperBg, 0.24f).copy(alpha = if (isDark) 0.97f else 0.98f)
    val specularColor = Color.White.copy(alpha = if (isDark) 0.15f else 0.65f)
    Box(
        modifier = modifier
            .xmShadow(XmShadowLevel.Floating, shape, darkOverride = isDark)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
            .border(0.5.dp, borderColor, shape)
            .drawBehind {
                val inset = minOf(specularInset.toPx(), size.width * 0.25f)
                val endX = (size.width - inset).coerceAtLeast(inset)
                drawLine(
                    color = specularColor,
                    start = Offset(inset, 0.75f),
                    end = Offset(endX, 0.75f),
                    strokeWidth = 1.dp.toPx(),
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun RowScope.ReaderActionSlot(
    icon: ImageVector,
    label: String,
    fg: Color,
    muted: Color,
    active: Boolean,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val iconTint = if (active) accent else fg
    val textTint = if (active) accent else muted
    Column(
        modifier = Modifier
            .weight(1f)
            .sharedPressable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textTint,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
