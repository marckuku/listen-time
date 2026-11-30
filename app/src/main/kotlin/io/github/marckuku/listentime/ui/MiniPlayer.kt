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
import kotlin.math.abs
import kotlinx.coroutines.launch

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
    val openLabel = stringResource(R.string.player_open)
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
                .swipeToSkip(enabled = active, onSwipe = swipe, onOpen = onOpen)
                .clickable(enabled = active, onClickLabel = openLabel, role = Role.Button, onClick = onOpen)
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // How far through it is, as a hairline around the cover, as 喜马拉雅 shows it: the play button stays just a
            // play button, and the ring is small enough to read as part of the picture rather than a control.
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
                if (coverUrl != null) Cover(coverUrl, ring, shape)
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
 * A horizontal drag on the mini player: released past [SwipeThreshold] to the left calls [onSwipe] with true, to the
 * right with false. The row follows the finger, slides out when the swipe counts and the one that replaces it comes in
 * from the other side; a shorter drag springs back. A drag upwards opens the full player through [onOpen]; a drag
 * downwards is left to the page behind.
 *
 * The drag is keyed on its [enabled] flag alone: the player publishes its position four times a second, and a key that
 * changed with it would throw the drag away halfway and leave the row standing off to one side. A row with nothing in
 * it neither follows the finger nor slides away.
 */
@Composable
private fun Modifier.swipeToSkip(enabled: Boolean, onSwipe: (Boolean) -> Unit, onOpen: () -> Unit): Modifier {
    val animated = rememberAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestSwipe by rememberUpdatedState(onSwipe)
    val latestOpen by rememberUpdatedState(onOpen)
    val latestMotion by rememberUpdatedState(motion)
    // What the row has been dragged by, and the part of it that is settling on its own once the finger is gone.
    var drag by remember { mutableFloatStateOf(0f) }
    val settle = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(0) }
    val latestWidth by rememberUpdatedState(width)

    // Whichever job is newest owns the row; the ones before it may be cancelled and must not move it again.
    var generation by remember { mutableIntStateOf(0) }
    fun settleWith(body: suspend () -> Unit) {
        val mine = ++generation
        scope.launch {
            try {
                body()
            } finally {
                // However it ends, cancelled or not, the row comes back to where it belongs.
                if (mine == generation) runCatching { settle.snapTo(0f) }
            }
        }
    }
    // A drag that begins while a settle is under way takes the row over: the settle's own tail, and its animation, must
    // not move it any more.
    fun takeOver() {
        val mine = ++generation
        scope.launch {
            runCatching { settle.stop() }
            // A newer settle may have started meanwhile, and the row is theirs to move.
            if (mine == generation) runCatching { settle.snapTo(0f) }
        }
    }
    // A row that empties under the finger keeps whatever it had been dragged by unless it is put back here.
    LaunchedEffect(enabled) {
        if (!enabled) {
            drag = 0f
            takeOver()
        }
    }

    return this
        .onSizeChanged { width = it.width }
        .graphicsLayer {
            val offset = drag + settle.value
            translationX = offset
            // Fades as it travels, so a swipe that ends up changing nothing still reads as the same row.
            val travel = if (width > 0) abs(offset) / width else 0f
            alpha = 1f - travel.coerceIn(0f, 1f) * SwipeFade
        }
        .pointerInput(enabled, density) {
            // Dragging the bar up opens the player, as the design asks of the floating bar.
            if (!enabled) return@pointerInput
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
        .pointerInput(enabled, density) {
            if (!enabled) return@pointerInput
            val threshold = with(density) { SwipeThreshold.toPx() }
            detectHorizontalDragGestures(
                onDragStart = {
                    // Picks up from wherever a settle left it, so the row never jumps under the finger.
                    val carried = settle.value
                    takeOver()
                    drag = carried
                },
                onDragCancel = {
                    val travelled = drag
                    drag = 0f
                    // Springing back from where the finger left it, not from where the row started.
                    settleWith {
                        settle.snapTo(travelled)
                        settle.animateTo(0f, latestMotion.defaultEffectsSpec())
                    }
                },
                onDragEnd = {
                    val travelled = drag
                    drag = 0f
                    val direction = when {
                        travelled < -threshold -> -1f
                        travelled > threshold -> 1f
                        else -> 0f
                    }
                    val distance = if (latestWidth > 0) latestWidth.toFloat() else threshold * 4
                    settleWith {
                        settle.snapTo(travelled)
                        when {
                            // Too short to count: back where it was. Nothing is animated when motion is off.
                            direction == 0f || !animated -> settle.snapTo(0f)
                            else -> {
                                settle.animateTo(direction * distance, latestMotion.fastEffectsSpec())
                                // The next one enters from the side the swipe was heading for.
                                settle.snapTo(-direction * distance * SwipeEnterFraction)
                                settle.animateTo(0f, latestMotion.defaultEffectsSpec())
                            }
                        }
                        // The change lands once the row is back in place, so what it shows is what it moved to.
                        if (direction != 0f) latestSwipe(direction < 0)
                    }
                },
            ) { change, amount ->
                change.consume()
                drag += amount
            }
        }
}

/** The corner of the mini player's cover, shared by the picture and the ring around it. */
private val CoverCorner = 12.dp

/** How far a finger has to travel to change what is playing. */
private val SwipeThreshold = 64.dp

/** How far the bar has to be dragged up to open the player. */
private val OpenThreshold = 24.dp

/** How thick the ring around the mini player's cover is. */
private val RingStroke = 2.dp

/** How far the row has faded by the time it has been dragged its own width. */
private const val SwipeFade = 0.7f

/** How much of the row's width the next one comes in from, so it arrives quickly rather than after a whole width. */
private const val SwipeEnterFraction = 0.4f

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
