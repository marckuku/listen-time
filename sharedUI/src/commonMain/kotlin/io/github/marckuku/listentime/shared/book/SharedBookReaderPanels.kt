@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_default
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_tab_roles
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_analyzing
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_analyzing_progress
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_title
import io.github.marckuku.listentime.shared.generated.resources.book_tts_error
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_pick_speaker
import io.github.marckuku.listentime.shared.generated.resources.book_tts_manage_engines
import io.github.marckuku.listentime.shared.generated.resources.player_open
import io.github.marckuku.listentime.shared.generated.resources.book_cache_title
import io.github.marckuku.listentime.shared.generated.resources.book_detail_toc_title
import io.github.marckuku.listentime.shared.generated.resources.book_preset_edit
import io.github.marckuku.listentime.shared.generated.resources.book_preset_new
import io.github.marckuku.listentime.shared.generated.resources.book_preset_save
import io.github.marckuku.listentime.shared.generated.resources.book_preset_save_as_new
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_cover
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_fade
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_none
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_scroll
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_slide
import io.github.marckuku.listentime.shared.generated.resources.book_reader_desktop_shortcuts
import io.github.marckuku.listentime.shared.generated.resources.book_reader_font_size
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_none
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_one
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_two
import io.github.marckuku.listentime.shared.generated.resources.book_reader_justify
import io.github.marckuku.listentime.shared.generated.resources.book_reader_letter_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_line_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_bottom
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_horizontal
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_top
import io.github.marckuku.listentime.shared.generated.resources.book_reader_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_paragraph_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_pin_toc
import io.github.marckuku.listentime.shared.generated.resources.book_reader_prev_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_purify_summary
import io.github.marckuku.listentime.shared.generated.resources.book_reader_purify_toggle
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_layout
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_margins
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_style
import io.github.marckuku.listentime.shared.generated.resources.book_reader_tab_typography
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_amoled
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_bg
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_cream
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_custom_new
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_delete
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_fg
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_green
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_is_dark
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_mist
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_name
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_paper
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_sample
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_system
import io.github.marckuku.listentime.shared.generated.resources.book_reader_theme_warm
import io.github.marckuku.listentime.shared.generated.resources.book_reader_title_center
import io.github.marckuku.listentime.shared.generated.resources.book_reader_toc
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_auto
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_label
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_single
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_spread
import io.github.marckuku.listentime.shared.generated.resources.book_reader_unpin_toc
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_bold
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_light
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_medium
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_normal
import io.github.marckuku.listentime.shared.generated.resources.book_settings_page_anim
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch_count
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch_off
import io.github.marckuku.listentime.shared.generated.resources.book_settings_reset_reader
import io.github.marckuku.listentime.shared.generated.resources.book_settings_show_footer
import io.github.marckuku.listentime.shared.generated.resources.book_settings_show_header
import io.github.marckuku.listentime.shared.generated.resources.book_toc_cached
import io.github.marckuku.listentime.shared.generated.resources.book_toc_jump_bottom
import io.github.marckuku.listentime.shared.generated.resources.book_toc_jump_top
import io.github.marckuku.listentime.shared.generated.resources.book_toc_locate_current
import io.github.marckuku.listentime.shared.generated.resources.book_toc_reverse
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_count
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_toc_search_hint
import io.github.marckuku.listentime.shared.generated.resources.book_toc_summary_cached
import io.github.marckuku.listentime.shared.generated.resources.book_tts_auto_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_follow_page
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_section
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
import io.github.marckuku.listentime.shared.generated.resources.bookmark_delete_action
import io.github.marckuku.listentime.shared.generated.resources.listen_empty_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.book_toc_refresh
import io.github.marckuku.listentime.shared.generated.resources.narration_highlight
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_generalize
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_generalize_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_generalizing
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_import_count
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_restore_literal
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_scan_action
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_scan_clean
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_scan_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_scan_title
import io.github.marckuku.listentime.shared.generated.resources.purify_edit
import io.github.marckuku.listentime.shared.generated.resources.purify_hits
import io.github.marckuku.listentime.shared.generated.resources.purify_name
import io.github.marckuku.listentime.shared.generated.resources.purify_new
import io.github.marckuku.listentime.shared.generated.resources.purify_pattern
import io.github.marckuku.listentime.shared.generated.resources.purify_regex
import io.github.marckuku.listentime.shared.generated.resources.purify_replacement
import io.github.marckuku.listentime.shared.generated.resources.purify_scope
import io.github.marckuku.listentime.shared.generated.resources.purify_scope_hint
import io.github.marckuku.listentime.shared.generated.resources.purify_title
import io.github.marckuku.listentime.shared.ui.LocalSharedOpenAiSettings
import io.github.marckuku.listentime.shared.ui.SharedAiRequiredDialog
import io.github.marckuku.listentime.shared.ui.SharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.SharedDialogCheckDot
import io.github.marckuku.listentime.shared.ui.SharedDialogFooter
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.isWideDesktopModal
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.SharedScrollingTabs
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

internal enum class ReaderPanelMode { None, Settings, ReadAloud }
internal enum class ReaderSettingsTab { Style, Typography, Layout, More }

internal data class ReaderBookmarkItem(
    val id: String,
    val chapterIndex: Int,
    val chapterTitle: String,
    val snippet: String,
)

internal fun ReaderFontWeight.toComposeWeight(): FontWeight = when (this) {
    ReaderFontWeight.Light -> FontWeight.Light
    ReaderFontWeight.Normal -> FontWeight.Normal
    ReaderFontWeight.Medium -> FontWeight.Medium
    ReaderFontWeight.Bold -> FontWeight.Bold
}

internal fun parseHexColorOrNull(raw: String): Long? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    return if (clean.length == 6) 0xFF000000L or parsed else parsed
}

internal fun formatHexColor(argb: Long): String {
    val rgb = (argb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')
    return "#$rgb"
}

private fun formatDecimal(value: Float, decimals: Int): String {
    val scale = if (decimals == 1) 10f else 100f
    val scaled = (value * scale).roundToInt()
    val sign = if (scaled < 0) "-" else ""
    val absScaled = abs(scaled)
    val div = scale.toInt()
    val whole = absScaled / div
    val frac = (absScaled % div).toString().padStart(decimals, '0')
    return "$sign$whole.$frac"
}

@Composable
internal fun ReaderTocSidebarContent(
    book: Book,
    chapters: List<BookChapter>,
    currentIndex: Int,
    cachedIndices: Set<Int>,
    isCaching: Boolean,
    bookmarks: List<ReaderBookmarkItem>,
    canPin: Boolean,
    isPinned: Boolean,
    focusSearchNonce: Int,
    requestedTab: Int = 0,
    requestedTabNonce: Int = 0,
    onRefreshChapters: (() -> Unit)? = null,
    onTogglePin: () -> Unit,
    onOpenCache: (() -> Unit)?,
    onDeleteBookmark: (String) -> Unit,
    onSelectChapter: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var drawerTab by remember { mutableIntStateOf(requestedTab.coerceIn(0, 1)) } // 0 = TOC, 1 = Bookmarks
    var query by remember { mutableStateOf("") }
    var reversed by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(requestedTabNonce) {
        if (requestedTabNonce > 0) {
            drawerTab = requestedTab.coerceIn(0, 1)
        }
    }

    val displayed = remember(chapters, query, reversed) {
        val base = if (reversed) chapters.asReversed() else chapters
        val q = query.trim().lowercase()
        if (q.isEmpty()) base else base.filter { it.title.lowercase().contains(q) }
    }
    val currentPosInDisplayed = remember(displayed, currentIndex) {
        displayed.indexOfFirst { it.index == currentIndex }.coerceAtLeast(0)
    }

    LaunchedEffect(drawerTab, chapters.size) {
        if (drawerTab == 0 && displayed.isNotEmpty()) {
            listState.scrollToItem((currentPosInDisplayed - 4).coerceAtLeast(0))
        }
    }

    LaunchedEffect(focusSearchNonce) {
        if (focusSearchNonce > 0) {
            drawerTab = 0
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = book.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val summary = if (!book.isLocal && cachedIndices.isNotEmpty()) {
                        stringResource(Res.string.book_toc_summary_cached, chapters.size, cachedIndices.size)
                    } else {
                        stringResource(Res.string.book_detail_toc_title, chapters.size)
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (drawerTab == 0) {
                    if (onOpenCache != null) {
                        IconButton(onClick = onOpenCache, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (isCaching) SharedIcons.Outlined.Downloading else SharedIcons.Outlined.Download,
                                contentDescription = stringResource(Res.string.book_cache_title),
                                tint = if (isCaching) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (displayed.isNotEmpty()) {
                                scope.launch { listState.animateScrollToItem((currentPosInDisplayed - 4).coerceAtLeast(0)) }
                            }
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = SharedIcons.Outlined.MyLocation,
                            contentDescription = stringResource(Res.string.book_toc_locate_current),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = { reversed = !reversed }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Sort,
                            contentDescription = stringResource(Res.string.book_toc_reverse),
                            tint = if (reversed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (canPin) {
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (isPinned) SharedIcons.Outlined.LeftPanelClose else SharedIcons.Outlined.LeftPanelOpen,
                            contentDescription = stringResource(
                                if (isPinned) Res.string.book_reader_unpin_toc else Res.string.book_reader_pin_toc,
                            ),
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.action_close),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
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
                            text = stringResource(Res.string.listen_empty_bookmarks),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val bmListState = rememberLazyListState()
                    LazyColumn(
                        state = bmListState,
                        modifier = Modifier.fillMaxSize().xmVerticalScrollbar(bmListState),
                    ) {
                        items(bookmarks, key = { it.id }) { bm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .sharedQuietClickable { onSelectChapter(bm.chapterIndex) }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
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
                            SharedMediaHairlineDivider(startIndent = 6.dp)
                        }
                    }
                }
            } else {
                SharedSearchFieldRow(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(Res.string.book_toc_search_hint),
                    onSubmit = {},
                    modifier = Modifier.focusRequester(searchFocusRequester),
                )
                if (query.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.book_toc_search_count, displayed.size),
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (displayed.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.book_toc_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (chapters.isEmpty() && onRefreshChapters != null) {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.book_toc_refresh),
                                    primary = true,
                                    onClick = onRefreshChapters,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(listState),
                        contentPadding = PaddingValues(end = 10.dp, bottom = if (displayed.size > 15) 56.dp else 12.dp),
                    ) {
                        items(displayed, key = { "${it.index}:${it.url}" }) { chapter ->
                            val isCurrent = chapter.index == currentIndex
                            val isCached = chapter.index in cachedIndices
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .sharedQuietClickable(enabled = !chapter.isVolume) {
                                        onSelectChapter(chapter.index)
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    )
                                }
                            }
                            SharedMediaHairlineDivider(startIndent = 17.dp)
                        }
                    }
                }
            }
        }

        // Quick-jump floating pill for long chapter lists (Top / Current / Bottom).
        if (drawerTab == 0 && query.isBlank() && displayed.size > 15) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .xmShadow(XmShadowLevel.Floating, CircleShape),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            SharedIcons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(Res.string.book_toc_jump_top),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch { listState.animateScrollToItem((currentPosInDisplayed - 4).coerceAtLeast(0)) }
                        },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            SharedIcons.Outlined.MyLocation,
                            contentDescription = stringResource(Res.string.book_toc_locate_current),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { scope.launch { listState.animateScrollToItem(displayed.lastIndex) } },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            SharedIcons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(Res.string.book_toc_jump_bottom),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReaderSettingsInspectorContent(
    graph: AppGraph,
    settings: ReaderSettings,
    purificationEnabled: Boolean,
    isDesktopInspector: Boolean,
    onOpenPurifyManager: () -> Unit,
    onScanChapterPurify: (() -> Unit)? = null,
    onClose: () -> Unit,
) {
    var activeTab by remember { mutableStateOf(ReaderSettingsTab.Style) }
    var editingPreset by remember { mutableStateOf<ReaderThemePreset?>(null) }
    var creatingNewPreset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isDesktopInspector) Modifier.heightIn(max = 560.dp) else Modifier.heightIn(max = 380.dp))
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
                Icon(
                    SharedIcons.Outlined.Close,
                    contentDescription = stringResource(Res.string.action_close),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    ReaderInspectorSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.book_reader_theme),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            val activePreset = settings.activePreset()
                            if (activePreset != null) {
                                IconButton(
                                    onClick = {
                                        creatingNewPreset = false
                                        editingPreset = activePreset
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        SharedIcons.Outlined.Edit,
                                        contentDescription = stringResource(Res.string.book_preset_edit),
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = DefaultReaderPresets.SYSTEM_ID) {
                                ReaderThemeSwatchCard(
                                    label = stringResource(Res.string.book_reader_theme_system),
                                    sample = stringResource(Res.string.book_reader_theme_sample),
                                    bgColor = MaterialTheme.colorScheme.surface,
                                    fgColor = MaterialTheme.colorScheme.onSurface,
                                    selected = settings.activePresetId == DefaultReaderPresets.SYSTEM_ID,
                                    onClick = {
                                        graph.books.updateReaderSettings { it.copy(activePresetId = DefaultReaderPresets.SYSTEM_ID) }
                                    },
                                )
                            }
                            items(settings.resolvedPresets(), key = { it.id }) { preset ->
                                val label = presetLabels[preset.id]?.let { stringResource(it) } ?: preset.name.ifBlank { preset.id }
                                ReaderThemeSwatchCard(
                                    label = label,
                                    sample = stringResource(Res.string.book_reader_theme_sample),
                                    bgColor = Color(preset.bgColor),
                                    fgColor = Color(preset.textColor),
                                    selected = settings.activePresetId == preset.id,
                                    onClick = {
                                        graph.books.updateReaderSettings { it.copy(activePresetId = preset.id) }
                                    },
                                )
                            }
                            item(key = "add-custom-preset") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .sharedQuietClickable {
                                            creatingNewPreset = true
                                            editingPreset = ReaderThemePreset(
                                                id = "custom-${currentTimeMillis()}",
                                                name = "",
                                                textColor = 0xFF2B2620L,
                                                bgColor = 0xFFF5EFE6L,
                                                isDark = false,
                                                builtIn = false,
                                            )
                                        }
                                        .padding(2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 62.dp, height = 46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                                RoundedCornerShape(12.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            SharedIcons.Outlined.Add,
                                            contentDescription = stringResource(Res.string.book_preset_new),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = stringResource(Res.string.book_preset_new),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Narration highlight accent
                    ReaderInspectorSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.narration_highlight),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                enabled = settings.ttsHighlightColor != null,
                                onClick = { graph.books.updateReaderSettings { it.copy(ttsHighlightColor = null) } },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(stringResource(Res.string.appearance_color_default))
                            }
                        }
                        val accentChoices = listOf(
                            0xFF00796BL, 0xFF1976D2L, 0xFF7442B9L, 0xFFBB355EL, 0xFFC25408L,
                            0xFF2E7D32L, 0xFF00838FL, 0xFFAD1457L,
                        )
                        val activeAccent = settings.ttsHighlightColor
                            ?: (MaterialTheme.colorScheme.primary.toArgb().toLong() and 0xFFFFFFFFL)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(accentChoices) { colorLong ->
                                val picked = activeAccent == colorLong
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(colorLong))
                                        .border(
                                            width = if (picked) 2.dp else 1.dp,
                                            color = if (picked) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape,
                                        )
                                        .sharedQuietClickable {
                                            graph.books.updateReaderSettings { it.copy(ttsHighlightColor = colorLong) }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (picked) {
                                        Icon(
                                            SharedIcons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (Color(colorLong).luminance() > 0.5f) Color.Black else Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Page turn animation
                    ReaderInspectorSectionCard {
                        Text(
                            text = stringResource(Res.string.book_settings_page_anim),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val anims = listOf(
                            PageAnimMode.Cover to Res.string.book_reader_anim_cover,
                            PageAnimMode.Slide to Res.string.book_reader_anim_slide,
                            PageAnimMode.Fade to Res.string.book_reader_anim_fade,
                            PageAnimMode.Scroll to Res.string.book_reader_anim_scroll,
                            PageAnimMode.None to Res.string.book_reader_anim_none,
                        )
                        val selectedAnim = if (settings.readMode == ReadMode.Scroll) PageAnimMode.Scroll else settings.pageAnim
                        ReaderChoiceRow(
                            options = anims.map { it.first },
                            selected = selectedAnim,
                            label = { mode ->
                                stringResource(anims.first { it.first == mode }.second)
                            },
                            onSelect = { animMode ->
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

                ReaderSettingsTab.Typography -> {
                    ReaderInspectorSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.book_reader_font_size),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = settings.fontSizeSp.roundToInt().toString(),
                                style = MaterialTheme.typography.labelLarge.sharedTabular(),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    graph.books.updateReaderSettings {
                                        it.copy(fontSizeSp = (it.fontSizeSp - 1f).coerceIn(12f, 36f))
                                    }
                                },
                                enabled = settings.fontSizeSp > 12f,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(SharedIcons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            SharedThinSlider(
                                value = settings.fontSizeSp,
                                onValueChange = { v ->
                                    graph.books.updateReaderSettings { it.copy(fontSizeSp = v.roundToInt().toFloat().coerceIn(12f, 36f)) }
                                },
                                valueRange = 12f..36f,
                                label = stringResource(Res.string.book_reader_font_size),
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    graph.books.updateReaderSettings {
                                        it.copy(fontSizeSp = (it.fontSizeSp + 1f).coerceIn(12f, 36f))
                                    }
                                },
                                enabled = settings.fontSizeSp < 36f,
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(SharedIcons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = stringResource(Res.string.book_reader_weight),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val weights = listOf(
                            ReaderFontWeight.Light to Res.string.book_reader_weight_light,
                            ReaderFontWeight.Normal to Res.string.book_reader_weight_normal,
                            ReaderFontWeight.Medium to Res.string.book_reader_weight_medium,
                            ReaderFontWeight.Bold to Res.string.book_reader_weight_bold,
                        )
                        ReaderChoiceRow(
                            options = weights.map { it.first },
                            selected = settings.fontWeight,
                            label = { w -> stringResource(weights.first { it.first == w }.second) },
                            weight = { it.toComposeWeight() },
                            onSelect = { w -> graph.books.updateReaderSettings { it.copy(fontWeight = w) } },
                        )
                    }

                    ReaderInspectorSectionCard {
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_reader_line_spacing),
                            valueText = formatDecimal(settings.lineHeightMultiplier, 2),
                            value = settings.lineHeightMultiplier,
                            valueRange = 1.2f..2.4f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                graph.books.updateReaderSettings { it.copy(lineHeightMultiplier = snapped.coerceIn(1.2f, 2.4f)) }
                            },
                        )
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_reader_paragraph_spacing),
                            valueText = settings.paragraphSpacingDp.roundToInt().toString(),
                            value = settings.paragraphSpacingDp,
                            valueRange = 0f..32f,
                            onValueChange = { v ->
                                graph.books.updateReaderSettings { it.copy(paragraphSpacingDp = v.roundToInt().toFloat()) }
                            },
                        )
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_reader_letter_spacing),
                            valueText = formatDecimal(settings.letterSpacingEm, 2),
                            value = settings.letterSpacingEm,
                            valueRange = -0.02f..0.20f,
                            onValueChange = { v ->
                                val snapped = (v * 100f).roundToInt() / 100f
                                graph.books.updateReaderSettings { it.copy(letterSpacingEm = snapped.coerceIn(-0.02f, 0.20f)) }
                            },
                        )
                    }
                }

                ReaderSettingsTab.Layout -> {
                    ReaderInspectorSectionCard {
                        Text(
                            text = stringResource(Res.string.book_reader_two_page_label),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        ReaderChoiceRow(
                            options = listOf(ReaderTwoPageMode.Auto, ReaderTwoPageMode.Single, ReaderTwoPageMode.Always),
                            selected = settings.twoPageMode,
                            label = { mode ->
                                stringResource(
                                    when (mode) {
                                        ReaderTwoPageMode.Auto -> Res.string.book_reader_two_page_auto
                                        ReaderTwoPageMode.Single -> Res.string.book_reader_two_page_single
                                        ReaderTwoPageMode.Always -> Res.string.book_reader_two_page_spread
                                    },
                                )
                            },
                            onSelect = { mode -> graph.books.updateReaderSettings { it.copy(twoPageMode = mode) } },
                        )

                        Text(
                            text = stringResource(Res.string.book_reader_indent),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        ReaderChoiceRow(
                            options = listOf(0, 1, 2),
                            selected = settings.paragraphIndent.coerceIn(0, 2),
                            label = { indent ->
                                stringResource(
                                    when (indent) {
                                        0 -> Res.string.book_reader_indent_none
                                        1 -> Res.string.book_reader_indent_one
                                        else -> Res.string.book_reader_indent_two
                                    },
                                )
                            },
                            onSelect = { indent -> graph.books.updateReaderSettings { it.copy(paragraphIndent = indent) } },
                        )
                    }

                    ReaderInspectorSectionCard {
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_reader_margin_horizontal),
                            valueText = settings.horizontalPaddingDp.roundToInt().toString(),
                            value = settings.horizontalPaddingDp,
                            valueRange = 12f..48f,
                            onValueChange = { v ->
                                graph.books.updateReaderSettings { it.copy(horizontalPaddingDp = v.roundToInt().toFloat()) }
                            },
                        )
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_reader_margin_top),
                            valueText = settings.topPaddingDp.roundToInt().toString(),
                            value = settings.topPaddingDp,
                            valueRange = 4f..48f,
                            onValueChange = { v ->
                                graph.books.updateReaderSettings { it.copy(topPaddingDp = v.roundToInt().toFloat()) }
                            },
                        )
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_reader_margin_bottom),
                            valueText = settings.bottomPaddingDp.roundToInt().toString(),
                            value = settings.bottomPaddingDp,
                            valueRange = 4f..48f,
                            onValueChange = { v ->
                                graph.books.updateReaderSettings { it.copy(bottomPaddingDp = v.roundToInt().toFloat()) }
                            },
                        )
                    }

                    ReaderInspectorSectionCard {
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
                }

                ReaderSettingsTab.More -> {
                    ReaderInspectorSectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .sharedQuietClickable(onClick = onOpenPurifyManager),
                            ) {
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
                                text = stringResource(Res.string.book_settings_show_header),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            SharedXmSwitch(
                                checked = settings.showHeaderInfo,
                                onCheckedChange = { show ->
                                    graph.books.updateReaderSettings { it.copy(showHeaderInfo = show) }
                                },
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
                                    graph.books.updateReaderSettings { it.copy(showFooterInfo = show) }
                                },
                            )
                        }
                    }

                    ReaderInspectorSectionCard {
                        val prefetchCount = settings.prefetchChapterCount.coerceIn(0, 20)
                        ReaderSliderSettingRow(
                            label = stringResource(Res.string.book_settings_prefetch),
                            valueText = if (prefetchCount == 0) {
                                stringResource(Res.string.book_settings_prefetch_off)
                            } else {
                                stringResource(Res.string.book_settings_prefetch_count, prefetchCount)
                            },
                            value = prefetchCount.toFloat(),
                            valueRange = 0f..20f,
                            onValueChange = { v ->
                                graph.books.updateReaderSettings {
                                    it.copy(prefetchChapterCount = v.roundToInt().coerceIn(0, 20))
                                }
                            },
                        )

                        Text(
                            text = stringResource(Res.string.book_reader_desktop_shortcuts),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onOpenPurifyManager) {
                                Text(stringResource(Res.string.purify_title))
                            }
                            if (onScanChapterPurify != null) {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.ai_purify_scan_action),
                                    trailingIcon = SharedIcons.Outlined.AutoAwesome,
                                    onClick = onScanChapterPurify,
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                // Reset typography/layout fields only, preserving themes, prefetch, and TTS settings.
                                graph.books.updateReaderSettings { cur ->
                                    ReaderSettings(
                                        theme = cur.theme,
                                        activePresetId = cur.activePresetId,
                                        themePresets = cur.themePresets,
                                        pageAnim = cur.pageAnim,
                                        readMode = cur.readMode,
                                        followSystemBrightness = cur.followSystemBrightness,
                                        brightness = cur.brightness,
                                        volumeKeyTurnPage = cur.volumeKeyTurnPage,
                                        keepScreenOn = cur.keepScreenOn,
                                        immersiveStatusBar = cur.immersiveStatusBar,
                                        prefetchChapterCount = cur.prefetchChapterCount,
                                        cacheConcurrency = cur.cacheConcurrency,
                                        ttsHighlightColor = cur.ttsHighlightColor,
                                        ttsEngineType = cur.ttsEngineType,
                                        ttsSystemEnginePkg = cur.ttsSystemEnginePkg,
                                        ttsSystemVoiceName = cur.ttsSystemVoiceName,
                                        ttsHttpSourceId = cur.ttsHttpSourceId,
                                        ttsSpeechRate = cur.ttsSpeechRate,
                                        ttsPitch = cur.ttsPitch,
                                        ttsAutoNextChapter = cur.ttsAutoNextChapter,
                                        ttsFollowPage = cur.ttsFollowPage,
                                    )
                                }
                            },
                        ) {
                            Text(stringResource(Res.string.book_settings_reset_reader))
                        }
                    }
                }
            }
        }
    }

    editingPreset?.let { preset ->
        ReaderThemePresetDialog(
            initial = preset,
            isNew = creatingNewPreset,
            onDismiss = { editingPreset = null },
            onSave = { updated, asNew ->
                graph.books.updateReaderSettings { cur ->
                    val existing = cur.resolvedPresets()
                    val nextList = if (asNew || existing.none { it.id == updated.id }) {
                        val copy = updated.copy(id = "custom-${currentTimeMillis()}", builtIn = false)
                        return@updateReaderSettings cur.copy(
                            activePresetId = copy.id,
                            themePresets = existing + copy,
                        )
                    } else {
                        existing.map { if (it.id == updated.id) updated else it }
                    }
                    cur.copy(activePresetId = updated.id, themePresets = nextList)
                }
                editingPreset = null
            },
            onDelete = if (!creatingNewPreset && !preset.builtIn) ({
                graph.books.updateReaderSettings { cur ->
                    val nextList = cur.resolvedPresets().filterNot { it.id == preset.id }
                    val nextActive = if (cur.activePresetId == preset.id) {
                        nextList.firstOrNull()?.id ?: DefaultReaderPresets.SYSTEM_ID
                    } else {
                        cur.activePresetId
                    }
                    cur.copy(activePresetId = nextActive, themePresets = nextList)
                }
                editingPreset = null
            }) else null,
        )
    }
}

@Composable
private fun ReaderThemeSwatchCard(
    label: String,
    sample: String,
    bgColor: Color,
    fgColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .sharedQuietClickable(onClick = onClick)
            .padding(2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 62.dp, height = 46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bgColor)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = sample,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = fgColor,
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        SharedIcons.Outlined.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(64.dp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ReaderInspectorSectionCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
private fun <T> ReaderChoiceRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    weight: (T) -> FontWeight = { FontWeight.Medium },
    onSelect: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            val bg = animateSharedColor(
                if (active) colors.primaryContainer else colors.surfaceContainer,
                label = "readerChoiceBg",
            )
            val fg = animateSharedColor(
                if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
                label = "readerChoiceFg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .sharedQuietSelectable(selected = active, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    color = fg,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.SemiBold else weight(option),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ReaderSliderSettingRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.sharedTabular(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        SharedThinSlider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            label = label,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ReaderThemePresetDialog(
    initial: ReaderThemePreset,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ReaderThemePreset, Boolean) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var bgHex by remember(initial) { mutableStateOf(formatHexColor(initial.bgColor)) }
    var fgHex by remember(initial) { mutableStateOf(formatHexColor(initial.textColor)) }
    var darkPaper by remember(initial) { mutableStateOf(initial.isDark) }
    val bgColorLong = parseHexColorOrNull(bgHex)
    val fgColorLong = parseHexColorOrNull(fgHex)
    val canSubmit = name.isNotBlank() && bgColorLong != null && fgColorLong != null

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(if (isNew) Res.string.book_reader_theme_custom_new else Res.string.book_preset_edit),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (bgColorLong != null && fgColorLong != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(bgColorLong),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    isError = bgColorLong == null,
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = fgHex,
                    onValueChange = { fgHex = it },
                    label = stringResource(Res.string.book_reader_theme_fg),
                    isError = fgColorLong == null,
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
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(Res.string.book_reader_theme_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!isNew && initial.builtIn) {
                    TextButton(
                        enabled = canSubmit,
                        onClick = {
                            onSave(
                                initial.copy(
                                    name = name.trim(),
                                    bgColor = bgColorLong ?: return@TextButton,
                                    textColor = fgColorLong ?: return@TextButton,
                                    isDark = darkPaper,
                                    builtIn = false,
                                ),
                                true,
                            )
                        },
                    ) {
                        Text(stringResource(Res.string.book_preset_save_as_new))
                    }
                }
                Button(
                    enabled = canSubmit,
                    onClick = {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                bgColor = bgColorLong ?: return@Button,
                                textColor = fgColorLong ?: return@Button,
                                isDark = darkPaper,
                            ),
                            isNew,
                        )
                    },
                ) {
                    Text(stringResource(if (isNew) Res.string.action_confirm else Res.string.book_preset_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun ReaderReadAloudInspectorContent(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    state: SharedBookNarrationState,
    voices: List<io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo>,
    settings: ReaderSettings,
    isDesktopInspector: Boolean,
    onStartHere: () -> Unit,
    onClose: () -> Unit,
    onOpenFullscreenPlayer: (() -> Unit)? = null,
    onOpenAiSettings: (() -> Unit)? = null,
) {
    val httpTtsSources by graph.books.httpTtsSources.collectAsState()
    val httpConfigVersion by graph.books.httpTtsConfigVersion.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()
    var showVoiceManager by remember { mutableStateOf(false) }
    var showCastManager by remember { mutableStateOf(false) }
    val activeHttpSource = remember(httpTtsSources, settings.ttsHttpSourceId, httpConfigVersion) {
        if (settings.ttsEngineType == TtsEngineType.Http) {
            settings.ttsHttpSourceId?.let { id -> httpTtsSources.firstOrNull { it.id == id } }
                ?: httpTtsSources.firstOrNull()
        } else {
            null
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isDesktopInspector) Modifier.heightIn(max = 560.dp) else Modifier.heightIn(max = 380.dp))
            .xmVerticalScroll(rememberScrollState())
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
                val subtitleLine = buildString {
                    if (!state.currentSpeaker.isNullOrBlank()) {
                        append(state.currentSpeaker)
                        if (state.chapterTitle.isNotBlank()) append(" · ") // ui-text: data
                    }
                    append(state.chapterTitle)
                }
                if (subtitleLine.isNotBlank()) {
                    Text(
                        text = subtitleLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (state.active) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_tts_stop),
                    danger = true,
                    onClick = narration::stop,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                Icon(
                    SharedIcons.Outlined.Close,
                    contentDescription = stringResource(Res.string.action_close),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Quick entry strip: Fullscreen Narration Player / Voice Manager / Book Cast
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.active && onOpenFullscreenPlayer != null) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.player_open),
                    primary = true,
                    onClick = {
                        onClose()
                        onOpenFullscreenPlayer()
                    },
                )
            }
            SharedSettingsPillButton(
                label = stringResource(Res.string.book_tts_manage_engines),
                neutral = true,
                onClick = { showVoiceManager = true },
            )
            if (state.active && aiConfig.isConfigured && aiConfig.multiRoleEnabled && state.bookUrl.isNotBlank()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.ai_cast_tab_roles),
                    neutral = true,
                    onClick = { showCastManager = true },
                )
            }
        }

        if (state.multiRoleAnalyzing) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (state.multiRoleProgressTotal > 0) {
                        stringResource(
                            Res.string.ai_multi_role_analyzing_progress,
                            state.multiRoleProgressDone,
                            state.multiRoleProgressTotal,
                        )
                    } else {
                        stringResource(Res.string.ai_multi_role_analyzing)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        state.error?.takeIf { it.isNotBlank() }?.let { errText ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${stringResource(Res.string.book_tts_error)} · $errText", // ui-text: data
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Transport controls: Prev Chapter / Prev Para / Play-Pause / Next Para / Next Chapter
        ReaderInspectorSectionCard {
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
        }

        // Continuous speech rate slider (0.5x - 3.0x, step 0.1x) + 5 presets + sleep timer
        ReaderInspectorSectionCard {
            ReaderSliderSettingRow(
                label = stringResource(Res.string.book_tts_speed),
                valueText = "${formatDecimal(state.speechRate, 1)}×", // ui-text: data
                value = state.speechRate,
                valueRange = 0.5f..3.0f,
                onValueChange = { v ->
                    val snapped = (v * 10f).roundToInt() / 10f
                    narration.setSpeechRate(snapped.coerceIn(0.5f, 3.0f))
                },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf(0.8f, 1.0f, 1.2f, 1.5f, 2.0f)) { rate ->
                    val selected = abs(state.speechRate - rate) < 0.04f
                    BookFilterPill(
                        label = "${formatDecimal(rate, 1)}×", // ui-text: data
                        selected = selected,
                        onClick = { narration.setSpeechRate(rate) },
                    )
                }
            }

            // Sleep timer (Off / 15m / 30m / 60m / After chapter) — fixed per-preset highlight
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
                        selected = state.sleepTimer.active && !state.stopAfterChapter && state.sleepPresetMinutes == mins,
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

        if (voices.isNotEmpty() || httpTtsSources.isNotEmpty() || (activeHttpSource != null && activeHttpSource.speakers.isNotEmpty())) {
            ReaderInspectorSectionCard {
                if (voices.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_tts_system_voice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            BookFilterPill(
                                label = stringResource(Res.string.book_tts_system_default),
                                selected = settings.ttsEngineType == TtsEngineType.System && state.voiceName.isBlank(),
                                onClick = { narration.selectSystemVoice("") },
                            )
                        }
                        items(voices.take(18), key = { "${it.name}:${it.localeTag}" }) { voice ->
                            BookFilterPill(
                                label = voice.displayName,
                                selected = settings.ttsEngineType == TtsEngineType.System && state.voiceName == voice.name,
                                onClick = { narration.selectSystemVoice(voice.name) },
                            )
                        }
                    }
                }

                if (httpTtsSources.isNotEmpty()) {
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
                                onClick = { narration.selectHttpTtsSource(src.id) },
                            )
                        }
                    }
                }

                if (activeHttpSource != null && activeHttpSource.speakers.isNotEmpty()) {
                    val activeSpeaker = remember(activeHttpSource, httpConfigVersion) { activeHttpSource.activeSpeaker() }
                    Text(
                        text = stringResource(Res.string.book_tts_http_pick_speaker),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(activeHttpSource.speakers.take(24), key = { it.toneID }) { sp ->
                            BookFilterPill(
                                label = sp.speakerName,
                                selected = activeSpeaker?.toneID == sp.toneID,
                                onClick = {
                                    graph.books.selectHttpTtsSpeaker(activeHttpSource, sp.toneID)
                                    narration.onHttpTtsConfigChanged()
                                },
                            )
                        }
                    }
                }
            }
        }

        val multiRoleAiReason = sharedAiRequirementReason(aiConfig)
        val multiRoleActive = multiRoleAiReason == null && aiConfig.multiRoleEnabled
        var multiRoleAiPrompt by remember { mutableStateOf<SharedAiRequirementReason?>(null) }

        ReaderInspectorSectionCard {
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
                    checked = multiRoleActive,
                    onCheckedChange = { enabled ->
                        if (enabled && multiRoleAiReason != null) {
                            multiRoleAiPrompt = multiRoleAiReason
                        } else {
                            graph.aiSettings.update { it.copy(multiRoleEnabled = enabled) }
                            narration.refreshMultiRoleBindings(requeue = true)
                        }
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
        multiRoleAiPrompt?.let { reason ->
            SharedAiRequiredDialog(
                reason = reason,
                featureName = stringResource(Res.string.ai_multi_role_title),
                onDismiss = { multiRoleAiPrompt = null },
                onBeforeNavigate = onClose,
                onOpenSettings = onOpenAiSettings ?: LocalSharedOpenAiSettings.current,
            )
        }
    }

    if (showVoiceManager) {
        SharedBookTtsManagerDialog(
            graph = graph,
            narration = narration,
            onOpenAiSettings = onOpenAiSettings,
            onDismiss = { showVoiceManager = false },
        )
    }

    if (showCastManager && state.bookUrl.isNotBlank()) {
        SharedBookCastManagerDialog(
            graph = graph,
            narration = narration,
            bookUrl = state.bookUrl,
            bookName = state.bookName,
            onDismiss = { showCastManager = false },
        )
    }
}

@Composable
internal fun ReaderQuickPurifyDialog(
    bookName: String,
    initialPattern: String,
    onSave: (SharedPurifyRule) -> Unit,
    onDismiss: () -> Unit,
    graph: AppGraph? = null,
    book: Book? = null,
    chapter: BookChapter? = null,
    rawChapterBody: String? = null,
    onOpenAiSettings: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val aiConfig = graph?.aiSettings?.config?.collectAsState()?.value
    val smartGenReason = sharedAiRequirementReason(aiConfig, featureEnabled = aiConfig?.smartPurifyEnabled == true)
    val hasChapterContext = graph != null && book != null && chapter != null && !rawChapterBody.isNullOrBlank()

    var name by remember(initialPattern) { mutableStateOf(initialPattern.take(24)) }
    var pattern by remember(initialPattern) { mutableStateOf(initialPattern) }
    var replacement by remember(initialPattern) { mutableStateOf("") }
    var scopeText by remember(bookName) { mutableStateOf(bookName) }
    var isRegex by remember(initialPattern) { mutableStateOf(false) }

    var generalizing by remember(initialPattern) { mutableStateOf(false) }
    var preGeneralizeSnapshot by remember(initialPattern) { mutableStateOf<SharedPurifyRule?>(null) }
    var smartResult by remember(initialPattern) { mutableStateOf<SharedSmartPurifyCandidate?>(null) }
    var smartError by remember(initialPattern) { mutableStateOf(false) }
    var promptGenReason by remember { mutableStateOf<SharedAiRequirementReason?>(null) }

    val patternValid = pattern.isNotEmpty() && (!isRegex || runCatching { Regex(pattern) }.isSuccess)
    val wide = isWideDesktopModal()

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 560.dp,
        maxHeight = 600.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(if (initialPattern.isBlank()) Res.string.purify_new else Res.string.purify_edit),
            onDismiss = onDismiss,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SharedXmTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(Res.string.purify_name),
                modifier = Modifier.fillMaxWidth(),
            )
            if (hasChapterContext) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.purify_pattern),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (generalizing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text(
                                text = stringResource(Res.string.ai_purify_generalizing),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else if (preGeneralizeSnapshot != null) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.ai_purify_restore_literal),
                            neutral = true,
                            onClick = {
                                preGeneralizeSnapshot?.let { snap ->
                                    name = snap.name
                                    pattern = snap.pattern
                                    replacement = snap.replacement
                                    scopeText = snap.scope.orEmpty()
                                    isRegex = snap.isRegex
                                }
                                preGeneralizeSnapshot = null
                                smartResult = null
                                smartError = false
                            },
                        )
                    } else {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.ai_purify_generalize),
                            trailingIcon = SharedIcons.Outlined.AutoAwesome,
                            enabled = smartGenReason != null || pattern.isNotBlank(),
                            onClick = {
                                if (smartGenReason != null) {
                                    promptGenReason = smartGenReason
                                    return@SharedSettingsPillButton
                                }
                                val g = graph ?: return@SharedSettingsPillButton
                                val b = book ?: return@SharedSettingsPillButton
                                val c = chapter ?: return@SharedSettingsPillButton
                                val body = rawChapterBody ?: return@SharedSettingsPillButton
                                val snap = SharedPurifyRule(
                                    name = name,
                                    pattern = pattern,
                                    replacement = replacement,
                                    scope = scopeText,
                                    isRegex = isRegex,
                                )
                                generalizing = true
                                smartError = false
                                scope.launch {
                                    val res = g.books.smartGeneralizePurifyRule(b, c, body, snap.pattern)
                                    generalizing = false
                                    res.onSuccess { verified ->
                                        preGeneralizeSnapshot = snap
                                        smartResult = verified
                                        name = verified.rule.name
                                        pattern = verified.rule.pattern
                                        replacement = verified.rule.replacement
                                        scopeText = verified.rule.scope.orEmpty()
                                        isRegex = verified.rule.isRegex
                                    }.onFailure {
                                        smartError = true
                                    }
                                }
                            },
                        )
                    }
                }
            }
            SharedXmTextField(
                value = pattern,
                onValueChange = { pattern = it; smartError = false },
                label = if (hasChapterContext) null else stringResource(Res.string.purify_pattern),
                placeholder = if (hasChapterContext) stringResource(Res.string.purify_pattern) else null,
                isError = pattern.isNotEmpty() && !patternValid,
                modifier = Modifier.fillMaxWidth(),
            )
            if (smartError) {
                Text(
                    text = stringResource(Res.string.ai_purify_generalize_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            smartResult?.let { verified ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.purify_hits, verified.hitCount),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (verified.sampleMatch.isNotBlank()) {
                            Text(
                                text = verified.sampleMatch,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SharedXmTextField(
                        value = replacement,
                        onValueChange = { replacement = it },
                        label = stringResource(Res.string.purify_replacement),
                        modifier = Modifier.weight(1f),
                    )
                    SharedXmTextField(
                        value = scopeText,
                        onValueChange = { scopeText = it },
                        label = stringResource(Res.string.purify_scope),
                        placeholder = stringResource(Res.string.purify_scope_hint),
                        imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                SharedXmTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    label = stringResource(Res.string.purify_replacement),
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = scopeText,
                    onValueChange = { scopeText = it },
                    label = stringResource(Res.string.purify_scope),
                    placeholder = stringResource(Res.string.purify_scope_hint),
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = stringResource(Res.string.purify_regex), style = MaterialTheme.typography.bodyMedium)
                SharedXmSwitch(checked = isRegex, onCheckedChange = { isRegex = it })
            }
        }

        SharedDialogFooter(
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = onDismiss,
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    enabled = patternValid && !generalizing,
                    onClick = {
                        onSave(
                            SharedPurifyRule(
                                name = name.trim().ifBlank { pattern.take(24) },
                                pattern = pattern,
                                replacement = replacement,
                                scope = scopeText.trim().takeIf { it.isNotEmpty() },
                                isEnabled = true,
                                isRegex = isRegex,
                            ),
                        )
                        onDismiss()
                    },
                )
            },
        )
    }

    promptGenReason?.let { reason ->
        SharedAiRequiredDialog(
            reason = reason,
            featureName = stringResource(Res.string.ai_purify_generalize),
            onDismiss = { promptGenReason = null },
            onBeforeNavigate = onDismiss,
            onOpenSettings = onOpenAiSettings ?: LocalSharedOpenAiSettings.current,
        )
    }
}

@Composable
internal fun ReaderSmartPurifyScanDialog(
    graph: AppGraph,
    book: Book,
    chapter: BookChapter,
    rawChapterBody: String,
    onImportRules: (List<SharedPurifyRule>) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    var loading by remember(book.bookUrl, chapter.url) { mutableStateOf(true) }
    var failed by remember(book.bookUrl, chapter.url) { mutableStateOf(false) }
    var candidates by remember(book.bookUrl, chapter.url) { mutableStateOf<List<SharedSmartPurifyCandidate>>(emptyList()) }
    var selectedIds by remember(book.bookUrl, chapter.url) { mutableStateOf<Set<Long>>(emptySet()) }
    var attempt by remember(book.bookUrl, chapter.url) { mutableIntStateOf(0) }

    LaunchedEffect(book.bookUrl, chapter.url, attempt) {
        loading = true
        failed = false
        val res = graph.books.smartScanChapterPurify(book, chapter, rawChapterBody)
        loading = false
        res.onSuccess { list ->
            candidates = list
            selectedIds = list.mapTo(linkedSetOf()) { it.rule.id }
        }.onFailure {
            failed = true
        }
    }

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 600.dp,
        maxHeight = 600.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(Res.string.ai_purify_scan_title),
            countBadge = candidates.size.takeIf { !loading && !failed && it > 0 },
            supporting = chapter.title.takeIf { it.isNotBlank() },
            onDismiss = onDismiss,
        )

        when {
            loading -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(Res.string.ai_purify_generalizing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            failed -> Text(
                text = stringResource(Res.string.ai_purify_scan_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            candidates.isEmpty() -> Text(
                text = stringResource(Res.string.ai_purify_scan_clean),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            else -> {
                val scanListState = rememberLazyListState()
                LazyColumn(
                    state = scanListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 380.dp)
                        .xmVerticalScrollbar(scanListState),
                    contentPadding = PaddingValues(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(candidates, key = { it.rule.id }) { item ->
                        val checked = item.rule.id in selectedIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                palette.cardSurface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .sharedQuietClickable {
                                    selectedIds = if (checked) selectedIds - item.rule.id else selectedIds + item.rule.id
                                },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SharedDialogCheckDot(selected = checked)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = item.rule.name.ifBlank { item.rule.pattern.take(24) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = stringResource(Res.string.purify_hits, item.hitCount),
                                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = item.rule.pattern,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.sampleMatch.isNotBlank()) {
                                        Text(
                                            text = item.sampleMatch,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SharedDialogFooter(
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = onDismiss,
                )
                when {
                    failed -> SharedSettingsPillButton(
                        label = stringResource(Res.string.action_confirm),
                        primary = true,
                        onClick = { attempt++ },
                    )
                    candidates.isNotEmpty() -> SharedSettingsPillButton(
                        label = stringResource(Res.string.ai_purify_import_count, selectedIds.size),
                        primary = true,
                        enabled = selectedIds.isNotEmpty(),
                        onClick = {
                            val picked = candidates.filter { it.rule.id in selectedIds }.map { it.rule }
                            onImportRules(picked)
                            onDismiss()
                        },
                    )
                    else -> SharedSettingsPillButton(
                        label = stringResource(Res.string.action_confirm),
                        primary = true,
                        enabled = !loading,
                        onClick = onDismiss,
                    )
                }
            },
        )
    }
}
