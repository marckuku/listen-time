package io.github.marckuku.listentime.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.book.SharedBookNarrationState
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_empty
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_larger
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_smaller
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_lock_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_show_translation
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_lock
import io.github.marckuku.listentime.shared.generated.resources.desktop_window_close
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.playback.SharedNowPlayingState
import io.github.marckuku.listentime.shared.playback.SharedPlaybackProgress
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.animateSharedFloat
import io.github.marckuku.listentime.shared.ui.sharedPressable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

/**
 * Borderless transparent always-on-top desktop lyrics & live transcript overlay (`docs/MULTIPLATFORM.md` §5.2).
 *
 * Key guarantees:
 * - Never steals keyboard/IME focus (`focusable = false` unconditionally);
 * - Isolates 250ms [progressFlow] ticks inside a leaf composable so the window and chrome never recompose per tick;
 * - Overlay hover toolbar never shifts lyrics vertically; window height scales cleanly with [DesktopLyricsState.fontSizeSp];
 * - Supports Music synced lyrics (+ optional translation), Book Narration paragraphs (up to 2 lines + speaker),
 *   and timed Audiobook transcripts with crisp drop-shadow legibility on both light and dark desktop wallpapers.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DesktopLyricOverlayWindow(
    state: DesktopLyricsState,
    nowPlaying: SharedNowPlayingState,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    narrationState: SharedBookNarrationState,
    isPlaying: Boolean,
    canPrevious: Boolean,
    canNext: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleLock: () -> Unit,
    onClose: () -> Unit,
    onPositionChanged: (Int, Int) -> Unit,
    renderingPaused: Boolean = false,
) {
    if (!state.visible) return

    val windowTitle = stringResource(Res.string.desktop_lyrics_title)
    val dynamicHeight = (state.fontSizeSp * 3.5f + 74f).dp.coerceIn(144.dp, 212.dp)
    val windowState = rememberWindowState(
        size = DpSize(740.dp, dynamicHeight),
        position = if (state.x != null && state.y != null) {
            WindowPosition(state.x.dp, state.y.dp)
        } else {
            WindowPosition.Aligned(Alignment.BottomCenter)
        },
    )

    LaunchedEffect(dynamicHeight) {
        if (windowState.size.height != dynamicHeight) {
            windowState.size = DpSize(windowState.size.width, dynamicHeight)
        }
    }

    LaunchedEffect(state.x, state.y) {
        if (state.x == null && state.y == null) {
            windowState.position = WindowPosition.Aligned(Alignment.BottomCenter)
        }
    }

    Window(
        onCloseRequest = onClose,
        state = windowState,
        title = windowTitle,
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = false,
    ) {
        LaunchedEffect(state.locked, windowTitle) {
            // Re-apply after initial native window realization so macOS/Win32 handles are bound cleanly.
            DesktopClickThrough.apply(window, windowTitle, state.locked)
            delay(120)
            DesktopClickThrough.apply(window, windowTitle, state.locked)
        }
        LaunchedEffect(windowState.position) {
            val pos = windowState.position
            if (pos is WindowPosition.Absolute) {
                delay(300)
                onPositionChanged(pos.x.value.toInt(), pos.y.value.toInt())
            }
        }

        var hovered by remember { mutableStateOf(false) }
        var showLockToast by remember { mutableStateOf(false) }
        LaunchedEffect(state.locked) {
            if (state.locked) {
                hovered = false
                showLockToast = true
                delay(2800)
                showLockToast = false
            } else {
                showLockToast = false
            }
        }

        val animated = rememberPlatformAnimationsEnabled()
        val motion = MaterialTheme.motionScheme
        val showChrome = !state.locked && hovered
        val canvasShape = RoundedCornerShape(24.dp)

        // Pure frameless text when idle or locked (zero distracting dark box over the desktop);
        // reveal a whisper-light translucent cushion + floating Liquid Glass toolbar pill only on hover.
        val hoverCushion = animateSharedColor(
            if (showChrome) Color(0x52101318) else Color.Transparent,
            label = "desktopLyricsCushion",
        )
        val hoverRim = animateSharedColor(
            if (showChrome) Color.White.copy(alpha = 0.14f) else Color.Transparent,
            label = "desktopLyricsRim",
        )
        val pillBrush = remember {
            Brush.verticalGradient(
                listOf(Color(0xE01C2028), Color(0xD412151C)),
            )
        }

        val contentBlock: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(canvasShape)
                    .background(hoverCushion)
                    .border(0.6.dp, hoverRim, canvasShape)
                    .onPointerEvent(PointerEventType.Enter) { if (!state.locked) hovered = true }
                    .onPointerEvent(PointerEventType.Exit) { hovered = false }
                    .padding(horizontal = 24.dp, vertical = 10.dp),
            ) {
                // Lyric lines occupy a stable centered area below the reserved top toolbar slot (zero vertical jump).
                DesktopLyricLines(
                    state = state,
                    nowPlaying = nowPlaying,
                    progressFlow = progressFlow,
                    narrationState = narrationState,
                    isPlaying = isPlaying,
                    showLockToast = showLockToast,
                    renderingPaused = renderingPaused,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 34.dp),
                )

                // Compact static Liquid Glass floating toolbar capsule visible only on unlocked hover.
                AnimatedVisibility(
                    visible = showChrome,
                    enter = if (animated) {
                        fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { -it / 3 }
                    } else {
                        fadeIn(snap())
                    },
                    exit = if (animated) {
                        fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 3 }
                    } else {
                        fadeOut(snap())
                    },
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBrush)
                            .border(0.65.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LyricChromeIconButton(
                            icon = SharedIcons.Filled.SkipPrevious,
                            contentDescription = stringResource(Res.string.music_previous),
                            enabled = canPrevious,
                            onClick = onPrevious,
                        )
                        LyricChromeIconButton(
                            icon = if (isPlaying) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) Res.string.action_pause else Res.string.action_play,
                            ),
                            iconSize = 19.dp,
                            onClick = onPlayPause,
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Filled.SkipNext,
                            contentDescription = stringResource(Res.string.music_next),
                            enabled = canNext,
                            onClick = onNext,
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(1.dp)
                                .height(14.dp)
                                .background(Color.White.copy(alpha = 0.16f)),
                        )
                        if (nowPlaying.translations.isNotEmpty()) {
                            LyricChromeIconButton(
                                icon = SharedIcons.Outlined.Translate,
                                contentDescription = stringResource(Res.string.desktop_lyrics_show_translation),
                                active = state.showTranslation,
                                iconSize = 15.dp,
                                onClick = onToggleTranslation,
                            )
                        }
                        LyricChromeIconButton(
                            icon = SharedIcons.Filled.Remove,
                            contentDescription = stringResource(Res.string.desktop_lyrics_font_smaller),
                            enabled = state.fontSizeSp > 14,
                            iconSize = 15.dp,
                            onClick = { onFontSizeChange(state.fontSizeSp - 2) },
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Outlined.Add,
                            contentDescription = stringResource(Res.string.desktop_lyrics_font_larger),
                            enabled = state.fontSizeSp < 34,
                            iconSize = 15.dp,
                            onClick = { onFontSizeChange(state.fontSizeSp + 2) },
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Outlined.Lock,
                            contentDescription = stringResource(Res.string.desktop_tray_lyrics_lock),
                            iconSize = 15.dp,
                            onClick = onToggleLock,
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Outlined.Close,
                            contentDescription = stringResource(Res.string.desktop_window_close),
                            iconSize = 15.dp,
                            onClick = onClose,
                        )
                    }
                }
            }
        }

        if (state.locked) {
            contentBlock()
        } else {
            WindowDraggableArea(modifier = Modifier.fillMaxSize()) {
                contentBlock()
            }
        }
    }
}

private data class LyricDisplaySnapshot(
    val primary: String,
    val secondary: String,
    val allowTwoPrimaryLines: Boolean,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DesktopLyricLines(
    state: DesktopLyricsState,
    nowPlaying: SharedNowPlayingState,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    narrationState: SharedBookNarrationState,
    isPlaying: Boolean,
    showLockToast: Boolean,
    renderingPaused: Boolean,
    modifier: Modifier = Modifier,
) {
    val narrationActive = narrationState.active && !nowPlaying.isPlaying
    val displayProgressFlow = if (renderingPaused) {
        remember(renderingPaused) { MutableStateFlow(progressFlow.value) }
    } else {
        progressFlow
    }
    val displayFlow = remember(nowPlaying, narrationState, narrationActive, state.showTranslation, displayProgressFlow) {
        displayProgressFlow
            .map { progress ->
                if (narrationActive && narrationState.currentText.isNotBlank()) {
                    val secondary = buildString {
                        if (!narrationState.currentSpeaker.isNullOrBlank()) {
                            append(narrationState.currentSpeaker)
                            if (narrationState.chapterTitle.isNotBlank()) append(" · ") // ui-text: data
                        }
                        append(narrationState.chapterTitle.ifBlank { narrationState.bookName })
                    }
                    LyricDisplaySnapshot(
                        primary = narrationState.currentText,
                        secondary = secondary,
                        allowTwoPrimaryLines = true,
                    )
                } else {
                    val liveLyric = nowPlaying.activeLyricLine(progress.positionMs)
                    val liveTranslation = if (state.showTranslation) {
                        nowPlaying.activeTranslationLine(progress.positionMs)
                    } else {
                        ""
                    }
                    val primary = liveLyric.ifBlank { nowPlaying.content?.title.orEmpty() }
                    val secondary = when {
                        liveTranslation.isNotBlank() -> liveTranslation
                        liveLyric.isNotBlank() -> nowPlaying.content?.title.orEmpty()
                        else -> nowPlaying.content?.subtitle.orEmpty()
                    }
                    LyricDisplaySnapshot(
                        primary = primary,
                        secondary = secondary,
                        allowTwoPrimaryLines = false,
                    )
                }
            }
            .distinctUntilChanged()
    }
    val initialSnapshot = remember(nowPlaying, narrationState, narrationActive, state.showTranslation) {
        val pos = progressFlow.value.positionMs
        if (narrationActive && narrationState.currentText.isNotBlank()) {
            LyricDisplaySnapshot(
                primary = narrationState.currentText,
                secondary = narrationState.chapterTitle.ifBlank { narrationState.bookName },
                allowTwoPrimaryLines = true,
            )
        } else {
            val liveLyric = nowPlaying.activeLyricLine(pos)
            val liveTrans = if (state.showTranslation) nowPlaying.activeTranslationLine(pos) else ""
            LyricDisplaySnapshot(
                primary = liveLyric.ifBlank { nowPlaying.content?.title.orEmpty() },
                secondary = when {
                    liveTrans.isNotBlank() -> liveTrans
                    liveLyric.isNotBlank() -> nowPlaying.content?.title.orEmpty()
                    else -> nowPlaying.content?.subtitle.orEmpty()
                },
                allowTwoPrimaryLines = false,
            )
        }
    }
    val snapshot by displayFlow.collectAsState(initial = initialSnapshot)

    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val contentAlpha = animateSharedFloat(if (isPlaying || snapshot.primary.isBlank()) 1f else 0.78f, "lyricsPlayAlpha")
    val primaryShadow = remember {
        Shadow(
            color = Color(0xC8000000),
            offset = Offset(0f, 2f),
            blurRadius = 11f,
        )
    }
    val secondaryShadow = remember {
        Shadow(
            color = Color(0xB8000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 8f,
        )
    }

    val emptyFallback = stringResource(Res.string.desktop_lyrics_empty)
    val lockHint = stringResource(Res.string.desktop_lyrics_lock_hint)
    val resolvedPrimary = snapshot.primary.ifBlank { emptyFallback }
    val resolvedSecondary = snapshot.secondary

    Column(
        modifier = modifier.alpha(contentAlpha),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = resolvedPrimary,
            transitionSpec = {
                if (animated) {
                    (fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { it / 4 }) togetherWith
                        (fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 4 })
                } else {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                }
            },
            label = "desktopLyricsPrimary",
        ) { line ->
            OutlinedFloatingLyricText(
                text = line,
                fontSizeSp = state.fontSizeSp,
                lineHeightSp = state.fontSizeSp + 7,
                fontWeight = FontWeight.Bold,
                fillColor = Color(0xFFFAFBFD),
                strokeWidthPx = 3.4f,
                shadow = primaryShadow,
                maxLines = if (snapshot.allowTwoPrimaryLines) 2 else 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (showLockToast) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(CircleShape)
                    .background(Color(0xD6151920))
                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = lockHint,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (resolvedSecondary.isNotBlank()) {
            val subSize = (state.fontSizeSp - 6).coerceIn(12, 19)
            OutlinedFloatingLyricText(
                text = resolvedSecondary,
                fontSizeSp = subSize,
                lineHeightSp = subSize + 5,
                fontWeight = FontWeight.Medium,
                fillColor = Color(0xEBEEF3F8),
                strokeWidthPx = 2.6f,
                shadow = secondaryShadow,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
            )
        }
    }
}

/**
 * Dual-pass outlined floating lyric text (crisp dark halo stroke + soft ambient shadow beneath bright fill)
 * so lyrics stay effortlessly legible directly over both bright white documents and dark wallpapers
 * without requiring an intrusive opaque background rectangle.
 */
@Composable
private fun OutlinedFloatingLyricText(
    text: String,
    fontSizeSp: Int,
    lineHeightSp: Int,
    fontWeight: FontWeight,
    fillColor: Color,
    strokeWidthPx: Float,
    shadow: Shadow,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    val strokeStyle = remember(fontSizeSp, lineHeightSp, fontWeight, strokeWidthPx, shadow) {
        TextStyle(
            color = Color(0xC80B0D12),
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp,
            fontWeight = fontWeight,
            drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round),
            shadow = shadow,
            textAlign = TextAlign.Center,
        )
    }
    val fillStyle = remember(fontSizeSp, lineHeightSp, fontWeight, fillColor) {
        TextStyle(
            color = fillColor,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeightSp.sp,
            fontWeight = fontWeight,
            textAlign = TextAlign.Center,
        )
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = strokeStyle,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = text,
            style = fillStyle,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LyricChromeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
) {
    val tint = when {
        !enabled -> Color.White.copy(alpha = 0.30f)
        active -> MaterialTheme.colorScheme.primary
        else -> Color.White.copy(alpha = 0.90f)
    }
    Box(
        modifier = Modifier
            .size(28.dp)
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
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
