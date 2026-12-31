package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import kotlin.math.PI
import kotlin.math.sin

private const val PressedScale = 0.975f
private const val SteadySkeletonAlpha = 0.6f

/** Smoothly animates a UI color transition using [MaterialTheme.motionScheme], snapping when animations are disabled. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun animateSharedColor(target: Color, label: String = "sharedUiColor"): Color {
    val animated = rememberPlatformAnimationsEnabled()
    val spec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    return animateColorAsState(target, if (animated) spec else snap(), label = label).value
}

/** Smoothly animates a UI dimension transition using [MaterialTheme.motionScheme], snapping when disabled. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun animateSharedDp(target: Dp, label: String = "sharedUiDp"): Dp {
    val animated = rememberPlatformAnimationsEnabled()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    return animateDpAsState(target, if (animated) spec else snap(), label = label).value
}

/** Smoothly animates a UI float transition using [MaterialTheme.motionScheme], snapping when disabled. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun animateSharedFloat(target: Float, label: String = "sharedUiFloat"): Float {
    val animated = rememberPlatformAnimationsEnabled()
    val spec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    return animateFloatAsState(target, if (animated) spec else snap(), label = label).value
}

/**
 * Tactile press effect for cards, tiles, and glass buttons (`ui.md` §2.4 & `desktop.md` §4.1):
 * zero Material ripple, `0.975×` critically-damped spring scale on press, hand pointer cursor on desktop,
 * and optional calm hover surface highlight.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.sharedPressable(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    enabled: Boolean = true,
    hoverShape: Shape? = null,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val animated = rememberPlatformAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animated) PressedScale else 1f,
        animationSpec = if (animated) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "sharedPress",
    )
    val hoverColor = MaterialTheme.colorScheme.onSurface
    val hoverTint = animateSharedColor(
        if (hovered && enabled && hoverShape != null) {
            hoverColor.copy(alpha = 0.045f)
        } else {
            hoverColor.copy(alpha = 0f)
        },
        label = "sharedPressHover",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (hoverShape != null) Modifier.clip(hoverShape).background(hoverTint) else Modifier)
        .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
        .hoverable(interaction, enabled = enabled)
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onLongClick = onLongClick,
            onClick = onClick,
        )
}

/**
 * Clickable modifier with zero Material ripple, desktop hand cursor, and optional subtle hover tint for media/list rows.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.sharedQuietClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClick: (() -> Unit)? = null,
    hoverShape: Shape? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val hoverColor = MaterialTheme.colorScheme.onSurface
    val hoverBg = animateSharedColor(
        if (hovered && enabled && hoverShape != null) {
            hoverColor.copy(alpha = 0.045f)
        } else {
            hoverColor.copy(alpha = 0f)
        },
        label = "sharedRowHover",
    )
    val base = this
        .then(if (hoverShape != null) Modifier.clip(hoverShape).background(hoverBg) else Modifier)
        .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
        .hoverable(interaction, enabled = enabled)
    if (onLongClick != null) {
        base.combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onLongClick = onLongClick,
            onClick = onClick,
        )
    } else {
        base.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
    }
}

/** Selectable modifier with zero Material ripple and desktop hand pointer for tabs, swatches, and choice tiles. */
fun Modifier.sharedQuietSelectable(
    selected: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    this
        .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
        .hoverable(interaction, enabled = enabled)
        .selectable(
            selected = selected,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}

/** Toggleable modifier with zero Material ripple and desktop hand pointer for switch rows. */
fun Modifier.sharedQuietToggleable(
    value: Boolean,
    enabled: Boolean = true,
    role: Role? = Role.Switch,
    onValueChange: (Boolean) -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    this
        .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
        .hoverable(interaction, enabled = enabled)
        .toggleable(
            value = value,
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onValueChange = onValueChange,
        )
}

/** Smoothly swaps content with scale + fade + [SizeTransform] via [MaterialTheme.motionScheme]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <S> SharedXmSwap(
    target: S,
    modifier: Modifier = Modifier,
    scale: Float = 0.94f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable (S) -> Unit,
) {
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = {
            if (animated) {
                (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultEffectsSpec(), initialScale = scale)) togetherWith
                    (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastEffectsSpec(), targetScale = scale)) using
                    SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
            } else {
                fadeIn(snap()) togetherWith fadeOut(snap())
            }
        },
        contentAlignment = contentAlignment,
        label = "SharedXmSwap",
    ) { content(it) }
}

/**
 * Animated three-bar audio waveform indicator (`ui.md` §2.4 & `desktop.md` §4.2):
 * freezes immediately when paused, when window rendering is paused/minimized, or when Reduce Motion is enabled.
 */
@Composable
fun SharedPlayingBars(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    running: Boolean = LocalSharedPlaybackRunning.current,
) {
    val renderingPaused = LocalSharedRenderingPaused.current
    val animated = rememberPlatformAnimationsEnabled()
    val at = if (running && !renderingPaused && animated) {
        val phase by rememberInfiniteTransition(label = "sharedPlaying").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1_100, easing = LinearEasing)),
            label = "phase",
        )
        phase
    } else {
        0.35f
    }
    Canvas(modifier) {
        val bars = 3
        val width = size.width / (bars * 2f - 1f)
        val gap = width
        val low = size.height * 0.22f
        val high = size.height
        for (index in 0 until bars) {
            val wave = sin((at + index * 0.16f) * 2f * PI.toFloat())
            val height = low + (high - low) * (0.5f + 0.5f * wave)
            drawRoundRect(
                color = color,
                topLeft = Offset(index * (width + gap), size.height - height),
                size = Size(width, height),
                cornerRadius = CornerRadius(width / 2f),
            )
        }
    }
}

val SharedPlayingMarkSize = 18.dp

/** Softly pulsing placeholder block that stops pulsing when minimized or animations are disabled. */
@Composable
fun Modifier.sharedSkeleton(shape: Shape = MaterialTheme.shapes.small): Modifier {
    val renderingPaused = LocalSharedRenderingPaused.current
    val alpha = if (rememberPlatformAnimationsEnabled() && !renderingPaused) {
        val pulse by rememberInfiniteTransition(label = "sharedSkeleton").animateFloat(
            initialValue = 0.4f,
            targetValue = 0.88f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "alpha",
        )
        pulse
    } else {
        SteadySkeletonAlpha
    }
    return background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha), shape)
}

/** Matching-geometry media list skeleton so loading views never show a lonely centered spinner. */
@Composable
fun SharedListSkeleton(
    modifier: Modifier = Modifier,
    rows: Int = 6,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp).sharedSkeleton(RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(0.55f).height(14.dp).sharedSkeleton())
                    Box(Modifier.fillMaxWidth(0.32f).height(11.dp).sharedSkeleton())
                }
            }
        }
    }
}

/**
 * Mirrors Android `BackMotion.kt`: adapts [MaterialTheme.motionScheme]'s default spatial spring with a `1.dp`
 * pixel visibility threshold so push/pop page transitions settle crisply without sub-pixel tail oscillation.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSharedPageSlideSpec(): FiniteAnimationSpec<IntOffset> {
    val raw = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val thresholdPx = with(LocalDensity.current) { 1.dp.roundToPx().coerceAtLeast(1) }
    return remember(raw, thresholdPx) {
        if (raw is SpringSpec<IntOffset>) {
            spring(
                dampingRatio = raw.dampingRatio,
                stiffness = raw.stiffness,
                visibilityThreshold = IntOffset(thresholdPx, thresholdPx),
            )
        } else {
            raw
        }
    }
}

/** Android `openTransform` parity: new page slides in from trailing edge while previous page drifts 1/3 opposite. */
fun sharedOpenTransform(
    direction: Int,
    spatial: FiniteAnimationSpec<IntOffset>,
    effects: FiniteAnimationSpec<Float>,
): ContentTransform =
    (slideInHorizontally(spatial) { it * direction } + fadeIn(effects)) togetherWith
        (slideOutHorizontally(spatial) { -it * direction / 3 } + fadeOut(effects))

/** Android `backTransform` parity: popping page exits toward trailing edge while underlying page returns from 1/3 offset. */
fun sharedBackTransform(
    direction: Int,
    spatial: FiniteAnimationSpec<IntOffset>,
    effects: FiniteAnimationSpec<Float>,
): ContentTransform =
    (slideInHorizontally(spatial) { -it * direction / 3 } + fadeIn(effects)) togetherWith
        (slideOutHorizontally(spatial) { it * direction } + fadeOut(effects))

private const val MaxKeptStackLayers = 8

private data class StackSlotKey<R>(
    val depth: Int,
    val route: R?,
)

private data class StackTransition<R>(
    val id: Int,
    val from: StackSlotKey<R>,
    val to: StackSlotKey<R>,
    val isPush: Boolean,
    val exiting: StackSlotKey<R>?,
)

private data class TabTransition<T>(
    val id: Int,
    val from: T,
    val to: T,
)

private class StackTracker<R>(
    var lastTop: StackSlotKey<R>,
    var lastKeyToken: Any,
    var seq: Int = 0,
)

private class TabTracker<T>(
    var lastTab: T,
    var seq: Int = 0,
)

/**
 * Keeps a composed subtree's runtime state (remembered data, `LazyListState`, scroll offsets) alive
 * while hidden, without paying any measure, layout, draw, pointer hit-test, or focus traversal cost.
 * Also pauses infinite animations (`SharedPlayingBars`, `sharedSkeleton`) while hidden.
 */
@Composable
private fun SharedKeepAliveSlot(
    visible: Boolean,
    interactive: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val parentPaused = LocalSharedRenderingPaused.current
    CompositionLocalProvider(LocalSharedRenderingPaused provides (parentPaused || !visible)) {
        Layout(
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusProperties { canFocus = interactive }
                        .then(
                            if (interactive) {
                                Modifier
                            } else {
                                Modifier.pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            },
                        ),
                ) {
                    content()
                }
            },
            modifier = modifier,
        ) { measurables, constraints ->
            if (!visible) {
                layout(0, 0) {}
            } else {
                val placeables = measurables.map { it.measure(constraints) }
                val width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth
                val height = placeables.maxOfOrNull { it.height } ?: constraints.minHeight
                layout(width, height) {
                    placeables.forEach { it.placeRelative(0, 0) }
                }
            }
        }
    }
}

/**
 * Animated back-stack host for detail routes (`List<R>`) that preserves the root and underlying stack
 * screens in composition so navigating back restores the exact mode, query, filters, and scroll position.
 * Popped routes glide out cleanly with [MaterialTheme.motionScheme] and are disposed once exited.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <R> SharedStackAnimatedContent(
    stack: List<R>,
    modifier: Modifier = Modifier,
    contentKey: (List<R>) -> Any = { list -> list.size to list.lastOrNull() },
    content: @Composable (topRoute: R?) -> Unit,
) {
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val rawSpatial = motion.defaultSpatialSpec<Float>()
    val slideSpec: FiniteAnimationSpec<Float> = remember(rawSpatial) {
        if (rawSpatial is SpringSpec<Float>) {
            spring(
                dampingRatio = rawSpatial.dampingRatio,
                stiffness = rawSpatial.stiffness,
                visibilityThreshold = 0.002f,
            )
        } else {
            rawSpatial
        }
    }
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val surfaceBg = MaterialTheme.colorScheme.background
    val focusManager = LocalFocusManager.current

    val allEntries = remember(stack) {
        buildList(stack.size + 1) {
            add(StackSlotKey<R>(depth = 0, route = null))
            stack.forEachIndexed { idx, route ->
                add(StackSlotKey(depth = idx + 1, route = route))
            }
        }
    }
    val keptEntries = remember(allEntries) {
        if (allEntries.size <= MaxKeptStackLayers + 1) {
            allEntries
        } else {
            val minKeptDepth = allEntries.size - MaxKeptStackLayers
            allEntries.filter { it.depth == 0 || it.depth >= minKeptDepth }
        }
    }
    val currentTop = allEntries.last()
    // Observe custom contentKey if callers provide one for identity tracking.
    val currentKeyToken = contentKey(stack)

    val tracker = remember { StackTracker(currentTop, currentKeyToken) }
    var transition by remember { mutableStateOf<StackTransition<R>?>(null) }
    val progress = remember { Animatable(1f) }
    var startedTransitionId by remember { mutableIntStateOf(0) }

    if (currentTop != tracker.lastTop || currentKeyToken != tracker.lastKeyToken) {
        val prev = tracker.lastTop
        tracker.lastTop = currentTop
        tracker.lastKeyToken = currentKeyToken
        if (animated) {
            val nextId = ++tracker.seq
            transition = StackTransition(
                id = nextId,
                from = prev,
                to = currentTop,
                isPush = currentTop.depth >= prev.depth,
                exiting = prev.takeIf { it !in keptEntries },
            )
        } else {
            transition = null
        }
    }

    var lastFocusedTop by remember { mutableStateOf(currentTop) }
    LaunchedEffect(currentTop) {
        if (lastFocusedTop != currentTop) {
            lastFocusedTop = currentTop
            focusManager.clearFocus(force = true)
        }
    }

    val activeTransition = transition
    LaunchedEffect(activeTransition?.id) {
        val t = activeTransition ?: return@LaunchedEffect
        progress.snapTo(0f)
        startedTransitionId = t.id
        progress.animateTo(1f, animationSpec = slideSpec)
        if (transition?.id == t.id) {
            transition = null
        }
    }

    val p = when {
        activeTransition == null -> 1f
        startedTransitionId != activeTransition.id -> 0f
        else -> progress.value
    }

    val exiting = activeTransition?.exiting
    val renderEntries = if (exiting != null && exiting !in keptEntries) {
        keptEntries + exiting
    } else {
        keptEntries
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        for (entry in renderEntries) {
            key(entry) {
                val isTop = entry == currentTop
                val isExiting = exiting != null && entry == exiting
                val isFrom = activeTransition != null && entry == activeTransition.from
                val isTo = activeTransition != null && entry == activeTransition.to
                val visible = isTop || isFrom || isExiting
                val interactive = isTop && activeTransition == null
                val layerZ = when {
                    activeTransition == null -> if (isTop) 1f else 0f
                    activeTransition.isPush && isTo -> 2f
                    !activeTransition.isPush && (isExiting || isFrom) -> 2f
                    visible -> 1f
                    else -> 0f
                }

                val layerModifier = Modifier
                    .fillMaxSize()
                    .zIndex(layerZ)
                    .graphicsLayer {
                        if (activeTransition != null) {
                            when {
                                activeTransition.isPush && isFrom -> {
                                    translationX = -size.width * dir / 3f * p
                                    alpha = (1f - p).coerceIn(0f, 1f)
                                }
                                activeTransition.isPush && isTo -> {
                                    translationX = size.width * dir * (1f - p)
                                    alpha = (p * 1.4f).coerceIn(0f, 1f)
                                }
                                !activeTransition.isPush && isTo -> {
                                    translationX = -size.width * dir / 3f * (1f - p)
                                    alpha = (p * 1.25f).coerceIn(0f, 1f)
                                }
                                !activeTransition.isPush && (isExiting || isFrom) -> {
                                    translationX = size.width * dir * p
                                    alpha = (1f - p).coerceIn(0f, 1f)
                                }
                            }
                        }
                    }
                    .then(if (entry.depth > 0) Modifier.background(surfaceBg) else Modifier)

                SharedKeepAliveSlot(
                    visible = visible,
                    interactive = interactive,
                    modifier = layerModifier,
                ) {
                    content(entry.route)
                }
            }
        }
    }
}

/**
 * Lazy keep-alive container for top-level navigation tabs: each tab is composed on first visit and
 * kept alive across tab switches with zero background layout/draw/focus overhead, freeing any tab
 * removed from [allowedTabs].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> SharedKeepAliveTabHost(
    selectedTab: T,
    allowedTabs: Set<T>,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val animated = rememberPlatformAnimationsEnabled()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val focusManager = LocalFocusManager.current

    var mountedTabs by remember { mutableStateOf(listOf(selectedTab)) }
    val filtered = mountedTabs.filter { it in allowedTabs || it == selectedTab }
    val activeMounted = if (selectedTab in filtered) filtered else filtered + selectedTab
    if (activeMounted != mountedTabs) {
        mountedTabs = activeMounted
    }

    val tracker = remember { TabTracker(selectedTab) }
    var transition by remember { mutableStateOf<TabTransition<T>?>(null) }
    val progress = remember { Animatable(1f) }
    var startedTransitionId by remember { mutableIntStateOf(0) }

    if (selectedTab != tracker.lastTab) {
        val prev = tracker.lastTab
        tracker.lastTab = selectedTab
        if (animated) {
            transition = TabTransition(id = ++tracker.seq, from = prev, to = selectedTab)
        } else {
            transition = null
        }
    }

    var lastFocusedTab by remember { mutableStateOf(selectedTab) }
    LaunchedEffect(selectedTab) {
        if (lastFocusedTab != selectedTab) {
            lastFocusedTab = selectedTab
            focusManager.clearFocus(force = true)
        }
    }

    val activeTransition = transition
    LaunchedEffect(activeTransition?.id) {
        val t = activeTransition ?: return@LaunchedEffect
        progress.snapTo(0f)
        startedTransitionId = t.id
        progress.animateTo(1f, animationSpec = effectsSpec)
        if (transition?.id == t.id) {
            transition = null
        }
    }

    val p = when {
        activeTransition == null -> 1f
        startedTransitionId != activeTransition.id -> 0f
        else -> progress.value
    }

    Box(modifier = modifier.fillMaxSize()) {
        for (tab in activeMounted) {
            key(tab) {
                val isCurrent = tab == selectedTab
                val isFrom = activeTransition != null && tab == activeTransition.from
                val visible = isCurrent || isFrom
                val interactive = isCurrent && activeTransition == null

                SharedKeepAliveSlot(
                    visible = visible,
                    interactive = interactive,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (activeTransition != null) {
                                alpha = when {
                                    isCurrent -> p.coerceIn(0f, 1f)
                                    isFrom -> (1f - p).coerceIn(0f, 1f)
                                    else -> 0f
                                }
                            }
                        },
                ) {
                    content(tab)
                }
            }
        }
    }
}

/** Fullscreen player overlay enter transition: rises smoothly from bottom dock with subtle fade. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSharedPlayerEnter(): EnterTransition {
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()
    return if (animated) {
        slideInVertically(slideSpec) { it / 2 } + fadeIn(motion.defaultEffectsSpec())
    } else {
        fadeIn(snap())
    }
}

/** Fullscreen player overlay exit transition: descends smoothly back toward the dock. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSharedPlayerExit(): ExitTransition {
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()
    return if (animated) {
        slideOutVertically(slideSpec) { it / 2 } + fadeOut(motion.fastEffectsSpec())
    } else {
        fadeOut(snap())
    }
}

/** Book reader enter transition matching Android `bookOpenTransform` (hinged at left spine). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSharedBookOpenEnter(): EnterTransition {
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    return if (animated) {
        scaleIn(
            animationSpec = motion.defaultEffectsSpec(),
            initialScale = 0.88f,
            transformOrigin = TransformOrigin(0f, 0.5f),
        ) + fadeIn(motion.defaultEffectsSpec())
    } else {
        fadeIn(snap())
    }
}

/** Book reader exit transition matching Android `bookCloseTransform`. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberSharedBookCloseExit(): ExitTransition {
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    return if (animated) {
        scaleOut(
            animationSpec = motion.fastEffectsSpec(),
            targetScale = 0.88f,
            transformOrigin = TransformOrigin(0f, 0.5f),
        ) + fadeOut(motion.fastEffectsSpec())
    } else {
        fadeOut(snap())
    }
}
