package io.github.marckuku.listentime.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

/** Top-level navigation item descriptor shared across mobile, tablet, and desktop shells. */
data class SharedNavItem(
    val id: String,
    val labelRes: StringResource,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

/** Snapshot rendered by [SharedWidePlaybackDock] on `≥840dp` tablet and desktop windows. */
data class WideDockState(
    val title: String,
    val subtitle: String,
    val isPlaying: Boolean,
    val isBusy: Boolean = false,
    val progress: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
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

private val CollapsedRailWidth = 80.dp
private val ExpandedRailWidth = 216.dp
private val WideDockShape = RoundedCornerShape(24.dp)

/**
 * Cross-platform adaptive workspace scaffold following `harness/rules/ui.md`:
 * - `<600dp`: compact single column with bottom navigation & mini player slots
 * - `600–839dp`: collapsed 80dp side rail
 * - `≥840dp`: expandable 80dp/216dp side rail (never displaying global Ximalaya account identity) + optional
 *   master-detail dual-pane workspace + bottom static Liquid Glass playback dock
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
        val bottomInset = when {
            windowSpec.isDualPane && wideDock != null -> 124.dp
            !windowSpec.useSideNav && compactMiniPlayer != null -> 156.dp
            !windowSpec.useSideNav -> 92.dp
            compactMiniPlayer != null -> 96.dp
            else -> 24.dp
        }

        Box(modifier.fillMaxSize()) {
            Row(Modifier.fillMaxSize()) {
                if (windowSpec.useSideNav) {
                    SharedNavigationRail(
                        destinations = destinations,
                        selectedId = selectedId,
                        onSelect = onSelect,
                        expanded = railExpanded,
                        canExpand = windowSpec.canExpandRail,
                        onToggleExpanded = { railOverride = !railExpanded },
                        topContent = railTopContent,
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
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
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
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
    val isDark = colors.background.luminance() < 0.5f
    val isOled = colors.background == Color.Black
    val railColor = when {
        isOled -> Color.Black
        isDark -> Color(0xFF14161A)
        else -> Color(0xFFFAFBFC)
    }
    val dividerColor = colors.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.42f)
    val effectiveExpanded = expanded && canExpand
    val width by animateDpAsState(
        targetValue = if (effectiveExpanded) ExpandedRailWidth else CollapsedRailWidth,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "sharedRailWidth",
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(railColor)
            .drawBehind {
                drawLine(
                    color = dividerColor,
                    start = Offset(size.width - 0.5.dp.toPx(), 0f),
                    end = Offset(size.width - 0.5.dp.toPx(), size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(width)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .selectableGroup(),
        horizontalAlignment = if (effectiveExpanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        topContent?.invoke()

        if (canExpand) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (effectiveExpanded) Arrangement.spacedBy(8.dp) else Arrangement.Center,
            ) {
                IconButton(onClick = onToggleExpanded) {
                    Icon(
                        imageVector = if (effectiveExpanded) SharedIcons.Outlined.ArrowBack else SharedIcons.Outlined.ViewList,
                        contentDescription = stringResource(
                            if (effectiveExpanded) Res.string.nav_rail_collapse else Res.string.nav_rail_expand,
                        ),
                        tint = colors.onSurfaceVariant,
                    )
                }
                AnimatedVisibility(
                    visible = effectiveExpanded,
                    enter = if (animate) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
                    exit = if (animate) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
                ) {
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Spacer(Modifier.height(4.dp))
        }

        destinations.forEach { destination ->
            key(destination.id) {
                val active = destination.id == selectedId
                val hoverInteraction = remember { MutableInteractionSource() }
                val hovered by hoverInteraction.collectIsHoveredAsState()
                val tint = animateSharedColor(
                    if (active) colors.primary else colors.onSurfaceVariant,
                    label = "sharedRailTint",
                )
                val pillBg = animateSharedColor(
                    when {
                        active -> colors.primary.copy(alpha = if (isDark) 0.16f else 0.11f)
                        hovered -> colors.onSurface.copy(alpha = 0.045f)
                        else -> Color.Transparent
                    },
                    label = "sharedRailBg",
                )
                AnimatedContent(
                    targetState = effectiveExpanded,
                    transitionSpec = {
                        val spec = if (animate) motion.fastEffectsSpec<Float>() else snap()
                        fadeIn(spec) togetherWith fadeOut(spec)
                    },
                    label = "sharedRailItem",
                ) { isExpanded ->
                    if (isExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillBg)
                                .hoverable(hoverInteraction)
                                .sharedQuietSelectable(
                                    selected = active,
                                    role = Role.Tab,
                                    onClick = { onSelect(destination.id) },
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (active) destination.selectedIcon else destination.icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = tint,
                            )
                            Text(
                                text = stringResource(destination.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillBg)
                                .hoverable(hoverInteraction)
                                .sharedQuietSelectable(
                                    selected = active,
                                    role = Role.Tab,
                                    onClick = { onSelect(destination.id) },
                                )
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = if (active) destination.selectedIcon else destination.icon,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = tint,
                            )
                            Text(
                                text = stringResource(destination.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = tint,
                                textAlign = TextAlign.Center,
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

/** Static Liquid Glass floating compact mini player bar for `<840dp` windows. */
@Composable
fun SharedCompactMiniPlayer(
    state: WideDockState,
    artwork: @Composable () -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<SharedPlaybackProgress>? = null,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val shape = RoundedCornerShape(22.dp)
    val container = if (isDark) Color(0xEC1B1F25) else Color(0xF2FFFFFF)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else colors.outlineVariant.copy(alpha = 0.55f)
    val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)

    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .height(54.dp)
            .xmShadow(XmShadowLevel.Floating, shape, darkOverride = isDark),
        shape = shape,
        color = container,
        shadowElevation = 0.dp,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val inset = 20.dp.toPx().coerceAtMost(size.width / 4f)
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
                    .weight(1f)
                    .fillMaxWidth()
                    .sharedPressable(onClick = onOpenPlayer)
                    .padding(start = 8.dp, end = 6.dp),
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
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                    if (state.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary,
                        )
                    } else {
                        SharedXmSwap(target = state.isPlaying) { playing ->
                            Icon(
                                imageVector = if (playing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (playing) Res.string.action_pause else Res.string.action_play,
                                ),
                                modifier = Modifier.size(22.dp),
                                tint = colors.primary,
                            )
                        }
                    }
                }
                IconButton(onClick = onOpenQueue, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = SharedIcons.Outlined.QueueMusic,
                        contentDescription = stringResource(Res.string.player_queue),
                        modifier = Modifier.size(20.dp),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            CompactMiniProgressBar(
                fallbackProgress = state.progress,
                progressFlow = progressFlow,
            )
        }
    }
}

@Composable
private fun CompactMiniProgressBar(
    fallbackProgress: Float,
    progressFlow: StateFlow<SharedPlaybackProgress>?,
) {
    val colors = MaterialTheme.colorScheme
    val liveProgress = progressFlow?.collectAsState()?.value
    val ratio = (liveProgress?.ratio ?: fallbackProgress).coerceIn(0f, 1f)
    LinearProgressIndicator(
        progress = { ratio },
        modifier = Modifier.fillMaxWidth().height(2.dp),
        color = colors.primary,
        trackColor = colors.outlineVariant.copy(alpha = 0.25f),
        drawStopIndicator = {},
    )
}

/**
 * Three-zone static Liquid Glass bottom playback dock for `≥840dp` tablet and desktop windows:
 * left artwork + title/subtitle, center previous/play-pause/next + slim progress & tabular time,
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
    leadingExtra: (@Composable () -> Unit)? = null,
    centerLeftAction: (@Composable () -> Unit)? = null,
    centerRightAction: (@Composable () -> Unit)? = null,
    trailingExtra: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val container = if (isDark) Color(0xEC1B1F25) else Color(0xF2FFFFFF)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else colors.outlineVariant.copy(alpha = 0.55f)
    val topRim = if (isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.96f)

    Surface(
        modifier = modifier
            .widthIn(max = 980.dp)
            .fillMaxWidth()
            .heightIn(min = 70.dp)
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
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .sharedPressable(
                                onClick = onOpenPlayer,
                                hoverShape = RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        artwork()
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.subtitle.isNotBlank()) {
                                Text(
                                    text = state.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                        IconButton(onClick = onPrevious, enabled = state.canPrevious, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = SharedIcons.Filled.SkipPrevious,
                                contentDescription = stringResource(Res.string.music_previous),
                                modifier = Modifier.size(20.dp),
                                tint = if (state.canPrevious) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                            )
                        }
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
                        IconButton(onClick = onNext, enabled = state.canNext, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = SharedIcons.Filled.SkipNext,
                                contentDescription = stringResource(Res.string.music_next),
                                modifier = Modifier.size(20.dp),
                                tint = if (state.canNext) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                            )
                        }
                        centerRightAction?.invoke()
                    }

                    WideDockProgressRow(
                        trackKey = state.title,
                        fallbackPositionMs = state.positionMs,
                        fallbackDurationMs = state.durationMs,
                        fallbackProgress = state.progress,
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
                    IconButton(onClick = onOpenQueue, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = SharedIcons.Outlined.QueueMusic,
                            contentDescription = stringResource(Res.string.player_queue),
                            modifier = Modifier.size(20.dp),
                            tint = colors.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenPlayer, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = SharedIcons.Filled.KeyboardArrowUp,
                            contentDescription = stringResource(Res.string.player_open),
                            modifier = Modifier.size(22.dp),
                            tint = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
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
    progressFlow: StateFlow<SharedPlaybackProgress>?,
    onSeekTo: ((Long) -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    var draggingRatio by remember(trackKey) { mutableStateOf<Float?>(null) }
    val live = progressFlow?.collectAsState()?.value
    val durationMs = live?.durationMs?.takeIf { it > 0L } ?: fallbackDurationMs
    val positionMs = live?.positionMs ?: fallbackPositionMs
    val liveRatio = live?.ratio ?: fallbackProgress
    val shownRatio = draggingRatio ?: liveRatio.coerceIn(0f, 1f)
    val shownPosMs = draggingRatio?.let { (it * durationMs).toLong() } ?: positionMs

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = formatDockTime(shownPosMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        if (onSeekTo != null) {
            Slider(
                value = shownRatio,
                enabled = durationMs > 0L,
                onValueChange = { draggingRatio = it },
                onValueChangeFinished = {
                    draggingRatio?.let { target ->
                        onSeekTo((target * durationMs).toLong())
                    }
                    draggingRatio = null
                },
                modifier = Modifier.weight(1f).height(22.dp),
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
            text = formatDockTime(durationMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
