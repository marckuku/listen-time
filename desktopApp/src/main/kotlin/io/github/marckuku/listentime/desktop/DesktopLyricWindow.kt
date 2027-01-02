package io.github.marckuku.listentime.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
    val dynamicHeight = (state.fontSizeSp * 3.4f + 64f).dp.coerceIn(132.dp, 196.dp)
    val windowState = rememberWindowState(
        size = DpSize(660.dp, dynamicHeight),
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
        val shape = RoundedCornerShape(22.dp)

        // When locked, drop to a feather-light translucent scrim so shadowed text floats directly over wallpapers;
        // when hovering unlocked, elevate to a crisp static Liquid Glass pill with 1px top specular rim.
        val glassBg = animateSharedColor(
            when {
                showChrome -> Color(0xD814171C)
                state.locked -> Color(0x36101216)
                else -> Color(0x8A121417)
            },
            label = "desktopLyricsBg",
        )
        val rimColor = animateSharedColor(
            when {
                showChrome -> Color.White.copy(alpha = 0.24f)
                state.locked -> Color.White.copy(alpha = 0f)
                else -> Color.White.copy(alpha = 0.11f)
            },
            label = "desktopLyricsRim",
        )
        val topSpecular = animateSharedColor(
            if (showChrome) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0f),
            label = "desktopLyricsSpecular",
        )

        val contentBlock: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(shape)
                    .background(glassBg)
                    .border(0.75.dp, rimColor, shape)
                    .drawWithContent {
                        drawContent()
                        if (topSpecular.alpha > 0.01f) {
                            val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
                            drawLine(
                                color = topSpecular,
                                start = Offset(inset, 0.75.dp.toPx()),
                                end = Offset(size.width - inset, 0.75.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }
                    .onPointerEvent(PointerEventType.Enter) { if (!state.locked) hovered = true }
                    .onPointerEvent(PointerEventType.Exit) { hovered = false }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                // Lyric lines occupy a stable centered canvas with fixed top reserve so hover chrome never shifts text.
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
                        .padding(top = 24.dp),
                )

                // Overlay hover control bar pinned at top-center (zero vertical displacement on enter/exit).
                AnimatedVisibility(
                    visible = showChrome,
                    enter = if (animated) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
                    exit = if (animated) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Row(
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
                            iconSize = 20.dp,
                            onClick = onPlayPause,
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Filled.SkipNext,
                            contentDescription = stringResource(Res.string.music_next),
                            enabled = canNext,
                            onClick = onNext,
                        )
                        if (nowPlaying.translations.isNotEmpty()) {
                            LyricChromeIconButton(
                                icon = SharedIcons.Outlined.Translate,
                                contentDescription = stringResource(Res.string.desktop_lyrics_show_translation),
                                active = state.showTranslation,
                                iconSize = 16.dp,
                                onClick = onToggleTranslation,
                            )
                        }
                        LyricChromeIconButton(
                            icon = SharedIcons.Filled.Remove,
                            contentDescription = stringResource(Res.string.desktop_lyrics_font_smaller),
                            enabled = state.fontSizeSp > 14,
                            iconSize = 16.dp,
                            onClick = { onFontSizeChange(state.fontSizeSp - 2) },
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Outlined.Add,
                            contentDescription = stringResource(Res.string.desktop_lyrics_font_larger),
                            enabled = state.fontSizeSp < 34,
                            iconSize = 16.dp,
                            onClick = { onFontSizeChange(state.fontSizeSp + 2) },
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Outlined.Lock,
                            contentDescription = stringResource(Res.string.desktop_tray_lyrics_lock),
                            iconSize = 16.dp,
                            onClick = onToggleLock,
                        )
                        LyricChromeIconButton(
                            icon = SharedIcons.Outlined.Close,
                            contentDescription = stringResource(Res.string.desktop_window_close),
                            iconSize = 16.dp,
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
    val contentAlpha = animateSharedFloat(if (isPlaying || snapshot.primary.isBlank()) 1f else 0.72f, "lyricsPlayAlpha")
    val textShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.75f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f,
        )
    }

    val emptyFallback = stringResource(Res.string.desktop_lyrics_empty)
    val lockHint = stringResource(Res.string.desktop_lyrics_lock_hint)
    val resolvedPrimary = snapshot.primary.ifBlank { emptyFallback }
    val resolvedSecondary = when {
        showLockToast -> lockHint
        snapshot.secondary.isNotBlank() -> snapshot.secondary
        else -> ""
    }

    Column(
        modifier = modifier.alpha(contentAlpha),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = resolvedPrimary,
            transitionSpec = {
                if (animated) {
                    fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec())
                } else {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                }
            },
            label = "desktopLyricsPrimary",
        ) { line ->
            Text(
                text = line,
                style = TextStyle(
                    color = Color.White,
                    fontSize = state.fontSizeSp.sp,
                    lineHeight = (state.fontSizeSp + 6).sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = textShadow,
                    textAlign = TextAlign.Center,
                ),
                maxLines = if (snapshot.allowTwoPrimaryLines) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (resolvedSecondary.isNotBlank()) {
            val subSize = (state.fontSizeSp - 5).coerceIn(11, 20)
            Text(
                text = resolvedSecondary,
                style = TextStyle(
                    color = if (showLockToast) MaterialTheme.colorScheme.primaryContainer else Color.White.copy(alpha = 0.78f),
                    fontSize = subSize.sp,
                    lineHeight = (subSize + 4).sp,
                    fontWeight = if (showLockToast) FontWeight.Medium else FontWeight.Normal,
                    shadow = textShadow,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            )
        }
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
