@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.marckuku.listentime.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
private data class ScrollbarMetrics(
    val scrollable: Boolean,
    val thumbFraction: Float,
    val scrollFraction: Float,
)

private val EmptyScrollbarMetrics = ScrollbarMetrics(
    scrollable = false,
    thumbFraction = 1f,
    scrollFraction = 0f,
)

private const val ScrollbarFadeOutDelayMs = 1100L
private val ScrollbarIdleWidth = 3.5.dp
private val ScrollbarActiveWidth = 6.5.dp
private val ScrollbarHitEdgeWidth = 18.dp

/**
 * Refined macOS/iOS-style overlay vertical scrollbar for [LazyListState]:
 * - Zero layout shift (floats inside the end edge);
 * - Auto-fades out after idle (zero idle redraw cost);
 * - Smoothly expands on desktop edge hover or active thumb drag for fast scrubbing;
 * - Respects system "remove animations" preference via [rememberPlatformAnimationsEnabled].
 */
fun Modifier.xmVerticalScrollbar(
    state: LazyListState,
    enabled: Boolean = true,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    endPadding: Dp = 3.dp,
    minThumbLength: Dp = 34.dp,
    alwaysVisible: Boolean = false,
): Modifier = composed {
    if (!enabled) return@composed this
    val scope = rememberCoroutineScope()
    val metrics by remember(state) {
        derivedStateOf { computeLazyListMetrics(state) }
    }
    xmVerticalScrollbarCore(
        metrics = metrics,
        isScrolling = state.isScrollInProgress,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        endPadding = endPadding,
        minThumbLength = minThumbLength,
        alwaysVisible = alwaysVisible,
        onScrub = { targetFraction ->
            val info = state.layoutInfo
            val total = info.totalItemsCount
            val visible = info.visibleItemsInfo
            if (total > 0 && visible.isNotEmpty()) {
                val clamped = targetFraction.coerceIn(0f, 1f)
                val avgSize = (visible.sumOf { it.size }.toFloat() / visible.size).coerceAtLeast(1f)
                val maxIndex = (total - 1).coerceAtLeast(0)
                val rawPos = clamped * maxIndex
                val index = rawPos.toInt().coerceIn(0, maxIndex)
                val offset = if (clamped >= 0.998f) {
                    (avgSize * 2f).roundToInt()
                } else {
                    ((rawPos - index) * avgSize).roundToInt().coerceAtLeast(0)
                }
                scope.launch { state.scrollToItem(index, offset) }
            }
        },
    )
}

/**
 * Refined macOS/iOS-style overlay vertical scrollbar for [LazyGridState].
 */
fun Modifier.xmVerticalScrollbar(
    state: LazyGridState,
    enabled: Boolean = true,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    endPadding: Dp = 3.dp,
    minThumbLength: Dp = 34.dp,
    alwaysVisible: Boolean = false,
): Modifier = composed {
    if (!enabled) return@composed this
    val scope = rememberCoroutineScope()
    val metrics by remember(state) {
        derivedStateOf { computeLazyGridMetrics(state) }
    }
    xmVerticalScrollbarCore(
        metrics = metrics,
        isScrolling = state.isScrollInProgress,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        endPadding = endPadding,
        minThumbLength = minThumbLength,
        alwaysVisible = alwaysVisible,
        onScrub = { targetFraction ->
            val info = state.layoutInfo
            val total = info.totalItemsCount
            if (total > 0) {
                val clamped = targetFraction.coerceIn(0f, 1f)
                val maxIndex = (total - 1).coerceAtLeast(0)
                val index = (clamped * maxIndex).roundToInt().coerceIn(0, maxIndex)
                scope.launch { state.scrollToItem(index, 0) }
            }
        },
    )
}

/**
 * Refined macOS/iOS-style overlay vertical scrollbar for [ScrollState] (verticalScroll containers).
 */
fun Modifier.xmVerticalScrollbar(
    state: ScrollState,
    enabled: Boolean = true,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    endPadding: Dp = 3.dp,
    minThumbLength: Dp = 34.dp,
    alwaysVisible: Boolean = false,
): Modifier = composed {
    if (!enabled) return@composed this
    val scope = rememberCoroutineScope()
    val metrics by remember(state) {
        derivedStateOf { computeScrollStateMetrics(state) }
    }
    xmVerticalScrollbarCore(
        metrics = metrics,
        isScrolling = state.isScrollInProgress,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        endPadding = endPadding,
        minThumbLength = minThumbLength,
        alwaysVisible = alwaysVisible,
        onScrub = { targetFraction ->
            val maxVal = state.maxValue
            if (maxVal > 0) {
                val target = (targetFraction.coerceIn(0f, 1f) * maxVal).roundToInt()
                scope.launch { state.scrollTo(target) }
            }
        },
    )
}

/**
 * Combines [xmVerticalScrollbar] (in viewport space) with [verticalScroll] for concise, bug-free usage.
 * Set [contentEndPadding] (e.g. `10.dp` in dialogs/cards without outer horizontal gutter) so the thumb never overlaps
 * right-aligned text, switches, or icon actions.
 */
fun Modifier.xmVerticalScroll(
    state: ScrollState,
    enabled: Boolean = true,
    scrollbar: Boolean = true,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    endPadding: Dp = 2.dp,
    contentEndPadding: Dp = 0.dp,
): Modifier = this
    .xmVerticalScrollbar(
        state = state,
        enabled = scrollbar,
        topPadding = topPadding,
        bottomPadding = bottomPadding,
        endPadding = endPadding,
    )
    .verticalScroll(state = state, enabled = enabled)
    .then(if (contentEndPadding > 0.dp) Modifier.padding(end = contentEndPadding) else Modifier)

/**
 * Convenience overload accepting any [ScrollableState] (`LazyListState`, `LazyGridState`, or `ScrollState`).
 */
fun Modifier.xmVerticalScrollbar(
    state: ScrollableState,
    enabled: Boolean = true,
    topPadding: Dp = 6.dp,
    bottomPadding: Dp = 6.dp,
    endPadding: Dp = 3.dp,
    minThumbLength: Dp = 34.dp,
    alwaysVisible: Boolean = false,
): Modifier = when (state) {
    is LazyListState -> xmVerticalScrollbar(state, enabled, topPadding, bottomPadding, endPadding, minThumbLength, alwaysVisible)
    is LazyGridState -> xmVerticalScrollbar(state, enabled, topPadding, bottomPadding, endPadding, minThumbLength, alwaysVisible)
    is ScrollState -> xmVerticalScrollbar(state, enabled, topPadding, bottomPadding, endPadding, minThumbLength, alwaysVisible)
    else -> this
}

@Composable
private fun Modifier.xmVerticalScrollbarCore(
    metrics: ScrollbarMetrics,
    isScrolling: Boolean,
    topPadding: Dp,
    bottomPadding: Dp,
    endPadding: Dp,
    minThumbLength: Dp,
    alwaysVisible: Boolean,
    onScrub: (Float) -> Unit,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animate = rememberPlatformAnimationsEnabled()
    val isDark = scheme.background.luminance() < 0.5f

    var hovered by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(alwaysVisible) }

    LaunchedEffect(alwaysVisible, metrics.scrollable, isScrolling, hovered, dragging) {
        if (!metrics.scrollable) {
            shown = false
        } else if (alwaysVisible || isScrolling || hovered || dragging) {
            shown = true
        } else {
            delay(ScrollbarFadeOutDelayMs)
            shown = false
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (shown && metrics.scrollable) 1f else 0f,
        animationSpec = when {
            !animate -> snap()
            shown -> tween(durationMillis = 140)
            else -> tween(durationMillis = 360)
        },
        label = "xmScrollbarAlpha",
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (hovered || dragging) ScrollbarActiveWidth else ScrollbarIdleWidth,
        animationSpec = if (animate) motion.fastSpatialSpec() else snap(),
        label = "xmScrollbarWidth",
    )
    val trackAlpha by animateFloatAsState(
        targetValue = when {
            !metrics.scrollable -> 0f
            dragging -> 0.11f
            hovered -> 0.06f
            else -> 0f
        },
        animationSpec = if (animate) motion.fastEffectsSpec() else snap(),
        label = "xmScrollbarTrackAlpha",
    )
    val targetThumbColor = when {
        dragging -> scheme.primary.copy(alpha = if (isDark) 0.92f else 0.88f)
        hovered -> if (isDark) Color.White.copy(alpha = 0.52f) else scheme.onSurface.copy(alpha = 0.46f)
        else -> if (isDark) Color.White.copy(alpha = 0.30f) else scheme.onSurface.copy(alpha = 0.28f)
    }
    val thumbColor by animateColorAsState(
        targetValue = targetThumbColor,
        animationSpec = if (animate) motion.fastEffectsSpec() else snap(),
        label = "xmScrollbarColor",
    )
    val rimColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.36f)
    val trackColor = if (isDark) Color.White else scheme.onSurface

    val latestMetrics by rememberUpdatedState(metrics)
    val latestAlpha by rememberUpdatedState(alpha)
    val latestOnScrub by rememberUpdatedState(onScrub)
    val latestHovered by rememberUpdatedState(hovered)

    return this
        .pointerInput(Unit) {
            // Passive edge-hover observer: never consumes events so content clicks/scrolls are untouched.
            awaitPointerEventScope {
                val hitEdgePx = ScrollbarHitEdgeWidth.toPx()
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    when (event.type) {
                        PointerEventType.Move, PointerEventType.Enter -> {
                            val pos = event.changes.firstOrNull()?.position
                            hovered = latestMetrics.scrollable &&
                                pos != null &&
                                pos.x >= size.width - hitEdgePx &&
                                pos.y in 0f..size.height.toFloat()
                        }
                        PointerEventType.Exit -> {
                            hovered = false
                        }
                    }
                }
            }
        }
        .pointerInput(topPadding, bottomPadding, minThumbLength) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val m = latestMetrics
                val hitEdgePx = ScrollbarHitEdgeWidth.toPx()
                val canGrab = m.scrollable &&
                    (latestAlpha > 0.05f || latestHovered) &&
                    down.position.x >= size.width - hitEdgePx
                if (!canGrab) return@awaitEachGesture

                val topPx = topPadding.toPx()
                val bottomPx = bottomPadding.toPx()
                val trackHeight = (size.height - topPx - bottomPx).coerceAtLeast(1f)
                val thumbHeight = (trackHeight * m.thumbFraction)
                    .coerceIn(minThumbLength.toPx().coerceAtMost(trackHeight), trackHeight)
                val travel = (trackHeight - thumbHeight).coerceAtLeast(1f)

                fun fractionFromY(y: Float): Float =
                    ((y - topPx - thumbHeight / 2f) / travel).coerceIn(0f, 1f)

                down.consume()
                dragging = true
                latestOnScrub(fractionFromY(down.position.y))
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        latestOnScrub(fractionFromY(change.position.y))
                    }
                } finally {
                    dragging = false
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (alpha <= 0.005f || !metrics.scrollable) return@drawWithContent

            val topPx = topPadding.toPx()
            val bottomPx = bottomPadding.toPx()
            val endPx = endPadding.toPx()
            val trackHeight = (size.height - topPx - bottomPx)
            if (trackHeight <= 4f) return@drawWithContent

            val widthPx = thumbWidth.toPx()
            val minThumbPx = minThumbLength.toPx().coerceAtMost(trackHeight)
            val thumbHeight = (trackHeight * metrics.thumbFraction).coerceIn(minThumbPx, trackHeight)
            val travel = (trackHeight - thumbHeight).coerceAtLeast(0f)
            val thumbTop = topPx + travel * metrics.scrollFraction
            val thumbLeft = (size.width - endPx - widthPx).coerceAtLeast(0f)
            val radius = CornerRadius(widthPx / 2f, widthPx / 2f)

            if (trackAlpha > 0.003f) {
                drawRoundRect(
                    color = trackColor.copy(alpha = trackAlpha * alpha),
                    topLeft = Offset(thumbLeft, topPx),
                    size = Size(widthPx, trackHeight),
                    cornerRadius = radius,
                )
            }

            drawRoundRect(
                color = thumbColor.copy(alpha = thumbColor.alpha * alpha),
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(widthPx, thumbHeight),
                cornerRadius = radius,
            )

            // Crisp hairline rim keeps the pill legible over artwork, paper presets, and light/dark surfaces.
            drawRoundRect(
                color = rimColor.copy(alpha = rimColor.alpha * alpha),
                topLeft = Offset(thumbLeft, thumbTop),
                size = Size(widthPx, thumbHeight),
                cornerRadius = radius,
                style = Stroke(width = 0.5.dp.toPx()),
            )
        }
}

private fun computeScrollStateMetrics(state: ScrollState): ScrollbarMetrics {
    val maxVal = state.maxValue
    val viewport = state.viewportSize
    if (maxVal <= 0 || maxVal == Int.MAX_VALUE || viewport <= 0) return EmptyScrollbarMetrics
    val total = (viewport + maxVal).toFloat()
    val thumbFrac = (viewport.toFloat() / total).coerceIn(0.05f, 1f)
    val scrollFrac = (state.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
    return ScrollbarMetrics(scrollable = true, thumbFraction = thumbFrac, scrollFraction = scrollFrac)
}

private fun computeLazyListMetrics(state: LazyListState): ScrollbarMetrics {
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo
    val scrollable = total > 0 && visible.isNotEmpty() && (state.canScrollForward || state.canScrollBackward)
    if (!scrollable) return EmptyScrollbarMetrics

    val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
    val spacing = info.mainAxisItemSpacing
    val avgSize = (visible.sumOf { it.size }.toFloat() / visible.size).coerceAtLeast(1f)
    val stride = avgSize + spacing
    val estimatedTotalPx = (total * stride - spacing + info.beforeContentPadding + info.afterContentPadding)
        .coerceAtLeast(viewportPx.toFloat() + 1f)
    val thumbFrac = (viewportPx.toFloat() / estimatedTotalPx).coerceIn(0.05f, 0.92f)

    val scrollFrac = when {
        !state.canScrollBackward -> 0f
        !state.canScrollForward -> 1f
        else -> {
            val first = visible.first()
            val scrolledPx = (first.index * stride - first.offset + info.beforeContentPadding).coerceAtLeast(0f)
            val maxScrollPx = (estimatedTotalPx - viewportPx).coerceAtLeast(1f)
            (scrolledPx / maxScrollPx).coerceIn(0f, 1f)
        }
    }
    return ScrollbarMetrics(scrollable = true, thumbFraction = thumbFrac, scrollFraction = scrollFrac)
}

private fun computeLazyGridMetrics(state: LazyGridState): ScrollbarMetrics {
    val info = state.layoutInfo
    val total = info.totalItemsCount
    val visible = info.visibleItemsInfo
    val scrollable = total > 0 && visible.isNotEmpty() && (state.canScrollForward || state.canScrollBackward)
    if (!scrollable) return EmptyScrollbarMetrics

    val viewportPx = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
    val spacing = info.mainAxisItemSpacing
    val first = visible.first()
    val firstRowY = first.offset.y
    val cols = visible.count { it.offset.y == firstRowY }.coerceAtLeast(1)
    val totalRows = ((total + cols - 1) / cols).coerceAtLeast(1)
    val distinctRows = visible.groupBy { it.offset.y }.values
    val avgRowHeight = (distinctRows.sumOf { rowItems -> rowItems.maxOf { it.size.height } }.toFloat() / distinctRows.size)
        .coerceAtLeast(1f)
    val stride = avgRowHeight + spacing
    val estimatedTotalPx = (totalRows * stride - spacing + info.beforeContentPadding + info.afterContentPadding)
        .coerceAtLeast(viewportPx.toFloat() + 1f)
    val thumbFrac = (viewportPx.toFloat() / estimatedTotalPx).coerceIn(0.05f, 0.92f)

    val scrollFrac = when {
        !state.canScrollBackward -> 0f
        !state.canScrollForward -> 1f
        else -> {
            val firstRowIdx = first.index / cols
            val scrolledPx = (firstRowIdx * stride - first.offset.y + info.beforeContentPadding).coerceAtLeast(0f)
            val maxScrollPx = (estimatedTotalPx - viewportPx).coerceAtLeast(1f)
            (scrolledPx / maxScrollPx).coerceIn(0f, 1f)
        }
    }
    return ScrollbarMetrics(scrollable = true, thumbFraction = thumbFrac, scrollFraction = scrollFrac)
}
