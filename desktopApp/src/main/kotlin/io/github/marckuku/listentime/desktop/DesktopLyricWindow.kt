package io.github.marckuku.listentime.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.book.SharedBookNarrationState
import io.github.marckuku.listentime.shared.playback.SharedNowPlayingState
import io.github.marckuku.listentime.shared.playback.SharedPlaybackProgress
import kotlinx.coroutines.flow.StateFlow
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_empty
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_larger
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_smaller
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_lock_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_lock
import io.github.marckuku.listentime.shared.generated.resources.desktop_window_close
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import org.jetbrains.compose.resources.stringResource

/**
 * Borderless transparent always-on-top desktop lyrics & live transcript overlay (`docs/MULTIPLATFORM.md` §5.2).
 * Only composed while [state.visible] is true; supports OS click-through lock and static Liquid Glass hover chrome.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesktopLyricOverlayWindow(
    state: DesktopLyricsState,
    nowPlaying: SharedNowPlayingState,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    narrationState: SharedBookNarrationState,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onToggleLock: () -> Unit,
    onClose: () -> Unit,
    onPositionChanged: (Int, Int) -> Unit,
) {
    if (!state.visible) return

    val progress by progressFlow.collectAsState()
    val liveLyric = nowPlaying.activeLyricLine(progress.positionMs)
    val liveTranslation = nowPlaying.activeTranslationLine(progress.positionMs)
    val primaryLine = when {
        liveLyric.isNotBlank() -> liveLyric
        narrationState.active && narrationState.currentText.isNotBlank() -> narrationState.currentText
        else -> nowPlaying.content?.title.orEmpty()
    }
    val secondaryLine = when {
        liveTranslation.isNotBlank() -> liveTranslation
        liveLyric.isNotBlank() -> nowPlaying.content?.title.orEmpty()
        narrationState.active && narrationState.currentText.isNotBlank() -> narrationState.chapterTitle
        else -> nowPlaying.content?.subtitle.orEmpty()
    }

    val windowTitle = stringResource(Res.string.desktop_lyrics_title)
    val windowState = rememberWindowState(
        size = DpSize(620.dp, 118.dp),
        position = if (state.x != null && state.y != null) {
            WindowPosition(state.x.dp, state.y.dp)
        } else {
            WindowPosition.Aligned(Alignment.BottomCenter)
        },
    )

    Window(
        onCloseRequest = onClose,
        state = windowState,
        title = windowTitle,
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        focusable = !state.locked,
    ) {
        LaunchedEffect(state.locked, windowTitle) {
            DesktopClickThrough.apply(window, windowTitle, state.locked)
        }
        LaunchedEffect(windowState.position) {
            val pos = windowState.position
            if (pos is WindowPosition.Absolute) {
                onPositionChanged(pos.x.value.toInt(), pos.y.value.toInt())
            }
        }

        var hovered by remember { mutableStateOf(false) }
        val showChrome = !state.locked && hovered
        val shape = RoundedCornerShape(22.dp)
        val glassBg = if (showChrome) Color(0xCC121417) else Color(0x88121417)
        val rim = Color.White.copy(alpha = if (showChrome) 0.22f else 0.10f)

        val contentBlock: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(shape)
                    .background(glassBg)
                    .border(1.dp, rim, shape)
                    .onPointerEvent(PointerEventType.Enter) { hovered = true }
                    .onPointerEvent(PointerEventType.Exit) { hovered = false }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (showChrome) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onPrevious, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    SharedIcons.Filled.SkipPrevious,
                                    contentDescription = stringResource(Res.string.music_previous),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = onPlayPause, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    if (isPlaying) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isPlaying) Res.string.action_pause else Res.string.action_play,
                                    ),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = onNext, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    SharedIcons.Filled.SkipNext,
                                    contentDescription = stringResource(Res.string.music_next),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "A-", // ui-text: data
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClickLabel = stringResource(Res.string.desktop_lyrics_font_smaller),
                                    ) { onFontSizeChange(state.fontSizeSp - 2) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            Text(
                                text = "A+", // ui-text: data
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClickLabel = stringResource(Res.string.desktop_lyrics_font_larger),
                                    ) { onFontSizeChange(state.fontSizeSp + 2) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            Text(
                                text = stringResource(Res.string.desktop_tray_lyrics_lock),
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onToggleLock,
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    SharedIcons.Outlined.Close,
                                    contentDescription = stringResource(Res.string.desktop_window_close),
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = primaryLine.ifBlank { stringResource(Res.string.desktop_lyrics_empty) },
                        color = Color.White,
                        fontSize = state.fontSizeSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val subtitle = when {
                        secondaryLine.isNotBlank() -> secondaryLine
                        state.locked -> stringResource(Res.string.desktop_lyrics_lock_hint)
                        else -> ""
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = (state.fontSizeSp - 5).coerceAtLeast(11).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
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
