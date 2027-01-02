package io.github.marckuku.listentime.shared.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import io.github.marckuku.listentime.core.book.model.PageAnimMode
import io.github.marckuku.listentime.core.book.model.ReadMode
import io.github.marckuku.listentime.core.book.model.ReaderFontWeight
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.ReaderTwoPageMode
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.book.narration.ExtraVoiceMode
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedDetailScrollColumn
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.book.SharedBookNarrationCoordinator
import io.github.marckuku.listentime.shared.book.SharedBookSourcesScreen
import io.github.marckuku.listentime.shared.book.SharedPurifyRule
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_split_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_unified_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_empty_summary
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_summary
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_cover
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_fade
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_none
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_scroll
import io.github.marckuku.listentime.shared.generated.resources.book_reader_anim_slide
import io.github.marckuku.listentime.shared.generated.resources.book_reader_font_size
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_none
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_one
import io.github.marckuku.listentime.shared.generated.resources.book_reader_indent_two
import io.github.marckuku.listentime.shared.generated.resources.book_reader_justify
import io.github.marckuku.listentime.shared.generated.resources.book_reader_keep_screen_on
import io.github.marckuku.listentime.shared.generated.resources.book_reader_letter_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_line_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_margin_horizontal
import io.github.marckuku.listentime.shared.generated.resources.book_reader_paragraph_spacing
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_auto
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_label
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_single
import io.github.marckuku.listentime.shared.generated.resources.book_reader_two_page_spread
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_bold
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_light
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_medium
import io.github.marckuku.listentime.shared.generated.resources.book_reader_weight_normal
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_clear_body
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_clear_title
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_concurrency
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_concurrency_value
import io.github.marckuku.listentime.shared.generated.resources.book_settings_cache_count_zero
import io.github.marckuku.listentime.shared.generated.resources.book_settings_concurrency_hint
import io.github.marckuku.listentime.shared.generated.resources.book_settings_immersive
import io.github.marckuku.listentime.shared.generated.resources.book_settings_offline_cache
import io.github.marckuku.listentime.shared.generated.resources.book_settings_page_anim
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch_count
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch_hint
import io.github.marckuku.listentime.shared.generated.resources.book_settings_prefetch_off
import io.github.marckuku.listentime.shared.generated.resources.book_settings_preview_adjust
import io.github.marckuku.listentime.shared.generated.resources.book_settings_preview_label
import io.github.marckuku.listentime.shared.generated.resources.book_settings_preview_sample
import io.github.marckuku.listentime.shared.generated.resources.book_settings_reset_done
import io.github.marckuku.listentime.shared.generated.resources.book_settings_reset_reader
import io.github.marckuku.listentime.shared.generated.resources.book_settings_section_cache
import io.github.marckuku.listentime.shared.generated.resources.book_settings_section_layout
import io.github.marckuku.listentime.shared.generated.resources.book_settings_section_sources
import io.github.marckuku.listentime.shared.generated.resources.book_settings_show_footer
import io.github.marckuku.listentime.shared.generated.resources.book_settings_sources_empty
import io.github.marckuku.listentime.shared.generated.resources.book_settings_sources_hint
import io.github.marckuku.listentime.shared.generated.resources.book_sources_title
import io.github.marckuku.listentime.shared.generated.resources.book_tts_auto_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_http
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_system
import io.github.marckuku.listentime.shared.generated.resources.book_tts_follow_page
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_section
import io.github.marckuku.listentime.shared.generated.resources.book_tts_pitch
import io.github.marckuku.listentime.shared.generated.resources.book_tts_settings_title
import io.github.marckuku.listentime.shared.generated.resources.book_tts_speed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_summary_http
import io.github.marckuku.listentime.shared.generated.resources.book_tts_summary_multi_role
import io.github.marckuku.listentime.shared.generated.resources.book_tts_summary_system
import io.github.marckuku.listentime.shared.generated.resources.purify_after
import io.github.marckuku.listentime.shared.generated.resources.purify_before
import io.github.marckuku.listentime.shared.generated.resources.purify_default
import io.github.marckuku.listentime.shared.generated.resources.purify_delete
import io.github.marckuku.listentime.shared.generated.resources.purify_duplicate
import io.github.marckuku.listentime.shared.generated.resources.purify_edit
import io.github.marckuku.listentime.shared.generated.resources.purify_empty
import io.github.marckuku.listentime.shared.generated.resources.purify_export_rules
import io.github.marckuku.listentime.shared.generated.resources.purify_import
import io.github.marckuku.listentime.shared.generated.resources.purify_input
import io.github.marckuku.listentime.shared.generated.resources.purify_name
import io.github.marckuku.listentime.shared.generated.resources.purify_new
import io.github.marckuku.listentime.shared.generated.resources.purify_pattern
import io.github.marckuku.listentime.shared.generated.resources.purify_preview
import io.github.marckuku.listentime.shared.generated.resources.purify_regex
import io.github.marckuku.listentime.shared.generated.resources.purify_replacement
import io.github.marckuku.listentime.shared.generated.resources.purify_scope
import io.github.marckuku.listentime.shared.generated.resources.purify_scope_hint
import io.github.marckuku.listentime.shared.generated.resources.purify_summary
import io.github.marckuku.listentime.shared.generated.resources.purify_title
import io.github.marckuku.listentime.shared.generated.resources.settings_action_clear
import io.github.marckuku.listentime.shared.generated.resources.settings_book_settings
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedDialogFooter
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedSegmentedSettingsCard
import io.github.marckuku.listentime.shared.ui.isWideDesktopModal
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedPageSlideSpec
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedBackTransform
import io.github.marckuku.listentime.shared.ui.sharedOpenTransform
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class BookSettingsSubPage {
    Overview,
    Sources,
    Purify,
    Tts,
}

private fun PageAnimMode.labelRes(): StringResource = when (this) {
    PageAnimMode.Cover -> Res.string.book_reader_anim_cover
    PageAnimMode.Slide -> Res.string.book_reader_anim_slide
    PageAnimMode.Fade -> Res.string.book_reader_anim_fade
    PageAnimMode.Scroll -> Res.string.book_reader_anim_scroll
    PageAnimMode.None -> Res.string.book_reader_anim_none
}

private fun PageAnimMode.icon(): ImageVector = when (this) {
    PageAnimMode.Cover -> SharedIcons.Outlined.FlipToFront
    PageAnimMode.Slide -> SharedIcons.Outlined.ViewCarousel
    PageAnimMode.Fade -> SharedIcons.Outlined.BlurOn
    PageAnimMode.Scroll -> SharedIcons.Outlined.SwapVert
    PageAnimMode.None -> SharedIcons.Outlined.Block
}

/**
 * Full Reading settings panel matching Android `BookSettingsScreen`:
 * Book sources, text cleanup rule manager & editor, Read-aloud/HTTP TTS settings, live typography preview,
 * 5 page-turn animations, two-page layout, preload & cache concurrency, and chapter cache size/clear.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedBookSettingsPanel(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator? = null,
    onRequestImportSourceFile: (() -> Unit)? = null,
    onShowMessage: ((String) -> Unit)? = null,
    openTtsRequestId: Int = 0,
    modifier: Modifier = Modifier,
) {
    val sources by graph.books.sources.collectAsState()
    val httpTtsSources by graph.books.httpTtsSources.collectAsState()
    val voicePool by graph.books.voicePool.collectAsState()
    val settings by graph.books.readerSettings.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()
    val purifyEnabled by graph.books.purificationEnabled.collectAsState()
    val removeDup by graph.books.removeDuplicateTitle.collectAsState()
    val purifyRules by graph.books.purificationRules.collectAsState()
    val cacheVersion by graph.books.chapterCacheVersion.collectAsState()

    val scope = rememberCoroutineScope()
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()

    var subPage by rememberSaveable { mutableStateOf(BookSettingsSubPage.Overview) }
    var lastHandledTtsRequest by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(openTtsRequestId) {
        if (openTtsRequestId > lastHandledTtsRequest) {
            lastHandledTtsRequest = openTtsRequestId
            subPage = BookSettingsSubPage.Tts
        }
    }
    var cacheBytes by remember { mutableLongStateOf(0L) }
    var showTypographyDialog by rememberSaveable { mutableStateOf(false) }
    var showAnimDialog by rememberSaveable { mutableStateOf(false) }
    var showPrefetchDialog by rememberSaveable { mutableStateOf(false) }
    var showConcurrencyDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(subPage, cacheVersion) {
        if (subPage == BookSettingsSubPage.Overview) {
            cacheBytes = runCatching { graph.books.chapterCacheTotalBytes() }.getOrDefault(0L)
        }
    }

    SharedBackHandler(enabled = subPage != BookSettingsSubPage.Overview) {
        subPage = BookSettingsSubPage.Overview
    }

    AnimatedContent(
        targetState = subPage,
        transitionSpec = {
            if (!animate) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else if (targetState != BookSettingsSubPage.Overview) {
                sharedOpenTransform(1, slideSpec, motion.defaultEffectsSpec())
            } else {
                sharedBackTransform(1, slideSpec, motion.defaultEffectsSpec())
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "bookSettingsDrillIn",
    ) { page ->
        when (page) {
            BookSettingsSubPage.Sources -> {
                SharedBookSourcesScreen(
                    graph = graph,
                    onBack = { subPage = BookSettingsSubPage.Overview },
                    onRequestImportFile = onRequestImportSourceFile,
                )
            }
            BookSettingsSubPage.Purify -> {
                SharedBookPurifySubPage(
                    enabled = purifyEnabled,
                    removeDuplicateTitle = removeDup,
                    rules = purifyRules,
                    onBack = { subPage = BookSettingsSubPage.Overview },
                    onToggleEnabled = graph.books::setPurificationEnabled,
                    onToggleDuplicate = graph.books::setRemoveDuplicateTitle,
                    onSaveRule = graph.books::savePurifyRule,
                    onToggleRule = graph.books::togglePurifyRule,
                    onDeleteRule = graph.books::deletePurifyRule,
                    onImportRules = graph.books::importPurifyRules,
                    onExportRules = graph.books::exportPurifyRules,
                )
            }
            BookSettingsSubPage.Tts -> {
                SharedBookTtsSubPage(
                    graph = graph,
                    narration = narration,
                    settings = settings,
                    httpSources = httpTtsSources,
                    onBack = { subPage = BookSettingsSubPage.Overview },
                    onUpdateSettings = graph.books::updateReaderSettings,
                )
            }
            BookSettingsSubPage.Overview -> {
                val enabledTextSources = remember(sources) { sources.count { it.enabled && it.isTextSource() } }
                val activeHttpTts = settings.ttsHttpSourceId?.let { id -> httpTtsSources.firstOrNull { it.id == id } }
                val rateTenths = (settings.ttsSpeechRate * 10f).roundToInt().coerceAtLeast(1)
                val rateLabel = "${rateTenths / 10}.${rateTenths % 10}"
                val poolModeLabel = stringResource(
                    if (voicePool.extraVoiceMode == ExtraVoiceMode.SplitByGender) {
                        Res.string.ai_voice_extra_split_short
                    } else {
                        Res.string.ai_voice_extra_unified_short
                    },
                )
                val poolSummary = if (voicePool.configuredCount > 0) {
                    stringResource(Res.string.ai_voice_pool_summary, voicePool.configuredCount, poolModeLabel)
                } else {
                    stringResource(Res.string.ai_voice_pool_empty_summary, poolModeLabel)
                }
                val ttsSummary = when {
                    aiConfig.isConfigured && aiConfig.multiRoleEnabled ->
                        stringResource(Res.string.book_tts_summary_multi_role, poolSummary, rateLabel)
                    settings.ttsEngineType == TtsEngineType.Http && activeHttpTts != null -> {
                        val spk = activeHttpTts.activeSpeaker()
                        val name = if (spk != null) "${activeHttpTts.name} · ${spk.speakerName}" else activeHttpTts.name
                        stringResource(Res.string.book_tts_summary_http, name, rateLabel)
                    }
                    else -> stringResource(Res.string.book_tts_summary_system, rateLabel)
                }

                SharedDetailScrollColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.settings_book_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )

                    SharedSplicedSettingsGroup(label = stringResource(Res.string.book_settings_section_sources)) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.LibraryBooks,
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.book_sources_title),
                                supporting = if (sources.isEmpty()) {
                                    stringResource(Res.string.book_settings_sources_empty)
                                } else {
                                    stringResource(Res.string.book_settings_sources_hint, enabledTextSources, sources.size)
                                },
                                showChevron = true,
                                onClick = { subPage = BookSettingsSubPage.Sources },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.AutoAwesome,
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.purify_title),
                                supporting = stringResource(
                                    Res.string.purify_summary,
                                    purifyRules.count { it.isEnabled },
                                    purifyRules.size,
                                ),
                                showChevron = true,
                                onClick = { subPage = BookSettingsSubPage.Purify },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Headphones,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.book_tts_settings_title),
                                supporting = ttsSummary,
                                showChevron = true,
                                onClick = { subPage = BookSettingsSubPage.Tts },
                            )
                        }
                    }

                    SharedSplicedSettingsGroup(label = stringResource(Res.string.book_settings_section_layout)) {
                        item { shape ->
                            SharedReaderLayoutPreviewCard(
                                shape = shape,
                                settings = settings,
                                onAdjust = { showTypographyDialog = true },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = settings.pageAnim.icon(),
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.book_settings_page_anim),
                                endValue = stringResource(settings.pageAnim.labelRes()),
                                showDropdownCaret = true,
                                onClick = { showAnimDialog = true },
                            )
                        }
                        item { shape ->
                            SharedSegmentedSettingsCard(
                                shape = shape,
                                icon = SharedIcons.Outlined.MenuBook,
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.book_reader_two_page_label),
                                labels = listOf(
                                    stringResource(Res.string.book_reader_two_page_auto),
                                    stringResource(Res.string.book_reader_two_page_single),
                                    stringResource(Res.string.book_reader_two_page_spread),
                                ),
                                selected = when (settings.twoPageMode) {
                                    ReaderTwoPageMode.Auto -> 0
                                    ReaderTwoPageMode.Single -> 1
                                    ReaderTwoPageMode.Always -> 2
                                },
                                onSelect = { idx ->
                                    graph.books.updateReaderSettings {
                                        it.copy(
                                            twoPageMode = when (idx) {
                                                0 -> ReaderTwoPageMode.Auto
                                                1 -> ReaderTwoPageMode.Single
                                                else -> ReaderTwoPageMode.Always
                                            },
                                        )
                                    }
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Info,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.book_settings_show_footer),
                                checked = settings.showFooterInfo,
                                onClick = { graph.books.updateReaderSettings { it.copy(showFooterInfo = !it.showFooterInfo) } },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = settings.showFooterInfo,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.LightMode,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.book_reader_keep_screen_on),
                                checked = settings.keepScreenOn,
                                onClick = { graph.books.updateReaderSettings { it.copy(keepScreenOn = !it.keepScreenOn) } },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = settings.keepScreenOn,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Tune,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.book_settings_immersive),
                                checked = settings.immersiveStatusBar,
                                onClick = { graph.books.updateReaderSettings { it.copy(immersiveStatusBar = !it.immersiveStatusBar) } },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = settings.immersiveStatusBar,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.RestartAlt,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.book_settings_reset_reader),
                                onClick = {
                                    graph.books.updateReaderSettings { cur ->
                                        ReaderSettings(
                                            theme = cur.theme,
                                            activePresetId = cur.activePresetId,
                                            themePresets = cur.themePresets,
                                            pageAnim = cur.pageAnim,
                                            readMode = cur.readMode,
                                            twoPageMode = cur.twoPageMode,
                                            keepScreenOn = cur.keepScreenOn,
                                            immersiveStatusBar = cur.immersiveStatusBar,
                                            prefetchChapterCount = cur.prefetchChapterCount,
                                            cacheConcurrency = cur.cacheConcurrency,
                                            ttsEngineType = cur.ttsEngineType,
                                            ttsHttpSourceId = cur.ttsHttpSourceId,
                                            ttsSpeechRate = cur.ttsSpeechRate,
                                            ttsPitch = cur.ttsPitch,
                                            ttsAutoNextChapter = cur.ttsAutoNextChapter,
                                            ttsFollowPage = cur.ttsFollowPage,
                                        )
                                    }
                                    scope.launch {
                                        onShowMessage?.invoke(getString(Res.string.book_settings_reset_done))
                                    }
                                },
                            )
                        }
                    }

                    SharedSplicedSettingsGroup(label = stringResource(Res.string.book_settings_section_cache)) {
                        item { shape ->
                            val prefetchLabel = if (settings.prefetchChapterCount <= 0) {
                                stringResource(Res.string.book_settings_prefetch_off)
                            } else {
                                stringResource(Res.string.book_settings_prefetch_count, settings.prefetchChapterCount)
                            }
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Downloading,
                                tone = SharedSettingsTone.Amber,
                                title = stringResource(Res.string.book_settings_prefetch),
                                supporting = stringResource(Res.string.book_settings_prefetch_hint),
                                endValue = prefetchLabel,
                                showDropdownCaret = true,
                                onClick = { showPrefetchDialog = true },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Speed,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.book_settings_cache_concurrency),
                                supporting = stringResource(Res.string.book_settings_concurrency_hint),
                                endValue = stringResource(
                                    Res.string.book_settings_cache_concurrency_value,
                                    settings.cacheConcurrency.coerceIn(1, 8),
                                ),
                                showDropdownCaret = true,
                                onClick = { showConcurrencyDialog = true },
                            )
                        }
                        item { shape ->
                            val hasCache = cacheBytes > 0L
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Storage,
                                tone = SharedSettingsTone.Danger,
                                title = stringResource(Res.string.book_settings_offline_cache),
                                supporting = if (hasCache) {
                                    formatStorageSize(cacheBytes)
                                } else {
                                    stringResource(Res.string.book_settings_cache_count_zero)
                                },
                                enabled = hasCache,
                                onClick = if (hasCache) ({ showClearCacheDialog = true }) else null,
                                trailing = {
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.settings_action_clear),
                                        danger = true,
                                        enabled = hasCache,
                                        onClick = { showClearCacheDialog = true },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTypographyDialog) {
        XmAlertDialog(
            onDismissRequest = { showTypographyDialog = false },
            title = { Text(stringResource(Res.string.book_settings_section_layout)) },
            text = {
                Column(
                    modifier = Modifier.xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val fontSizeLabel = stringResource(Res.string.book_reader_font_size)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = fontSizeLabel, style = MaterialTheme.typography.labelLarge)
                        Text(text = "${settings.fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelLarge.sharedTabular()) // ui-text: data
                    }
                    SharedThinSlider(
                        value = settings.fontSizeSp.coerceIn(12f, 36f),
                        onValueChange = { next ->
                            graph.books.updateReaderSettings { it.copy(fontSizeSp = next.coerceIn(12f, 36f)) }
                        },
                        valueRange = 12f..36f,
                        label = fontSizeLabel,
                    )

                    Text(text = stringResource(Res.string.book_reader_weight), style = MaterialTheme.typography.labelLarge)
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.book_reader_weight_light),
                            stringResource(Res.string.book_reader_weight_normal),
                            stringResource(Res.string.book_reader_weight_medium),
                            stringResource(Res.string.book_reader_weight_bold),
                        ),
                        selected = ReaderFontWeight.entries.indexOf(settings.fontWeight).coerceAtLeast(0),
                        onSelect = { idx ->
                            graph.books.updateReaderSettings { it.copy(fontWeight = ReaderFontWeight.entries[idx]) }
                        },
                    )

                    val lineSpacingLabel = stringResource(Res.string.book_reader_line_spacing)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = lineSpacingLabel, style = MaterialTheme.typography.labelLarge)
                        Text(text = "${formatOneDecimalLocal(settings.lineHeightMultiplier.toDouble())}×", style = MaterialTheme.typography.labelLarge.sharedTabular()) // ui-text: data
                    }
                    SharedThinSlider(
                        value = settings.lineHeightMultiplier.coerceIn(1.2f, 2.4f),
                        onValueChange = { next ->
                            graph.books.updateReaderSettings { it.copy(lineHeightMultiplier = next.coerceIn(1.2f, 2.4f)) }
                        },
                        valueRange = 1.2f..2.4f,
                        label = lineSpacingLabel,
                    )

                    val paraLabel = stringResource(Res.string.book_reader_paragraph_spacing)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = paraLabel, style = MaterialTheme.typography.labelLarge)
                        Text(text = "${settings.paragraphSpacingDp.toInt()} dp", style = MaterialTheme.typography.labelLarge.sharedTabular()) // ui-text: data
                    }
                    SharedThinSlider(
                        value = settings.paragraphSpacingDp.coerceIn(0f, 32f),
                        onValueChange = { next ->
                            graph.books.updateReaderSettings { it.copy(paragraphSpacingDp = next.coerceIn(0f, 32f)) }
                        },
                        valueRange = 0f..32f,
                        label = paraLabel,
                    )

                    val letterLabel = stringResource(Res.string.book_reader_letter_spacing)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = letterLabel, style = MaterialTheme.typography.labelLarge)
                        Text(text = "${formatOneDecimalLocal((settings.letterSpacingEm * 10f).toDouble())}", style = MaterialTheme.typography.labelLarge.sharedTabular()) // ui-text: data
                    }
                    SharedThinSlider(
                        value = settings.letterSpacingEm.coerceIn(0f, 0.2f),
                        onValueChange = { next ->
                            graph.books.updateReaderSettings { it.copy(letterSpacingEm = next.coerceIn(0f, 0.2f)) }
                        },
                        valueRange = 0f..0.2f,
                        label = letterLabel,
                    )

                    val marginLabel = stringResource(Res.string.book_reader_margin_horizontal)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = marginLabel, style = MaterialTheme.typography.labelLarge)
                        Text(text = "${settings.horizontalPaddingDp.toInt()} dp", style = MaterialTheme.typography.labelLarge.sharedTabular()) // ui-text: data
                    }
                    SharedThinSlider(
                        value = settings.horizontalPaddingDp.coerceIn(8f, 48f),
                        onValueChange = { next ->
                            graph.books.updateReaderSettings { it.copy(horizontalPaddingDp = next.coerceIn(8f, 48f)) }
                        },
                        valueRange = 8f..48f,
                        label = marginLabel,
                    )

                    Text(text = stringResource(Res.string.book_reader_indent), style = MaterialTheme.typography.labelLarge)
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.book_reader_indent_none),
                            stringResource(Res.string.book_reader_indent_one),
                            stringResource(Res.string.book_reader_indent_two),
                        ),
                        selected = settings.paragraphIndent.coerceIn(0, 2),
                        onSelect = { idx ->
                            graph.books.updateReaderSettings { it.copy(paragraphIndent = idx) }
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = stringResource(Res.string.book_reader_justify), style = MaterialTheme.typography.bodyMedium)
                        SharedXmSwitch(
                            checked = settings.justifyText,
                            onCheckedChange = { on -> graph.books.updateReaderSettings { it.copy(justifyText = on) } },
                        )
                    }
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    onClick = { showTypographyDialog = false },
                )
            },
        )
    }

    if (showAnimDialog) {
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.book_settings_page_anim),
            options = PageAnimMode.entries.map { mode ->
                SharedChoiceOption(
                    value = mode,
                    label = stringResource(mode.labelRes()),
                    icon = mode.icon(),
                )
            },
            selected = settings.pageAnim,
            onSelect = { mode ->
                graph.books.updateReaderSettings {
                    it.copy(
                        pageAnim = mode,
                        readMode = if (mode == PageAnimMode.Scroll) ReadMode.Scroll else ReadMode.Paged,
                    )
                }
            },
            onDismiss = { showAnimDialog = false },
        )
    }

    if (showPrefetchDialog) {
        val options = listOf(0, 1, 3, 5, 10, 20)
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.book_settings_prefetch),
            supporting = stringResource(Res.string.book_settings_prefetch_hint),
            options = options.map { count ->
                val label = if (count == 0) {
                    stringResource(Res.string.book_settings_prefetch_off)
                } else {
                    stringResource(Res.string.book_settings_prefetch_count, count)
                }
                SharedChoiceOption(value = count, label = label)
            },
            selected = settings.prefetchChapterCount,
            tabular = true,
            onSelect = { count -> graph.books.updateReaderSettings { it.copy(prefetchChapterCount = count) } },
            onDismiss = { showPrefetchDialog = false },
        )
    }

    if (showConcurrencyDialog) {
        val options = listOf(1, 2, 4, 6, 8)
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.book_settings_cache_concurrency),
            supporting = stringResource(Res.string.book_settings_concurrency_hint),
            options = options.map { count ->
                SharedChoiceOption(
                    value = count,
                    label = stringResource(Res.string.book_settings_cache_concurrency_value, count),
                )
            },
            selected = settings.cacheConcurrency.coerceIn(1, 8),
            tabular = true,
            onSelect = { count -> graph.books.updateReaderSettings { it.copy(cacheConcurrency = count) } },
            onDismiss = { showConcurrencyDialog = false },
        )
    }

    if (showClearCacheDialog) {
        val sizeText = formatStorageSize(cacheBytes)
        XmAlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text(stringResource(Res.string.book_settings_cache_clear_title)) },
            text = { Text(stringResource(Res.string.book_settings_cache_clear_body, sizeText)) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { showClearCacheDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_clear),
                    danger = true,
                    onClick = {
                        showClearCacheDialog = false
                        scope.launch {
                            graph.books.clearChapterCache()
                            cacheBytes = 0L
                        }
                    },
                )
            },
        )
    }
}

@Composable
private fun SharedReaderLayoutPreviewCard(
    shape: Shape,
    settings: ReaderSettings,
    onAdjust: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val preset = remember(settings.activePresetId, settings.themePresets) {
        settings.activePreset()
    }
    val isDark = scheme.background.luminance() < 0.5f
    val paperBg = if (preset == null) {
        if (isDark) Color(0xFF16191D) else Color(0xFFF8F9FA)
    } else {
        Color(preset.bgColor.toInt())
    }
    val paperText = if (preset == null) {
        if (isDark) Color(0xFFE6E9EE) else Color(0xFF1B1F23)
    } else {
        Color(preset.textColor.toInt())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(onClick = onAdjust)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.book_settings_preview_label),
                    fontSize = 12.5.sp,
                    color = scheme.onSurfaceVariant,
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_settings_preview_adjust),
                    onClick = onAdjust,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(paperBg)
                    .border(
                        width = 1.dp,
                        color = scheme.outlineVariant.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                val previewSize = settings.fontSizeSp.coerceIn(12f, 24f)
                val previewWeight = when (settings.fontWeight) {
                    ReaderFontWeight.Light -> FontWeight.Light
                    ReaderFontWeight.Normal -> FontWeight.Normal
                    ReaderFontWeight.Medium -> FontWeight.Medium
                    ReaderFontWeight.Bold -> FontWeight.Bold
                }
                Text(
                    text = stringResource(Res.string.book_settings_preview_sample),
                    color = paperText,
                    fontSize = previewSize.sp,
                    fontWeight = previewWeight,
                    lineHeight = (previewSize * settings.lineHeightMultiplier).sp,
                    letterSpacing = settings.letterSpacingEm.em,
                )
            }
        }
    }
}

@Composable
private fun SharedBookPurifySubPage(
    enabled: Boolean,
    removeDuplicateTitle: Boolean,
    rules: List<SharedPurifyRule>,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleDuplicate: (Boolean) -> Unit,
    onSaveRule: (SharedPurifyRule) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onImportRules: (String) -> Int,
    onExportRules: () -> String,
) {
    val clipboard = LocalClipboardManager.current
    var editingRule by remember { mutableStateOf<SharedPurifyRule?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importRaw by remember { mutableStateOf("") }

    SharedDetailScrollColumn(
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                text = stringResource(Res.string.purify_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (rules.isNotEmpty()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_export_rules),
                    onClick = { clipboard.setText(AnnotatedString(onExportRules())) },
                )
            }
            SharedSettingsPillButton(
                label = stringResource(Res.string.purify_import),
                onClick = {
                    importRaw = ""
                    showImportDialog = true
                },
            )
            SharedSettingsPillButton(
                label = stringResource(Res.string.purify_new),
                primary = true,
                onClick = { editingRule = SharedPurifyRule() },
            )
        }

        SharedSplicedSettingsGroup {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.purify_default),
                    checked = enabled,
                    onClick = { onToggleEnabled(!enabled) },
                    trailing = { SharedXmSwitch(checked = enabled, onCheckedChange = null) },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.DoneAll,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.purify_duplicate),
                    checked = removeDuplicateTitle,
                    onClick = { onToggleDuplicate(!removeDuplicateTitle) },
                    trailing = { SharedXmSwitch(checked = removeDuplicateTitle, onCheckedChange = null) },
                )
            }
        }

        if (rules.isEmpty()) {
            Text(
                text = stringResource(Res.string.purify_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
            )
        } else {
            SharedSplicedSettingsGroup {
                rules.forEach { rule ->
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            title = rule.name.ifBlank { rule.pattern },
                            supporting = rule.pattern,
                            onClick = { editingRule = rule },
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                                        Icon(
                                            imageVector = SharedIcons.Outlined.Delete,
                                            contentDescription = stringResource(Res.string.purify_delete),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    SharedXmSwitch(
                                        checked = rule.isEnabled,
                                        onCheckedChange = { onToggleRule(rule.id, it) },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    editingRule?.let { initial ->
        var name by remember(initial) { mutableStateOf(initial.name) }
        var pattern by remember(initial) { mutableStateOf(initial.pattern) }
        var replacement by remember(initial) { mutableStateOf(initial.replacement) }
        var scopeText by remember(initial) { mutableStateOf(initial.scope.orEmpty()) }
        var isRegex by remember(initial) { mutableStateOf(initial.isRegex) }
        var sampleText by remember(initial) { mutableStateOf("") }
        val patternValid = pattern.isNotEmpty() && (!isRegex || runCatching { Regex(pattern) }.isSuccess)
        val previewResult = remember(sampleText, pattern, replacement, isRegex, patternValid) {
            if (sampleText.isBlank() || !patternValid) null
            else runCatching {
                if (isRegex) Regex(pattern).replace(sampleText, replacement)
                else sampleText.replace(pattern, replacement)
            }.getOrNull()
        }

        val wide = isWideDesktopModal()
        SharedFloatingDialog(
            onDismissRequest = { editingRule = null },
            maxWidth = 560.dp,
            maxHeight = 620.dp,
            verticalSpacing = 12.dp,
        ) {
            SharedDialogHeader(
                title = stringResource(if (initial.id == 0L) Res.string.purify_new else Res.string.purify_edit),
                onDismiss = { editingRule = null },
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
                SharedXmTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = stringResource(Res.string.purify_pattern),
                    isError = pattern.isNotEmpty() && !patternValid,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    Text(
                        text = stringResource(Res.string.purify_regex),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    SharedXmSwitch(checked = isRegex, onCheckedChange = { isRegex = it })
                }
                SharedXmTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it },
                    label = stringResource(Res.string.purify_preview),
                    placeholder = stringResource(Res.string.purify_before),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (previewResult != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.purify_after),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = previewResult,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            SharedDialogFooter(
                trailing = {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_cancel),
                        neutral = true,
                        onClick = { editingRule = null },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_confirm),
                        primary = true,
                        enabled = patternValid,
                        onClick = {
                            onSaveRule(
                                initial.copy(
                                    name = name.trim(),
                                    pattern = pattern,
                                    replacement = replacement,
                                    scope = scopeText.trim().takeIf { it.isNotEmpty() },
                                    isRegex = isRegex,
                                ),
                            )
                            editingRule = null
                        },
                    )
                },
            )
        }
    }

    if (showImportDialog) {
        SharedFloatingDialog(
            onDismissRequest = { showImportDialog = false },
            maxWidth = 540.dp,
            maxHeight = 520.dp,
            verticalSpacing = 12.dp,
        ) {
            SharedDialogHeader(
                title = stringResource(Res.string.purify_import),
                onDismiss = { showImportDialog = false },
            )
            SharedXmTextField(
                value = importRaw,
                onValueChange = { importRaw = it },
                placeholder = stringResource(Res.string.purify_input),
                minLines = 5,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
            SharedDialogFooter(
                trailing = {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_cancel),
                        neutral = true,
                        onClick = { showImportDialog = false },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_confirm),
                        primary = true,
                        enabled = importRaw.isNotBlank(),
                        onClick = {
                            onImportRules(importRaw)
                            showImportDialog = false
                        },
                    )
                },
            )
        }
    }
}

private fun formatOneDecimalLocal(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0).toLong()
    val whole = rounded / 10L
    val frac = kotlin.math.abs(rounded % 10L)
    return "$whole.$frac"
}
