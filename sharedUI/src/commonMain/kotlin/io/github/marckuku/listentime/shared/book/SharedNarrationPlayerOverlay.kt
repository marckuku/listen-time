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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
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
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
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
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_timer
import io.github.marckuku.listentime.shared.generated.resources.book_tts_speed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.narration_chapter_short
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
import io.github.marckuku.listentime.shared.generated.resources.player_speed_value
import io.github.marckuku.listentime.shared.generated.resources.purify_summary
import io.github.marckuku.listentime.shared.generated.resources.purify_title
import io.github.marckuku.listentime.shared.listen.PlayerCompanionTabBar
import io.github.marckuku.listentime.shared.listen.PlayerGlassToolIsland
import io.github.marckuku.listentime.shared.listen.PlayerIslandSlot
import io.github.marckuku.listentime.shared.listen.PlayerStageIconAction
import io.github.marckuku.listentime.shared.listen.SharedSleepDialog
import io.github.marckuku.listentime.shared.listen.SharedSpeedDialog
import io.github.marckuku.listentime.shared.ui.SharedDetailArtworkBackdrop
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedModeSwitch
import io.github.marckuku.listentime.shared.ui.SharedPlayingBars
import io.github.marckuku.listentime.shared.ui.SharedPlayingMarkSize
import io.github.marckuku.listentime.shared.ui.SharedSeekBar
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwap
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
}

/**
 * 1:1 Unified fullscreen / dual-stage cross-platform novel read-aloud player overlay
 * (`ui.md` §5, Android `NarrationPlayer.kt` & `SharedListenPlayerOverlay.kt` parity):
 * - Wide (`≥840dp & ≥480dp`): Liquid Glass dual-stage with 3:4 portrait book cover, left-aligned
 *   `PlayerMetaHeader`, 3 icon-only stage actions, unified seekbar, 5-button zero-ripple transport,
 *   bottom 4-slot Liquid Glass `PlayerGlassToolIsland` (`目录 · 倍速 · 定时 · 停止`), and animated
 *   right Liquid Glass companion panel (`正文` / `目录` + trailing `RecordVoiceOver` glass button).
 * - Compact (`<840dp`): `SharedModeSwitch` (`播放` / `正文`) + `HorizontalPager` + pull-down dismiss
 *   + transport bar on Text page + modal dialogs.
 * - Speed (`SharedSpeedDialog(narration = true)`), Sleep (`SharedSleepDialog(isNarration = true)`),
 *   Reading Options (`SharedNarrationOptionsDialog`), Voice & Cast Manager (`SharedBookTtsManagerDialog`),
 *   and Speaker Reassignment (`SharedReassignSpeakerDialog`) all match Android 1:1.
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

    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val emphasis = settings.ttsHighlightColor?.let { Color(it) } ?: scheme.primary
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()

    var showCompanion by rememberSaveable { mutableStateOf(true) }
    var companionTab by rememberSaveable { mutableStateOf(SharedNarrationCompanionTab.Text) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showOptionsDialog by remember { mutableStateOf(false) }
    var showContentsDialog by remember { mutableStateOf(false) }
    var showVoiceManager by remember { mutableStateOf(false) }
    var reassignTarget by remember { mutableStateOf<SharedParagraphSpeakerChip?>(null) }
    var showPurifyDialog by remember { mutableStateOf(false) }

    SharedBackHandler(enabled = true) {
        when {
            reassignTarget != null -> reassignTarget = null
            showPurifyDialog -> showPurifyDialog = false
            showVoiceManager -> showVoiceManager = false
            showOptionsDialog -> showOptionsDialog = false
            showSpeedDialog -> showSpeedDialog = false
            showSleepDialog -> showSleepDialog = false
            showContentsDialog -> showContentsDialog = false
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
        onOpenReader(
            currentBook.copy(durChapterIndex = state.chapterIndex, durChapterPos = state.charOffset),
            state.chapterIndex,
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = scheme.background,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val isDualStage = maxWidth >= 840.dp && maxHeight >= 480.dp
            val companionWidth = (maxWidth * 0.55f).coerceAtLeast(360.dp).coerceAtMost(maxWidth * 0.62f)

            SharedDetailArtworkBackdrop(
                artworkUrl = state.bookCoverUrl,
                modifier = Modifier.fillMaxSize(),
            )

            Column(Modifier.fillMaxSize()) {
                if (isDualStage) {
                    // Wide Dual-Stage Top Bar matching SharedListenPlayerOverlay & Android DualStagePlayerTopBar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SharedTopGlassIconButton(
                            icon = SharedIcons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(Res.string.player_minimize),
                            onClick = onDismiss,
                        )
                        Spacer(Modifier.weight(1f))
                        SharedTopGlassIconButton(
                            icon = if (showCompanion) SharedIcons.Outlined.LeftPanelClose else SharedIcons.Outlined.LeftPanelOpen,
                            contentDescription = stringResource(Res.string.player_companion_toggle),
                            onClick = { showCompanion = !showCompanion },
                        )
                    }

                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        NarrationPrimaryStage(
                            state = state,
                            emphasis = emphasis,
                            isDark = isDark,
                            isDualStage = true,
                            showPreviewLine = !(showCompanion && companionTab == SharedNarrationCompanionTab.Text),
                            tocActive = showCompanion && companionTab == SharedNarrationCompanionTab.Contents,
                            speedDialogOpen = showSpeedDialog,
                            sleepDialogOpen = showSleepDialog,
                            onOpenReader = ::jumpToReader,
                            onOpenPreview = {
                                companionTab = SharedNarrationCompanionTab.Text
                                showCompanion = true
                            },
                            onOpenOptions = { showOptionsDialog = true },
                            onOpenVoiceManager = { showVoiceManager = true },
                            onOpenContents = {
                                companionTab = SharedNarrationCompanionTab.Contents
                                showCompanion = true
                            },
                            onOpenSpeed = { showSpeedDialog = true },
                            onOpenSleep = { showSleepDialog = true },
                            onDismiss = onDismiss,
                            narration = narration,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )

                        AnimatedVisibility(
                            visible = showCompanion,
                            enter = if (animate) {
                                expandHorizontally(motion.defaultSpatialSpec(), expandFrom = Alignment.Start) +
                                    slideInHorizontally(motion.defaultSpatialSpec()) { it / 8 } +
                                    fadeIn(motion.fastEffectsSpec())
                            } else {
                                fadeIn(snap())
                            },
                            exit = if (animate) {
                                shrinkHorizontally(motion.defaultSpatialSpec(), shrinkTowards = Alignment.Start) +
                                    slideOutHorizontally(motion.defaultSpatialSpec()) { it / 8 } +
                                    fadeOut(motion.fastEffectsSpec())
                            } else {
                                fadeOut(snap())
                            },
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            val isOled = isDark && scheme.background == Color.Black
                            val companionShape = RoundedCornerShape(26.dp)
                            val glassFill = remember(isDark, isOled) {
                                when {
                                    isOled -> Brush.verticalGradient(listOf(Color(0xE013161C), Color(0xD40D0F14)))
                                    isDark -> Brush.verticalGradient(listOf(Color(0xE01D2129), Color(0xD4161A21)))
                                    else -> Brush.verticalGradient(listOf(Color(0xEBFFFFFF), Color(0xDCF6F8FB)))
                                }
                            }
                            val edgeBrush = remember(isDark, scheme.outlineVariant) {
                                if (isDark) {
                                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f)))
                                } else {
                                    Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.40f)))
                                }
                            }
                            val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)

                            Box(
                                modifier = Modifier
                                    .width(companionWidth)
                                    .fillMaxHeight()
                                    .padding(top = 4.dp, end = 20.dp, bottom = 18.dp, start = 6.dp)
                                    .xmShadow(XmShadowLevel.Floating, companionShape, darkOverride = isDark)
                                    .clip(companionShape)
                                    .background(glassFill)
                                    .border(0.6.dp, edgeBrush, companionShape)
                                    .drawWithContent {
                                        drawContent()
                                        val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
                                        drawLine(
                                            color = topRim,
                                            start = Offset(inset, 0.75.dp.toPx()),
                                            end = Offset(size.width - inset, 0.75.dp.toPx()),
                                            strokeWidth = 1.dp.toPx(),
                                        )
                                    },
                            ) {
                                Column(Modifier.fillMaxSize()) {
                                    val tabs = listOf(
                                        SharedNarrationCompanionTab.Text to stringResource(Res.string.narration_text),
                                        SharedNarrationCompanionTab.Contents to stringResource(Res.string.book_reader_toc),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        PlayerCompanionTabBar(
                                            labels = tabs.map { it.second },
                                            selected = tabs.indexOfFirst { it.first == companionTab }.coerceAtLeast(0),
                                            onSelect = { idx -> companionTab = tabs[idx].first },
                                            modifier = Modifier.weight(1f),
                                        )
                                        SharedTopGlassIconButton(
                                            icon = SharedIcons.Outlined.RecordVoiceOver,
                                            contentDescription = stringResource(Res.string.book_tts_manage_engines),
                                            onClick = { showVoiceManager = true },
                                        )
                                    }
                                    Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp)) {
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
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Compact (<840dp): 2-page pager (`播放` / `正文`) matching Android NarrationPlayer.kt 1:1
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                            )
                        }
                        if (pagerState.currentPage == 1) {
                            SharedTopGlassIconButton(
                                icon = SharedIcons.Outlined.RecordVoiceOver,
                                contentDescription = stringResource(Res.string.book_tts_manage_engines),
                                onClick = { showVoiceManager = true },
                            )
                        } else {
                            Spacer(Modifier.size(40.dp))
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) { page ->
                        if (page == 0) {
                            NarrationPrimaryStage(
                                state = state,
                                emphasis = emphasis,
                                isDark = isDark,
                                isDualStage = false,
                                showPreviewLine = true,
                                tocActive = showContentsDialog,
                                speedDialogOpen = showSpeedDialog,
                                sleepDialogOpen = showSleepDialog,
                                onOpenReader = ::jumpToReader,
                                onOpenPreview = {
                                    scope.launch {
                                        if (animate) pagerState.animateScrollToPage(1) else pagerState.scrollToPage(1)
                                    }
                                },
                                onOpenOptions = { showOptionsDialog = true },
                                onOpenVoiceManager = { showVoiceManager = true },
                                onOpenContents = { showContentsDialog = true },
                                onOpenSpeed = { showSpeedDialog = true },
                                onOpenSleep = { showSleepDialog = true },
                                onDismiss = onDismiss,
                                narration = narration,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = palette.cardSurface.copy(alpha = 0.90f),
                                border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Box(Modifier.weight(1f).fillMaxWidth()) {
                                        NarrationTextStream(
                                            state = state,
                                            emphasis = emphasis,
                                            narration = narration,
                                            onTapSpeakerChip = { reassignTarget = it },
                                        )
                                    }
                                    NarrationTransportBlock(
                                        state = state,
                                        emphasis = emphasis,
                                        isDark = isDark,
                                        narration = narration,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        SharedSpeedDialog(
            speed = state.speechRate,
            isAlbumScoped = false,
            narration = true,
            onSetSpeed = narration::setSpeechRate,
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showSleepDialog) {
        SharedSleepDialog(
            sleepTimer = state.sleepTimer,
            isSong = false,
            isNarration = true,
            initialCustomMinutes = remember { narration.lastSleepMinutes() },
            onStartMinutes = narration::startSleepMinutes,
            onExtendFiveMin = { narration.extendSleepMinutes(5) },
            onStopAtItemEnd = narration::stopAfterCurrentChapter,
            onCancel = narration::cancelSleepTimer,
            onDismiss = { showSleepDialog = false },
        )
    }

    if (showOptionsDialog) {
        SharedNarrationOptionsDialog(
            graph = graph,
            narration = narration,
            purifyEnabledCount = purifyRules.count { it.isEnabled },
            purifyTotalCount = purifyRules.size,
            onOpenPurify = {
                showOptionsDialog = false
                showPurifyDialog = true
            },
            onDismiss = { showOptionsDialog = false },
        )
    }

    if (showContentsDialog) {
        XmAlertDialog(
            onDismissRequest = { showContentsDialog = false },
            title = { Text(stringResource(Res.string.book_reader_toc)) },
            text = {
                Box(Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 460.dp)) {
                    NarrationChaptersList(
                        state = state,
                        emphasis = emphasis,
                        narration = narration,
                        onPicked = { showContentsDialog = false },
                    )
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    neutral = true,
                    onClick = { showContentsDialog = false },
                )
            },
        )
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
        val currentBook = narration.currentBook()
        val currentChapter = narration.currentChapters().getOrNull(state.chapterIndex)
        val currentBody = state.paragraphs.joinToString("\n").takeIf { it.isNotBlank() }
        ReaderQuickPurifyDialog(
            bookName = state.bookName,
            initialPattern = "",
            graph = graph,
            book = currentBook,
            chapter = currentChapter,
            rawChapterBody = currentBody,
            onOpenAiSettings = onOpenAiSettings,
            onSave = { rule -> graph.books.savePurifyRule(rule) },
            onDismiss = { showPurifyDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NarrationPrimaryStage(
    state: SharedBookNarrationState,
    emphasis: Color,
    isDark: Boolean,
    isDualStage: Boolean,
    showPreviewLine: Boolean,
    tocActive: Boolean,
    speedDialogOpen: Boolean,
    sleepDialogOpen: Boolean,
    onOpenReader: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenVoiceManager: () -> Unit,
    onOpenContents: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSleep: () -> Unit,
    onDismiss: () -> Unit,
    narration: SharedBookNarrationCoordinator,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val isPlaying = state.speaking && !state.paused
    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "narrationCoverScale",
    )

    BoxWithConstraints(
        modifier = modifier.then(
            if (!isDualStage) {
                Modifier.pointerInput(onDismiss) {
                    var draggedY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { draggedY = 0f },
                        onDragEnd = {
                            if (draggedY > 110f) onDismiss()
                            draggedY = 0f
                        },
                        onDragCancel = { draggedY = 0f },
                    ) { _, dragAmount ->
                        if (dragAmount > 0f) draggedY += dragAmount
                    }
                }
            } else {
                Modifier
            },
        ),
    ) {
        val coverHeight = (minOf((maxWidth - 64.dp) / 0.75f, maxHeight * 0.42f))
            .coerceIn(168.dp, if (isDualStage) 268.dp else 260.dp)
        val tightVertical = maxHeight < 560.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .xmVerticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (tightVertical) 6.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Portrait 3:4 book cover matching Android NarrationPlayer (`Hero` shadow, 18dp corner)
            val coverShape = RoundedCornerShape(18.dp)
            SharedArtworkImage(
                url = state.bookCoverUrl,
                shape = coverShape,
                fallbackIcon = SharedIcons.Outlined.MenuBook,
                fallbackIconSize = 52.dp,
                modifier = Modifier
                    .height(coverHeight)
                    .aspectRatio(0.75f)
                    .graphicsLayer {
                        scaleX = coverScale
                        scaleY = coverScale
                    }
                    .xmShadow(XmShadowLevel.Hero, coverShape, darkOverride = isDark),
            )

            Spacer(Modifier.height(if (tightVertical) 14.dp else 20.dp))

            // Left-aligned PlayerMetaHeader (`ui.md` §5 & Android PlayerChrome.PlayerMetaHeader 1:1)
            Column(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = state.chapterTitle.ifBlank { state.bookName },
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.bookName.isNotBlank() && state.bookName != state.chapterTitle) {
                    val readDesc = stringResource(Res.string.narration_read)
                    Row(
                        modifier = Modifier
                            .heightIn(min = 26.dp)
                            .sharedQuietClickable(
                                role = Role.Button,
                                onClickLabel = readDesc,
                                onClick = onOpenReader,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.bookName,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = SharedIcons.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                }

                // Single-line plain theme-colored live preview (smoothly hides when dual-stage shows Text)
                val previewText = state.currentText.ifBlank { state.paragraphs.firstOrNull().orEmpty() }
                AnimatedVisibility(
                    visible = showPreviewLine && previewText.isNotBlank(),
                    enter = if (animate) {
                        expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.fastEffectsSpec())
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animate) {
                        shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
                    } else {
                        fadeOut(snap())
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(6.dp))
                        AnimatedContent(
                            targetState = previewText,
                            transitionSpec = {
                                if (animate) {
                                    (fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { it / 4 }) togetherWith
                                        (fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 4 })
                                } else {
                                    fadeIn(snap()) togetherWith fadeOut(snap())
                                }
                            },
                            label = "narrationPreviewLine",
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(onClick = onOpenPreview),
                        ) { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                                fontWeight = FontWeight.Medium,
                                color = emphasis,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (tightVertical) 8.dp else 12.dp))

            // 3 quiet icon-only stage actions matching Android NarrationControls (Options / Voices / Restart)
            Row(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerStageIconAction(
                    icon = SharedIcons.Outlined.Tune,
                    contentDescription = stringResource(Res.string.narration_options),
                    onClick = onOpenOptions,
                )
                PlayerStageIconAction(
                    icon = SharedIcons.Outlined.RecordVoiceOver,
                    contentDescription = stringResource(Res.string.book_tts_manage_engines),
                    onClick = onOpenVoiceManager,
                )
                PlayerStageIconAction(
                    icon = SharedIcons.Filled.Replay,
                    contentDescription = stringResource(Res.string.player_go_to_start),
                    enabled = state.canSeek,
                    tint = if (state.canSeek) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.36f),
                    onClick = narration::restartChapter,
                )
            }

            Spacer(Modifier.height(if (tightVertical) 6.dp else 10.dp))

            NarrationTransportBlock(
                state = state,
                emphasis = emphasis,
                isDark = isDark,
                narration = narration,
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            )

            state.error?.takeIf { it.isNotBlank() }?.let { err ->
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = scheme.errorContainer,
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${stringResource(Res.string.book_tts_error)} · $err", // ui-text: data
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            primary = true,
                            onClick = narration::resume,
                        )
                    }
                }
            }

            Spacer(Modifier.height(if (tightVertical) 12.dp else 18.dp))

            // Bottom Liquid Glass 4-slot tool island matching Android ListeningTools order 1:1: TOC · Speed · Sleep · Stop
            val speedChanged = abs(state.speechRate - 1.0f) > 0.02f
            val speedText = if (speedChanged) {
                stringResource(Res.string.player_speed_value, formatNarrationRate(state.speechRate))
            } else {
                stringResource(Res.string.book_tts_speed)
            }
            val sleepActive = state.sleepTimer.active || state.stopAfterChapter
            val sleepLabel = when {
                state.stopAfterChapter || state.sleepTimer.atEpisodeEnd -> stringResource(Res.string.narration_chapter_short)
                state.sleepTimer.active -> formatDockTime(state.sleepTimer.remainingMs ?: 0L)
                else -> stringResource(Res.string.book_tts_sleep_timer)
            }

            PlayerGlassToolIsland(modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
                PlayerIslandSlot(
                    icon = SharedIcons.Outlined.Toc,
                    label = stringResource(Res.string.book_reader_toc),
                    active = tocActive,
                    enabled = state.totalChapters > 0,
                    accentOverride = emphasis,
                    onClick = onOpenContents,
                    modifier = Modifier.weight(1f),
                )
                PlayerIslandSlot(
                    icon = if (speedChanged) null else SharedIcons.Outlined.Speed,
                    label = speedText,
                    active = speedChanged || speedDialogOpen,
                    accentOverride = emphasis,
                    tabular = true,
                    onClick = onOpenSpeed,
                    modifier = Modifier.weight(1f),
                )
                PlayerIslandSlot(
                    icon = if (sleepActive) SharedIcons.Filled.Timer else SharedIcons.Outlined.Timer,
                    label = sleepLabel,
                    active = sleepActive || sleepDialogOpen,
                    accentOverride = emphasis,
                    tabular = sleepActive,
                    onClick = onOpenSleep,
                    modifier = Modifier.weight(1f),
                )
                PlayerIslandSlot(
                    icon = SharedIcons.Outlined.Close,
                    label = stringResource(Res.string.book_tts_stop),
                    danger = true,
                    onClick = narration::stop,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NarrationTransportBlock(
    state: SharedBookNarrationState,
    emphasis: Color,
    isDark: Boolean,
    narration: SharedBookNarrationCoordinator,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isPlaying = state.speaking && !state.paused
    val isError = !state.error.isNullOrBlank()
    var scrubbingRatio by remember(state.chapterIndex) { mutableStateOf<Float?>(null) }
    val displayRatio = scrubbingRatio ?: state.progress
    val displayPosMs = scrubbingRatio?.let { (it * state.durationMs).toLong() } ?: state.positionMs

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SharedSeekBar(
                value = displayRatio,
                enabled = state.canSeek,
                compact = false,
                activeColor = emphasis,
                stateDescriptionText = "${formatDockTime(displayPosMs)} / ${formatDockTime(state.durationMs)}",
                onValueChange = { r -> scrubbingRatio = r.coerceIn(0f, 1f) },
                onValueChangeFinished = {
                    val target = scrubbingRatio
                    scrubbingRatio = null
                    if (target != null && state.durationMs > 0L) {
                        narration.seekTo((target * state.durationMs).toLong())
                    }
                },
                onValueChangeCancelled = { scrubbingRatio = null },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDockTime(displayPosMs),
                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                    color = if (scrubbingRatio != null) emphasis else scheme.onSurfaceVariant,
                )
                Text(
                    text = formatDockTime(state.durationMs),
                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        // 5-button zero-ripple transport row: Prev Para · Prev Chapter · 68dp Play · Next Chapter · Next Para
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val prevParaEnabled = state.totalUtterances > 0 && (state.canPreviousChapter || state.paragraphIndex > 0)
            PlayerStageIconAction(
                icon = SharedIcons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(Res.string.book_tts_prev_para),
                enabled = prevParaEnabled,
                tint = if (prevParaEnabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.36f),
                buttonSize = 48.dp,
                iconSize = 28.dp,
                onClick = narration::previousParagraph,
            )
            PlayerStageIconAction(
                icon = SharedIcons.Filled.SkipPrevious,
                contentDescription = stringResource(Res.string.book_reader_prev_chapter),
                enabled = state.canPreviousChapter,
                tint = if (state.canPreviousChapter) scheme.onSurface else scheme.onSurface.copy(alpha = 0.36f),
                buttonSize = 48.dp,
                iconSize = 30.dp,
                onClick = narration::previousChapter,
            )

            val onPlayFg = if (emphasis.luminance() > 0.5f) Color.Black else Color.White
            Surface(
                shape = CircleShape,
                color = emphasis,
                modifier = Modifier
                    .size(68.dp)
                    .xmShadow(XmShadowLevel.Floating, CircleShape, darkOverride = isDark)
                    .sharedPressable(
                        role = Role.Button,
                        onClick = if (isError) narration::resume else narration::togglePlayPause,
                    ),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = onPlayFg,
                        )
                    } else {
                        val iconKey = when {
                            isError -> 2
                            isPlaying -> 1
                            else -> 0
                        }
                        SharedXmSwap(target = iconKey) { key ->
                            Icon(
                                imageVector = when (key) {
                                    2 -> SharedIcons.Outlined.Refresh
                                    1 -> SharedIcons.Filled.Pause
                                    else -> SharedIcons.Filled.PlayArrow
                                },
                                contentDescription = stringResource(
                                    when (key) {
                                        2 -> Res.string.action_retry
                                        1 -> Res.string.book_tts_pause
                                        else -> Res.string.book_tts_resume
                                    },
                                ),
                                tint = onPlayFg,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }

            PlayerStageIconAction(
                icon = SharedIcons.Filled.SkipNext,
                contentDescription = stringResource(Res.string.book_reader_next_chapter),
                enabled = state.canNextChapter,
                tint = if (state.canNextChapter) scheme.onSurface else scheme.onSurface.copy(alpha = 0.36f),
                buttonSize = 48.dp,
                iconSize = 30.dp,
                onClick = narration::nextChapter,
            )
            val nextParaEnabled = state.totalUtterances > 0 && (state.canNextChapter || state.paragraphIndex < state.paragraphs.lastIndex)
            PlayerStageIconAction(
                icon = SharedIcons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.book_tts_next_para),
                enabled = nextParaEnabled,
                tint = if (nextParaEnabled) scheme.onSurface else scheme.onSurface.copy(alpha = 0.36f),
                buttonSize = 48.dp,
                iconSize = 28.dp,
                onClick = narration::nextParagraph,
            )
        }
    }
}

/**
 * 1:1 Reading Options dialog matching Android `NarrationToolSheet.kt`:
 * Strictly separates reading options (`跟随翻页`, `自动朗读下一章`, `替换净化`) from voice/TTS management.
 */
@Composable
private fun SharedNarrationOptionsDialog(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    purifyEnabledCount: Int,
    purifyTotalCount: Int,
    onOpenPurify: () -> Unit,
    onDismiss: () -> Unit,
) {
    val settings by graph.books.readerSettings.collectAsState()
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.narration_options),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .sharedPressable(
                                hoverShape = CircleShape,
                                role = Role.Button,
                                onClickLabel = stringResource(Res.string.action_close),
                                onClick = onDismiss,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            SharedIcons.Outlined.Close,
                            contentDescription = stringResource(Res.string.action_close),
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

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
                            SharedXmSwitch(
                                checked = settings.ttsAutoNextChapter,
                                onCheckedChange = narration::setAutoNextChapter,
                            )
                        },
                    )
                }

                SharedSplicedSettingsRow(
                    shape = sharedSplicedItemShape(0, 1),
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.purify_title),
                    supporting = stringResource(Res.string.purify_summary, purifyEnabledCount, purifyTotalCount),
                    showChevron = true,
                    onClick = onOpenPurify,
                )
            }
        },
        confirmButton = {},
    )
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
            contentPadding = PaddingValues(top = 12.dp, bottom = 72.dp, start = 4.dp, end = 12.dp),
            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(listState, bottomPadding = 52.dp),
        ) {
            item(key = "header") {
                Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = state.chapterTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!state.error.isNullOrBlank()) {
                        Text(
                            text = stringResource(Res.string.book_tts_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else if (state.paragraphIndex in state.paragraphs.indices) {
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
                                    color = chipBg.copy(alpha = if (current) 0.95f else 0.68f),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .sharedQuietClickable(role = Role.Button) { onTapSpeakerChip(chip) },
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

        // Floating multi-role AI analysis / failure retry pill matching Android frostedDock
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
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, end = if (!follow) 52.dp else 0.dp)
                    .xmShadow(XmShadowLevel.Floating, CircleShape),
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 36.dp).padding(start = 12.dp, end = if (isError) 8.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.multiRoleAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = SharedIcons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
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
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .sharedPressable(
                                    hoverShape = CircleShape,
                                    role = Role.Button,
                                    onClickLabel = stringResource(Res.string.action_close),
                                    onClick = narration::dismissMultiRoleError,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                SharedIcons.Outlined.Close,
                                contentDescription = stringResource(Res.string.action_close),
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
            contentPadding = PaddingValues(end = 10.dp, bottom = 52.dp),
            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(listState, bottomPadding = 52.dp),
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
