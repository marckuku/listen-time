package io.github.marckuku.listentime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmPreview
import io.github.marckuku.listentime.core.designsystem.XmPreviews
import io.github.marckuku.listentime.core.media.NowPlaying
import io.github.marckuku.listentime.core.media.PlaybackArbiter
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.ui.components.Cover
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.ui.screens.playbackMessage
import io.github.marckuku.listentime.ui.screens.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MiniPlayer(
    arbiter: PlaybackArbiter? = null,
    onOpen: () -> Unit = {},
    modifier: Modifier = Modifier,
    onQueue: () -> Unit = {},
) {
    val now = arbiter?.nowPlaying?.collectAsStateWithLifecycle()?.value ?: NowPlaying()
    val title = now.item?.title
    val subtitle = now.item?.subtitle.orEmpty()
    val coverUrl = now.item?.coverUrl
    val active = now.active
    val phase = now.phase
    val wantsToPlay = now.wantsToPlay
    val error = now.errorCode
    val loadingQueue = now.isLoadingQueue
    val progress = if (now.durationMs > 0) (now.positionMs.toFloat() / now.durationMs).coerceIn(0f, 1f) else 0f
    val toggle: () -> Unit = { arbiter?.toggle() }
    // Swiping left plays the next episode or song, swiping right the previous one, as QQ音乐 and 喜马拉雅 do. A previous
    // one that is already under way starts again first, the way a player's previous key works.
    val swipe: (Boolean) -> Unit = { forward ->
        if (forward) arbiter?.next() else arbiter?.previous()
    }

    val animated = rememberAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestSwipe by rememberUpdatedState(swipe)
    val latestSpec by rememberUpdatedState<() -> androidx.compose.animation.core.FiniteAnimationSpec<Float>> { motion.defaultEffectsSpec() }
    val latestAnimated by rememberUpdatedState(animated)
    val latestOpen by rememberUpdatedState(onOpen)
    val openLabel = stringResource(R.string.player_open)
    // What the bar shows is the item it was last laid out with; a change of item is what a swipe and an advance have in
    // common, so both come in the same way, from the side the change was heading for.
    val itemKey = now.item?.key
    val latestKey by rememberUpdatedState(itemKey)
    val slide = remember { SlideState() }

    LaunchedEffect(itemKey) {
        if (slide.shownKey == itemKey) return@LaunchedEffect
        val first = slide.shownKey
        slide.shownKey = itemKey
        // A swipe of the listener's own is already sliding the newcomer in; nothing was there before, nothing to animate.
        if (first == null || slide.own) {
            slide.slide.snapTo(0f)
            return@LaunchedEffect
        }
        if (!animated) {
            slide.slide.snapTo(0f)
            return@LaunchedEffect
        }
        val distance = slide.width.takeIf { it > 0 }?.toFloat() ?: return@LaunchedEffect
        slide.slide.snapTo(distance)
        slide.slide.animateTo(0f, motion.defaultEffectsSpec())
    }

    Surface(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .pointerInput(active, density) {
                    // Dragging the bar up opens the player, as the design asks of the floating bar.
                    if (!active) return@pointerInput
                    val open = with(density) { OpenThreshold.toPx() }
                    var dragged = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragCancel = { dragged = 0f },
                        onDragEnd = { if (dragged < -open) latestOpen() },
                    ) { change, amount ->
                        dragged += amount
                        if (dragged < 0f) change.consume()
                    }
                }
                .pointerInput(active, density) {
                    if (!active) return@pointerInput
                    val threshold = with(density) { SwipeThreshold.toPx() }
                    detectHorizontalDragGestures(
                        onDragStart = {
                            // A settle still under way hands the bar over, so it never jumps under the finger.
                            slide.generation++
                            scope.launch {
                                runCatching { slide.slide.stop() }
                                slide.drag = slide.slide.value
                                runCatching { slide.slide.snapTo(0f) }
                            }
                        },
                        onDragCancel = {
                            val travelled = slide.drag
                            slide.drag = 0f
                            scope.launch {
                                val mine = ++slide.generation
                                slide.slide.snapTo(travelled)
                                slide.slide.animateTo(0f, latestSpec())
                                if (mine == slide.generation) runCatching { slide.slide.snapTo(0f) }
                            }
                        },
                        onDragEnd = {
                            val travelled = slide.drag
                            slide.drag = 0f
                            val direction = when {
                                travelled < -threshold -> -1f
                                travelled > threshold -> 1f
                                else -> 0f
                            }
                            scope.launch {
                                val mine = ++slide.generation
                                slide.slide.snapTo(travelled)
                                if (direction == 0f || !latestAnimated) {
                                    slide.slide.animateTo(0f, latestSpec())
                                    return@launch
                                }
                                val distance = slide.width.takeIf { it > 0 }?.toFloat() ?: (threshold * 4)
                                try {
                                    slide.slide.animateTo(-direction * distance, motion.fastEffectsSpec())
                                    if (mine != slide.generation) return@launch
                                    // The bar is out of sight now, so the side the next one appears on cannot be seen.
                                    val before = latestKey
                                    slide.own = true
                                    latestSwipe(direction < 0)
                                    // The next episode may take a moment to arrive, and may not arrive at all; the bar
                                    // waits for it, so what slides back in is always what is playing.
                                    withTimeoutOrNull(SwipeSwapTimeoutMs) {
                                        while (latestKey == before) delay(FrameMs)
                                    }
                                    if (mine != slide.generation) return@launch
                                    slide.slide.snapTo(direction * distance)
                                    slide.slide.animateTo(0f, latestSpec())
                                } finally {
                                    slide.own = false
                                    if (mine == slide.generation) runCatching { slide.slide.snapTo(0f) }
                                }
                            }
                        },
                    ) { change, amount ->
                        change.consume()
                        slide.drag += amount
                    }
                }
                .clickable(enabled = active, onClickLabel = openLabel, role = Role.Button, onClick = onOpen)
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Only what is playing moves; the keys stay where they are, so a swipe never takes them from under a finger.
            Row(
                modifier = Modifier
                    .onSizeChanged { slide.width = it.width }
                    .graphicsLayer { translationX = slide.travel },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // How far through it is, as a hairline around the cover, as 喜马拉雅 shows it: the play button stays just
                // a play button, and the ring is small enough to read as part of the picture rather than a control.
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    val shape = RoundedCornerShape(CoverCorner)
                    val ring = Modifier
                        .size(44.dp)
                        .playbackRing(
                            progress = if (active) progress else 0f,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            corner = CoverCorner,
                        )
                    // No crossfade: a picture that fades up from the placeholder blinks as the bar redraws with the
                    // progress, and the slide already says that what is showing has changed.
                    if (coverUrl != null) Cover(coverUrl, ring, shape, crossfade = false)
                    else Surface(modifier = ring, shape = shape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = XmIcons.Filled.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = title ?: stringResource(R.string.mini_player_idle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (!active) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val supporting = if (error != null) stringResource(playbackMessage(error)) else subtitle
                    if (supporting.isNotEmpty()) {
                        Text(
                            supporting, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            // The two buttons sit together at the end: the queue keeps the edge, play moves over to it.
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = toggle, enabled = active) {
                    val retry = phase == PlaybackPhase.Failed
                    Icon(
                        imageVector = if (retry) XmIcons.Filled.Refresh else if (wantsToPlay) XmIcons.Filled.Pause else XmIcons.Filled.PlayArrow,
                        contentDescription = stringResource(if (retry) R.string.action_retry else if (wantsToPlay) R.string.action_pause else R.string.action_play),
                    )
                }
                // The queue opens from here for both kinds, as in QQ音乐 and 喜马拉雅. While the album's queue is still
                // being read there is nothing to open yet, so the same place shows that it is on its way.
                if (loadingQueue) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else if (active) IconButton(onClick = onQueue) {
                    Icon(XmIcons.Outlined.QueueMusic, stringResource(R.string.player_queue))
                }
            }
        }
    }
}

/**
 * What a swipe has moved the bar by: [drag] while a finger is on it, [slide] while it settles on its own, and [width] to
 * know how far a whole change travels. [generation] tells a settle whether it is still the newest one, [own] whether the
 * swipe came from the listener rather than from one item ending and the next starting, and [shownKey] which item the bar
 * was last laid out with.
 */
private class SlideState {
    var drag by mutableFloatStateOf(0f)
    val slide = Animatable(0f)
    var width by mutableIntStateOf(0)
    var generation by mutableIntStateOf(0)
    var own by mutableStateOf(false)
    var shownKey by mutableStateOf<String?>(null)
    val travel: Float get() = drag + slide.value
}

/** The corner of the mini player's cover, shared by the picture and the ring around it. */
private val CoverCorner = 12.dp

/** How far a finger has to travel to change what is playing. */
private val SwipeThreshold = 64.dp

/** How far the bar has to be dragged up to open the player. */
private val OpenThreshold = 24.dp

/** How thick the ring around the mini player's cover is. */
private val RingStroke = 2.dp

/** How long the bar waits for the item a swipe asked for before it slides back with what is still playing. */
private const val SwipeSwapTimeoutMs = 600L

/** How often that wait looks again; one frame at a time is what the change arrives in. */
private const val FrameMs = 16L

/**
 * How far through the item is, drawn as a hairline just inside the shape it wraps. Nothing is drawn until it has started,
 * so an idle player shows only the picture. The line starts at the top and runs clockwise, so the last stretch before the
 * end is the corner nearest the queue button beside it.
 */
private fun Modifier.playbackRing(progress: Float, color: Color, trackColor: Color, corner: Dp): Modifier = drawWithContent {
    drawContent()
    val done = progress.coerceIn(0f, 1f)
    if (done <= 0f) return@drawWithContent
    val stroke = RingStroke.toPx()
    val inset = stroke / 2f
    val width = size.width - stroke
    val height = size.height - stroke
    if (width <= 0f || height <= 0f) return@drawWithContent
    val radius = corner.toPx() - inset
    val arc = Path().apply {
        addRoundRect(
            RoundRect(
                left = inset, top = inset, right = inset + width, bottom = inset + height,
                cornerRadius = CornerRadius(radius.coerceAtLeast(0f)),
            ),
        )
    }
    drawPath(arc, trackColor, style = Stroke(width = stroke))
    val measure = PathMeasure().apply { setPath(arc, false) }
    val drawn = Path().apply { measure.getSegment(0f, measure.length * done, this, true) }
    drawPath(drawn, color, style = Stroke(width = stroke))
}

@XmPreviews
@Composable
private fun MiniPlayerPreview() = XmPreview { MiniPlayer() }
