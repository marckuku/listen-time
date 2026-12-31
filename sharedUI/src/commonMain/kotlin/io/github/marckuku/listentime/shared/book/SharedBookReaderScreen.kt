package io.github.marckuku.listentime.shared.book

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookChapter
import io.github.marckuku.listentime.core.book.model.DefaultReaderPresets
import io.github.marckuku.listentime.core.book.model.PageAnimMode
import io.github.marckuku.listentime.core.book.model.ReadMode
import io.github.marckuku.listentime.core.book.model.ReaderFontWeight
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.ReaderThemePreset
import io.github.marckuku.listentime.core.book.model.ReaderTwoPageMode
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedPageSlideSpec
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_title
import io.github.marckuku.listentime.shared.generated.resources.bookmark_add
import io.github.marckuku.listentime.shared.generated.resources.bookmark_delete_action
import io.github.marckuku.listentime.shared.generated.resources.bookmark_empty
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_cover
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_fade
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_none
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_scroll
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_slide
import io.github.marckuku.listentime.shared.generated.resources.book_reader_justify
import io.github.marckuku.listentime.shared.generated.resources.book_reader_letter_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_bottom
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_top
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_bg
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_custom_new
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_fg
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_is_dark
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_name
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_bold
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_light
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_medium
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_normal
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_section
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_more
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.book_detail_add_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_detail_remove_shelf
import io.github.marckuku.listentime.shared.generated.resources.book_reader_day
import io.github.marckuku.listentime.shared.generated.resources.book_reader_font_size
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_none
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_one
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_two
import io.github.marckuku.listentime.shared.generated.resources.book_reader_line_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_load_failed
import io.github.marckuku.listentime.shared.generated.resources.book_reader_loading
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_horizontal
import io.github.marckuku.listentime.shared.generated.resources.book_reader_mode
import io.github.marckuku.listentime.shared.generated.resources.book_reader_mode_paged
import io.github.marckuku.listentime.shared.generated.resources.book_reader_mode_scroll
import io.github.marckuku.listentime.shared.generated.resources.book_reader_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_night
import io.github.marckuku.listentime.shared.generated.resources.book_reader_page_indicator
import io.github.marckuku.listentime.shared.generated.resources.book_reader_paragraph_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_prev_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_purify_summary
import io.github.marckuku.listentime.shared.generated.resources.book_reader_purify_toggle
import io.github.marckuku.listentime.shared.generated.resources.book_reader_settings
import io.github.marckuku.listentime.shared.generated.resources.book_reader_shortcut_hint
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_layout
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_margins
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_style
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_typography
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_amoled
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_cream
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_green
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_mist
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_paper
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_system
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_warm
import io.github.marckuku.listentime.shared.generated.resources.book_reader_title_center
import io.github.marckuku.listentime.shared.generated.resources.book_reader_toc
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_auto
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_label
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_single
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_spread
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_clear
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_title
import io.github.marckuku.listentime.shared.generated.resources.book_settings_reset_reader
import io.github.marckuku.listentime.shared.generated.resources.book_settings_show_footer
import io.github.marckuku.listentime.shared.generated.resources.book_switch_source
import io.github.marckuku.listentime.shared.generated.resources.book_toc_cached
import io.github.marckuku.listentime.shared.generated.resources.book_toc_locate_current
import io.github.marckuku.listentime.shared.generated.resources.book_toc_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_toc_reverse
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_count
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_auto_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_follow_page
import io.github.marckuku.listentime.shared.generated.resources.book_tts_next_para
import io.github.marckuku.listentime.shared.generated.resources.book_tts_pause
import io.github.marckuku.listentime.shared.generated.resources.book_tts_prev_para
import io.github.marckuku.listentime.shared.generated.resources.book_tts_resume
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_minutes
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_off
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_timer
import io.github.marckuku.listentime.shared.generated.resources.book_tts_speed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_voice
import io.github.marckuku.listentime.shared.generated.resources.book_tts_title
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class ReaderPanelMode { None, Settings, ReadAloud }
private enum class ReaderSettingsTab { Style, Typography, Layout, More }

private data class ReaderBookmarkItem(
    val id: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val snippet: String,
)

private fun ReaderFontWeight.toComposeWeight(): FontWeight = when (this) {
    ReaderFontWeight.Light -> FontWeight.Light
    ReaderFontWeight.Normal -> FontWeight.Normal
    ReaderFontWeight.Medium -> FontWeight.Medium
    ReaderFontWeight.Bold -> FontWeight.Bold
}

private fun parseHexColorOrNull(raw: String): Long? {
    val clean = raw.trim().removePrefix("#")
    val hex = when (clean.length) {
        6 -> "FF$clean"
        8 -> clean
        else -> return null
    }
    return hex.toLongOrNull(16)
}

/**
 * Full-stage immersive Book Reader mounted inside `SharedWorkspaceScaffold.immersiveContent` (`harness/rules/ui.md` §6.3):
 * - Overlay chrome never shifts or reflows book text;
 * - Supports centered single-column paper (`≤680dp`) and automatic/manual wide-screen two-page spreads;
 * - Keyboard page-turn hook (`pageTurnEvent`: nonce to delta -1/+1) for Desktop arrows/Space/PageUp/PageDown;
 * - Integrated TOC side drawer, 4-tab typography & layout settings, purification toggle, source switching, and read-aloud.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedBookReaderScreen(
    initialBook: Book,
    initialChapterIndex: Int?,
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    pageTurnEvent: Pair<Int, Int>? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowSpec = LocalWindowSpec.current
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    val settings by graph.books.readerSettings.collectAsState()
    val shelf by graph.books.shelf.collectAsState()
    val purificationEnabled by graph.books.purificationEnabled.collectAsState()
    val cacheVersion by graph.books.chapterCacheVersion.collectAsState()
    val narrationState by narration.state.collectAsState()
    val voices by narration.availableVoices.collectAsState()

    var book by remember(initialBook.bookUrl) {
        mutableStateOf(shelf.firstOrNull { it.bookUrl == initialBook.bookUrl } ?: initialBook)
    }
    val onShelf = shelf.any { it.bookUrl == book.bookUrl }

    var chapters by remember(book.bookUrl) { mutableStateOf<List<BookChapter>>(emptyList()) }
    var chapterIndex by remember(book.bookUrl) {
        mutableIntStateOf((initialChapterIndex ?: book.durChapterIndex).coerceAtLeast(0))
    }
    var chapterTitle by remember(book.bookUrl) { mutableStateOf(book.durChapterTitle.orEmpty()) }
    var paragraphs by remember(book.bookUrl) { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember(book.bookUrl) { mutableStateOf(true) }
    var loadError by remember(book.bookUrl) { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var jumpToLastPageOnLoad by remember { mutableStateOf(false) }

    var currentPageIndex by remember(book.bookUrl) { mutableIntStateOf(0) }
    var menusVisible by remember { mutableStateOf(false) }
    var showTocDrawer by remember { mutableStateOf(false) }
    var panelMode by remember { mutableStateOf(ReaderPanelMode.None) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSwitchDialog by remember { mutableStateOf(false) }
    val bookmarkStore = remember(graph) { graph.kvFactory.open("book-bookmarks") }
    var bookBookmarks by remember(book.bookUrl) {
        val raw = bookmarkStore.getString(book.bookUrl, null).orEmpty()
        val parsed = raw.lines().mapNotNull { line ->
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
        mutableStateOf(parsed)
    }

    fun persistBookmarks(next: List<ReaderBookmarkItem>) {
        bookBookmarks = next
        bookmarkStore.edit {
            if (next.isEmpty()) remove(book.bookUrl)
            else putString(
                book.bookUrl,
                next.joinToString("\n") { "${it.id}\u001F${it.chapterIndex}\u001F${it.chapterTitle}\u001F${it.snippet}" },
            )
        }
    }

    val cachedIndices = remember(book.bookUrl, chapters, cacheVersion) {
        graph.books.cachedChapterIndices(book.bookUrl, chapters)
    }

    // Load chapter list once per book/source.
    LaunchedEffect(book.bookUrl) {
        graph.books.markBookOpened(book.bookUrl)
        graph.books.loadChapters(book, forceRefresh = false).onSuccess { loaded ->
            chapters = loaded
            if (loaded.isNotEmpty()) {
                val safeIdx = chapterIndex.coerceIn(0, loaded.lastIndex)
                chapterIndex = safeIdx
            }
        }
    }

    // Load active chapter content (automatically applying purification rules via gateway).
    LaunchedEffect(book.bookUrl, chapters, chapterIndex, reloadNonce, purificationEnabled) {
        val current = chapters.getOrNull(chapterIndex) ?: return@LaunchedEffect
        loading = true
        loadError = false
        val result = graph.books.loadChapterText(
            book = book,
            chapter = current,
            chapters = chapters,
            forceRefresh = reloadNonce > 0,
        )
        result.onSuccess { text ->
            chapterTitle = text.title.ifBlank { current.title }
            paragraphs = splitChapterParagraphs(text.body)
            loadError = false
            graph.books.updateReadingProgress(
                bookUrl = book.bookUrl,
                chapterIndex = chapterIndex,
                chapterPos = 0,
                chapterTitle = chapterTitle,
                totalChapters = chapters.size,
            )
        }.onFailure {
            loadError = true
        }
        loading = false
    }

    val activePreset = settings.activePreset()
    val systemDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paperBg = activePreset?.let { Color(it.bgColor) } ?: MaterialTheme.colorScheme.background
    val paperFg = activePreset?.let { Color(it.textColor) } ?: MaterialTheme.colorScheme.onBackground
    val isDarkPaper = activePreset?.isDark ?: systemDark
    val overlayBg = if (isDarkPaper) Color(0xEB181B20) else Color(0xF0FFFFFF)
    val overlayFg = if (isDarkPaper) Color(0xFFE6E8EC) else Color(0xFF1A1C1E)
    val overlaySub = overlayFg.copy(alpha = 0.68f)
    val overlayBorder = if (isDarkPaper) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)

    val useTwoPage = settings.readMode == ReadMode.Paged && when (settings.twoPageMode) {
        ReaderTwoPageMode.Auto -> windowSpec.isTwoPageReaderEligible
        ReaderTwoPageMode.Single -> false
        ReaderTwoPageMode.Always -> windowSpec.isDualPane
    }
    val pageStep = if (useTwoPage) 2 else 1

    fun goAdjacentChapter(delta: Int, endOfChapter: Boolean = false): Boolean {
        var next = chapterIndex + delta
        while (next in chapters.indices && chapters[next].isVolume) {
            next += delta
        }
        if (next !in chapters.indices) return false
        jumpToLastPageOnLoad = endOfChapter
        chapterIndex = next
        return true
    }

    val activeNarrationParagraph = if (
        narrationState.active &&
        narrationState.bookUrl == book.bookUrl &&
        narrationState.chapterIndex == chapterIndex
    ) {
        narrationState.paragraphIndex
    } else null

    // Sync reader chapter when read-aloud auto-advances to the next chapter.
    LaunchedEffect(narrationState.active, narrationState.bookUrl, narrationState.chapterIndex) {
        if (narrationState.active &&
            narrationState.bookUrl == book.bookUrl &&
            settings.ttsFollowPage &&
            narrationState.chapterIndex in chapters.indices &&
            narrationState.chapterIndex != chapterIndex
        ) {
            jumpToLastPageOnLoad = false
            chapterIndex = narrationState.chapterIndex
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(paperBg),
    ) {
        val totalWidthDp = maxWidth.value
        val totalHeightDp = maxHeight.value
        val hPadDp = settings.horizontalPaddingDp.coerceIn(12f, 48f)
        val headerFooterReserve = (if (settings.showHeaderInfo) 34f else 12f) + (if (settings.showFooterInfo) 34f else 12f)
        val columnWidthDp = if (useTwoPage) {
            ((totalWidthDp.coerceAtMost(1280f) - hPadDp * 2f - 52f) / 2f).coerceAtLeast(240f)
        } else {
            (totalWidthDp.coerceAtMost(680f) - hPadDp * 2f).coerceAtLeast(220f)
        }
        val columnHeightDp = (totalHeightDp - headerFooterReserve - settings.topPaddingDp - settings.bottomPaddingDp).coerceAtLeast(220f)

        val pages = remember(
            paragraphs,
            columnWidthDp,
            columnHeightDp,
            settings.fontSizeSp,
            settings.lineHeightMultiplier,
            settings.paragraphSpacingDp,
            settings.paragraphIndent,
        ) {
            paginateChapterParagraphs(
                paragraphs = paragraphs,
                columnWidthDp = columnWidthDp,
                columnHeightDp = columnHeightDp,
                fontSizeSp = settings.fontSizeSp,
                lineHeightMultiplier = settings.lineHeightMultiplier,
                paragraphSpacingDp = settings.paragraphSpacingDp,
                paragraphIndent = settings.paragraphIndent,
            )
        }

        LaunchedEffect(chapterIndex, pages.size, jumpToLastPageOnLoad) {
            if (pages.isNotEmpty()) {
                currentPageIndex = if (jumpToLastPageOnLoad) {
                    val lastBase = if (useTwoPage) ((pages.lastIndex / 2) * 2) else pages.lastIndex
                    jumpToLastPageOnLoad = false
                    lastBase.coerceIn(0, pages.lastIndex)
                } else {
                    currentPageIndex.coerceIn(0, pages.lastIndex)
                }
            }
        }

        // Follow narration paragraph across pages when auto-follow is enabled.
        LaunchedEffect(activeNarrationParagraph, pages) {
            if (activeNarrationParagraph != null && settings.ttsFollowPage && settings.readMode == ReadMode.Paged) {
                val targetPage = findPageForParagraph(pages, activeNarrationParagraph)
                currentPageIndex = if (useTwoPage) (targetPage / 2) * 2 else targetPage
            }
        }

        fun turnPage(delta: Int) {
            if (settings.readMode != ReadMode.Paged || loading || loadError) return
            val target = currentPageIndex + delta * pageStep
            when {
                target < 0 -> goAdjacentChapter(-1, endOfChapter = true)
                target > pages.lastIndex -> goAdjacentChapter(+1, endOfChapter = false)
                else -> currentPageIndex = if (useTwoPage) (target / 2) * 2 else target
            }
        }

        LaunchedEffect(pageTurnEvent) {
            val delta = pageTurnEvent?.second ?: return@LaunchedEffect
            if (delta != 0 && !showTocDrawer && panelMode == ReaderPanelMode.None) {
                turnPage(delta)
            }
        }

        // 1. Underlying Reading Stage (NEVER shifts or reflows when overlay chrome opens)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(settings.readMode, currentPageIndex, pages.size, menusVisible, panelMode) {
                    detectTapGestures { offset ->
                        if (panelMode != ReaderPanelMode.None) {
                            panelMode = ReaderPanelMode.None
                            return@detectTapGestures
                        }
                        if (menusVisible) {
                            menusVisible = false
                            return@detectTapGestures
                        }
                        if (settings.readMode == ReadMode.Paged) {
                            val relX = offset.x / size.width.coerceAtLeast(1)
                            when {
                                relX < 0.28f -> turnPage(-1)
                                relX > 0.72f -> turnPage(+1)
                                else -> menusVisible = true
                            }
                        } else {
                            menusVisible = true
                        }
                    }
                },
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (settings.showHeaderInfo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPadDp.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chapterTitle.ifBlank { book.name },
                            style = MaterialTheme.typography.labelMedium,
                            color = paperFg.copy(alpha = 0.56f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (narrationState.active && narrationState.bookUrl == book.bookUrl) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    menusVisible = true
                                    panelMode = ReaderPanelMode.ReadAloud
                                },
                            ) {
                                Text(
                                    text = stringResource(Res.string.book_tts_title),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when {
                        loading -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.4.dp)
                                Text(
                                    text = stringResource(Res.string.book_reader_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = paperFg.copy(alpha = 0.68f),
                                )
                            }
                        }
                        loadError -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.book_reader_load_failed),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = paperFg.copy(alpha = 0.78f),
                                )
                                Button(onClick = { reloadNonce++ }) {
                                    Text(stringResource(Res.string.action_retry))
                                }
                            }
                        }
                        settings.readMode == ReadMode.Scroll -> {
                            SelectionContainer {
                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = hPadDp.dp,
                                        end = hPadDp.dp,
                                        top = settings.topPaddingDp.dp,
                                        bottom = settings.bottomPaddingDp.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp),
                                    modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                                ) {
                                    item(key = "title") {
                                        Text(
                                            text = chapterTitle,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontSize = (settings.fontSizeSp + 4f).sp,
                                                lineHeight = ((settings.fontSizeSp + 4f) * 1.35f).sp,
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = paperFg,
                                            textAlign = if (settings.titleCenter) TextAlign.Center else TextAlign.Start,
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                        )
                                    }
                                    items(paragraphs.indices.toList(), key = { it }) { paraIdx ->
                                        val indent = "\u3000".repeat(settings.paragraphIndent.coerceIn(0, 4))
                                        val highlighted = activeNarrationParagraph == paraIdx
                                        Text(
                                            text = indent + paragraphs[paraIdx],
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = settings.fontSizeSp.sp,
                                                lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                                                fontWeight = settings.fontWeight.toComposeWeight(),
                                                letterSpacing = settings.letterSpacingEm.em,
                                            ),
                                            textAlign = if (settings.justifyText) TextAlign.Justify else TextAlign.Start,
                                            color = if (highlighted) MaterialTheme.colorScheme.primary else paperFg,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                                    else Color.Transparent,
                                                )
                                                .padding(horizontal = if (highlighted) 4.dp else 0.dp),
                                        )
                                    }
                                    item(key = "chapter_nav_footer") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 36.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            FilledTonalButton(
                                                onClick = { goAdjacentChapter(-1, endOfChapter = false) },
                                                enabled = chapterIndex > 0,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(stringResource(Res.string.book_reader_prev_chapter))
                                            }
                                            Button(
                                                onClick = { goAdjacentChapter(+1, endOfChapter = false) },
                                                enabled = chapterIndex < chapters.lastIndex,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(stringResource(Res.string.book_reader_next_chapter))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            val pageSlideSpec = rememberSharedPageSlideSpec()
                            val motion = MaterialTheme.motionScheme
                            AnimatedContent(
                                targetState = Triple(chapterIndex, currentPageIndex, useTwoPage),
                                transitionSpec = {
                                    val forward = targetState.first > initialState.first ||
                                        (targetState.first == initialState.first && targetState.second >= initialState.second)
                                    val dir = if (forward) 1 else -1
                                    if (!animate || settings.pageAnim == PageAnimMode.None) {
                                        fadeIn(snap()) togetherWith fadeOut(snap())
                                    } else {
                                        when (settings.pageAnim) {
                                            PageAnimMode.Fade ->
                                                fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                                            PageAnimMode.Cover -> {
                                                if (forward) {
                                                    (slideInHorizontally(pageSlideSpec) { it } + fadeIn(motion.fastEffectsSpec())) togetherWith
                                                        fadeOut(motion.defaultEffectsSpec())
                                                } else {
                                                    fadeIn(motion.defaultEffectsSpec()) togetherWith
                                                        (slideOutHorizontally(pageSlideSpec) { it } + fadeOut(motion.fastEffectsSpec()))
                                                }
                                            }
                                            PageAnimMode.Slide, PageAnimMode.Scroll -> {
                                                (slideInHorizontally(pageSlideSpec) { it * dir } + fadeIn(motion.fastEffectsSpec())) togetherWith
                                                    (slideOutHorizontally(pageSlideSpec) { -it * dir } + fadeOut(motion.fastEffectsSpec()))
                                            }
                                            PageAnimMode.None ->
                                                fadeIn(snap()) togetherWith fadeOut(snap())
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter,
                                label = "readerPageTurn",
                            ) { (_, pageIdx, spread) ->
                                if (spread) {
                                    val leftPage = pages.getOrNull(pageIdx)
                                    val rightPage = pages.getOrNull(pageIdx + 1)
                                    Row(
                                        modifier = Modifier
                                            .widthIn(max = 1280.dp)
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = hPadDp.dp,
                                                vertical = settings.topPaddingDp.dp,
                                            ),
                                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                                    ) {
                                        Box(Modifier.weight(1f).fillMaxHeight()) {
                                            if (leftPage != null) {
                                                ReaderPageColumn(
                                                    page = leftPage,
                                                    chapterTitle = chapterTitle,
                                                    settings = settings,
                                                    textColor = paperFg,
                                                    activeNarrationParagraph = activeNarrationParagraph,
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .fillMaxHeight()
                                                .background(paperFg.copy(alpha = 0.08f)),
                                        )
                                        Box(Modifier.weight(1f).fillMaxHeight()) {
                                            if (rightPage != null) {
                                                ReaderPageColumn(
                                                    page = rightPage,
                                                    chapterTitle = chapterTitle,
                                                    settings = settings,
                                                    textColor = paperFg,
                                                    activeNarrationParagraph = activeNarrationParagraph,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val singlePage = pages.getOrNull(pageIdx)
                                    Box(
                                        modifier = Modifier
                                            .widthIn(max = 680.dp)
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = hPadDp.dp,
                                                vertical = settings.topPaddingDp.dp,
                                            ),
                                    ) {
                                        if (singlePage != null) {
                                            ReaderPageColumn(
                                                page = singlePage,
                                                chapterTitle = chapterTitle,
                                                settings = settings,
                                                textColor = paperFg,
                                                activeNarrationParagraph = activeNarrationParagraph,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (settings.showFooterInfo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPadDp.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val chapterProgress = if (chapters.isNotEmpty()) {
                            "${chapterIndex + 1}/${chapters.size}"
                        } else ""
                        Text(
                            text = chapterProgress,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = paperFg.copy(alpha = 0.54f),
                        )
                        Spacer(Modifier.weight(1f))
                        if (settings.readMode == ReadMode.Paged && pages.isNotEmpty()) {
                            val indicator = if (useTwoPage && currentPageIndex + 1 <= pages.lastIndex) {
                                "${currentPageIndex + 1}-${currentPageIndex + 2}/${pages.size}"
                            } else {
                                stringResource(Res.string.book_reader_page_indicator, currentPageIndex + 1, pages.size)
                            }
                            Text(
                                text = indicator,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = paperFg.copy(alpha = 0.54f),
                            )
                        }
                    }
                }
            }
        }

        // 2. Top Static Liquid Glass Overlay Chrome (zero text reflow)
        AnimatedVisibility(
            visible = menusVisible,
            enter = if (animate) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
            exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                color = overlayBg,
                contentColor = overlayFg,
                border = BorderStroke(0.5.dp, overlayBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onExit) {
                        Icon(
                            imageVector = SharedIcons.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = book.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = buildString {
                            if (chapterTitle.isNotBlank()) append(chapterTitle)
                            if (book.originName.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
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
                    IconButton(
                        onClick = {
                            val snippet = paragraphs.getOrNull(pages.getOrNull(currentPageIndex)?.firstParagraphIndex ?: 0)
                                .orEmpty().take(60).replace('\u001F', ' ').replace('\n', ' ')
                            val item = ReaderBookmarkItem(
                                id = "${currentTimeMillis()}-$chapterIndex",
                                chapterIndex = chapterIndex,
                                chapterTitle = chapterTitle.replace('\u001F', ' '),
                                snippet = snippet,
                            )
                            persistBookmarks(listOf(item) + bookBookmarks)
                        },
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.BookmarkAdd,
                            contentDescription = stringResource(Res.string.bookmark_add),
                        )
                    }
                    IconButton(onClick = { reloadNonce++ }) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Refresh,
                            contentDescription = stringResource(Res.string.book_toc_refresh),
                        )
                    }
                    if (!book.isLocal) {
                        IconButton(onClick = { showSwitchDialog = true }) {
                            Icon(
                                imageVector = SharedIcons.Outlined.ChangeCircle,
                                contentDescription = stringResource(Res.string.book_switch_source),
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                imageVector = SharedIcons.Outlined.MoreHoriz,
                                contentDescription = stringResource(Res.string.action_more),
                            )
                        }
                        SharedMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            SharedMenuItem(
                                text = stringResource(
                                    if (onShelf) Res.string.book_detail_remove_shelf else Res.string.book_detail_add_shelf,
                                ),
                                icon = if (onShelf) SharedIcons.Filled.CollectionsBookmark else SharedIcons.Outlined.CollectionsBookmark,
                                destructive = onShelf,
                                onClick = {
                                    showMoreMenu = false
                                    if (onShelf) graph.books.removeFromShelf(book.bookUrl) else graph.books.addToShelf(book)
                                },
                            )
                        }
                    }
                }
            }
        }

        // 3. Bottom Overlay Chrome + Expandable Settings / Read-Aloud Panels
        AnimatedVisibility(
            visible = menusVisible,
            enter = if (animate) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
            exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (panelMode == ReaderPanelMode.Settings) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = overlayBg,
                        contentColor = overlayFg,
                        border = BorderStroke(0.5.dp, overlayBorder),
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    ) {
                        ReaderSettingsSheetContent(
                            graph = graph,
                            settings = settings,
                            purificationEnabled = purificationEnabled,
                            onClose = { panelMode = ReaderPanelMode.None },
                        )
                    }
                } else if (panelMode == ReaderPanelMode.ReadAloud) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = overlayBg,
                        contentColor = overlayFg,
                        border = BorderStroke(0.5.dp, overlayBorder),
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    ) {
                        ReaderReadAloudPanel(
                            graph = graph,
                            narration = narration,
                            state = narrationState,
                            voices = voices,
                            settings = settings,
                            onStartHere = {
                                val firstPara = pages.getOrNull(currentPageIndex)?.firstParagraphIndex ?: 0
                                narration.start(
                                    book = book,
                                    chapters = chapters,
                                    chapterIndex = chapterIndex,
                                    paragraphs = paragraphs,
                                    chapterTitle = chapterTitle,
                                    startParagraphIndex = firstPara,
                                )
                            },
                            onClose = { panelMode = ReaderPanelMode.None },
                        )
                    }
                }

                // Classic 2-row bottom control island (Chapter slider + 4 equal actions: TOC / Read Aloud / Day-Night / Settings)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = overlayBg,
                    contentColor = overlayFg,
                    border = BorderStroke(0.5.dp, overlayBorder),
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        var sliderDraft by remember(chapterIndex, chapters.size) {
                            mutableStateOf(chapterIndex.toFloat())
                        }
                        var dragging by remember { mutableStateOf(false) }

                        if (dragging && chapters.isNotEmpty()) {
                            val previewIdx = sliderDraft.roundToInt().coerceIn(0, chapters.lastIndex)
                            val previewTitle = "${previewIdx + 1}/${chapters.size} · ${chapters[previewIdx].title}"
                            Text(
                                text = previewTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                enabled = chapterIndex > 0,
                                onClick = { goAdjacentChapter(-1, endOfChapter = false) },
                            ) {
                                Text(stringResource(Res.string.book_reader_prev_chapter))
                            }
                            Slider(
                                value = if (dragging) sliderDraft else chapterIndex.toFloat(),
                                onValueChange = {
                                    dragging = true
                                    sliderDraft = it
                                },
                                onValueChangeFinished = {
                                    dragging = false
                                    if (chapters.isNotEmpty()) {
                                        val nextIdx = sliderDraft.roundToInt().coerceIn(0, chapters.lastIndex)
                                        if (nextIdx != chapterIndex) {
                                            jumpToLastPageOnLoad = false
                                            chapterIndex = nextIdx
                                        }
                                    }
                                },
                                valueRange = 0f..(chapters.lastIndex.coerceAtLeast(1)).toFloat(),
                                enabled = chapters.size > 1,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                enabled = chapterIndex < chapters.lastIndex,
                                onClick = { goAdjacentChapter(+1, endOfChapter = false) },
                            ) {
                                Text(stringResource(Res.string.book_reader_next_chapter))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            ReaderActionSlot(
                                icon = SharedIcons.Outlined.ViewList,
                                label = stringResource(Res.string.book_reader_toc),
                                active = showTocDrawer,
                                onClick = {
                                    panelMode = ReaderPanelMode.None
                                    showTocDrawer = true
                                },
                            )
                            ReaderActionSlot(
                                icon = SharedIcons.Outlined.RecordVoiceOver,
                                label = stringResource(Res.string.book_tts_title),
                                active = panelMode == ReaderPanelMode.ReadAloud || narrationState.active,
                                onClick = {
                                    narration.refreshVoices()
                                    if (!narrationState.active && paragraphs.isNotEmpty()) {
                                        val firstPara = pages.getOrNull(currentPageIndex)?.firstParagraphIndex ?: 0
                                        narration.start(
                                            book = book,
                                            chapters = chapters,
                                            chapterIndex = chapterIndex,
                                            paragraphs = paragraphs,
                                            chapterTitle = chapterTitle,
                                            startParagraphIndex = firstPara,
                                        )
                                    }
                                    panelMode = if (panelMode == ReaderPanelMode.ReadAloud) {
                                        ReaderPanelMode.None
                                    } else {
                                        ReaderPanelMode.ReadAloud
                                    }
                                },
                            )
                            ReaderActionSlot(
                                icon = if (isDarkPaper) SharedIcons.Outlined.LightMode else SharedIcons.Outlined.DarkMode,
                                label = stringResource(if (isDarkPaper) Res.string.book_reader_day else Res.string.book_reader_night),
                                active = false,
                                onClick = {
                                    val nextPresetId = if (isDarkPaper) "paper" else "dark"
                                    graph.books.updateReaderSettings { it.copy(activePresetId = nextPresetId) }
                                },
                            )
                            ReaderActionSlot(
                                icon = SharedIcons.Outlined.Tune,
                                label = stringResource(Res.string.book_reader_settings),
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

        // 4. TOC Side Drawer (full height, 3dp accent left bar for active chapter, cached text label)
        AnimatedVisibility(
            visible = showTocDrawer,
            enter = if (animate) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
            exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showTocDrawer = false },
                    ),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = 280.dp, max = 380.dp)
                        .fillMaxWidth(0.84f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    ReaderTocDrawerContent(
                        book = book,
                        chapters = chapters,
                        currentIndex = chapterIndex,
                        cachedIndices = cachedIndices,
                        bookmarks = bookBookmarks,
                        onDeleteBookmark = { id -> persistBookmarks(bookBookmarks.filterNot { it.id == id }) },
                        onSelectChapter = { idx ->
                            jumpToLastPageOnLoad = false
                            chapterIndex = idx
                            showTocDrawer = false
                            menusVisible = false
                        },
                        onClose = { showTocDrawer = false },
                    )
                }
            }
        }
    }

    if (showSwitchDialog) {
        SharedBookSwitchSourceDialog(
            book = book,
            currentChapterTitle = chapterTitle,
            graph = graph,
            onDismiss = { showSwitchDialog = false },
            onSwitched = { nextBook, nextChapters ->
                book = nextBook
                chapters = nextChapters
                chapterIndex = nextBook.durChapterIndex.coerceIn(0, (nextChapters.size - 1).coerceAtLeast(0))
                showSwitchDialog = false
            },
        )
    }
}

@Composable
private fun ReaderPageColumn(
    page: ReaderTextPage,
    chapterTitle: String,
    settings: ReaderSettings,
    textColor: Color,
    activeNarrationParagraph: Int?,
) {
    SelectionContainer {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp),
        ) {
            if (page.showChapterTitle && chapterTitle.isNotBlank()) {
                Text(
                    text = chapterTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = (settings.fontSizeSp + 4f).sp,
                        lineHeight = ((settings.fontSizeSp + 4f) * 1.32f).sp,
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    textAlign = if (settings.titleCenter) TextAlign.Center else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
            val indent = "\u3000".repeat(settings.paragraphIndent.coerceIn(0, 4))
            page.paragraphs.forEach { item ->
                val highlighted = activeNarrationParagraph == item.paragraphIndex
                Text(
                    text = if (item.isParagraphStart) indent + item.text else item.text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = settings.fontSizeSp.sp,
                        lineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp,
                        fontWeight = settings.fontWeight.toComposeWeight(),
                        letterSpacing = settings.letterSpacingEm.em,
                    ),
                    textAlign = if (settings.justifyText) TextAlign.Justify else TextAlign.Start,
                    color = if (highlighted) MaterialTheme.colorScheme.primary else textColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            else Color.Transparent,
                        )
                        .padding(horizontal = if (highlighted) 4.dp else 0.dp),
                )
            }
        }
    }
}

@Composable
private fun ReaderActionSlot(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = tint,
        )
    }
}

@Composable
private fun ReaderTocDrawerContent(
    book: Book,
    chapters: List<BookChapter>,
    currentIndex: Int,
    cachedIndices: Set<Int>,
    bookmarks: List<ReaderBookmarkItem>,
    onDeleteBookmark: (String) -> Unit,
    onSelectChapter: (Int) -> Unit,
    onClose: () -> Unit,
) {
    var drawerTab by remember { mutableIntStateOf(0) } // 0 = TOC, 1 = Bookmarks
    var query by remember { mutableStateOf("") }
    var reversed by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val displayed = remember(chapters, query, reversed) {
        val base = if (reversed) chapters.asReversed() else chapters
        val q = query.trim().lowercase()
        if (q.isEmpty()) base else base.filter { it.title.lowercase().contains(q) }
    }

    LaunchedEffect(drawerTab) {
        if (drawerTab == 0) {
            val idx = displayed.indexOfFirst { it.index == currentIndex }
            if (idx >= 0) {
                listState.scrollToItem((idx - 3).coerceAtLeast(0))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = book.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (drawerTab == 0) {
                IconButton(
                    onClick = {
                        val idx = displayed.indexOfFirst { it.index == currentIndex }
                        if (idx >= 0) {
                            scope.launch { listState.scrollToItem((idx - 2).coerceAtLeast(0)) }
                        }
                    },
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Check,
                        contentDescription = stringResource(Res.string.book_toc_locate_current),
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = { reversed = !reversed }) {
                    Icon(
                        imageVector = SharedIcons.Outlined.SwapVert,
                        contentDescription = stringResource(Res.string.book_toc_reverse),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = SharedIcons.Outlined.Close,
                    contentDescription = stringResource(Res.string.action_close),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        SharedSlidingSegments(
            labels = listOf(
                stringResource(Res.string.book_reader_toc),
                stringResource(Res.string.player_bookmarks),
            ),
            selected = drawerTab,
            onSelect = { drawerTab = it },
        )
        Spacer(Modifier.height(8.dp))
        if (drawerTab == 1) {
            if (bookmarks.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.bookmark_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectChapter(bm.chapterIndex) },
                                )
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = bm.chapterTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (bm.snippet.isNotBlank()) {
                                    Text(
                                        text = bm.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = SharedIcons.Outlined.Delete,
                                    contentDescription = stringResource(Res.string.bookmark_delete_action),
                                    modifier = Modifier.size(17.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                    }
                }
            }
            return
        }
        SharedSearchFieldRow(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(Res.string.book_toc_search_hint),
            onSubmit = {},
        )
        if (query.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.book_toc_search_count, displayed.size),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (displayed.isEmpty()) {
            Text(
                text = stringResource(Res.string.book_toc_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(displayed, key = { "${it.index}:${it.url}" }) { chapter ->
                    val isCurrent = chapter.index == currentIndex
                    val isCached = chapter.index in cachedIndices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !chapter.isVolume,
                                onClick = { onSelectChapter(chapter.index) },
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primary else Color.Transparent,
                                ),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.bodyMedium,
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
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                }
            }
        }
    }
}

@Composable
private fun ReaderSettingsSheetContent(
    graph: AppGraph,
    settings: ReaderSettings,
    purificationEnabled: Boolean,
    onClose: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(ReaderSettingsTab.Style) }
    var showNewThemeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val settingTabs = listOf(
                ReaderSettingsTab.Style to stringResource(Res.string.book_reader_tab_style),
                ReaderSettingsTab.Typography to stringResource(Res.string.book_reader_tab_typography),
                ReaderSettingsTab.Layout to stringResource(Res.string.book_reader_tab_layout),
                ReaderSettingsTab.More to stringResource(Res.string.book_reader_tab_margins),
            )
            Box(Modifier.weight(1f)) {
                SharedScrollingTabs(
                    labels = settingTabs.map { it.second },
                    selected = settingTabs.indexOfFirst { it.first == activeTab }.coerceAtLeast(0),
                    onSelect = { activeTab = settingTabs[it].first },
                    showDivider = false,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(SharedIcons.Outlined.Close, contentDescription = stringResource(Res.string.action_close), modifier = Modifier.size(18.dp))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                ReaderSettingsTab.Style -> {
                    val presetLabels = mapOf(
                        "paper" to Res.string.book_reader_theme_paper,
                        "warm" to Res.string.book_reader_theme_warm,
                        "cream" to Res.string.book_reader_theme_cream,
                        "green" to Res.string.book_reader_theme_green,
                        "mist" to Res.string.book_reader_theme_mist,
                        "dark" to Res.string.book_reader_theme_dark,
                        "amoled" to Res.string.book_reader_theme_amoled,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            BookFilterPill(
                                label = stringResource(Res.string.book_reader_theme_system),
                                selected = settings.activePresetId == DefaultReaderPresets.SYSTEM_ID,
                                onClick = {
                                    graph.books.updateReaderSettings { it.copy(activePresetId = DefaultReaderPresets.SYSTEM_ID) }
                                },
                            )
                        }
                        items(settings.resolvedPresets(), key = { it.id }) { preset ->
                            val selected = settings.activePresetId == preset.id
                            val label = presetLabels[preset.id]?.let { stringResource(it) } ?: preset.name.ifBlank { preset.id }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(preset.bgColor),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    graph.books.updateReaderSettings { it.copy(activePresetId = preset.id) }
                                },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(preset.textColor),
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                )
                            }
                        }
                        item(key = "new-custom-theme") {
                            BookFilterPill(
                                label = stringResource(Res.string.book_reader_theme_custom_new),
                                selected = false,
                                onClick = { showNewThemeDialog = true },
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val anims = listOf(
                            PageAnimMode.Cover to Res.string.book_reader_anim_cover,
                            PageAnimMode.Slide to Res.string.book_reader_anim_slide,
                            PageAnimMode.Fade to Res.string.book_reader_anim_fade,
                            PageAnimMode.Scroll to Res.string.book_reader_anim_scroll,
                            PageAnimMode.None to Res.string.book_reader_anim_none,
                        )
                        items(anims, key = { it.first.name }) { (animMode, labelRes) ->
                            val active = (animMode == PageAnimMode.Scroll && settings.readMode == ReadMode.Scroll) ||
                                (animMode != PageAnimMode.Scroll && settings.readMode == ReadMode.Paged && settings.pageAnim == animMode)
                            BookFilterPill(
                                label = stringResource(labelRes),
                                selected = active,
                                onClick = {
                                    graph.books.updateReaderSettings {
                                        if (animMode == PageAnimMode.Scroll) {
                                            it.copy(readMode = ReadMode.Scroll, pageAnim = PageAnimMode.Scroll)
                                        } else {
                                            it.copy(readMode = ReadMode.Paged, pageAnim = animMode)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                ReaderSettingsTab.Typography -> {
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_font_size),
                        valueText = "${settings.fontSizeSp.roundToInt()}",
                        canDecrease = settings.fontSizeSp > 12f,
                        canIncrease = settings.fontSizeSp < 36f,
                        onDecrease = {
                            graph.books.updateReaderSettings { it.copy(fontSizeSp = (it.fontSizeSp - 1f).coerceAtLeast(12f)) }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings { it.copy(fontSizeSp = (it.fontSizeSp + 1f).coerceAtMost(36f)) }
                        },
                    )
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_line_spacing),
                        valueText = "${((settings.lineHeightMultiplier * 10f).roundToInt() / 10f)}",
                        canDecrease = settings.lineHeightMultiplier > 1.25f,
                        canIncrease = settings.lineHeightMultiplier < 2.4f,
                        onDecrease = {
                            graph.books.updateReaderSettings {
                                it.copy(lineHeightMultiplier = (it.lineHeightMultiplier - 0.1f).coerceAtLeast(1.2f))
                            }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings {
                                it.copy(lineHeightMultiplier = (it.lineHeightMultiplier + 0.1f).coerceAtMost(2.4f))
                            }
                        },
                    )
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_paragraph_spacing),
                        valueText = "${settings.paragraphSpacingDp.roundToInt()}",
                        canDecrease = settings.paragraphSpacingDp > 4f,
                        canIncrease = settings.paragraphSpacingDp < 28f,
                        onDecrease = {
                            graph.books.updateReaderSettings {
                                it.copy(paragraphSpacingDp = (it.paragraphSpacingDp - 2f).coerceAtLeast(4f))
                            }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings {
                                it.copy(paragraphSpacingDp = (it.paragraphSpacingDp + 2f).coerceAtMost(28f))
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.book_reader_weight),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        val weights = listOf(
                            ReaderFontWeight.Light to Res.string.book_reader_weight_light,
                            ReaderFontWeight.Normal to Res.string.book_reader_weight_normal,
                            ReaderFontWeight.Medium to Res.string.book_reader_weight_medium,
                            ReaderFontWeight.Bold to Res.string.book_reader_weight_bold,
                        )
                        weights.forEach { (w, res) ->
                            BookFilterPill(
                                label = stringResource(res),
                                selected = settings.fontWeight == w,
                                onClick = { graph.books.updateReaderSettings { it.copy(fontWeight = w) } },
                            )
                        }
                    }
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_letter_spacing),
                        valueText = "${((settings.letterSpacingEm * 100f).roundToInt() / 100f)}",
                        canDecrease = settings.letterSpacingEm > 0f,
                        canIncrease = settings.letterSpacingEm < 0.2f,
                        onDecrease = {
                            graph.books.updateReaderSettings {
                                it.copy(letterSpacingEm = (it.letterSpacingEm - 0.02f).coerceAtLeast(0f))
                            }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings {
                                it.copy(letterSpacingEm = (it.letterSpacingEm + 0.02f).coerceAtMost(0.2f))
                            }
                        },
                    )
                }

                ReaderSettingsTab.Layout -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.book_reader_two_page_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_reader_two_page_auto),
                            selected = settings.twoPageMode == ReaderTwoPageMode.Auto,
                            onClick = { graph.books.updateReaderSettings { it.copy(twoPageMode = ReaderTwoPageMode.Auto) } },
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_reader_two_page_single),
                            selected = settings.twoPageMode == ReaderTwoPageMode.Single,
                            onClick = { graph.books.updateReaderSettings { it.copy(twoPageMode = ReaderTwoPageMode.Single) } },
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_reader_two_page_spread),
                            selected = settings.twoPageMode == ReaderTwoPageMode.Always,
                            onClick = { graph.books.updateReaderSettings { it.copy(twoPageMode = ReaderTwoPageMode.Always) } },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.book_reader_indent),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_reader_indent_none),
                            selected = settings.paragraphIndent == 0,
                            onClick = { graph.books.updateReaderSettings { it.copy(paragraphIndent = 0) } },
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_reader_indent_one),
                            selected = settings.paragraphIndent == 1,
                            onClick = { graph.books.updateReaderSettings { it.copy(paragraphIndent = 1) } },
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_reader_indent_two),
                            selected = settings.paragraphIndent == 2,
                            onClick = { graph.books.updateReaderSettings { it.copy(paragraphIndent = 2) } },
                        )
                    }
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_margin_horizontal),
                        valueText = "${settings.horizontalPaddingDp.roundToInt()}",
                        canDecrease = settings.horizontalPaddingDp > 12f,
                        canIncrease = settings.horizontalPaddingDp < 48f,
                        onDecrease = {
                            graph.books.updateReaderSettings {
                                it.copy(horizontalPaddingDp = (it.horizontalPaddingDp - 4f).coerceAtLeast(12f))
                            }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings {
                                it.copy(horizontalPaddingDp = (it.horizontalPaddingDp + 4f).coerceAtMost(48f))
                            }
                        },
                    )
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_margin_top),
                        valueText = "${settings.topPaddingDp.roundToInt()}",
                        canDecrease = settings.topPaddingDp > 8f,
                        canIncrease = settings.topPaddingDp < 48f,
                        onDecrease = {
                            graph.books.updateReaderSettings {
                                it.copy(topPaddingDp = (it.topPaddingDp - 4f).coerceAtLeast(8f))
                            }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings {
                                it.copy(topPaddingDp = (it.topPaddingDp + 4f).coerceAtMost(48f))
                            }
                        },
                    )
                    ReaderStepperRow(
                        label = stringResource(Res.string.book_reader_margin_bottom),
                        valueText = "${settings.bottomPaddingDp.roundToInt()}",
                        canDecrease = settings.bottomPaddingDp > 8f,
                        canIncrease = settings.bottomPaddingDp < 48f,
                        onDecrease = {
                            graph.books.updateReaderSettings {
                                it.copy(bottomPaddingDp = (it.bottomPaddingDp - 4f).coerceAtLeast(8f))
                            }
                        },
                        onIncrease = {
                            graph.books.updateReaderSettings {
                                it.copy(bottomPaddingDp = (it.bottomPaddingDp + 4f).coerceAtMost(48f))
                            }
                        },
                    )
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.book_reader_justify),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        SharedXmSwitch(
                            checked = settings.justifyText,
                            onCheckedChange = { justify ->
                                graph.books.updateReaderSettings { it.copy(justifyText = justify) }
                            },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.book_reader_title_center),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        SharedXmSwitch(
                            checked = settings.titleCenter,
                            onCheckedChange = { centered ->
                                graph.books.updateReaderSettings { it.copy(titleCenter = centered) }
                            },
                        )
                    }
                }

                ReaderSettingsTab.More -> {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.book_reader_purify_toggle),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(Res.string.book_reader_purify_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SharedXmSwitch(
                            checked = purificationEnabled,
                            onCheckedChange = graph.books::setPurificationEnabled,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.book_settings_show_footer),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        SharedXmSwitch(
                            checked = settings.showFooterInfo,
                            onCheckedChange = { show ->
                                graph.books.updateReaderSettings {
                                    it.copy(showHeaderInfo = show, showFooterInfo = show)
                                }
                            },
                        )
                    }
                    Text(
                        text = stringResource(Res.string.book_reader_shortcut_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = {
                            graph.books.updateReaderSettings { ReaderSettings() }
                        },
                    ) {
                        Text(stringResource(Res.string.book_settings_reset_reader))
                    }
                }
            }
        }
    }

    if (showNewThemeDialog) {
        var name by remember { mutableStateOf("") }
        var bgHex by remember { mutableStateOf("#F5EFE6") }
        var fgHex by remember { mutableStateOf("#2B2620") }
        var darkPaper by remember { mutableStateOf(false) }
        val bgColorLong = parseHexColorOrNull(bgHex)
        val fgColorLong = parseHexColorOrNull(fgHex)
        XmAlertDialog(
            onDismissRequest = { showNewThemeDialog = false },
            title = { Text(stringResource(Res.string.book_reader_theme_custom_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (bgColorLong != null && fgColorLong != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(bgColorLong),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = name.ifBlank { stringResource(Res.string.book_reader_theme_custom_new) },
                                color = Color(fgColorLong),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                    SharedXmTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = stringResource(Res.string.book_reader_theme_name),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SharedXmTextField(
                        value = bgHex,
                        onValueChange = { bgHex = it },
                        label = stringResource(Res.string.book_reader_theme_bg),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SharedXmTextField(
                        value = fgHex,
                        onValueChange = { fgHex = it },
                        label = stringResource(Res.string.book_reader_theme_fg),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.book_reader_theme_is_dark),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        SharedXmSwitch(checked = darkPaper, onCheckedChange = { darkPaper = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && bgColorLong != null && fgColorLong != null,
                    onClick = {
                        val preset = ReaderThemePreset(
                            id = "custom-${currentTimeMillis()}",
                            name = name.trim(),
                            textColor = fgColorLong ?: return@Button,
                            bgColor = bgColorLong ?: return@Button,
                            isDark = darkPaper,
                            builtIn = false,
                        )
                        graph.books.updateReaderSettings { cur ->
                            cur.copy(
                                activePresetId = preset.id,
                                themePresets = cur.resolvedPresets() + preset,
                            )
                        }
                        showNewThemeDialog = false
                    },
                ) {
                    Text(stringResource(Res.string.action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewThemeDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReaderReadAloudPanel(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    state: SharedBookNarrationState,
    voices: List<io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo>,
    settings: ReaderSettings,
    onStartHere: () -> Unit,
    onClose: () -> Unit,
) {
    val httpTtsSources by graph.books.httpTtsSources.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.book_tts_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (state.chapterTitle.isNotBlank()) {
                    Text(
                        text = state.chapterTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (state.active) {
                TextButton(onClick = narration::stop) {
                    Text(
                        text = stringResource(Res.string.book_tts_stop),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(SharedIcons.Outlined.Close, contentDescription = stringResource(Res.string.action_close), modifier = Modifier.size(18.dp))
            }
        }

        // Transport controls: Prev Chapter / Prev Para / Play-Pause / Next Para / Next Chapter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = narration::previousChapter, enabled = state.active) {
                Text(stringResource(Res.string.book_reader_prev_chapter), style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = narration::previousParagraph, enabled = state.active) {
                Icon(SharedIcons.Filled.SkipPrevious, contentDescription = stringResource(Res.string.book_tts_prev_para))
            }
            Surface(
                onClick = {
                    if (state.active) narration.togglePlayPause() else onStartHere()
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = if (state.speaking && !state.paused) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (state.speaking && !state.paused) Res.string.book_tts_pause else Res.string.book_tts_resume,
                            ),
                        )
                    }
                }
            }
            IconButton(onClick = narration::nextParagraph, enabled = state.active) {
                Icon(SharedIcons.Filled.SkipNext, contentDescription = stringResource(Res.string.book_tts_next_para))
            }
            TextButton(onClick = narration::nextChapter, enabled = state.active) {
                Text(stringResource(Res.string.book_reader_next_chapter), style = MaterialTheme.typography.labelMedium)
            }
        }

        // Speech rate presets (0.8, 1.0, 1.2, 1.5, 2.0x)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.book_tts_speed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(0.8f, 1.0f, 1.2f, 1.5f, 2.0f)) { rate ->
                    val selected = kotlin.math.abs(state.speechRate - rate) < 0.05f
                    BookFilterPill(
                        label = "${rate}×",
                        selected = selected,
                        onClick = { narration.setSpeechRate(rate) },
                    )
                }
            }
        }

        // Sleep timer (Off / 15m / 30m / 60m / After chapter)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.book_tts_sleep_timer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    BookFilterPill(
                        label = stringResource(Res.string.book_tts_sleep_off),
                        selected = !state.sleepTimer.active && !state.stopAfterChapter,
                        onClick = narration::cancelSleepTimer,
                    )
                }
                items(listOf(15, 30, 60)) { mins ->
                    BookFilterPill(
                        label = stringResource(Res.string.book_tts_sleep_minutes, mins),
                        selected = state.sleepTimer.active && !state.stopAfterChapter,
                        onClick = { narration.startSleepMinutes(mins) },
                    )
                }
                item {
                    BookFilterPill(
                        label = stringResource(Res.string.book_tts_sleep_chapter),
                        selected = state.stopAfterChapter,
                        onClick = narration::stopAfterCurrentChapter,
                    )
                }
            }
        }

        // System voice selector when voices are discovered
        if (voices.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.book_tts_system_voice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        BookFilterPill(
                            label = stringResource(Res.string.book_tts_system_default),
                            selected = state.voiceName.isBlank(),
                            onClick = { narration.selectSystemVoice("") },
                        )
                    }
                    items(voices.take(18), key = { "${it.name}:${it.localeTag}" }) { voice ->
                        BookFilterPill(
                            label = voice.displayName,
                            selected = state.voiceName == voice.name,
                            onClick = { narration.selectSystemVoice(voice.name) },
                        )
                    }
                }
            }
        }

        if (httpTtsSources.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.book_tts_http_section),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(httpTtsSources, key = { it.id }) { src ->
                        val selected = settings.ttsEngineType == TtsEngineType.Http && settings.ttsHttpSourceId == src.id
                        BookFilterPill(
                            label = src.name,
                            selected = selected,
                            onClick = {
                                graph.books.updateReaderSettings {
                                    it.copy(ttsEngineType = TtsEngineType.Http, ttsHttpSourceId = src.id)
                                }
                            },
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.ai_multi_role_title),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(Res.string.ai_multi_role_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SharedXmSwitch(
                checked = aiConfig.multiRoleEnabled,
                onCheckedChange = { enabled ->
                    graph.aiSettings.update { it.copy(multiRoleEnabled = enabled) }
                },
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.book_tts_follow_page),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            SharedXmSwitch(checked = settings.ttsFollowPage, onCheckedChange = narration::setFollowPage)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.book_tts_auto_next_chapter),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            SharedXmSwitch(checked = settings.ttsAutoNextChapter, onCheckedChange = narration::setAutoNextChapter)
        }
    }
}

@Composable
private fun ReaderStepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        FilledTonalButton(
            onClick = onDecrease,
            enabled = canDecrease,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text("−") // ui-text: data
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            modifier = Modifier.widthIn(min = 38.dp),
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(
            onClick = onIncrease,
            enabled = canIncrease,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text("+") // ui-text: data
        }
    }
}


