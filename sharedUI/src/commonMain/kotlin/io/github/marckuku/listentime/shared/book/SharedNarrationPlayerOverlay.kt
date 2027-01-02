package io.github.marckuku.listentime.shared.book

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_extra_chip
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_analyzing
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_analyzing_progress
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_badge
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_failed_detail
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_default
import io.github.marckuku.listentime.shared.generated.resources.book_reader_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_prev_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_toc
import io.github.marckuku.listentime.shared.generated.resources.book_tts_auto_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_error
import io.github.marckuku.listentime.shared.generated.resources.book_tts_follow_page
import io.github.marckuku.listentime.shared.generated.resources.book_tts_manage_engines
import io.github.marckuku.listentime.shared.generated.resources.book_tts_next_para
import io.github.marckuku.listentime.shared.generated.resources.book_tts_pause
import io.github.marckuku.listentime.shared.generated.resources.book_tts_prev_para
import io.github.marckuku.listentime.shared.generated.resources.book_tts_resume
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_timer
import io.github.marckuku.listentime.shared.generated.resources.book_tts_speed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.narration_chapter_end
import io.github.marckuku.listentime.shared.generated.resources.narration_chapter_short
import io.github.marckuku.listentime.shared.generated.resources.narration_highlight
import io.github.marckuku.listentime.shared.generated.resources.narration_locate
import io.github.marckuku.listentime.shared.generated.resources.narration_options
import io.github.marckuku.listentime.shared.generated.resources.narration_paragraph
import io.github.marckuku.listentime.shared.generated.resources.narration_read
import io.github.marckuku.listentime.shared.generated.resources.narration_text
import io.github.marckuku.listentime.shared.generated.resources.player_companion_toggle
import io.github.marckuku.listentime.shared.generated.resources.player_go_to_start
import io.github.marckuku.listentime.shared.generated.resources.player_minimize
import io.github.marckuku.listentime.shared.generated.resources.player_page_playing
import io.github.marckuku.listentime.shared.generated.resources.player_queue_locate
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_add_five
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_custom_decrease
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_custom_increase
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_off_short
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_remaining
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_start_short
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_unit_minutes
import io.github.marckuku.listentime.shared.generated.resources.player_speed_reset
import io.github.marckuku.listentime.shared.generated.resources.player_speed_step_down
import io.github.marckuku.listentime.shared.generated.resources.player_speed_step_up
import io.github.marckuku.listentime.shared.generated.resources.player_speed_value
import io.github.marckuku.listentime.shared.generated.resources.purify_summary
import io.github.marckuku.listentime.shared.generated.resources.purify_title
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedSeekBar
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

enum class SharedNarrationCompanionTab {
    Text,
    Contents,
    Speed,
    Sleep,
    Options,
}

/**
 * Fullscreen / dual-stage cross-platform novel read-aloud player overlay (`ui.md` §5, Android `NarrationPlayer.kt` 1:1):
 * - Wide (`≥840dp & ≥480dp`): Liquid Glass dual-stage with portrait 3:4 book cover, 5-button transport,
 *   timeline seekbar, and animated right companion panel (`正文` / `目录` / `倍速` / `定时` / `选项`).
 * - Compact (`<840dp`): `SharedModeSwitch` (`播放` / `正文`) + `HorizontalPager` + modal tool dialogs.
 * - Directly opens [SharedBookTtsManagerDialog], [SharedReassignSpeakerDialog], and [ReaderQuickPurifyDialog],
 *   and allows one-tap return into the Book Reader at the active chapter/offset.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedNarrationPlayerOverlay(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    onDismiss: () -> Unit,
    onOpenReader: (Book, Int) -> Unit,
    onOpenAiSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by narration.state.collectAsState()
    val settings by graph.books.readerSettings.collectAsState()
    val purifyRules by graph.books.purificationRules.collectAsState()
    if (!state.active) return

    val emphasis = settings.ttsHighlightColor?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    var showCompanion by rememberSaveable { mutableStateOf(true) }
    var companionTab by rememberSaveable { mutableStateOf(SharedNarrationCompanionTab.Text) }
    var showVoiceManager by remember { mutableStateOf(false) }
    var reassignTarget by remember { mutableStateOf<SharedParagraphSpeakerChip?>(null) }
    var compactModalTab by remember { mutableStateOf<SharedNarrationCompanionTab?>(null) }
    var showPurifyDialog by remember { mutableStateOf(false) }

    SharedBackHandler(enabled = true) {
        when {
            reassignTarget != null -> reassignTarget = null
            showPurifyDialog -> showPurifyDialog = false
            showVoiceManager -> showVoiceManager = false
            compactModalTab != null -> compactModalTab = null
            else -> onDismiss()
        }
    }

    fun jumpToReader() {
        val currentBook = narration.currentBook()
            ?: graph.books.findShelfBook(state.bookUrl)
            ?: Book(
                bookUrl = state.bookUrl,
                origin = "",
                originName = "",
                name = state.bookName,
                author = state.bookAuthor,
                coverUrl = state.bookCoverUrl,
                durChapterIndex = state.chapterIndex,
                durChapterPos = state.charOffset,
                durChapterTitle = state.chapterTitle,
                totalChapterNum = state.totalChapters,
            )
        onDismiss()
        onOpenReader(currentBook.copy(durChapterIndex = state.chapterIndex, durChapterPos = state.charOffset), state.chapterIndex)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isDualStage = maxWidth >= 840.dp && maxHeight >= 480.dp
        val companionWidth = (maxWidth * 0.48f).coerceIn(380.dp, 540.dp)

        // Subtle blurred book cover ambient backdrop matching Listen & Music fullscreen players.
        SharedDetailArtworkBackdrop(
            artworkUrl = state.bookCoverUrl,
            modifier = Modifier
                .fillMaxWidth()
                .height((maxHeight * 0.68f).coerceAtMost(540.dp)),
        )

        Column(Modifier.fillMaxSize()) {
            if (isDualStage) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.player_minimize),
                        onClick = onDismiss,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        SharedTopGlassIconButton(
                            icon = SharedIcons.Outlined.RecordVoiceOver,
                            contentDescription = stringResource(Res.string.book_tts_manage_engines),
                            onClick = { showVoiceManager = true },
                        )
                        SharedTopGlassIconButton(
                            icon = if (showCompanion) SharedIcons.Outlined.LeftPanelClose else SharedIcons.Outlined.LeftPanelOpen,
                            contentDescription = stringResource(Res.string.player_companion_toggle),
                            onClick = { showCompanion = !showCompanion },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 24.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NarrationPrimaryStage(
                        state = state,
                        emphasis = emphasis,
                        showPreviewLine = !showCompanion,
                        onOpenReader = ::jumpToReader,
                        onOpenPreview = {
                            companionTab = SharedNarrationCompanionTab.Text
                            showCompanion = true
                        },
                        onOpenVoiceManager = { showVoiceManager = true },
                        onOpenTool = { tab ->
                            companionTab = tab
                            showCompanion = true
                        },
                        narration = narration,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )

                    AnimatedVisibility(
                        visible = showCompanion,
                        enter = if (animate) {
                            expandHorizontally(motion.defaultSpatialSpec(), expandFrom = Alignment.End) +
                                slideInHorizontally(motion.defaultSpatialSpec()) { it / 6 } +
                                fadeIn(motion.defaultEffectsSpec())
                        } else {
                            fadeIn(snap())
                        },
                        exit = if (animate) {
                            shrinkHorizontally(motion.defaultSpatialSpec(), shrinkTowards = Alignment.End) +
                                slideOutHorizontally(motion.defaultSpatialSpec()) { it / 6 } +
                                fadeOut(motion.fastEffectsSpec())
                        } else {
                            fadeOut(snap())
                        },
                    ) {
                        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                        val glassBg = if (isDark) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                        }
                        val glassBorder = if (isDark) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        }
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = glassBg,
                            border = BorderStroke(1.dp, glassBorder),
                            modifier = Modifier
                                .width(companionWidth)
                                .fillMaxHeight()
                                .xmShadow(XmShadowLevel.Floating, RoundedCornerShape(26.dp)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val tabs = listOf(
                                    SharedNarrationCompanionTab.Text to stringResource(Res.string.narration_text),
                                    SharedNarrationCompanionTab.Contents to stringResource(Res.string.book_reader_toc),
                                    SharedNarrationCompanionTab.Speed to stringResource(Res.string.book_tts_speed),
                                    SharedNarrationCompanionTab.Sleep to stringResource(Res.string.book_tts_sleep_timer),
                                    SharedNarrationCompanionTab.Options to stringResource(Res.string.narration_options),
                                )
                                SharedSlidingSegments(
                                    labels = tabs.map { it.second },
                                    selected = tabs.indexOfFirst { it.first == companionTab }.coerceAtLeast(0),
                                    onSelect = { idx -> companionTab = tabs[idx].first },
                                )
                                Box(Modifier.weight(1f).fillMaxWidth()) {
                                    when (companionTab) {
                                        SharedNarrationCompanionTab.Text -> NarrationTextStream(
                                            state = state,
                                            emphasis = emphasis,
                                            narration = narration,
                                            onTapSpeakerChip = { reassignTarget = it },
                                        )
                                        SharedNarrationCompanionTab.Contents -> NarrationChaptersList(
                                            state = state,
                                            emphasis = emphasis,
                                            narration = narration,
                                        )
                                        SharedNarrationCompanionTab.Speed -> NarrationSpeedPanel(
                                            rate = state.speechRate,
                                            onRate = narration::setSpeechRate,
                                        )
                                        SharedNarrationCompanionTab.Sleep -> NarrationSleepPanel(
                                            state = state,
                                            narration = narration,
                                        )
                                        SharedNarrationCompanionTab.Options -> NarrationOptionsPanel(
                                            graph = graph,
                                            narration = narration,
                                            purifyEnabledCount = purifyRules.count { it.isEnabled },
                                            purifyTotalCount = purifyRules.size,
                                            onOpenPurify = { showPurifyDialog = true },
                                            onOpenVoiceManager = { showVoiceManager = true },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Compact (<840dp): 2-page pager (Playing / Text)
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.player_minimize),
                        onClick = onDismiss,
                    )
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        SharedModeSwitch(
                            items = listOf(0, 1),
                            selected = pagerState.currentPage,
                            label = { idx ->
                                stringResource(if (idx == 0) Res.string.player_page_playing else Res.string.narration_text)
                            },
                            onSelect = { idx ->
                                scope.launch {
                                    if (animate) pagerState.animateScrollToPage(idx) else pagerState.scrollToPage(idx)
                                }
                            },
                        )
                    }
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Outlined.RecordVoiceOver,
                        contentDescription = stringResource(Res.string.book_tts_manage_engines),
                        onClick = { showVoiceManager = true },
                    )
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { page ->
                    if (page == 0) {
                        NarrationPrimaryStage(
                            state = state,
                            emphasis = emphasis,
                            showPreviewLine = true,
                            onOpenReader = ::jumpToReader,
                            onOpenPreview = {
                                scope.launch {
                                    if (animate) pagerState.animateScrollToPage(1) else pagerState.scrollToPage(1)
                                }
                            },
                            onOpenVoiceManager = { showVoiceManager = true },
                            onOpenTool = { tab -> compactModalTab = tab },
                            narration = narration,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    } else {
                        Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) {
                            NarrationTextStream(
                                state = state,
                                emphasis = emphasis,
                                narration = narration,
                                onTapSpeakerChip = { reassignTarget = it },
                            )
                        }
                    }
                }
            }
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

    reassignTarget?.let { chip ->
        SharedReassignSpeakerDialog(
            graph = graph,
            narration = narration,
            bookUrl = state.bookUrl,
            utteranceIndex = chip.utteranceIndex,
            currentSpeaker = chip.speaker,
            onDismiss = { reassignTarget = null },
        )
    }

    if (showPurifyDialog) {
        ReaderQuickPurifyDialog(
            bookName = state.bookName,
            initialPattern = "",
            onSave = { rule -> graph.books.savePurifyRule(rule) },
            onDismiss = { showPurifyDialog = false },
        )
    }

    compactModalTab?.let { modal ->
        val modalTitleRes = when (modal) {
            SharedNarrationCompanionTab.Contents -> Res.string.book_reader_toc
            SharedNarrationCompanionTab.Speed -> Res.string.book_tts_speed
            SharedNarrationCompanionTab.Sleep -> Res.string.book_tts_sleep_timer
            SharedNarrationCompanionTab.Options -> Res.string.narration_options
            SharedNarrationCompanionTab.Text -> Res.string.narration_text
        }
        XmAlertDialog(
            onDismissRequest = { compactModalTab = null },
            title = { Text(stringResource(modalTitleRes)) },
            text = {
                Box(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                    when (modal) {
                        SharedNarrationCompanionTab.Contents -> NarrationChaptersList(
                            state = state,
                            emphasis = emphasis,
                            narration = narration,
                            onPicked = { compactModalTab = null },
                        )
                        SharedNarrationCompanionTab.Speed -> NarrationSpeedPanel(
                            rate = state.speechRate,
                            onRate = narration::setSpeechRate,
                        )
                        SharedNarrationCompanionTab.Sleep -> NarrationSleepPanel(
                            state = state,
                            narration = narration,
                        )
                        SharedNarrationCompanionTab.Options -> NarrationOptionsPanel(
                            graph = graph,
                            narration = narration,
                            purifyEnabledCount = purifyRules.count { it.isEnabled },
                            purifyTotalCount = purifyRules.size,
                            onOpenPurify = {
                                compactModalTab = null
                                showPurifyDialog = true
                            },
                            onOpenVoiceManager = {
                                compactModalTab = null
                                showVoiceManager = true
                            },
                        )
                        SharedNarrationCompanionTab.Text -> Unit
                    }
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    primary = true,
                    onClick = { compactModalTab = null },
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NarrationPrimaryStage(
    state: SharedBookNarrationState,
    emphasis: Color,
    showPreviewLine: Boolean,
    onOpenReader: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenVoiceManager: () -> Unit,
    onOpenTool: (SharedNarrationCompanionTab) -> Unit,
    narration: SharedBookNarrationCoordinator,
    modifier: Modifier = Modifier,
) {
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val isPlaying = state.speaking && !state.paused
    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "narrationCoverScale",
    )

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Portrait 3:4 book cover
            Box(
                modifier = Modifier
                    .heightIn(min = 160.dp, max = 250.dp)
                    .aspectRatio(0.75f)
                    .graphicsLayer {
                        scaleX = coverScale
                        scaleY = coverScale
                    }
                    .xmShadow(XmShadowLevel.Modal, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                SharedArtworkImage(
                    url = state.bookCoverUrl,
                    shape = RoundedCornerShape(18.dp),
                    fallbackIcon = SharedIcons.Outlined.MenuBook,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Chapter title + Book name link back to reader + Live sentence preview
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = state.chapterTitle.ifBlank { state.bookName },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .sharedQuietClickable(onClick = onOpenReader)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = state.bookName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "· ${stringResource(Res.string.narration_read)}", // ui-text: data
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = emphasis,
                    )
                }

                val previewText = state.currentText.ifBlank { state.paragraphs.firstOrNull().orEmpty() }
                AnimatedVisibility(
                    visible = showPreviewLine && previewText.isNotBlank(),
                    enter = if (animate) {
                        expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec())
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animate) {
                        shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                    } else {
                        fadeOut(snap())
                    },
                ) {
                    AnimatedContent(
                        targetState = previewText,
                        transitionSpec = {
                            if (animate) {
                                fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                            } else {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            }
                        },
                        label = "narrationPreviewLine",
                    ) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = emphasis,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .sharedQuietClickable(onClick = onOpenPreview)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Quick stage actions: Options / Manage Voices / Restart chapter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NarrationQuickActionButton(
                    icon = SharedIcons.Outlined.Tune,
                    label = stringResource(Res.string.narration_options),
                    onClick = { onOpenTool(SharedNarrationCompanionTab.Options) },
                )
                NarrationQuickActionButton(
                    icon = SharedIcons.Outlined.RecordVoiceOver,
                    label = stringResource(Res.string.book_tts_manage_engines),
                    onClick = onOpenVoiceManager,
                )
                NarrationQuickActionButton(
                    icon = SharedIcons.Filled.Replay,
                    label = stringResource(Res.string.player_go_to_start),
                    enabled = state.canSeek,
                    onClick = narration::restartChapter,
                )
            }

            // Draggable timeline seekbar with tabular timestamps
            var scrubbingRatio by remember(state.chapterIndex) { mutableStateOf<Float?>(null) }
            val displayRatio = scrubbingRatio ?: state.progress
            val displayPosMs = scrubbingRatio?.let { (it * state.durationMs).toLong() } ?: state.positionMs
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SharedSeekBar(
                    value = displayRatio,
                    onValueChange = { r -> scrubbingRatio = r.coerceIn(0f, 1f) },
                    onValueChangeFinished = {
                        val target = scrubbingRatio
                        scrubbingRatio = null
                        if (target != null && state.durationMs > 0L) {
                            narration.seekTo((target * state.durationMs).toLong())
                        }
                    },
                    onValueChangeCancelled = { scrubbingRatio = null },
                    enabled = state.canSeek,
                    activeColor = emphasis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDockTime(displayPosMs),
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDockTime(state.durationMs),
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 5-button transport: Prev Para / Prev Chapter / Play-Pause / Next Chapter / Next Para
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val prevParaEnabled = state.totalUtterances > 0 && (state.canPreviousChapter || state.paragraphIndex > 0)
                IconButton(onClick = narration::previousParagraph, enabled = prevParaEnabled) {
                    Icon(
                        SharedIcons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(Res.string.book_tts_prev_para),
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = narration::previousChapter, enabled = state.canPreviousChapter) {
                    Icon(
                        SharedIcons.Filled.SkipPrevious,
                        contentDescription = stringResource(Res.string.book_reader_prev_chapter),
                        modifier = Modifier.size(30.dp),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = emphasis,
                    contentColor = if (emphasis.luminance() > 0.5f) Color.Black else Color.White,
                    modifier = Modifier
                        .size(64.dp)
                        .sharedPressable(onClick = narration::togglePlayPause, role = Role.Button),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = if (emphasis.luminance() > 0.5f) Color.Black else Color.White,
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                contentDescription = stringResource(if (isPlaying) Res.string.book_tts_pause else Res.string.book_tts_resume),
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = narration::nextChapter, enabled = state.canNextChapter) {
                    Icon(
                        SharedIcons.Filled.SkipNext,
                        contentDescription = stringResource(Res.string.book_reader_next_chapter),
                        modifier = Modifier.size(30.dp),
                    )
                }
                val nextParaEnabled = state.totalUtterances > 0 && (state.canNextChapter || state.paragraphIndex < state.paragraphs.lastIndex)
                IconButton(onClick = narration::nextParagraph, enabled = nextParaEnabled) {
                    Icon(
                        SharedIcons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(Res.string.book_tts_next_para),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            state.error?.takeIf { it.isNotBlank() }?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${stringResource(Res.string.book_tts_error)} · $err", // ui-text: data
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            onClick = narration::resume,
                        )
                    }
                }
            }

            // Bottom Liquid Glass tool island: TOC / Speed / Stop / Sleep
            val sleepLabel = when {
                state.stopAfterChapter || state.sleepTimer.atEpisodeEnd -> stringResource(Res.string.narration_chapter_short)
                state.sleepTimer.active -> formatDockTime(state.sleepTimer.remainingMs ?: 0L)
                else -> stringResource(Res.string.book_tts_sleep_timer)
            }
            val sleepActive = state.sleepTimer.active || state.stopAfterChapter
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NarrationDockToolItem(
                        icon = SharedIcons.Outlined.Toc,
                        label = stringResource(Res.string.book_reader_toc),
                        active = false,
                        accent = emphasis,
                        onClick = { onOpenTool(SharedNarrationCompanionTab.Contents) },
                    )
                    NarrationDockToolItem(
                        icon = SharedIcons.Outlined.Speed,
                        label = stringResource(Res.string.player_speed_value, formatNarrationRate(state.speechRate)),
                        active = abs(state.speechRate - 1.0f) > 0.02f,
                        accent = emphasis,
                        onClick = { onOpenTool(SharedNarrationCompanionTab.Speed) },
                    )
                    NarrationDockToolItem(
                        icon = SharedIcons.Outlined.Close,
                        label = stringResource(Res.string.book_tts_stop),
                        active = false,
                        accent = MaterialTheme.colorScheme.error,
                        tintOverride = MaterialTheme.colorScheme.error,
                        onClick = narration::stop,
                    )
                    NarrationDockToolItem(
                        icon = if (sleepActive) SharedIcons.Filled.Timer else SharedIcons.Outlined.Timer,
                        label = sleepLabel,
                        active = sleepActive,
                        accent = emphasis,
                        onClick = { onOpenTool(SharedNarrationCompanionTab.Sleep) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NarrationQuickActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val fg = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .sharedQuietClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
private fun NarrationDockToolItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    tintOverride: Color? = null,
    onClick: () -> Unit,
) {
    val fg = tintOverride ?: if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) accent.copy(alpha = 0.14f) else Color.Transparent)
            .sharedQuietClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(17.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.sharedTabular(),
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun NarrationTextStream(
    state: SharedBookNarrationState,
    emphasis: Color,
    narration: SharedBookNarrationCoordinator,
    onTapSpeakerChip: (SharedParagraphSpeakerChip) -> Unit,
) {
    val listState = rememberLazyListState()
    val dragging by listState.interactionSource.collectIsDraggedAsState()
    var follow by remember(state.chapterIndex) { mutableStateOf(true) }
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme

    LaunchedEffect(dragging) { if (dragging) follow = false }
    LaunchedEffect(follow, state.chapterIndex, state.paragraphIndex, state.paragraphs.size) {
        if (follow && state.paragraphs.isNotEmpty()) {
            val target = (state.paragraphIndex + 1).coerceIn(0, state.paragraphs.size)
            val offset = -(listState.layoutInfo.viewportSize.height / 4)
            if (animate) listState.animateScrollToItem(target, offset) else listState.scrollToItem(target, offset)
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = 72.dp, start = 4.dp, end = 4.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = state.chapterTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (state.paragraphIndex in state.paragraphs.indices) {
                        val paraStatus = buildString {
                            append(stringResource(Res.string.narration_paragraph, state.paragraphIndex + 1, state.paragraphs.size))
                            if (state.multiRoleActive) {
                                append(" · ") // ui-text: data
                                append(
                                    when {
                                        state.multiRoleAnalyzing && state.multiRoleProgressTotal > 0 -> stringResource(
                                            Res.string.ai_multi_role_analyzing_progress,
                                            state.multiRoleProgressDone,
                                            state.multiRoleProgressTotal,
                                        )
                                        state.multiRoleAnalyzing -> stringResource(Res.string.ai_multi_role_analyzing)
                                        state.multiRoleError != null -> stringResource(Res.string.ai_multi_role_failed)
                                        else -> stringResource(Res.string.ai_multi_role_badge)
                                    },
                                )
                            }
                        }
                        Text(
                            text = paraStatus,
                            style = MaterialTheme.typography.labelMedium.sharedTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            itemsIndexed(state.paragraphs, key = { idx, _ -> "p:$idx" }) { index, paragraph ->
                val current = state.paragraphIndex == index
                val textAlpha by animateFloatAsState(
                    targetValue = if (current || state.paragraphIndex < 0) 1f else 0.62f,
                    animationSpec = if (animate) motion.defaultEffectsSpec() else snap(),
                    label = "narrationParaAlpha",
                )
                val textScale by animateFloatAsState(
                    targetValue = if (current) 1.02f else 1f,
                    animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
                    label = "narrationParaScale",
                )
                val textColor by animateColorAsState(
                    targetValue = if (current) emphasis else MaterialTheme.colorScheme.onSurface,
                    animationSpec = if (animate) motion.defaultEffectsSpec() else snap(),
                    label = "narrationParaColor",
                )
                val chips = if (state.multiRoleActive) state.paragraphSpeakers[index].orEmpty() else emptyList()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { selected = current }
                        .sharedQuietClickable {
                            narration.jumpToParagraph(index)
                            follow = true
                        }
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (chips.isNotEmpty()) {
                        val scheme = MaterialTheme.colorScheme
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            chips.forEach { chip ->
                                val chipBg = when {
                                    chip.isExtra -> scheme.surfaceContainerHigh
                                    chip.gender == RoleGender.Female -> scheme.tertiaryContainer
                                    else -> scheme.primaryContainer
                                }
                                val chipFg = when {
                                    chip.isExtra -> scheme.onSurfaceVariant
                                    chip.gender == RoleGender.Female -> scheme.onTertiaryContainer
                                    else -> scheme.onPrimaryContainer
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = chipBg.copy(alpha = if (current) 0.95f else 0.7f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .sharedQuietClickable { onTapSpeakerChip(chip) },
                                ) {
                                    Text(
                                        text = if (chip.isExtra) {
                                            stringResource(Res.string.ai_cast_extra_chip, chip.speaker)
                                        } else {
                                            chip.speaker
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = chipFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 30.sp),
                        color = textColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = textScale
                                scaleY = textScale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                alpha = textAlpha
                            },
                    )
                }
            }
        }

        // Floating multi-role AI analysis / failure retry pill
        if (state.multiRoleActive && (state.multiRoleAnalyzing || state.multiRoleError != null)) {
            val isError = !state.multiRoleAnalyzing && state.multiRoleError != null
            val pillLabel = when {
                state.multiRoleAnalyzing && state.multiRoleProgressTotal > 0 -> stringResource(
                    Res.string.ai_multi_role_analyzing_progress,
                    state.multiRoleProgressDone,
                    state.multiRoleProgressTotal,
                )
                state.multiRoleAnalyzing -> stringResource(Res.string.ai_multi_role_analyzing)
                !state.multiRoleError.isNullOrBlank() -> stringResource(
                    Res.string.ai_multi_role_failed_detail,
                    state.multiRoleError.orEmpty(),
                )
                else -> stringResource(Res.string.ai_multi_role_failed)
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp, end = if (!follow) 48.dp else 0.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.multiRoleAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    }
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelMedium.sharedTabular(),
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isError) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            onClick = narration::retryMultiRoleAnalysis,
                        )
                        IconButton(onClick = narration::dismissMultiRoleError, modifier = Modifier.size(24.dp)) {
                            Icon(
                                SharedIcons.Outlined.Close,
                                contentDescription = stringResource(Res.string.action_close),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        if (!follow) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.MyLocation,
                contentDescription = stringResource(Res.string.narration_locate),
                onClick = { follow = true },
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
            )
        }
    }
}

@Composable
private fun NarrationChaptersList(
    state: SharedBookNarrationState,
    emphasis: Color,
    narration: SharedBookNarrationCoordinator,
    onPicked: () -> Unit = {},
) {
    val chapters = remember(state.bookUrl, state.totalChapters) { narration.currentChapters() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.chapterIndex.coerceAtLeast(0))
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 52.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(chapters, key = { idx, c -> "${c.url}:$idx" }) { index, chapter ->
                val current = index == state.chapterIndex
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sharedQuietClickable(enabled = !chapter.isVolume) {
                            narration.jumpToChapter(index)
                            onPicked()
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.width(34.dp), contentAlignment = Alignment.Center) {
                            if (current) {
                                SharedPlayingBars(
                                    running = state.speaking && !state.paused,
                                    color = emphasis,
                                    modifier = Modifier.size(SharedPlayingMarkSize),
                                )
                            } else if (!chapter.isVolume) {
                                Text(
                                    text = (index + 1).toString(),
                                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (current || chapter.isVolume) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (current) emphasis else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (index < chapters.lastIndex) {
                        SharedMediaHairlineDivider(startIndent = 54.dp)
                    }
                }
            }
        }
        SharedTopGlassIconButton(
            icon = SharedIcons.Outlined.MyLocation,
            contentDescription = stringResource(Res.string.player_queue_locate),
            onClick = { scope.launch { listState.scrollToItem(state.chapterIndex.coerceAtLeast(0)) } },
            modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NarrationSpeedPanel(
    rate: Float,
    onRate: (Float) -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    var sliderVal by remember(rate) { mutableFloatStateOf(rate.coerceIn(0.5f, 3.0f)) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.player_speed_step_down),
                        neutral = true,
                        enabled = rate > 0.51f,
                        onClick = { onRate((rate - 0.05f).coerceIn(0.5f, 3.0f)) },
                    )
                    Text(
                        text = stringResource(Res.string.player_speed_value, formatNarrationRate(sliderVal)),
                        style = MaterialTheme.typography.headlineMedium.sharedTabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.player_speed_step_up),
                        neutral = true,
                        enabled = rate < 2.99f,
                        onClick = { onRate((rate + 0.05f).coerceIn(0.5f, 3.0f)) },
                    )
                }
                SharedThinSlider(
                    value = sliderVal.coerceIn(0.5f, 2.0f),
                    onValueChange = { v ->
                        val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.5f, 2.0f)
                        sliderVal = snapped
                    },
                    onValueChangeFinished = { onRate(sliderVal) },
                    valueRange = 0.5f..2.0f,
                    label = stringResource(Res.string.book_tts_speed),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (abs(rate - 1.0f) > 0.02f) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.player_speed_reset),
                        neutral = true,
                        onClick = { onRate(1.0f) },
                    )
                }
            }
        }

        val presets = listOf(0.8f, 1.0f, 1.2f, 1.25f, 1.5f, 2.0f)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { preset ->
                val selected = abs(rate - preset) < 0.03f
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else palette.cardSurface,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .sharedQuietClickable { onRate(preset) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.player_speed_value, formatNarrationRate(preset)),
                            style = MaterialTheme.typography.titleSmall.sharedTabular(),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NarrationSleepPanel(
    state: SharedBookNarrationState,
    narration: SharedBookNarrationCoordinator,
) {
    val palette = rememberSharedSettingsPalette()
    var customMinutes by remember { mutableIntStateOf(narration.lastSleepMinutes().coerceIn(1, 120)) }
    val hasActive = state.sleepTimer.active || state.stopAfterChapter

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (hasActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (state.stopAfterChapter || state.sleepTimer.atEpisodeEnd) {
                            stringResource(Res.string.narration_chapter_end)
                        } else {
                            stringResource(Res.string.player_sleep_remaining, formatDockTime(state.sleepTimer.remainingMs ?: 0L))
                        },
                        style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    if (!state.stopAfterChapter && !state.sleepTimer.atEpisodeEnd) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.player_sleep_add_five),
                            onClick = { narration.extendSleepMinutes(5) },
                        )
                    }
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.player_sleep_off_short),
                        danger = true,
                        onClick = narration::cancelSleepTimer,
                    )
                }
            }
        }

        val presets = listOf(15, 30, 45, 60, 90)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { mins ->
                val selected = state.sleepTimer.active && !state.stopAfterChapter && state.sleepPresetMinutes == mins
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else palette.cardSurface,
                    modifier = Modifier
                        .widthIn(min = 92.dp)
                        .height(52.dp)
                        .sharedQuietClickable { narration.startSleepMinutes(mins) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mins.toString(),
                            style = MaterialTheme.typography.titleMedium.sharedTabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = stringResource(Res.string.player_sleep_unit_minutes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (state.stopAfterChapter) MaterialTheme.colorScheme.primaryContainer else palette.cardSurface,
                modifier = Modifier
                    .widthIn(min = 112.dp)
                    .height(52.dp)
                    .sharedQuietClickable { narration.stopAfterCurrentChapter() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        SharedIcons.Outlined.Bedtime,
                        contentDescription = null,
                        tint = if (state.stopAfterChapter) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(Res.string.book_tts_sleep_chapter),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.stopAfterChapter) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Custom minutes capsule
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.cardSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = { customMinutes = (customMinutes - 5).coerceAtLeast(1) },
                    enabled = customMinutes > 1,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        SharedIcons.Filled.Remove,
                        contentDescription = stringResource(Res.string.player_sleep_custom_decrease),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = "$customMinutes ${stringResource(Res.string.player_sleep_unit_minutes)}", // ui-text: data
                    style = MaterialTheme.typography.titleMedium.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                IconButton(
                    onClick = { customMinutes = (customMinutes + 5).coerceAtMost(120) },
                    enabled = customMinutes < 120,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        SharedIcons.Outlined.Add,
                        contentDescription = stringResource(Res.string.player_sleep_custom_increase),
                        modifier = Modifier.size(18.dp),
                    )
                }
                SharedSettingsPillButton(
                    label = stringResource(Res.string.player_sleep_start_short),
                    primary = true,
                    onClick = { narration.startSleepMinutes(customMinutes) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NarrationOptionsPanel(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    purifyEnabledCount: Int,
    purifyTotalCount: Int,
    onOpenPurify: () -> Unit,
    onOpenVoiceManager: () -> Unit,
) {
    val settings by graph.books.readerSettings.collectAsState()
    val palette = rememberSharedSettingsPalette()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
            SharedSplicedSettingsRow(
                shape = sharedSplicedItemShape(0, 2),
                icon = SharedIcons.Outlined.MenuBook,
                tone = SharedSettingsTone.Book,
                title = stringResource(Res.string.book_tts_follow_page),
                checked = settings.ttsFollowPage,
                onClick = { narration.setFollowPage(!settings.ttsFollowPage) },
                trailing = {
                    SharedXmSwitch(checked = settings.ttsFollowPage, onCheckedChange = narration::setFollowPage)
                },
            )
            SharedSplicedSettingsRow(
                shape = sharedSplicedItemShape(1, 2),
                icon = SharedIcons.Filled.SkipNext,
                tone = SharedSettingsTone.Neutral,
                title = stringResource(Res.string.book_tts_auto_next_chapter),
                checked = settings.ttsAutoNextChapter,
                onClick = { narration.setAutoNextChapter(!settings.ttsAutoNextChapter) },
                trailing = {
                    SharedXmSwitch(checked = settings.ttsAutoNextChapter, onCheckedChange = narration::setAutoNextChapter)
                },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
            SharedSplicedSettingsRow(
                shape = sharedSplicedItemShape(0, 2),
                icon = SharedIcons.Outlined.AutoAwesome,
                tone = SharedSettingsTone.Book,
                title = stringResource(Res.string.purify_title),
                supporting = stringResource(Res.string.purify_summary, purifyEnabledCount, purifyTotalCount),
                showChevron = true,
                onClick = onOpenPurify,
            )
            SharedSplicedSettingsRow(
                shape = sharedSplicedItemShape(1, 2),
                icon = SharedIcons.Outlined.RecordVoiceOver,
                tone = SharedSettingsTone.Listen,
                title = stringResource(Res.string.book_tts_manage_engines),
                showChevron = true,
                onClick = onOpenVoiceManager,
            )
        }

        // Highlight accent color picker
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.narration_highlight),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    if (settings.ttsHighlightColor != null) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.appearance_color_default),
                            neutral = true,
                            onClick = { graph.books.updateReaderSettings { it.copy(ttsHighlightColor = null) } },
                        )
                    }
                }
                val accentChoices = listOf(
                    0xFF00796BL, 0xFF1976D2L, 0xFF7442B9L, 0xFFBB355EL, 0xFFC25408L,
                    0xFF2E7D32L, 0xFF00838FL, 0xFFAD1457L,
                )
                val activeAccent = settings.ttsHighlightColor
                    ?: (MaterialTheme.colorScheme.primary.toArgb().toLong() and 0xFFFFFFFFL)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    accentChoices.forEach { colorLong ->
                        val picked = activeAccent == colorLong
                        Box(
                            modifier = Modifier
                                .size(30.dp)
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
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatNarrationRate(rate: Float): String {
    val hundredths = (rate * 100f).roundToInt()
    val whole = hundredths / 100
    val frac = hundredths % 100
    return when {
        frac == 0 -> whole.toString()
        frac % 10 == 0 -> "$whole.${frac / 10}"
        else -> "$whole.${frac.toString().padStart(2, '0')}"
    }
}
