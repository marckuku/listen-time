package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.media.BookmarkDraft
import io.github.marckuku.listentime.core.media.BookmarkEpisode
import io.github.marckuku.listentime.core.media.BookmarkNoteLimit
import io.github.marckuku.listentime.core.media.BookmarkSource
import io.github.marckuku.listentime.core.media.MusicLibrary
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.PlaybackBookmark
import io.github.marckuku.listentime.core.media.isBookmarkNoteValid
import io.github.marckuku.listentime.core.model.AlbumSkip
import io.github.marckuku.listentime.core.model.MaxSkipSeconds
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.plugin.MusicComment
import io.github.marckuku.listentime.core.protocol.TrackComment
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_load_more
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.bookmark_add
import io.github.marckuku.listentime.shared.generated.resources.bookmark_delete_action
import io.github.marckuku.listentime.shared.generated.resources.bookmark_delete_title
import io.github.marckuku.listentime.shared.generated.resources.bookmark_edit_note
import io.github.marckuku.listentime.shared.generated.resources.bookmark_empty
import io.github.marckuku.listentime.shared.generated.resources.bookmark_error
import io.github.marckuku.listentime.shared.generated.resources.bookmark_no_note
import io.github.marckuku.listentime.shared.generated.resources.bookmark_note
import io.github.marckuku.listentime.shared.generated.resources.bookmark_note_limit
import io.github.marckuku.listentime.shared.generated.resources.bookmark_save
import io.github.marckuku.listentime.shared.generated.resources.comment_all_replies
import io.github.marckuku.listentime.shared.generated.resources.comment_all_replies_count
import io.github.marckuku.listentime.shared.generated.resources.comment_copied
import io.github.marckuku.listentime.shared.generated.resources.comment_count
import io.github.marckuku.listentime.shared.generated.resources.comment_delete
import io.github.marckuku.listentime.shared.generated.resources.comment_delete_confirm
import io.github.marckuku.listentime.shared.generated.resources.comment_delete_title
import io.github.marckuku.listentime.shared.generated.resources.comment_detail_title
import io.github.marckuku.listentime.shared.generated.resources.comment_empty
import io.github.marckuku.listentime.shared.generated.resources.comment_failed
import io.github.marckuku.listentime.shared.generated.resources.comment_hint
import io.github.marckuku.listentime.shared.generated.resources.comment_hot_badge
import io.github.marckuku.listentime.shared.generated.resources.comment_like
import io.github.marckuku.listentime.shared.generated.resources.comment_op_badge
import io.github.marckuku.listentime.shared.generated.resources.comment_refresh
import io.github.marckuku.listentime.shared.generated.resources.comment_replies
import io.github.marckuku.listentime.shared.generated.resources.comment_replies_empty
import io.github.marckuku.listentime.shared.generated.resources.comment_reply_inline_colon
import io.github.marckuku.listentime.shared.generated.resources.comment_sign_in
import io.github.marckuku.listentime.shared.generated.resources.comment_sort_hot
import io.github.marckuku.listentime.shared.generated.resources.comment_sort_newest
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_create
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_name
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_new
import io.github.marckuku.listentime.shared.generated.resources.music_add_to_sheet
import io.github.marckuku.listentime.shared.generated.resources.music_comment_copy
import io.github.marckuku.listentime.shared.generated.resources.music_favorites
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_failed
import io.github.marckuku.listentime.shared.generated.resources.music_lyric_search
import io.github.marckuku.listentime.shared.generated.resources.music_nothing
import io.github.marckuku.listentime.shared.generated.resources.music_quality
import io.github.marckuku.listentime.shared.generated.resources.music_quality_high
import io.github.marckuku.listentime.shared.generated.resources.music_quality_low
import io.github.marckuku.listentime.shared.generated.resources.music_quality_standard
import io.github.marckuku.listentime.shared.generated.resources.music_quality_super
import io.github.marckuku.listentime.shared.generated.resources.music_search_hint
import io.github.marckuku.listentime.shared.generated.resources.music_sheet_already_added
import io.github.marckuku.listentime.shared.generated.resources.music_song_count
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.player_done
import io.github.marckuku.listentime.shared.generated.resources.player_music_mute
import io.github.marckuku.listentime.shared.generated.resources.player_page_comments
import io.github.marckuku.listentime.shared.generated.resources.player_page_transcript
import io.github.marckuku.listentime.shared.generated.resources.player_skip_decrease
import io.github.marckuku.listentime.shared.generated.resources.player_skip_increase
import io.github.marckuku.listentime.shared.generated.resources.player_skip_intro
import io.github.marckuku.listentime.shared.generated.resources.player_skip_outro
import io.github.marckuku.listentime.shared.generated.resources.player_skip_reset
import io.github.marckuku.listentime.shared.generated.resources.player_skip_scope
import io.github.marckuku.listentime.shared.generated.resources.player_skip_seconds
import io.github.marckuku.listentime.shared.generated.resources.player_skip_sign_in
import io.github.marckuku.listentime.shared.generated.resources.player_skip_suggestion
import io.github.marckuku.listentime.shared.generated.resources.player_skip_suggestion_failed
import io.github.marckuku.listentime.shared.generated.resources.player_skip_title
import io.github.marckuku.listentime.shared.generated.resources.player_skip_too_long
import io.github.marckuku.listentime.shared.generated.resources.player_skip_use
import io.github.marckuku.listentime.shared.generated.resources.player_transcript_empty
import io.github.marckuku.listentime.shared.generated.resources.player_volume
import io.github.marckuku.listentime.shared.generated.resources.player_volume_decrease
import io.github.marckuku.listentime.shared.generated.resources.player_volume_increase
import io.github.marckuku.listentime.shared.generated.resources.player_volume_mute
import io.github.marckuku.listentime.shared.generated.resources.player_volume_reset
import io.github.marckuku.listentime.shared.generated.resources.player_volume_scope
import io.github.marckuku.listentime.shared.generated.resources.player_volume_value
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedInlineIconActionButton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Helper mapping [MusicQuality] to localized string resource. */
@Composable
fun sharedMusicQualityLabel(quality: MusicQuality): String = when (quality) {
    MusicQuality.Low -> stringResource(Res.string.music_quality_low)
    MusicQuality.Standard -> stringResource(Res.string.music_quality_standard)
    MusicQuality.High -> stringResource(Res.string.music_quality_high)
    MusicQuality.Super -> stringResource(Res.string.music_quality_super)
}

/**
 * Tactile zero-ripple hold-to-repeat stepper button (`ui.md` §6.2):
 * single tap steps by 1 unit; holding repeats smoothly and accelerates when [accelerate] is true.
 */
@Composable
private fun HoldStepIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    accelerate: Boolean = false,
    onStep: (multiplier: Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()
    val latestOnStep by rememberUpdatedState(onStep)
    val latestEnabled by rememberUpdatedState(enabled)

    Box(
        modifier = Modifier
            .size(34.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .background(palette.softSurface)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .semantics {
                this.role = Role.Button
                this.contentDescription = contentDescription
            }
            .pointerInput(accelerate) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!latestEnabled) {
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }
                    latestOnStep(1)
                    val repeatJob = scope.launch {
                        delay(420)
                        var ticks = 0
                        while (latestEnabled) {
                            ticks++
                            val mult = when {
                                !accelerate -> 1
                                ticks >= 16 -> 15
                                ticks >= 6 -> 5
                                else -> 1
                            }
                            latestOnStep(mult)
                            delay(if (ticks >= 12) 70 else 100)
                        }
                    }
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        repeatJob.cancel()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CompanionQuietIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    size: androidx.compose.ui.unit.Dp = 32.dp,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.38f)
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
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** 1:1 Intro/Outro skip editor dialog with visual timeline preview, 1s hold-accelerating steppers, and server suggestion. */
@Composable
fun SharedSkipDialog(
    albumId: String,
    skip: AlbumSkip,
    durationMs: Long,
    graph: AppGraph,
    onApplySkip: (AlbumSkip) -> Unit,
    onDismiss: () -> Unit,
) {
    var intro by remember(skip) { mutableIntStateOf(skip.introSeconds) }
    var outro by remember(skip) { mutableIntStateOf(skip.outroSeconds) }
    var suggestionAttempt by remember { mutableIntStateOf(0) }
    var suggestedSkip by remember(albumId) { mutableStateOf<AlbumSkip?>(null) }
    var suggestionSignIn by remember(albumId) { mutableStateOf(false) }
    var suggestionFailed by remember(albumId) { mutableStateOf(false) }

    // Settle writes after rapid stepper taps instead of writing on every tick (`ui.md` §6.2)
    LaunchedEffect(intro, outro) {
        if (AlbumSkip(intro, outro) != skip) {
            delay(250)
            onApplySkip(AlbumSkip(intro, outro))
        }
    }

    LaunchedEffect(albumId, suggestionAttempt) {
        suggestionSignIn = false
        suggestionFailed = false
        suggestedSkip = null
        val creds = graph.accounts.primaryCredentials()
        if (creds == null) {
            suggestionSignIn = true
            return@LaunchedEffect
        }
        try {
            suggestedSkip = graph.skipApi.recommendation(creds, albumId)
        } catch (c: CancellationException) {
            throw c
        } catch (e: XmlyException) {
            if (e.code == "login_required") suggestionSignIn = true else suggestionFailed = true
        } catch (_: Throwable) {
            suggestionFailed = true
        }
    }

    fun finishAndDismiss() {
        val finalSkip = AlbumSkip(intro, outro)
        if (finalSkip != skip) onApplySkip(finalSkip)
        onDismiss()
    }

    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val tooLong = durationMs > 0L && (intro + outro) * 1_000L >= durationMs

    XmAlertDialog(
        onDismissRequest = ::finishAndDismiss,
        title = { Text(stringResource(Res.string.player_skip_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.player_skip_scope),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )

                if (durationMs > 0L) {
                    val totalSec = (durationMs / 1_000f).coerceAtLeast(1f)
                    val introFrac = if (tooLong) 0f else (intro / totalSec).coerceIn(0f, 1f)
                    val outroFrac = if (tooLong) 0f else (outro / totalSec).coerceIn(0f, 1f - introFrac)
                    val baseBarColor = animateSharedColor(if (tooLong) scheme.errorContainer else scheme.primary)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                                val r = CornerRadius(size.height / 2f, size.height / 2f)
                                val skipColor = scheme.outlineVariant.copy(alpha = 0.65f)
                                drawRoundRect(color = baseBarColor, cornerRadius = r)
                                if (introFrac > 0f) {
                                    val w = (size.width * introFrac).coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(color = skipColor, topLeft = Offset.Zero, size = Size(w, size.height), cornerRadius = r)
                                }
                                if (outroFrac > 0f) {
                                    val w = (size.width * outroFrac).coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        color = skipColor,
                                        topLeft = Offset(size.width - w, 0f),
                                        size = Size(w, size.height),
                                        cornerRadius = r,
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = formatDockTime(intro * 1_000L),
                                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                    color = if (intro > 0) scheme.primary else scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDockTime(durationMs),
                                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDockTime(outro * 1_000L),
                                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                    color = if (outro > 0) scheme.primary else scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                suggestedSkip?.takeIf { !it.isOff && it != AlbumSkip(intro, outro) }?.let { found ->
                    val bannerBg = scheme.primaryContainer.copy(alpha = 0.55f).compositeOver(palette.cardSurface)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = bannerBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.player_skip_suggestion, found.introSeconds, found.outroSeconds),
                                style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.player_skip_use),
                                onClick = {
                                    intro = found.introSeconds
                                    outro = found.outroSeconds
                                    onApplySkip(found)
                                },
                                primary = true,
                            )
                        }
                    }
                }
                if (suggestionSignIn) {
                    Text(
                        text = stringResource(Res.string.player_skip_sign_in),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                } else if (suggestionFailed) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.player_skip_suggestion_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            neutral = true,
                            onClick = { suggestionAttempt++ },
                        )
                    }
                }

                // Spliced 2-row M3E card (`ui.md` §2.1 & §6.2)
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    SkipStepperRow(
                        shape = sharedSplicedItemShape(0, 2),
                        label = stringResource(Res.string.player_skip_intro),
                        seconds = intro,
                        onChange = { next -> intro = next },
                    )
                    SkipStepperRow(
                        shape = sharedSplicedItemShape(1, 2),
                        label = stringResource(Res.string.player_skip_outro),
                        seconds = outro,
                        onChange = { next -> outro = next },
                    )
                }

                if (tooLong) {
                    Text(
                        text = stringResource(Res.string.player_skip_too_long),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                    )
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.player_done),
                primary = true,
                onClick = ::finishAndDismiss,
            )
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.player_skip_reset),
                neutral = true,
                enabled = intro != 0 || outro != 0,
                onClick = {
                    intro = 0
                    outro = 0
                    onApplySkip(AlbumSkip())
                },
            )
        },
    )
}

@Composable
private fun SkipStepperRow(
    shape: RoundedCornerShape,
    label: String,
    seconds: Int,
    onChange: (Int) -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = shape,
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            HoldStepIconButton(
                icon = SharedIcons.Filled.Remove,
                contentDescription = stringResource(Res.string.player_skip_decrease),
                enabled = seconds > 0,
                accelerate = true,
                onStep = { step -> onChange((seconds - step).coerceAtLeast(0)) },
            )
            Text(
                text = stringResource(Res.string.player_skip_seconds, seconds),
                style = MaterialTheme.typography.labelLarge.sharedTabular(),
                modifier = Modifier.width(68.dp),
                textAlign = TextAlign.Center,
            )
            HoldStepIconButton(
                icon = SharedIcons.Outlined.Add,
                contentDescription = stringResource(Res.string.player_skip_increase),
                enabled = seconds < MaxSkipSeconds,
                accelerate = true,
                onStep = { step -> onChange((seconds + step).coerceAtMost(MaxSkipSeconds)) },
            )
        }
    }
}

/** 1:1 Album volume dialog with 5% hold-steppers, 25/50/75/100% presets, release-settled slider, reset, and mute switch. */
@Composable
fun SharedVolumeDialog(
    volume: Float,
    muted: Boolean,
    isAlbumScoped: Boolean,
    onSetVolume: (Float) -> Unit,
    onSetMuted: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    var pct by remember(volume) { mutableIntStateOf((volume * 100f).roundToInt().coerceIn(0, 100)) }

    fun finishAndDismiss() {
        val currentTarget = pct / 100f
        if (kotlin.math.abs(currentTarget - volume) >= 0.005f) {
            onSetVolume(currentTarget)
        }
        onDismiss()
    }

    XmAlertDialog(
        onDismissRequest = ::finishAndDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.player_volume), modifier = Modifier.weight(1f))
                if (pct != 100) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.player_volume_reset),
                        neutral = true,
                        trailingIcon = SharedIcons.Outlined.RestartAlt,
                        onClick = { pct = 100; onSetVolume(1f) },
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isAlbumScoped) {
                    Text(
                        text = stringResource(Res.string.player_volume_scope),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth().alpha(if (muted) 0.45f else 1f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HoldStepIconButton(
                                icon = SharedIcons.Filled.Remove,
                                contentDescription = stringResource(Res.string.player_volume_decrease),
                                enabled = pct > 0,
                                onStep = {
                                    pct = (pct - 5).coerceAtLeast(0)
                                    onSetVolume(pct / 100f)
                                },
                            )
                            Text(
                                text = stringResource(Res.string.player_volume_value, pct),
                                fontSize = 32.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineLarge.sharedTabular(),
                                color = if (muted) scheme.onSurfaceVariant else scheme.primary,
                            )
                            HoldStepIconButton(
                                icon = SharedIcons.Outlined.Add,
                                contentDescription = stringResource(Res.string.player_volume_increase),
                                enabled = pct < 100,
                                onStep = {
                                    pct = (pct + 5).coerceAtMost(100)
                                    onSetVolume(pct / 100f)
                                },
                            )
                        }
                        SharedThinSlider(
                            value = pct.toFloat(),
                            valueRange = 0f..100f,
                            steps = 19,
                            label = stringResource(Res.string.player_volume),
                            onValueChange = { raw ->
                                pct = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)
                            },
                            onValueChangeFinished = {
                                onSetVolume(pct / 100f)
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().alpha(if (muted) 0.45f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (preset in listOf(25, 50, 75, 100)) {
                        val selected = pct == preset
                        val bg = animateSharedColor(
                            if (selected) scheme.primaryContainer else palette.cardSurface,
                            label = "volPresetBg",
                        )
                        val fg = animateSharedColor(
                            if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                            label = "volPresetFg",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .sharedPressable(
                                    hoverShape = RoundedCornerShape(14.dp),
                                    role = Role.RadioButton,
                                    onClick = { pct = preset; onSetVolume(preset / 100f) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(Res.string.player_volume_value, preset),
                                style = MaterialTheme.typography.labelLarge.sharedTabular(),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sharedQuietClickable(role = Role.Switch, onClick = { onSetMuted(!muted) })
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedSettingsToneBadge(
                            icon = if (muted) SharedIcons.Outlined.VolumeOff else SharedIcons.Outlined.VolumeUp,
                            tone = if (muted) SharedSettingsTone.Danger else SharedSettingsTone.Listen,
                        )
                        Text(
                            text = stringResource(
                                if (isAlbumScoped) Res.string.player_volume_mute else Res.string.player_music_mute,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        // Single switch semantics owned by the row (`ui.md` §6.2)
                        SharedXmSwitch(checked = muted, onCheckedChange = null)
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.player_done),
                primary = true,
                onClick = ::finishAndDismiss,
            )
        },
    )
}

/** 1:1 Episode bookmarks panel inside player companion stage (reads position lazily on Add to avoid 4Hz recomposition). */
@Composable
fun SharedBookmarksPanel(
    episode: SharedPlaybackContent.Episode,
    getPositionMs: () -> Long,
    graph: AppGraph,
    onJumpToMs: (Long) -> Unit,
    canSeek: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val bmEpisode = remember(episode.album.id, episode.track.id) {
        BookmarkEpisode(episode.album.id, episode.track.id)
    }
    var rows by remember(bmEpisode) { mutableStateOf<List<PlaybackBookmark>?>(null) }
    var loadFailed by remember(bmEpisode) { mutableStateOf(false) }
    var reloadNonce by remember(bmEpisode) { mutableIntStateOf(0) }
    var addingPositionMs by remember(bmEpisode) { mutableStateOf<Long?>(null) }
    var editingBookmark by remember(bmEpisode) { mutableStateOf<PlaybackBookmark?>(null) }
    var deletingBookmark by remember(bmEpisode) { mutableStateOf<PlaybackBookmark?>(null) }
    var busy by remember(bmEpisode) { mutableStateOf(false) }
    var actionFailed by remember(bmEpisode) { mutableStateOf(false) }

    SharedBackHandler(enabled = addingPositionMs != null && !busy) { addingPositionMs = null }
    SharedBackHandler(enabled = editingBookmark != null && !busy) { editingBookmark = null }
    SharedBackHandler(enabled = deletingBookmark != null && !busy) { deletingBookmark = null }

    LaunchedEffect(bmEpisode, reloadNonce) {
        loadFailed = false
        try {
            rows = graph.bookmarks.list(bmEpisode)
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            loadFailed = true
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.player_bookmarks),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            SharedSettingsPillButton(
                label = stringResource(Res.string.bookmark_add),
                onClick = {
                    actionFailed = false
                    addingPositionMs = getPositionMs().coerceAtLeast(0L)
                },
                primary = true,
                enabled = !busy && !loadFailed && rows != null && canSeek,
            )
        }

        if (actionFailed && deletingBookmark == null && addingPositionMs == null && editingBookmark == null) {
            Text(
                text = stringResource(Res.string.bookmark_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        when {
            loadFailed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.bookmark_error), color = MaterialTheme.colorScheme.error)
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_retry),
                    neutral = true,
                    onClick = { reloadNonce++ },
                )
            }
            rows == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            rows.orEmpty().isEmpty() -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.bookmark_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                val bmListState = rememberLazyListState()
                LazyColumn(
                    state = bmListState,
                    modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(bmListState, endPadding = 2.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(rows.orEmpty(), key = { it.id }) { bm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp)) { onJumpToMs(bm.positionMs) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = formatDockTime(bm.positionMs),
                                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = bm.note.ifBlank { stringResource(Res.string.bookmark_no_note) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (bm.note.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            CompanionQuietIconButton(
                                icon = SharedIcons.Outlined.Edit,
                                contentDescription = stringResource(Res.string.bookmark_edit_note),
                                enabled = !busy,
                                onClick = { editingBookmark = bm; actionFailed = false },
                            )
                            CompanionQuietIconButton(
                                icon = SharedIcons.Outlined.Delete,
                                contentDescription = stringResource(Res.string.bookmark_delete_action),
                                enabled = !busy,
                                onClick = { deletingBookmark = bm; actionFailed = false },
                            )
                        }
                        SharedMediaHairlineDivider(startIndent = 10.dp)
                    }
                }
            }
        }
    }

    val addPos = addingPositionMs
    if (addPos != null) {
        SharedBookmarkNoteDialog(
            title = stringResource(Res.string.bookmark_add),
            positionMs = addPos,
            initialNote = "",
            busy = busy,
            failed = actionFailed,
            onDismiss = { if (!busy) addingPositionMs = null },
            onSave = { note ->
                busy = true
                actionFailed = false
                scope.launch {
                    try {
                        val draft = BookmarkDraft(
                            episode = bmEpisode,
                            positionMs = addPos,
                            createdAtMs = currentTimeMillis(),
                            source = BookmarkSource(
                                albumTitle = episode.album.title,
                                trackTitle = episode.track.title,
                                anchor = episode.album.artist.ifBlank { episode.track.artist },
                                coverUrl = episode.artworkUrl,
                            ),
                        )
                        val created = graph.bookmarks.add(draft, note)
                        rows = (rows.orEmpty() + created).sortedWith(
                            compareByDescending<PlaybackBookmark> { it.createdAtMs }.thenByDescending { it.id },
                        )
                        addingPositionMs = null
                    } catch (_: Throwable) {
                        actionFailed = true
                    } finally {
                        busy = false
                    }
                }
            },
        )
    }

    val editTarget = editingBookmark
    if (editTarget != null) {
        SharedBookmarkNoteDialog(
            title = stringResource(Res.string.bookmark_edit_note),
            positionMs = editTarget.positionMs,
            initialNote = editTarget.note,
            busy = busy,
            failed = actionFailed,
            onDismiss = { if (!busy) editingBookmark = null },
            onSave = { note ->
                busy = true
                actionFailed = false
                scope.launch {
                    try {
                        val updated = graph.bookmarks.edit(editTarget, note)
                        rows = rows.orEmpty().map { if (it.id == updated.id) updated else it }
                        editingBookmark = null
                    } catch (e: Throwable) {
                        actionFailed = true
                        if (e.message?.contains("stale", ignoreCase = true) == true) {
                            reloadNonce++
                        }
                    } finally {
                        busy = false
                    }
                }
            },
        )
    }

    val deleteTarget = deletingBookmark
    if (deleteTarget != null) {
        XmAlertDialog(
            onDismissRequest = { if (!busy) deletingBookmark = null },
            title = { Text(stringResource(Res.string.bookmark_delete_title)) },
            text = if (actionFailed) {
                {
                    Text(
                        text = stringResource(Res.string.bookmark_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else null,
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.bookmark_delete_action),
                    danger = true,
                    enabled = !busy,
                    onClick = {
                        busy = true
                        actionFailed = false
                        scope.launch {
                            try {
                                graph.bookmarks.delete(deleteTarget)
                                rows = rows.orEmpty().filterNot { it.id == deleteTarget.id }
                                deletingBookmark = null
                            } catch (e: Throwable) {
                                actionFailed = true
                                if (e.message?.contains("stale", ignoreCase = true) == true) {
                                    reloadNonce++
                                }
                            } finally {
                                busy = false
                            }
                        }
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    enabled = !busy,
                    onClick = { deletingBookmark = null },
                )
            },
        )
    }
}

@Composable
private fun SharedBookmarkNoteDialog(
    title: String,
    positionMs: Long,
    initialNote: String,
    busy: Boolean,
    failed: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var note by remember(initialNote, positionMs) { mutableStateOf(initialNote) }
    val valid = remember(note) { isBookmarkNoteValid(note) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = formatDockTime(positionMs),
                        style = MaterialTheme.typography.labelLarge.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                SharedXmTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = stringResource(Res.string.bookmark_note),
                    enabled = !busy,
                    minLines = 2,
                    maxLines = 4,
                    isError = !valid,
                    supportingText = if (valid) null else stringResource(Res.string.bookmark_note_limit, BookmarkNoteLimit),
                    focusRequester = focusRequester,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (failed) {
                    Text(
                        text = stringResource(Res.string.bookmark_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.bookmark_save),
                primary = true,
                enabled = !busy && valid,
                onClick = { onSave(note) },
            )
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                enabled = !busy,
                onClick = onDismiss,
            )
        },
    )
}

/** 1:1 Episode official manuscript / transcript viewer panel with desktop text selection & manual refresh. */
@Composable
fun SharedTranscriptPanel(
    trackId: String,
    graph: AppGraph,
    modifier: Modifier = Modifier,
) {
    var loading by remember(trackId) { mutableStateOf(true) }
    var text by remember(trackId) { mutableStateOf<String?>(null) }
    var errorCode by remember(trackId) { mutableStateOf<String?>(null) }
    var retryNonce by remember(trackId) { mutableIntStateOf(0) }

    LaunchedEffect(trackId, retryNonce) {
        loading = true
        errorCode = null
        try {
            text = graph.transcript.manuscript(trackId)
        } catch (c: CancellationException) {
            throw c
        } catch (e: XmlyException) {
            errorCode = e.code
        } catch (_: Throwable) {
            errorCode = "network"
        } finally {
            loading = false
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.player_page_transcript),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            CompanionQuietIconButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.comment_refresh),
                enabled = !loading,
                onClick = { retryNonce++ },
            )
        }
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            errorCode != null -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(listenErrorRes(errorCode)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_retry),
                    neutral = true,
                    onClick = { retryNonce++ },
                )
            }
            text.isNullOrBlank() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.player_transcript_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxSize().xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val paragraphs = remember(text) {
                        text.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
                    }
                    paragraphs.forEach { para ->
                        Text(
                            text = para,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 28.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/** 1:1 Episode comments panel (Hot/Newest sort, auto-paging, threaded replies, ThumbUp like, post, delete, copy). */
@Suppress("DEPRECATION")
@Composable
fun SharedEpisodeCommentsPanel(
    trackId: String,
    graph: AppGraph,
    onOpenAccounts: () -> Unit,
    onShowMessage: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val copiedLabel = stringResource(Res.string.comment_copied)
    val signInLabel = stringResource(Res.string.comment_sign_in)

    var hot by rememberSaveable(trackId) { mutableStateOf(true) }
    var items by remember(trackId, hot) { mutableStateOf<List<TrackComment>>(emptyList()) }
    var totalCount by remember(trackId, hot) { mutableIntStateOf(0) }
    var page by remember(trackId, hot) { mutableIntStateOf(1) }
    var hasMore by remember(trackId, hot) { mutableStateOf(false) }
    var loading by remember(trackId, hot) { mutableStateOf(true) }
    var loadingMore by remember(trackId, hot) { mutableStateOf(false) }
    var loadMoreFailed by remember(trackId, hot) { mutableStateOf(false) }
    var errorCode by remember(trackId, hot) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(trackId, hot) { mutableIntStateOf(0) }
    var draft by remember(trackId) { mutableStateOf("") }
    var submitting by remember(trackId) { mutableStateOf(false) }
    var actionError by remember(trackId) { mutableStateOf(false) }
    var deleteCandidate by remember(trackId) { mutableStateOf<TrackComment?>(null) }
    var deleting by remember(trackId) { mutableStateOf(false) }
    var deleteFailed by remember(trackId) { mutableStateOf(false) }
    var repliesParent by remember(trackId) { mutableStateOf<TrackComment?>(null) }

    SharedBackHandler(enabled = repliesParent != null) { repliesParent = null }
    SharedBackHandler(enabled = deleteCandidate != null && !deleting) { deleteCandidate = null }

    val listState = rememberLazyListState()
    val accountsState by graph.accounts.state.collectAsState()
    val currentUid = remember(accountsState) {
        (accountsState as? io.github.marckuku.listentime.core.account.AccountsState.Ready)
            ?.accounts?.firstOrNull { it.primary }?.uid
    }

    LaunchedEffect(trackId, hot, reloadNonce) {
        loading = true
        errorCode = null
        loadMoreFailed = false
        try {
            val creds = graph.accounts.primaryCredentials()
            val res = graph.comments.load(trackId, 1, creds, hot = hot)
            items = res.items
            totalCount = res.total
            page = res.page
            hasMore = res.hasMore
        } catch (c: CancellationException) {
            throw c
        } catch (e: XmlyException) {
            errorCode = e.code
        } catch (_: Throwable) {
            errorCode = "network"
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loadingMore || !hasMore) return
        loadingMore = true
        loadMoreFailed = false
        scope.launch {
            try {
                val creds = graph.accounts.primaryCredentials()
                val res = graph.comments.load(trackId, page + 1, creds, hot = hot)
                val existingIds = items.mapTo(HashSet()) { it.id }
                items = items + res.items.filter { it.id !in existingIds }
                page = res.page
                hasMore = res.hasMore
                if (res.total > 0) totalCount = res.total
            } catch (_: Throwable) {
                loadMoreFailed = true
            } finally {
                loadingMore = false
            }
        }
    }

    val nearEnd by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(nearEnd, hasMore, loading, loadingMore, loadMoreFailed) {
        if (nearEnd && hasMore && !loading && !loadingMore && !loadMoreFailed) {
            loadMore()
        }
    }

    fun postComment() {
        val text = draft.trim()
        if (text.isEmpty() || submitting) return
        submitting = true
        actionError = false
        scope.launch {
            try {
                val creds = graph.accounts.primaryCredentials() ?: throw XmlyException("login_required")
                graph.comments.create(creds, trackId, text)
                draft = ""
                // Switch to Newest so the user immediately sees their newly posted comment (`PlayerComments.kt`)
                if (hot) {
                    hot = false
                } else {
                    reloadNonce++
                }
            } catch (_: Throwable) {
                actionError = true
            } finally {
                submitting = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (totalCount > 0) {
                        pluralStringResource(Res.plurals.comment_count, totalCount, totalCount)
                    } else {
                        stringResource(Res.string.player_page_comments)
                    },
                    style = MaterialTheme.typography.titleMedium.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SharedSlidingSegments(
                labels = listOf(
                    stringResource(Res.string.comment_sort_hot),
                    stringResource(Res.string.comment_sort_newest),
                ),
                selected = if (hot) 0 else 1,
                onSelect = { idx -> hot = idx == 0 },
                modifier = Modifier.width(148.dp),
            )
            CompanionQuietIconButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.comment_refresh),
                enabled = !loading,
                onClick = { reloadNonce++ },
            )
        }

        if (actionError) {
            Text(
                text = stringResource(Res.string.comment_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }

        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            errorCode != null -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(listenErrorRes(errorCode)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_retry),
                    neutral = true,
                    onClick = { reloadNonce++ },
                )
            }
            items.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.comment_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(listState, endPadding = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
            ) {
                items(items, key = { it.id }) { comment ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val formattedDate = comment.createdAtText.ifBlank {
                        comment.createdAtMillis?.let(::formatSharedDate).orEmpty()
                    }
                    val meta = listOf(formattedDate, comment.region).filter { it.isNotBlank() }.joinToString(" · ")
                    Box {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSecondaryClick { menuOpen = true },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SharedArtworkImage(
                                    url = comment.avatarUrl,
                                    shape = CircleShape,
                                    fallbackIcon = SharedIcons.Outlined.Person,
                                    fallbackIconSize = 14.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = comment.author,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (comment.pinned) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = stringResource(Res.string.comment_hot_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    CompanionQuietIconButton(
                                        icon = if (comment.liked) SharedIcons.Filled.ThumbUp else SharedIcons.Outlined.ThumbUpOutlined,
                                        contentDescription = stringResource(Res.string.comment_like),
                                        tint = if (comment.liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 30.dp,
                                        iconSize = 16.dp,
                                        onClick = {
                                            scope.launch {
                                                val creds = graph.accounts.primaryCredentials()
                                                if (creds == null) {
                                                    onShowMessage?.invoke(signInLabel)
                                                    return@launch
                                                }
                                                val nextLiked = !comment.liked
                                                try {
                                                    graph.comments.setLiked(creds, trackId, comment, nextLiked)
                                                    items = items.map {
                                                        if (it.id == comment.id) {
                                                            it.copy(
                                                                liked = nextLiked,
                                                                likes = (it.likes + if (nextLiked) 1 else -1).coerceAtLeast(0L),
                                                            )
                                                        } else it
                                                    }
                                                } catch (_: Throwable) {
                                                    actionError = true
                                                }
                                            }
                                        },
                                    )
                                    if (comment.likes > 0L) {
                                        Text(
                                            text = formatSharedCount(comment.likes),
                                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                            color = if (comment.liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (!currentUid.isNullOrBlank() && comment.uid == currentUid) {
                                        CompanionQuietIconButton(
                                            icon = SharedIcons.Outlined.Delete,
                                            contentDescription = stringResource(Res.string.comment_delete),
                                            size = 30.dp,
                                            iconSize = 16.dp,
                                            onClick = {
                                                deleteFailed = false
                                                deleteCandidate = comment
                                            },
                                        )
                                    }
                                }
                            }
                            Text(
                                text = comment.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 36.dp),
                            )
                            if (comment.previewReplies.isNotEmpty() || comment.replyCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 36.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .sharedQuietClickable(hoverShape = RoundedCornerShape(12.dp)) {
                                            repliesParent = comment
                                        },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        val colon = stringResource(Res.string.comment_reply_inline_colon)
                                        comment.previewReplies.forEach { reply ->
                                            Text(
                                                text = reply.author + colon + reply.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (comment.replyCount > 0) {
                                            Text(
                                                text = pluralStringResource(Res.plurals.comment_replies, comment.replyCount, comment.replyCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                            SharedMediaHairlineDivider(startIndent = 36.dp)
                        }
                        SharedMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            SharedMenuItem(
                                text = stringResource(Res.string.music_comment_copy),
                                icon = SharedIcons.Outlined.ContentPaste,
                                onClick = {
                                    menuOpen = false
                                    clipboard.setText(AnnotatedString(comment.content))
                                    onShowMessage?.invoke(copiedLabel)
                                },
                            )
                            if (comment.replyCount > 0 || comment.previewReplies.isNotEmpty()) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.comment_all_replies),
                                    icon = SharedIcons.Outlined.ChatBubbleOutline,
                                    onClick = {
                                        menuOpen = false
                                        repliesParent = comment
                                    },
                                )
                            }
                            if (!currentUid.isNullOrBlank() && comment.uid == currentUid) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.comment_delete),
                                    icon = SharedIcons.Outlined.Delete,
                                    destructive = true,
                                    onClick = {
                                        menuOpen = false
                                        deleteFailed = false
                                        deleteCandidate = comment
                                    },
                                )
                            }
                        }
                    }
                }
                if (hasMore) {
                    item(key = "load-more") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            when {
                                loadingMore -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                loadMoreFailed -> SharedSettingsPillButton(
                                    label = stringResource(Res.string.action_retry),
                                    neutral = true,
                                    onClick = ::loadMore,
                                )
                                else -> SharedSettingsPillButton(
                                    label = stringResource(Res.string.action_load_more),
                                    neutral = true,
                                    onClick = ::loadMore,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (currentUid.isNullOrBlank()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.comment_sign_in),
                    primary = true,
                    onClick = onOpenAccounts,
                )
            }
        } else {
            val sendHint = stringResource(Res.string.comment_hint)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedXmTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = sendHint,
                    size = SharedFieldSize.Compact,
                    enabled = !submitting,
                    imeAction = ImeAction.Send,
                    onImeAction = ::postComment,
                    modifier = Modifier.weight(1f),
                )
                SharedInlineIconActionButton(
                    icon = SharedIcons.Filled.Send,
                    contentDescription = sendHint,
                    size = SharedFieldSize.Compact,
                    onClick = ::postComment,
                    enabled = draft.isNotBlank() && !submitting,
                    primary = true,
                )
            }
        }
    }

    val threadParent = repliesParent
    if (threadParent != null) {
        SharedEpisodeCommentRepliesDialog(
            trackId = trackId,
            parent = threadParent,
            graph = graph,
            onDismiss = { repliesParent = null },
        )
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        XmAlertDialog(
            onDismissRequest = { if (!deleting) deleteCandidate = null },
            title = { Text(stringResource(Res.string.comment_delete_title)) },
            text = if (deleteFailed) {
                {
                    Text(
                        text = stringResource(Res.string.comment_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else null,
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.comment_delete_confirm),
                    danger = true,
                    enabled = !deleting,
                    onClick = {
                        deleting = true
                        deleteFailed = false
                        scope.launch {
                            val creds = graph.accounts.primaryCredentials()
                            if (creds == null) {
                                deleting = false
                                deleteFailed = true
                                return@launch
                            }
                            try {
                                graph.comments.delete(creds, trackId, pendingDelete)
                                items = items.filterNot { it.id == pendingDelete.id }
                                if (totalCount > 0) totalCount--
                                deleteCandidate = null
                            } catch (_: Throwable) {
                                deleteFailed = true
                            } finally {
                                deleting = false
                            }
                        }
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    enabled = !deleting,
                    onClick = { deleteCandidate = null },
                )
            },
        )
    }
}

@Composable
private fun SharedEpisodeCommentRepliesDialog(
    trackId: String,
    parent: TrackComment,
    graph: AppGraph,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var replies by remember(parent.id) { mutableStateOf<List<TrackComment>>(emptyList()) }
    var page by remember(parent.id) { mutableIntStateOf(1) }
    var hasMore by remember(parent.id) { mutableStateOf(false) }
    var total by remember(parent.id) { mutableIntStateOf(parent.replyCount) }
    var loading by remember(parent.id) { mutableStateOf(true) }
    var loadingMore by remember(parent.id) { mutableStateOf(false) }
    var failed by remember(parent.id) { mutableStateOf(false) }
    var reloadNonce by remember(parent.id) { mutableIntStateOf(0) }

    LaunchedEffect(parent.id, reloadNonce) {
        loading = true
        failed = false
        try {
            val res = graph.comments.load(trackId, 1, null, commentId = parent.id)
            replies = res.items
            page = res.page
            hasMore = res.hasMore
            if (res.total > 0) total = res.total
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            failed = true
        } finally {
            loading = false
        }
    }

    fun loadMoreReplies() {
        if (loadingMore || !hasMore) return
        loadingMore = true
        scope.launch {
            try {
                val res = graph.comments.load(trackId, page + 1, null, commentId = parent.id)
                val seen = replies.mapTo(HashSet()) { it.id }
                replies = replies + res.items.filter { it.id !in seen }
                page = res.page
                hasMore = res.hasMore
            } catch (_: Throwable) {
                failed = true
            } finally {
                loadingMore = false
            }
        }
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (total > 0) {
                    stringResource(Res.string.comment_all_replies_count, total)
                } else {
                    stringResource(Res.string.comment_detail_title)
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Original parent comment card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = rememberSharedSettingsPalette().cardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = parent.author,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(Res.string.comment_op_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(text = parent.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                when {
                    loading -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                    failed && replies.isEmpty() -> Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(Res.string.comment_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            neutral = true,
                            onClick = { reloadNonce++ },
                        )
                    }
                    replies.isEmpty() -> Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(Res.string.comment_replies_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {
                        val repliesState = rememberLazyListState()
                        LazyColumn(
                            state = repliesState,
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).xmVerticalScrollbar(repliesState, endPadding = 1.dp),
                            contentPadding = PaddingValues(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                        items(replies, key = { it.id }) { reply ->
                            val date = reply.createdAtText.ifBlank {
                                reply.createdAtMillis?.let(::formatSharedDate).orEmpty()
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = reply.author,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (date.isNotBlank()) {
                                        Text(
                                            text = date,
                                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(text = reply.content, style = MaterialTheme.typography.bodySmall)
                                SharedMediaHairlineDivider()
                            }
                        }
                        if (hasMore) {
                            item(key = "replies-more") {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    if (loadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        SharedSettingsPillButton(
                                            label = stringResource(Res.string.action_load_more),
                                            neutral = true,
                                            onClick = ::loadMoreReplies,
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}

/** 1:1 Music plugin comments panel (shown only when `musicLyrics.supportsComments(song.platform)` is true). */
@Suppress("DEPRECATION")
@Composable
fun SharedMusicCommentsPanel(
    song: MusicItem,
    graph: AppGraph,
    onShowMessage: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val copiedLabel = stringResource(Res.string.comment_copied)

    var comments by remember(song.key) { mutableStateOf<List<MusicComment>>(emptyList()) }
    var page by remember(song.key) { mutableIntStateOf(1) }
    var isEnd by remember(song.key) { mutableStateOf(true) }
    var loading by remember(song.key) { mutableStateOf(true) }
    var loadingMore by remember(song.key) { mutableStateOf(false) }
    var loadMoreFailed by remember(song.key) { mutableStateOf(false) }
    var failed by remember(song.key) { mutableStateOf(false) }
    var retryNonce by remember(song.key) { mutableIntStateOf(0) }
    var expandedReplies by remember(song.key) { mutableStateOf<Set<String>>(emptySet()) }
    val listState = rememberLazyListState()

    LaunchedEffect(song.key, retryNonce) {
        loading = true
        failed = false
        loadMoreFailed = false
        try {
            val res = graph.musicLyrics.comments(song, 1)
            comments = res.items
            page = 1
            isEnd = res.isEnd
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            failed = true
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loadingMore || isEnd) return
        loadingMore = true
        loadMoreFailed = false
        scope.launch {
            try {
                val res = graph.musicLyrics.comments(song, page + 1)
                comments = comments + res.items
                page += 1
                isEnd = res.isEnd
            } catch (_: Throwable) {
                loadMoreFailed = true
            } finally {
                loadingMore = false
            }
        }
    }

    val nearEnd by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(nearEnd, isEnd, loading, loadingMore, loadMoreFailed) {
        if (nearEnd && !isEnd && !loading && !loadingMore && !loadMoreFailed) {
            loadMore()
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.player_page_comments),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            CompanionQuietIconButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.comment_refresh),
                enabled = !loading,
                onClick = { retryNonce++ },
            )
        }
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            failed -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(Res.string.comment_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_retry),
                    neutral = true,
                    onClick = { retryNonce++ },
                )
            }
            comments.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.comment_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(listState, endPadding = 2.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(comments, key = { idx, c -> "${c.id ?: idx}-${c.nickName}" }) { idx, c ->
                    val rowKey = "${c.id ?: idx}-${c.nickName}"
                    var menuOpen by remember { mutableStateOf(false) }
                    val meta = listOf(
                        c.createAt?.let(::formatSharedDate).orEmpty(),
                        c.location.orEmpty(),
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                    Box {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSecondaryClick { menuOpen = true },
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SharedArtworkImage(
                                    url = c.avatar,
                                    shape = CircleShape,
                                    fallbackIcon = SharedIcons.Outlined.Person,
                                    fallbackIconSize = 14.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = c.nickName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                c.like?.takeIf { it > 0L }?.let { likes ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            SharedIcons.Outlined.ThumbUpOutlined,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = formatSharedCount(likes),
                                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = c.comment,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 34.dp),
                            )
                            if (c.replies.isNotEmpty()) {
                                val isExpanded = rowKey in expandedReplies
                                val shownReplies = if (isExpanded) c.replies else c.replies.take(3)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth().padding(start = 34.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        val colon = stringResource(Res.string.comment_reply_inline_colon)
                                        shownReplies.forEach { r ->
                                            Text(
                                                text = r.nickName + colon + r.comment,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (c.replies.size > 3 && !isExpanded) {
                                            Text(
                                                text = pluralStringResource(Res.plurals.comment_replies, c.replies.size, c.replies.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.sharedQuietClickable {
                                                    expandedReplies = expandedReplies + rowKey
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            SharedMediaHairlineDivider(startIndent = 34.dp)
                        }
                        SharedMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            SharedMenuItem(
                                text = stringResource(Res.string.music_comment_copy),
                                icon = SharedIcons.Outlined.ContentPaste,
                                onClick = {
                                    menuOpen = false
                                    clipboard.setText(AnnotatedString(c.comment))
                                    onShowMessage?.invoke(copiedLabel)
                                },
                            )
                        }
                    }
                }
                if (!isEnd) {
                    item(key = "music-comments-more") {
                        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            when {
                                loadingMore -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                loadMoreFailed -> SharedSettingsPillButton(
                                    label = stringResource(Res.string.action_retry),
                                    neutral = true,
                                    onClick = ::loadMore,
                                )
                                else -> SharedSettingsPillButton(
                                    label = stringResource(Res.string.action_load_more),
                                    neutral = true,
                                    onClick = ::loadMore,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 1:1 Add song(s) to playlist dialog (`AddToSheetSheet.kt` parity: duplicate-submit guard, auto-focus, plural counts). */
@Composable
fun SharedAddToSheetDialog(
    songs: List<MusicItem>,
    graph: AppGraph,
    onDismiss: () -> Unit,
    onShowMessage: ((String) -> Unit)? = null,
    onCompleted: (String) -> Unit = {},
) {
    val liked by graph.musicLibrary.liked.collectAsState()
    val sheets by graph.musicLibrary.sheets.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var submitted by remember { mutableStateOf(false) }
    val likesName = stringResource(Res.string.music_favorites)
    val alreadyAddedText = stringResource(Res.string.music_sheet_already_added)

    SharedBackHandler(enabled = creating) { creating = false }

    fun addToTarget(sheetId: String, sheetName: String) {
        if (submitted) return
        submitted = true
        val added = graph.musicLibrary.addSongs(sheetId, songs)
        if (added == 0) {
            onShowMessage?.invoke(alreadyAddedText)
        } else {
            onCompleted(sheetName)
        }
        onDismiss()
    }

    fun submitCreate() {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || submitted) return
        submitted = true
        val id = graph.musicLibrary.createSheet(trimmed)
        graph.musicLibrary.addSongs(id, songs)
        creating = false
        onCompleted(trimmed)
        onDismiss()
    }

    if (creating) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
        }
        XmAlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(Res.string.library_sheet_new)) },
            text = {
                SharedXmTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = stringResource(Res.string.library_sheet_name),
                    imeAction = ImeAction.Done,
                    onImeAction = ::submitCreate,
                    focusRequester = focusRequester,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.library_sheet_create),
                    primary = true,
                    enabled = newName.isNotBlank() && !submitted,
                    onClick = ::submitCreate,
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { creating = false },
                )
            },
        )
        return
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.music_add_to_sheet)) },
        text = {
            val addSheetListState = rememberLazyListState()
            LazyColumn(
                state = addSheetListState,
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).xmVerticalScrollbar(addSheetListState, endPadding = 1.dp),
                contentPadding = PaddingValues(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item(key = "new-sheet") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .sharedPressable(
                                hoverShape = RoundedCornerShape(12.dp),
                                onClick = { newName = ""; creating = true },
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedSettingsToneBadge(icon = SharedIcons.Outlined.Add, tone = SharedSettingsTone.Music)
                        Text(
                            text = stringResource(Res.string.library_sheet_new),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                item(key = MusicLibrary.LikesId) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .sharedPressable(
                                hoverShape = RoundedCornerShape(12.dp),
                                onClick = { addToTarget(MusicLibrary.LikesId, likesName) },
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedArtworkImage(
                            url = liked.firstOrNull()?.artwork,
                            shape = RoundedCornerShape(10.dp),
                            fallbackIcon = SharedIcons.Outlined.FavoriteBorder,
                            modifier = Modifier.size(36.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(likesName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = pluralStringResource(Res.plurals.music_song_count, liked.size, liked.size),
                                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(sheets, key = { it.id }) { sheet ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .sharedPressable(
                                hoverShape = RoundedCornerShape(12.dp),
                                onClick = { addToTarget(sheet.id, sheet.name) },
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedArtworkImage(
                            url = sheet.coverUrl,
                            shape = RoundedCornerShape(10.dp),
                            fallbackIcon = SharedIcons.Outlined.QueueMusic,
                            modifier = Modifier.size(36.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = sheet.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pluralStringResource(Res.plurals.music_song_count, sheet.songs.size, sheet.songs.size),
                                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}

/** 1:1 Online playback quality selector dialog using M3E spliced rows; tapping the active quality is a clean no-op. */
@Composable
fun SharedSongQualityDialog(
    currentQualityKey: String?,
    onSelect: (MusicQuality) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val active = MusicQuality.fromKey(currentQualityKey)
    val qualities = MusicQuality.entries
    val selectedBg = scheme.primaryContainer.copy(alpha = 0.55f).compositeOver(palette.cardSurface)

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.music_quality)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                qualities.forEachIndexed { index, quality ->
                    val selected = quality == active
                    val shape = sharedSplicedItemShape(index, qualities.size)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (selected) selectedBg else palette.cardSurface)
                            .sharedQuietClickable(role = Role.RadioButton) {
                                if (!selected) onSelect(quality)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = sharedMusicQualityLabel(quality),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) scheme.primary else scheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(
                                SharedIcons.Outlined.Check,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}

/** 1:1 Online lyric search & apply dialog (`MusicLyrics.lyricSearchTargets` + scrollable plugin chips + safe keys). */
@Composable
fun SharedLyricSearchDialog(
    song: MusicItem,
    graph: AppGraph,
    onApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val installedPlugins by graph.plugins.plugins.collectAsState()
    val displayNames = remember(installedPlugins) {
        installedPlugins.orEmpty().associate { it.platform to it.displayName }
    }
    val targets = remember(installedPlugins) { graph.musicLyrics.lyricSearchTargets() }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var query by remember(song.key) {
        mutableStateOf(listOf(song.title, song.artist).filter { it.isNotBlank() }.joinToString(" "))
    }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<MusicItem>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    var applyingKey by remember { mutableStateOf<String?>(null) }

    fun runSearch() {
        val target = targets.getOrNull(selectedIdx) ?: return
        val q = query.trim()
        if (q.isEmpty()) return
        searching = true
        failed = false
        scope.launch {
            try {
                val res = graph.musicCatalog.search(target.first, q, 1, target.second)
                results = res.items.filterIsInstance<MusicItem>()
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                failed = true
                results = emptyList()
            } finally {
                searching = false
            }
        }
    }

    LaunchedEffect(selectedIdx, targets.size) {
        if (selectedIdx >= targets.size) selectedIdx = 0
        if (targets.isNotEmpty() && query.isNotBlank()) runSearch()
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.music_lyric_search)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (targets.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(targets, key = { idx, (platform, _) -> "$platform-$idx" }) { idx, (platform, _) ->
                            SharedBrowseChip(
                                label = displayNames[platform] ?: platform,
                                selected = idx == selectedIdx,
                                onClick = { selectedIdx = idx },
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedXmTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(Res.string.music_search_hint),
                        size = SharedFieldSize.Compact,
                        imeAction = ImeAction.Search,
                        onImeAction = ::runSearch,
                        modifier = Modifier.weight(1f),
                    )
                    SharedInlineActionButton(
                        label = stringResource(Res.string.action_confirm),
                        size = SharedFieldSize.Compact,
                        onClick = ::runSearch,
                        enabled = !searching && query.isNotBlank(),
                        primary = true,
                    )
                }
                if (failed) {
                    Text(
                        text = stringResource(Res.string.music_lyric_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                when {
                    searching -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                    results.isEmpty() -> Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(Res.string.music_nothing),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        val lyricSearchListState = rememberLazyListState()
                        LazyColumn(
                            state = lyricSearchListState,
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).xmVerticalScrollbar(lyricSearchListState, endPadding = 1.dp),
                            contentPadding = PaddingValues(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                        itemsIndexed(results, key = { idx, item -> "${item.key}-$idx" }) { _, match ->
                            val isApplying = applyingKey == match.key
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .sharedQuietClickable(
                                        enabled = applyingKey == null,
                                        hoverShape = RoundedCornerShape(10.dp),
                                    ) {
                                        applyingKey = match.key
                                        failed = false
                                        scope.launch {
                                            val ok = runCatching { graph.musicLyrics.choose(song, match) }.getOrDefault(false)
                                            applyingKey = null
                                            if (ok) {
                                                onApplied()
                                                onDismiss()
                                            } else {
                                                failed = true
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = match.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = listOf(match.artist, match.album).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isApplying) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                }
                            }
                            SharedMediaHairlineDivider(startIndent = 10.dp)
                        }
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                neutral = true,
                onClick = onDismiss,
            )
        },
    )
}
