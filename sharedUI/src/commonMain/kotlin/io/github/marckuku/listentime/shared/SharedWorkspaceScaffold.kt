package io.github.marckuku.listentime.shared

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import io.github.marckuku.listentime.shared.ui.SharedSeekBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.ProvideWindowAdaptiveSpec
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.app_name
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.generated.resources.nav_rail_collapse
import io.github.marckuku.listentime.shared.generated.resources.nav_rail_expand
import io.github.marckuku.listentime.shared.generated.resources.player_open
import io.github.marckuku.listentime.shared.generated.resources.player_queue
import io.github.marckuku.listentime.shared.playback.SharedPlaybackProgress
import io.github.marckuku.listentime.shared.ui.LocalSharedRenderingPaused
import io.github.marckuku.listentime.shared.ui.SharedXmSwap
import kotlinx.coroutines.flow.StateFlow
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.rememberSharedBookCloseExit
import io.github.marckuku.listentime.shared.ui.rememberSharedBookOpenEnter
import io.github.marckuku.listentime.shared.ui.rememberSharedPageSlideSpec
import io.github.marckuku.listentime.shared.ui.rememberSharedPlayerEnter
import io.github.marckuku.listentime.shared.ui.rememberSharedPlayerExit
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Visual grouping inside the floating side navigation rail (`Primary` content, `Secondary` history, `Footer` system). */
enum class SharedNavSection {
    Primary,
    Secondary,
    Footer,
}

/** Top-level navigation item descriptor shared across mobile, tablet, and desktop shells. */
data class SharedNavItem(
    val id: String,
    val labelRes: StringResource,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val section: SharedNavSection = SharedNavSection.Primary,
)

/** Snapshot rendered by [SharedWidePlaybackDock] on `≥840dp` tablet and desktop windows. */
data class WideDockState(
    val trackId: String = "",
    val title: String,
    val subtitle: String,
    val isPlaying: Boolean,
    val isBusy: Boolean = false,
    val progress: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val leadingProgressText: String? = null,
    val trailingProgressText: String? = null,
    val canPrevious: Boolean = true,
    val canNext: Boolean = true,
)

/** Controls enter/exit transition style for [SharedWorkspaceScaffold]'s fullscreen immersive overlay. */
enum class SharedImmersiveKind {
    Player,
    Book,
}

/**
 * Dynamic bottom safe inset provided by [SharedWorkspaceScaffold] so scrollable content never gets
 * covered by the floating wide playback dock, compact mini player, or compact bottom navigation bar.
 */
val LocalSharedBottomInset = compositionLocalOf { 24.dp }

/**
 * LIFO back-action registry used on desktop & cross-platform shells so `Esc` cleanly dismisses
 * nested panels, search bars, multi-select toolbars, and drill-in subpages in top-down order.
 */
class SharedBackDispatcher {
    private val handlers = mutableListOf<() -> Boolean>()

    fun register(handler: () -> Boolean): () -> Unit {
        handlers.add(handler)
        return { handlers.remove(handler) }
    }

    fun dispatch(): Boolean {
        for (i in handlers.lastIndex downTo 0) {
            if (handlers[i].invoke()) return true
        }
        return false
    }
}

val LocalSharedBackDispatcher = compositionLocalOf<SharedBackDispatcher?> { null }

/** Registers a layered back/Escape consumer active while [enabled] is true. */
@Composable
fun SharedBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    val dispatcher = LocalSharedBackDispatcher.current ?: return
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnBack by rememberUpdatedState(onBack)
    DisposableEffect(dispatcher) {
        val unregister = dispatcher.register {
            if (currentEnabled) {
                currentOnBack()
                true
            } else {
                false
            }
        }
        onDispose { unregister() }
    }
}

private val CollapsedRailWidth = 68.dp
private val ExpandedRailWidth = 198.dp
private val RailOuterStartPadding = 14.dp
private val RailContentGap = 10.dp
private val CollapsedFloatingRailShape = RoundedCornerShape(26.dp)
private val ExpandedFloatingRailShape = RoundedCornerShape(24.dp)
private val RailItemShape = RoundedCornerShape(16.dp)
private val WideDockShape = RoundedCornerShape(24.dp)

/**
 * Cross-platform adaptive workspace scaffold following `harness/rules/ui.md`:
 * - `<600dp`: compact single column with bottom navigation & mini player slots
 * - `600–839dp`: collapsed 74dp floating glass side rail
 * - `≥840dp`: expandable 74dp/208dp floating glass side rail (never displaying global Ximalaya account identity) +
 *   optional master-detail dual-pane workspace + bottom static Liquid Glass playback dock
 * - Immersive pages (such as `BookReader` or fullscreen player) animate smoothly over the workspace.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedWorkspaceScaffold(
    destinations: List<SharedNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    railTopContent: (@Composable () -> Unit)? = null,
    toggleRailNonce: Int = 0,
    immersiveContent: (@Composable () -> Unit)? = null,
    immersiveKind: SharedImmersiveKind = SharedImmersiveKind.Player,
    wideDock: (@Composable () -> Unit)? = null,
    compactMiniPlayer: (@Composable () -> Unit)? = null,
    compactOverlay: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    ProvideWindowAdaptiveSpec {
        val windowSpec = LocalWindowSpec.current
        val animate = rememberPlatformAnimationsEnabled()
        val motion = MaterialTheme.motionScheme
        val slideSpec = rememberSharedPageSlideSpec()
        var railOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
        val railExpanded = railOverride ?: windowSpec.expandRailByDefault
        LaunchedEffect(toggleRailNonce) {
            if (toggleRailNonce > 0 && windowSpec.canExpandRail) {
                railOverride = !railExpanded
            }
        }

        // Keep last non-null overlay composables alive while exit animations run so dismiss glides smoothly.
        var lastImmersive by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
        var lastImmersiveKind by remember { mutableStateOf(immersiveKind) }
        if (immersiveContent != null) {
            lastImmersive = immersiveContent
            lastImmersiveKind = immersiveKind
        }
        var lastWideDock by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
        if (wideDock != null) lastWideDock = wideDock
        var lastCompactMini by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
        if (compactMiniPlayer != null) lastCompactMini = compactMiniPlayer

        val dockEnter = if (animate) {
            slideInVertically(slideSpec) { it } + fadeIn(motion.fastEffectsSpec())
        } else {
            fadeIn(snap())
        }
        val dockExit = if (animate) {
            slideOutVertically(slideSpec) { it } + fadeOut(motion.fastEffectsSpec())
        } else {
            fadeOut(snap())
        }
        val density = LocalDensity.current
        var measuredWideDockPx by remember { mutableIntStateOf(0) }
        val measuredWideDockDp = with(density) { measuredWideDockPx.toDp() }
        val bottomInset = when {
            windowSpec.isDualPane && wideDock != null ->
                maxOf(144.dp, if (measuredWideDockPx > 0) measuredWideDockDp + 44.dp else 144.dp)
            !windowSpec.useSideNav && compactMiniPlayer != null -> 168.dp
            !windowSpec.useSideNav -> 96.dp
            compactMiniPlayer != null -> 104.dp
            else -> 28.dp
        }

        val effectiveRailExpanded = windowSpec.useSideNav && railExpanded && windowSpec.canExpandRail
        val railExpandFraction by animateFloatAsState(
            targetValue = if (effectiveRailExpanded) 1f else 0f,
            animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
            label = "sharedWorkspaceRailFraction",
        )
        val railCardWidth = CollapsedRailWidth + (ExpandedRailWidth - CollapsedRailWidth) * railExpandFraction
        val railContentStartPadding = if (windowSpec.useSideNav) {
            RailOuterStartPadding + railCardWidth + RailContentGap
        } else {
            0.dp
        }

        Box(modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = railContentStartPadding),
            ) {
                CompositionLocalProvider(LocalSharedBottomInset provides bottomInset) {
                    content()
                }
                when {
                    windowSpec.isDualPane -> {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = wideDock != null,
                            enter = dockEnter,
                            exit = dockExit,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { measuredWideDockPx = it.height },
                                contentAlignment = Alignment.Center,
                            ) {
                                (wideDock ?: lastWideDock)?.invoke()
                            }
                        }
                    }
                    !windowSpec.useSideNav -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnimatedVisibility(
                                visible = compactMiniPlayer != null,
                                enter = dockEnter,
                                exit = dockExit,
                            ) {
                                (compactMiniPlayer ?: lastCompactMini)?.invoke()
                            }
                            SharedFloatingBottomBar(
                                destinations = destinations,
                                selectedId = selectedId,
                                onSelect = onSelect,
                            )
                        }
                    }
                    compactMiniPlayer != null || lastCompactMini != null -> {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = compactMiniPlayer != null,
                            enter = dockEnter,
                            exit = dockExit,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                (compactMiniPlayer ?: lastCompactMini)?.invoke()
                            }
                        }
                    }
                    compactOverlay != null -> {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            compactOverlay()
                        }
                    }
                }
            }

            if (windowSpec.useSideNav) {
                SharedNavigationRail(
                    destinations = destinations,
                    selectedId = selectedId,
                    onSelect = onSelect,
                    expanded = railExpanded,
                    canExpand = windowSpec.canExpandRail,
                    onToggleExpanded = { railOverride = !railExpanded },
                    topContent = railTopContent,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
            }

            val immersiveEnter = when (lastImmersiveKind) {
                SharedImmersiveKind.Book -> rememberSharedBookOpenEnter()
                SharedImmersiveKind.Player -> rememberSharedPlayerEnter()
            }
            val immersiveExit = when (lastImmersiveKind) {
                SharedImmersiveKind.Book -> rememberSharedBookCloseExit()
                SharedImmersiveKind.Player -> rememberSharedPlayerExit()
            }
            AnimatedVisibility(
                visible = immersiveContent != null,
                enter = immersiveEnter,
                exit = immersiveExit,
                modifier = Modifier.fillMaxSize(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    (immersiveContent ?: lastImmersive)?.invoke()
                }
            }
        }
    }
}

/**
 * Reusable `≥840dp` master-detail dual-pane container with independent left list width (`320–360dp`),
 * 1px hairline divider, and fluid right detail stage. Falls back to single-pane when width `<840dp`.
 */
@Composable
fun SharedDualPaneContent(
    listPane: @Composable () -> Unit,
    detailPane: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val windowSpec = LocalWindowSpec.current
    if (windowSpec.isDualPane && detailPane != null) {
        val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
        Row(modifier.fillMaxSize()) {
            Box(
                Modifier
                    .width(windowSpec.listPaneWidth)
                    .fillMaxHeight()
                    .drawBehind {
                        drawLine(
                            color = dividerColor,
                            start = Offset(size.width - 0.5.dp.toPx(), 0f),
                            end = Offset(size.width - 0.5.dp.toPx(), size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
            ) {
                listPane()
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                detailPane()
            }
        }
    } else {
        Box(modifier.fillMaxSize()) {
            listPane()
        }
    }
}

private data class SharedRailItemRect(val rootTopPx: Float, val heightPx: Float)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedNavigationRail(
    destinations: List<SharedNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    expanded: Boolean,
    canExpand: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
    topContent: (@Composable () -> Unit)? = null,
) {
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isDark = colors.background.luminance() < 0.5f
    val isOled = colors.background == Color.Black

    val glassFill = remember(isDark, isOled) {
        when {
            isOled -> Brush.verticalGradient(listOf(Color(0xEC14171D), Color(0xE00D1015)))
            isDark -> Brush.verticalGradient(listOf(Color(0xEC1E222A), Color(0xE0161A21)))
            else -> Brush.verticalGradient(listOf(Color(0xF6FFFFFF), Color(0xECF6F8FB)))
        }
    }
    val edgeBrush = remember(isDark, colors.outlineVariant) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
        } else {
            Brush.verticalGradient(listOf(Color.White, colors.outlineVariant.copy(alpha = 0.44f)))
        }
    }
    val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.98f)
    val sectionDividerColor = colors.outlineVariant.copy(alpha = if (isDark) 0.22f else 0.34f)

    val effectiveExpanded = expanded && canExpand
    val expandFraction by animateFloatAsState(
        targetValue = if (effectiveExpanded) 1f else 0f,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "sharedRailExpandFraction",
    )
    val cardWidth = CollapsedRailWidth + (ExpandedRailWidth - CollapsedRailWidth) * expandFraction
    val showExpandedLayout = expandFraction >= 0.45f
    val railShape = if (showExpandedLayout) ExpandedFloatingRailShape else CollapsedFloatingRailShape
    val layoutAlpha = if (showExpandedLayout) {
        ((expandFraction - 0.45f) / 0.35f).coerceIn(0f, 1f)
    } else {
        ((0.45f - expandFraction) / 0.35f).coerceIn(0f, 1f)
    }

    val primaryItems = remember(destinations) { destinations.filter { it.section == SharedNavSection.Primary } }
    val secondaryItems = remember(destinations) { destinations.filter { it.section == SharedNavSection.Secondary } }
    val footerItems = remember(destinations) { destinations.filter { it.section == SharedNavSection.Footer } }

    var trackRootTopPx by remember { mutableFloatStateOf(Float.NaN) }
    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    var secondaryDividerRootYPx by remember { mutableFloatStateOf(Float.NaN) }
    var footerDividerRootYPx by remember { mutableFloatStateOf(Float.NaN) }
    val itemRects = remember { mutableStateMapOf<String, SharedRailItemRect>() }
    LaunchedEffect(destinations) {
        val valid = destinations.mapTo(HashSet(destinations.size)) { it.id }
        itemRects.keys.retainAll(valid)
        if (primaryItems.isEmpty() || secondaryItems.isEmpty()) secondaryDividerRootYPx = Float.NaN
        if (footerItems.isEmpty()) footerDividerRootYPx = Float.NaN
    }

    val selectedRect = itemRects[selectedId]
    val targetTopPx = if (selectedRect != null && !trackRootTopPx.isNaN()) {
        val raw = selectedRect.rootTopPx - trackRootTopPx
        val maxTop = (trackHeightPx - selectedRect.heightPx).coerceAtLeast(0f)
        if (trackHeightPx > 0f) raw.coerceIn(0f, maxTop) else raw.coerceAtLeast(0f)
    } else {
        null
    }
    val targetHeightPx = selectedRect?.heightPx

    val thumbTopAnim = remember { Animatable(0f) }
    val thumbHeightAnim = remember { Animatable(0f) }
    var trackedSelection by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedId, targetTopPx, targetHeightPx, animate) {
        if (targetTopPx == null || targetHeightPx == null) return@LaunchedEffect
        val isFirstLayout = trackedSelection == null
        val selectionChanged = trackedSelection != null && trackedSelection != selectedId
        trackedSelection = selectedId
        when {
            isFirstLayout || !animate -> {
                thumbTopAnim.snapTo(targetTopPx)
                thumbHeightAnim.snapTo(targetHeightPx)
            }
            selectionChanged || thumbTopAnim.isRunning -> {
                launch { thumbTopAnim.animateTo(targetTopPx, motion.defaultSpatialSpec()) }
                launch { thumbHeightAnim.animateTo(targetHeightPx, motion.fastSpatialSpec()) }
            }
            else -> {
                thumbTopAnim.snapTo(targetTopPx)
                thumbHeightAnim.snapTo(targetHeightPx)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(RailOuterStartPadding + cardWidth + 4.dp),
    ) {
        if (topContent != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(),
            ) {
                topContent()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = RailOuterStartPadding,
                    end = 4.dp,
                    top = if (topContent != null) 42.dp else 16.dp,
                    bottom = 16.dp,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .wrapContentHeight()
                    .xmShadow(XmShadowLevel.Floating, railShape, darkOverride = isDark)
                    .clip(railShape)
                    .background(glassFill)
                    .border(0.6.dp, edgeBrush, railShape)
                    .drawWithContent {
                        drawContent()
                        val inset = 18.dp.toPx().coerceAtMost(size.width / 4f)
                        val y = 0.75.dp.toPx()
                        drawLine(
                            color = topRim,
                            start = Offset(inset, y),
                            end = Offset(size.width - inset, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(
                            horizontal = if (showExpandedLayout) 10.dp else 7.dp,
                            vertical = 12.dp,
                        )
                        .selectableGroup(),
                    horizontalAlignment = if (showExpandedLayout) Alignment.Start else Alignment.CenterHorizontally,
                ) {
                    SharedRailHeader(
                        expanded = showExpandedLayout,
                        canExpand = canExpand,
                        contentAlpha = layoutAlpha,
                        isDark = isDark,
                        onToggleExpanded = onToggleExpanded,
                    )

                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .onGloballyPositioned { coords ->
                                    trackRootTopPx = coords.positionInRoot().y
                                    trackHeightPx = coords.size.height.toFloat()
                                }
                                .drawBehind {
                                    if (trackRootTopPx.isNaN()) return@drawBehind
                                    val insetPx = (if (showExpandedLayout) 10.dp else 12.dp).toPx()
                                    val strokePx = 0.5.dp.toPx()
                                    if (!secondaryDividerRootYPx.isNaN()) {
                                        val y = secondaryDividerRootYPx - trackRootTopPx
                                        if (y in 0f..size.height) {
                                            drawLine(
                                                color = sectionDividerColor,
                                                start = Offset(insetPx, y),
                                                end = Offset(size.width - insetPx, y),
                                                strokeWidth = strokePx,
                                            )
                                        }
                                    }
                                    if (!footerDividerRootYPx.isNaN()) {
                                        val y = footerDividerRootYPx - trackRootTopPx
                                        if (y in 0f..size.height) {
                                            drawLine(
                                                color = sectionDividerColor,
                                                start = Offset(insetPx, y),
                                                end = Offset(size.width - insetPx, y),
                                                strokeWidth = strokePx,
                                            )
                                        }
                                    }
                                },
                        ) {
                            if (trackedSelection != null && thumbHeightAnim.value > 0.5f) {
                                val thumbHeightDp = with(density) { thumbHeightAnim.value.toDp() }
                                SharedRailSlidingThumb(
                                    heightDp = thumbHeightDp,
                                    expanded = showExpandedLayout,
                                    contentAlpha = layoutAlpha,
                                    isDark = isDark,
                                    isOled = isOled,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            val speedDpPerSec = if (animate) abs(thumbTopAnim.velocity) / density.density else 0f
                                            val stretchNorm = (speedDpPerSec / (speedDpPerSec + 850f)).coerceIn(0f, 1f)
                                            translationY = thumbTopAnim.value
                                            scaleY = 1f + stretchNorm * 0.22f
                                            scaleX = 1f - stretchNorm * 0.05f
                                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        },
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                                horizontalAlignment = if (showExpandedLayout) Alignment.Start else Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                primaryItems.forEach { destination ->
                                    key(destination.id) {
                                        SharedRailDestinationItem(
                                            destination = destination,
                                            active = destination.id == selectedId,
                                            expanded = showExpandedLayout,
                                            contentAlpha = layoutAlpha,
                                            isDark = isDark,
                                            onPositioned = { rootTop, height ->
                                                itemRects[destination.id] = SharedRailItemRect(rootTop, height)
                                            },
                                            onSelect = { onSelect(destination.id) },
                                        )
                                    }
                                }

                                if (secondaryItems.isNotEmpty()) {
                                    if (primaryItems.isNotEmpty()) {
                                        Spacer(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(13.dp)
                                                .onGloballyPositioned { coords ->
                                                    secondaryDividerRootYPx =
                                                        coords.positionInRoot().y + coords.size.height / 2f
                                                },
                                        )
                                    }
                                    secondaryItems.forEach { destination ->
                                        key(destination.id) {
                                            SharedRailDestinationItem(
                                                destination = destination,
                                                active = destination.id == selectedId,
                                                expanded = showExpandedLayout,
                                                contentAlpha = layoutAlpha,
                                                isDark = isDark,
                                                onPositioned = { rootTop, height ->
                                                    itemRects[destination.id] = SharedRailItemRect(rootTop, height)
                                                },
                                                onSelect = { onSelect(destination.id) },
                                            )
                                        }
                                    }
                                }

                                if (footerItems.isNotEmpty()) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(13.dp)
                                            .onGloballyPositioned { coords ->
                                                footerDividerRootYPx =
                                                    coords.positionInRoot().y + coords.size.height / 2f
                                            },
                                    )
                                    footerItems.forEach { destination ->
                                        key(destination.id) {
                                            SharedRailDestinationItem(
                                                destination = destination,
                                                active = destination.id == selectedId,
                                                expanded = showExpandedLayout,
                                                contentAlpha = layoutAlpha,
                                                isDark = isDark,
                                                onPositioned = { rootTop, height ->
                                                    itemRects[destination.id] = SharedRailItemRect(rootTop, height)
                                                },
                                                onSelect = { onSelect(destination.id) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedRailSlidingThumb(
    heightDp: androidx.compose.ui.unit.Dp,
    expanded: Boolean,
    contentAlpha: Float,
    isDark: Boolean,
    isOled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val baseGlass = when {
        isOled -> Color(0xFF14171D)
        isDark -> Color(0xFF1D2129)
        else -> Color(0xFFFAFBFD)
    }
    val topTint = colors.primary.copy(alpha = if (isDark) 0.24f else 0.13f).compositeOver(baseGlass)
    val bottomTint = colors.primary.copy(alpha = if (isDark) 0.17f else 0.08f).compositeOver(baseGlass)
    val glassFill = remember(topTint, bottomTint) {
        Brush.verticalGradient(listOf(topTint, bottomTint))
    }
    val edgeBrush = remember(isDark, colors.primary) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(colors.primary.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.92f), colors.primary.copy(alpha = 0.20f)),
            )
        }
    }
    val topRim = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.88f)

    Box(
        modifier = modifier
            .height(heightDp)
            .clip(RailItemShape)
            .background(glassFill)
            .border(0.6.dp, edgeBrush, RailItemShape)
            .drawWithContent {
                drawContent()
                val inset = 12.dp.toPx().coerceAtMost(size.width / 4f)
                val y = 0.75.dp.toPx()
                drawLine(
                    color = topRim,
                    start = Offset(inset, y),
                    end = Offset(size.width - inset, y),
                    strokeWidth = 1.dp.toPx(),
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .width(3.dp)
                    .height(16.dp)
                    .alpha(contentAlpha)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedRailHeader(
    expanded: Boolean,
    canExpand: Boolean,
    contentAlpha: Float,
    isDark: Boolean,
    onToggleExpanded: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(start = 6.dp, end = 2.dp)
                .alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            SharedRailBrandBadge(isDark = isDark)
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (canExpand) {
                SharedRailToggleButton(
                    expanded = true,
                    isDark = isDark,
                    onClick = onToggleExpanded,
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .alpha(contentAlpha),
            contentAlignment = Alignment.Center,
        ) {
            if (canExpand) {
                SharedRailToggleButton(
                    expanded = false,
                    isDark = isDark,
                    onClick = onToggleExpanded,
                )
            } else {
                SharedRailBrandBadge(isDark = isDark)
            }
        }
    }
}

@Composable
private fun SharedRailBrandBadge(isDark: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(colors.primary.copy(alpha = if (isDark) 0.18f else 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = SharedIcons.BrandMark,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedRailToggleButton(
    expanded: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animated = rememberPlatformAnimationsEnabled()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animated) 0.94f else 1f,
        animationSpec = if (animated) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "railToggleScale",
    )
    val bg = animateSharedColor(
        colors.onSurface.copy(alpha = if (hovered) (if (isDark) 0.09f else 0.06f) else 0f),
        label = "railToggleBg",
    )
    val tint = animateSharedColor(
        if (hovered) colors.onSurface else colors.onSurfaceVariant,
        label = "railToggleTint",
    )
    Box(
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (expanded) SharedIcons.Outlined.LeftPanelClose else SharedIcons.Outlined.LeftPanelOpen,
            contentDescription = stringResource(
                if (expanded) Res.string.nav_rail_collapse else Res.string.nav_rail_expand,
            ),
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedRailDestinationItem(
    destination: SharedNavItem,
    active: Boolean,
    expanded: Boolean,
    contentAlpha: Float,
    isDark: Boolean,
    onPositioned: (rootTopPx: Float, heightPx: Float) -> Unit,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && animated) 0.97f else 1f,
        animationSpec = if (animated) motion.fastEffectsSpec() else snap(),
        label = "sharedRailPress",
    )
    val tint = animateSharedColor(
        when {
            active -> colors.primary
            hovered -> colors.onSurface
            else -> colors.onSurfaceVariant
        },
        label = "sharedRailTint",
    )
    val hoverBg = animateSharedColor(
        colors.onSurface.copy(alpha = if (!active && hovered) (if (isDark) 0.07f else 0.045f) else 0f),
        label = "sharedRailHoverBg",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onPositioned(coords.positionInRoot().y, coords.size.height.toFloat())
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RailItemShape)
            .background(hoverBg)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction),
    ) {
        if (expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .selectable(
                        selected = active,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = onSelect,
                    )
                    .padding(start = 18.dp, end = 12.dp)
                    .alpha(contentAlpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (active) destination.selectedIcon else destination.icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = tint,
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = stringResource(destination.labelRes),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .selectable(
                        selected = active,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = onSelect,
                    )
                    .padding(vertical = 6.dp, horizontal = 3.dp)
                    .alpha(contentAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Icon(
                    imageVector = if (active) destination.selectedIcon else destination.icon,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = tint,
                )
                Text(
                    text = stringResource(destination.labelRes),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = tint,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Static Liquid Glass floating bottom navigation capsule for `<600dp` compact windows (`ui.md` §3 & §4.1):
 * 58dp height, 29dp radius, Outlined vs Filled icons, and zero active pill background.
 */
@Composable
fun SharedFloatingBottomBar(
    destinations: List<SharedNavItem>,
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val shape = RoundedCornerShape(29.dp)
    val container = if (isDark) Color(0xEC1B1F25) else Color(0xF2FFFFFF)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else colors.outlineVariant.copy(alpha = 0.52f)
    val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)

    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .height(58.dp)
            .xmShadow(XmShadowLevel.Floating, shape, darkOverride = isDark),
        shape = shape,
        color = container,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val inset = 22.dp.toPx().coerceAtMost(size.width / 4f)
                    val y = 0.75.dp.toPx()
                    drawLine(
                        color = topRim,
                        start = Offset(inset, y),
                        end = Offset(size.width - inset, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .selectableGroup()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val active = destination.id == selectedId
                val tint = animateSharedColor(
                    if (active) colors.primary else colors.onSurfaceVariant,
                    label = "sharedBottomNavTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .sharedQuietSelectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelect(destination.id) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = if (active) destination.selectedIcon else destination.icon,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp),
                        tint = tint,
                    )
                    Text(
                        text = stringResource(destination.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Static Liquid Glass floating compact mini player bar for `<840dp` windows (`ui.md` §4.1 & §5):
 * 58dp height, 24dp radius, 42dp artwork, 2.2dp circular progress ring on the play button (hidden when duration is 0),
 * swipe-up to expand fullscreen player, and horizontal swipe to switch track/episode.
 */
@Composable
fun SharedCompactMiniPlayer(
    state: WideDockState,
    artwork: @Composable () -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<SharedPlaybackProgress>? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    trailingIcon: ImageVector = SharedIcons.Outlined.QueueMusic,
    trailingContentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val shape = RoundedCornerShape(24.dp)
    val container = if (isDark) Color(0xEC1B1F25) else Color(0xF2FFFFFF)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else colors.outlineVariant.copy(alpha = 0.55f)
    val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)
    val resolvedTrailingDesc = trailingContentDescription ?: stringResource(Res.string.player_queue)

    val swipeModifier = Modifier
        .pointerInput(onOpenPlayer) {
            var draggedY = 0f
            detectVerticalDragGestures(
                onDragStart = { draggedY = 0f },
                onDragEnd = {
                    if (draggedY < -48f) onOpenPlayer()
                    draggedY = 0f
                },
                onDragCancel = { draggedY = 0f },
            ) { _, dragAmount ->
                draggedY += dragAmount
            }
        }
        .pointerInput(onPrevious, onNext, state.canPrevious, state.canNext) {
            if (onPrevious == null && onNext == null) return@pointerInput
            var draggedX = 0f
            detectHorizontalDragGestures(
                onDragStart = { draggedX = 0f },
                onDragEnd = {
                    if (draggedX < -56f && state.canNext) {
                        onNext?.invoke()
                    } else if (draggedX > 56f && state.canPrevious) {
                        onPrevious?.invoke()
                    }
                    draggedX = 0f
                },
                onDragCancel = { draggedX = 0f },
            ) { _, dragAmount ->
                draggedX += dragAmount
            }
        }

    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .height(58.dp)
            .xmShadow(XmShadowLevel.Floating, shape, darkOverride = isDark)
            .then(swipeModifier),
        shape = shape,
        color = container,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val inset = 22.dp.toPx().coerceAtMost(size.width / 4f)
                    val y = 0.75.dp.toPx()
                    drawLine(
                        color = topRim,
                        start = Offset(inset, y),
                        end = Offset(size.width - inset, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .sharedPressable(onClick = onOpenPlayer)
                .padding(start = 9.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            artwork()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.subtitle.isNotBlank()) {
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CompactMiniPlayButton(
                isPlaying = state.isPlaying,
                isBusy = state.isBusy,
                fallbackProgress = state.progress,
                fallbackDurationMs = state.durationMs,
                progressFlow = progressFlow,
                onClick = onTogglePlay,
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .sharedPressable(
                        hoverShape = CircleShape,
                        role = Role.Button,
                        onClickLabel = resolvedTrailingDesc,
                        onClick = onOpenQueue,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = resolvedTrailingDesc,
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CompactMiniPlayButton(
    isPlaying: Boolean,
    isBusy: Boolean,
    fallbackProgress: Float,
    fallbackDurationMs: Long,
    progressFlow: StateFlow<SharedPlaybackProgress>?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val renderingPaused = LocalSharedRenderingPaused.current
    val live = if (!renderingPaused) progressFlow?.collectAsState()?.value else progressFlow?.value
    val durationMs = live?.durationMs?.takeIf { it > 0L } ?: fallbackDurationMs
    val hasProgress = durationMs > 0L || (progressFlow == null && fallbackProgress > 0f)
    val ratio = (live?.ratio ?: fallbackProgress).coerceIn(0f, 1f)
    val playDesc = stringResource(if (isPlaying) Res.string.action_pause else Res.string.action_play)

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .sharedPressable(
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = playDesc,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (hasProgress && !isBusy) {
            val trackColor = colors.outlineVariant.copy(alpha = 0.32f)
            val activeColor = colors.primary
            Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                if (ratio > 0.001f) {
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ratio,
                        useCenter = false,
                        style = stroke,
                    )
                }
            }
        }
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.primary,
            )
        } else {
            SharedXmSwap(target = isPlaying) { playing ->
                Icon(
                    imageVector = if (playing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                    contentDescription = playDesc,
                    modifier = Modifier.size(20.dp),
                    tint = colors.primary,
                )
            }
        }
    }
}

/**
 * Three-zone static Liquid Glass bottom playback dock for `≥840dp` tablet and desktop windows (`desktop.md` §5.1):
 * left artwork + title/clickable subtitle, center previous/play-pause/next + slim progress & tabular time,
 * right queue + expand fullscreen trigger. Strictly static surface + 1px top specular rim (no real-time blur).
 */
@Composable
fun SharedWidePlaybackDock(
    state: WideDockState,
    artwork: @Composable () -> Unit,
    onOpenPlayer: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<SharedPlaybackProgress>? = null,
    onSeekTo: ((Long) -> Unit)? = null,
    onOpenSubtitle: (() -> Unit)? = null,
    leadingExtra: (@Composable () -> Unit)? = null,
    centerLeftAction: (@Composable () -> Unit)? = null,
    centerRightAction: (@Composable () -> Unit)? = null,
    trailingExtra: (@Composable () -> Unit)? = null,
    showQueueButton: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val container = if (isDark) Color(0xEC1B1F25) else Color(0xF2FFFFFF)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else colors.outlineVariant.copy(alpha = 0.55f)
    val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)

    Surface(
        modifier = modifier
            .widthIn(max = 940.dp)
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .xmShadow(XmShadowLevel.Floating, WideDockShape, darkOverride = isDark),
        shape = WideDockShape,
        color = container,
        contentColor = colors.onSurface,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val inset = 22.dp.toPx().coerceAtMost(size.width / 4f)
                    val y = 0.75.dp.toPx()
                    drawLine(
                        color = topRim,
                        start = Offset(inset, y),
                        end = Offset(size.width - inset, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1.05f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(13.dp))
                            .sharedPressable(onClick = onOpenPlayer, hoverShape = RoundedCornerShape(13.dp)),
                    ) {
                        artwork()
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .sharedPressable(onClick = onOpenPlayer, hoverShape = RoundedCornerShape(6.dp))
                                .padding(horizontal = 2.dp),
                        )
                        if (state.subtitle.isNotBlank()) {
                            val subHover = remember { MutableInteractionSource() }
                            val subHovered by subHover.collectIsHoveredAsState()
                            val subColor = animateSharedColor(
                                if (subHovered && onOpenSubtitle != null) colors.primary else colors.onSurfaceVariant,
                                label = "dockSubColor",
                            )
                            Text(
                                text = state.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .then(if (onOpenSubtitle != null) Modifier.hoverable(subHover) else Modifier)
                                    .sharedPressable(
                                        onClick = onOpenSubtitle ?: onOpenPlayer,
                                        hoverShape = RoundedCornerShape(6.dp),
                                    )
                                    .padding(horizontal = 2.dp),
                            )
                        }
                    }
                    leadingExtra?.invoke()
                }

                Column(
                    modifier = Modifier.weight(1.3f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        centerLeftAction?.invoke()
                        DockQuietIconButton(
                            icon = SharedIcons.Filled.SkipPrevious,
                            contentDescription = stringResource(Res.string.music_previous),
                            enabled = state.canPrevious,
                            tint = if (state.canPrevious) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                            size = 34.dp,
                            iconSize = 20.dp,
                            onClick = onPrevious,
                        )
                        Surface(
                            shape = CircleShape,
                            color = colors.primary,
                            contentColor = colors.onPrimary,
                            modifier = Modifier
                                .size(38.dp)
                                .sharedPressable(onClick = onTogglePlay),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.onPrimary,
                                    )
                                } else {
                                    SharedXmSwap(target = state.isPlaying) { playing ->
                                        Icon(
                                            imageVector = if (playing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                            contentDescription = stringResource(
                                                if (playing) Res.string.action_pause else Res.string.action_play,
                                            ),
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                        DockQuietIconButton(
                            icon = SharedIcons.Filled.SkipNext,
                            contentDescription = stringResource(Res.string.music_next),
                            enabled = state.canNext,
                            tint = if (state.canNext) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                            size = 34.dp,
                            iconSize = 20.dp,
                            onClick = onNext,
                        )
                        centerRightAction?.invoke()
                    }

                    WideDockProgressRow(
                        trackKey = state.trackId.ifBlank { state.title },
                        fallbackPositionMs = state.positionMs,
                        fallbackDurationMs = state.durationMs,
                        fallbackProgress = state.progress,
                        leadingTextOverride = state.leadingProgressText,
                        trailingTextOverride = state.trailingProgressText,
                        progressFlow = progressFlow,
                        onSeekTo = onSeekTo,
                    )
                }

                Row(
                    modifier = Modifier.weight(0.95f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    trailingExtra?.invoke()
                    if (showQueueButton) {
                        DockQuietIconButton(
                            icon = SharedIcons.Outlined.QueueMusic,
                            contentDescription = stringResource(Res.string.player_queue),
                            tint = colors.onSurfaceVariant,
                            size = 36.dp,
                            iconSize = 20.dp,
                            onClick = onOpenQueue,
                        )
                    }
                    DockQuietIconButton(
                        icon = SharedIcons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(Res.string.player_open),
                        tint = colors.onSurfaceVariant,
                        size = 36.dp,
                        iconSize = 22.dp,
                        onClick = onOpenPlayer,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockQuietIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .sharedPressable(
                enabled = enabled,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = tint,
        )
    }
}

fun formatDockTime(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1_000L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
}

@Composable
private fun WideDockProgressRow(
    trackKey: String,
    fallbackPositionMs: Long,
    fallbackDurationMs: Long,
    fallbackProgress: Float,
    leadingTextOverride: String?,
    trailingTextOverride: String?,
    progressFlow: StateFlow<SharedPlaybackProgress>?,
    onSeekTo: ((Long) -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val renderingPaused = LocalSharedRenderingPaused.current
    var draggingRatio by remember(trackKey) { mutableStateOf<Float?>(null) }
    val live = if (!renderingPaused) progressFlow?.collectAsState()?.value else progressFlow?.value
    val durationMs = live?.durationMs?.takeIf { it > 0L } ?: fallbackDurationMs
    val positionMs = live?.positionMs ?: fallbackPositionMs
    val liveRatio = live?.ratio ?: fallbackProgress
    val shownRatio = draggingRatio ?: liveRatio.coerceIn(0f, 1f)
    val shownPosMs = draggingRatio?.let { (it * durationMs).toLong() } ?: positionMs
    val posLabel = leadingTextOverride ?: formatDockTime(shownPosMs)
    val durLabel = trailingTextOverride ?: formatDockTime(durationMs)
    val posColor = animateSharedColor(
        if (draggingRatio != null) colors.primary else colors.onSurfaceVariant,
        label = "wideDockPosColor",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = posLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = posColor,
            maxLines = 1,
        )
        if (onSeekTo != null) {
            SharedSeekBar(
                value = shownRatio,
                enabled = durationMs > 0L,
                compact = true,
                stateDescriptionText = "$posLabel / $durLabel",
                onValueChange = { draggingRatio = it },
                onValueChangeFinished = {
                    draggingRatio?.let { target ->
                        onSeekTo((target * durationMs).toLong())
                    }
                    draggingRatio = null
                },
                onValueChangeCancelled = { draggingRatio = null },
                modifier = Modifier.weight(1f),
            )
        } else {
            LinearProgressIndicator(
                progress = { shownRatio },
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp),
                color = colors.primary,
                trackColor = colors.outlineVariant.copy(alpha = 0.45f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
        }
        Text(
            text = durLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
