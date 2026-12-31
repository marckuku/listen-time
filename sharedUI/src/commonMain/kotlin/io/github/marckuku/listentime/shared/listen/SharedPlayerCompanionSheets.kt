package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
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
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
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
import io.github.marckuku.listentime.shared.generated.resources.comment_delete
import io.github.marckuku.listentime.shared.generated.resources.comment_delete_confirm
import io.github.marckuku.listentime.shared.generated.resources.comment_delete_title
import io.github.marckuku.listentime.shared.generated.resources.comment_empty
import io.github.marckuku.listentime.shared.generated.resources.comment_failed
import io.github.marckuku.listentime.shared.generated.resources.comment_hint
import io.github.marckuku.listentime.shared.generated.resources.comment_like
import io.github.marckuku.listentime.shared.generated.resources.comment_refresh
import io.github.marckuku.listentime.shared.generated.resources.comment_reply_inline_colon
import io.github.marckuku.listentime.shared.generated.resources.comment_sign_in
import io.github.marckuku.listentime.shared.generated.resources.comment_sort_hot
import io.github.marckuku.listentime.shared.generated.resources.comment_sort_newest
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_create
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_name
import io.github.marckuku.listentime.shared.generated.resources.library_sheet_new
import io.github.marckuku.listentime.shared.generated.resources.music_add_to_sheet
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
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.player_done
import io.github.marckuku.listentime.shared.generated.resources.player_page_comments
import io.github.marckuku.listentime.shared.generated.resources.player_page_transcript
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
import io.github.marckuku.listentime.shared.generated.resources.player_volume_mute
import io.github.marckuku.listentime.shared.generated.resources.player_volume_reset
import io.github.marckuku.listentime.shared.generated.resources.player_volume_scope
import io.github.marckuku.listentime.shared.generated.resources.player_volume_value
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedInlineIconActionButton
import io.github.marckuku.listentime.shared.ui.SharedInlineTextField
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Helper mapping [MusicQuality] to localized string resource. */
@Composable
fun sharedMusicQualityLabel(quality: MusicQuality): String = when (quality) {
    MusicQuality.Low -> stringResource(Res.string.music_quality_low)
    MusicQuality.Standard -> stringResource(Res.string.music_quality_standard)
    MusicQuality.High -> stringResource(Res.string.music_quality_high)
    MusicQuality.Super -> stringResource(Res.string.music_quality_super)
}

/** 1:1 Intro/Outro skip editor dialog with visual timeline preview and Ximalaya server suggestion. */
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

    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val tooLong = durationMs > 0L && (intro + outro) * 1_000L >= durationMs

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.player_skip_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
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
                        shape = RoundedCornerShape(14.dp),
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
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (intro > 0) scheme.primary else scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDockTime(durationMs),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatDockTime(outro * 1_000L),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (outro > 0) scheme.primary else scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                suggestedSkip?.takeIf { !it.isOff && it != AlbumSkip(intro, outro) }?.let { found ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.player_skip_suggestion, found.introSeconds, found.outroSeconds),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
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
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.player_skip_suggestion_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { suggestionAttempt++ }) {
                            Text(stringResource(Res.string.action_retry))
                        }
                    }
                }

                SkipStepperRow(
                    label = stringResource(Res.string.player_skip_intro),
                    seconds = intro,
                    onChange = { next ->
                        intro = next
                        onApplySkip(AlbumSkip(next, outro))
                    },
                )
                SkipStepperRow(
                    label = stringResource(Res.string.player_skip_outro),
                    seconds = outro,
                    onChange = { next ->
                        outro = next
                        onApplySkip(AlbumSkip(intro, next))
                    },
                )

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
            Button(onClick = onDismiss) {
                Text(stringResource(Res.string.player_done))
            }
        },
        dismissButton = {
            TextButton(
                enabled = intro != 0 || outro != 0,
                onClick = {
                    intro = 0
                    outro = 0
                    onApplySkip(AlbumSkip())
                },
            ) {
                Text(stringResource(Res.string.player_skip_reset))
            }
        },
    )
}

@Composable
private fun SkipStepperRow(
    label: String,
    seconds: Int,
    onChange: (Int) -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(14.dp),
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
            IconButton(
                onClick = { onChange((seconds - 5).coerceAtLeast(0)) },
                enabled = seconds > 0,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(SharedIcons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(
                text = stringResource(Res.string.player_skip_seconds, seconds),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.width(64.dp),
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = { onChange((seconds + 5).coerceAtMost(MaxSkipSeconds)) },
                enabled = seconds < MaxSkipSeconds,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(SharedIcons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** 1:1 Album / global volume dialog with 5% steps, 25/50/75/100% presets, reset, and mute switch. */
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

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.player_volume), modifier = Modifier.weight(1f))
                if (pct != 100) {
                    TextButton(onClick = { pct = 100; onSetVolume(1f) }) {
                        Text(stringResource(Res.string.player_volume_reset))
                    }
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
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth().alpha(if (muted) 0.45f else 1f),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                enabled = pct > 0,
                                onClick = {
                                    pct = (pct - 5).coerceAtLeast(0)
                                    onSetVolume(pct / 100f)
                                },
                            ) {
                                Icon(SharedIcons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = stringResource(Res.string.player_volume_value, pct),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = if (muted) scheme.onSurfaceVariant else scheme.primary,
                            )
                            OutlinedButton(
                                enabled = pct < 100,
                                onClick = {
                                    pct = (pct + 5).coerceAtMost(100)
                                    onSetVolume(pct / 100f)
                                },
                            ) {
                                Icon(SharedIcons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                        Slider(
                            value = pct.toFloat(),
                            valueRange = 0f..100f,
                            steps = 19,
                            onValueChange = { raw ->
                                val next = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)
                                pct = next
                                onSetVolume(next / 100f)
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().alpha(if (muted) 0.45f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (preset in listOf(25, 50, 75, 100)) {
                        SharedModePill(
                            label = stringResource(Res.string.player_volume_value, preset),
                            selected = pct == preset,
                            onClick = { pct = preset; onSetVolume(preset / 100f) },
                            modifier = Modifier.weight(1f),
                        )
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
                            text = stringResource(Res.string.player_volume_mute),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        SharedXmSwitch(checked = muted, onCheckedChange = onSetMuted)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(Res.string.player_done))
            }
        },
    )
}

/** 1:1 Episode bookmarks panel inside player companion stage. */
@Composable
fun SharedBookmarksPanel(
    episode: SharedPlaybackContent.Episode,
    positionMs: Long,
    graph: AppGraph,
    onJumpToMs: (Long) -> Unit,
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
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    addingPositionMs = positionMs.coerceAtLeast(0L)
                },
                primary = true,
                enabled = !busy,
            )
        }

        if (actionFailed) {
            Text(
                text = stringResource(Res.string.bookmark_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        when {
            loadFailed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.bookmark_error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { reloadNonce++ }) { Text(stringResource(Res.string.action_retry)) }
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
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(rows.orEmpty(), key = { it.id }) { bm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .sharedQuietClickable { onJumpToMs(bm.positionMs) }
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
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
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
                        IconButton(
                            onClick = { editingBookmark = bm; actionFailed = false },
                            enabled = !busy,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                SharedIcons.Outlined.Edit,
                                contentDescription = stringResource(Res.string.bookmark_edit_note),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { deletingBookmark = bm; actionFailed = false },
                            enabled = !busy,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                SharedIcons.Outlined.Delete,
                                contentDescription = stringResource(Res.string.bookmark_delete_action),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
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
                    } catch (_: Throwable) {
                        actionFailed = true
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
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            try {
                                graph.bookmarks.delete(deleteTarget)
                                rows = rows.orEmpty().filterNot { it.id == deleteTarget.id }
                                deletingBookmark = null
                            } catch (_: Throwable) {
                                actionFailed = true
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) {
                    Text(stringResource(Res.string.bookmark_delete_action), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { deletingBookmark = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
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
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = formatDockTime(positionMs),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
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
            Button(enabled = !busy && valid, onClick = { onSave(note) }) {
                Text(stringResource(Res.string.bookmark_save))
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    )
}

/** 1:1 Episode official manuscript / transcript viewer panel. */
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
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.player_page_transcript),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            errorCode != null -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(listenErrorRes(errorCode)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { retryNonce++ }) { Text(stringResource(Res.string.action_retry)) }
            }
            text.isNullOrBlank() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.player_transcript_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val paragraphs = remember(text) {
                    text.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
                }
                paragraphs.forEach { para ->
                    Text(
                        text = para,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** 1:1 Episode comments panel (Hot/Newest sort, pagination, like, post, delete own comment). */
@Composable
fun SharedEpisodeCommentsPanel(
    trackId: String,
    graph: AppGraph,
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var hot by rememberSaveable(trackId) { mutableStateOf(true) }
    var items by remember(trackId, hot) { mutableStateOf<List<TrackComment>>(emptyList()) }
    var page by remember(trackId, hot) { mutableIntStateOf(1) }
    var hasMore by remember(trackId, hot) { mutableStateOf(false) }
    var loading by remember(trackId, hot) { mutableStateOf(true) }
    var loadingMore by remember(trackId, hot) { mutableStateOf(false) }
    var errorCode by remember(trackId, hot) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(trackId, hot) { mutableIntStateOf(0) }
    var draft by remember(trackId) { mutableStateOf("") }
    var submitting by remember(trackId) { mutableStateOf(false) }
    var actionError by remember(trackId) { mutableStateOf(false) }
    var deleteCandidate by remember(trackId) { mutableStateOf<TrackComment?>(null) }

    val accountsState by graph.accounts.state.collectAsState()
    val currentUid = remember(accountsState) {
        (accountsState as? io.github.marckuku.listentime.core.account.AccountsState.Ready)
            ?.accounts?.firstOrNull { it.primary }?.uid
    }

    LaunchedEffect(trackId, hot, reloadNonce) {
        loading = true
        errorCode = null
        try {
            val creds = graph.accounts.primaryCredentials()
            val res = graph.comments.load(trackId, 1, creds, hot = hot)
            items = res.items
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
        scope.launch {
            try {
                val creds = graph.accounts.primaryCredentials()
                val res = graph.comments.load(trackId, page + 1, creds, hot = hot)
                val existingIds = items.mapTo(HashSet()) { it.id }
                items = items + res.items.filter { it.id !in existingIds }
                page = res.page
                hasMore = res.hasMore
            } catch (_: Throwable) {
                actionError = true
            } finally {
                loadingMore = false
            }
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
                reloadNonce++
            } catch (_: Throwable) {
                actionError = true
            } finally {
                submitting = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.player_page_comments),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            SharedSlidingSegments(
                labels = listOf(
                    stringResource(Res.string.comment_sort_hot),
                    stringResource(Res.string.comment_sort_newest),
                ),
                selected = if (hot) 0 else 1,
                onSelect = { idx -> hot = idx == 0 },
                modifier = Modifier.width(148.dp),
            )
            IconButton(onClick = { reloadNonce++ }, modifier = Modifier.size(34.dp)) {
                Icon(
                    SharedIcons.Outlined.Refresh,
                    contentDescription = stringResource(Res.string.comment_refresh),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (actionError) {
            Text(
                text = stringResource(Res.string.comment_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            errorCode != null -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(listenErrorRes(errorCode)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { reloadNonce++ }) { Text(stringResource(Res.string.action_retry)) }
            }
            items.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.comment_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                items(items, key = { it.id }) { comment ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                Text(
                                    text = comment.author,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (comment.createdAtText.isNotBlank() || comment.region.isNotBlank()) {
                                    Text(
                                        text = listOf(comment.createdAtText, comment.region).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val creds = graph.accounts.primaryCredentials() ?: return@launch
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
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        imageVector = if (comment.liked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.FavoriteBorder,
                                        contentDescription = stringResource(Res.string.comment_like),
                                        tint = if (comment.liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                if (comment.likes > 0L) {
                                    Text(
                                        text = comment.likes.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!currentUid.isNullOrBlank() && comment.uid == currentUid) {
                                    IconButton(
                                        onClick = { deleteCandidate = comment },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            SharedIcons.Outlined.Delete,
                                            contentDescription = stringResource(Res.string.comment_delete),
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = comment.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (comment.previewReplies.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth(),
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
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                }
                if (hasMore) {
                    item(key = "load-more") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = ::loadMore, enabled = !loadingMore) {
                                Text(stringResource(if (loadingMore) Res.string.comment_refresh else Res.string.action_retry))
                            }
                        }
                    }
                }
            }
        }

        if (currentUid.isNullOrBlank()) {
            OutlinedButton(onClick = onOpenAccounts, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.comment_sign_in))
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SharedInlineTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = stringResource(Res.string.comment_hint),
                    enabled = !submitting,
                    imeAction = ImeAction.Send,
                    onImeAction = ::postComment,
                    modifier = Modifier.weight(1f),
                )
                SharedInlineIconActionButton(
                    icon = SharedIcons.Filled.Send,
                    contentDescription = null,
                    onClick = ::postComment,
                    enabled = draft.isNotBlank() && !submitting,
                    primary = true,
                )
            }
        }
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        XmAlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(Res.string.comment_delete_title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val creds = graph.accounts.primaryCredentials() ?: return@launch
                            try {
                                graph.comments.delete(creds, trackId, pendingDelete)
                                items = items.filterNot { it.id == pendingDelete.id }
                                deleteCandidate = null
                            } catch (_: Throwable) {
                                actionError = true
                            }
                        }
                    },
                ) {
                    Text(stringResource(Res.string.comment_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

/** 1:1 Music plugin comments panel (shown only when `musicLyrics.supportsComments(song.platform)` is true). */
@Composable
fun SharedMusicCommentsPanel(
    song: MusicItem,
    graph: AppGraph,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var comments by remember(song.key) { mutableStateOf<List<MusicComment>>(emptyList()) }
    var page by remember(song.key) { mutableIntStateOf(1) }
    var isEnd by remember(song.key) { mutableStateOf(true) }
    var loading by remember(song.key) { mutableStateOf(true) }
    var failed by remember(song.key) { mutableStateOf(false) }
    var retryNonce by remember(song.key) { mutableIntStateOf(0) }

    LaunchedEffect(song.key, retryNonce) {
        loading = true
        failed = false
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

    Column(
        modifier = modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(Res.string.player_page_comments),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
            failed -> Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Text(stringResource(Res.string.comment_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { retryNonce++ }) { Text(stringResource(Res.string.action_retry)) }
            }
            comments.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.comment_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(comments, key = { idx, c -> c.id ?: "$idx-${c.nickName}" }) { _, c ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                            Text(
                                text = c.nickName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            c.like?.takeIf { it > 0L }?.let { likes ->
                                Text(
                                    text = likes.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = c.comment,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (c.replies.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    val colon = stringResource(Res.string.comment_reply_inline_colon)
                                    c.replies.take(3).forEach { r ->
                                        Text(
                                            text = r.nickName + colon + r.comment,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                }
                if (!isEnd) {
                    item(key = "music-comments-more") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        runCatching {
                                            val res = graph.musicLyrics.comments(song, page + 1)
                                            comments = comments + res.items
                                            page += 1
                                            isEnd = res.isEnd
                                        }
                                    }
                                },
                            ) {
                                Text(stringResource(Res.string.action_retry))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 1:1 Add song(s) to playlist dialog (`AddToSheetSheet.kt` parity). */
@Composable
fun SharedAddToSheetDialog(
    songs: List<MusicItem>,
    graph: AppGraph,
    onDismiss: () -> Unit,
    onCompleted: (String) -> Unit = {},
) {
    val liked by graph.musicLibrary.liked.collectAsState()
    val sheets by graph.musicLibrary.sheets.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    val likesName = stringResource(Res.string.music_favorites)

    if (creating) {
        XmAlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(Res.string.library_sheet_new)) },
            text = {
                SharedXmTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = stringResource(Res.string.library_sheet_name),
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        val trimmed = newName.trim()
                        if (trimmed.isNotEmpty()) {
                            val id = graph.musicLibrary.createSheet(trimmed)
                            graph.musicLibrary.addSongs(id, songs)
                            creating = false
                            onCompleted(trimmed)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        val trimmed = newName.trim()
                        val id = graph.musicLibrary.createSheet(trimmed)
                        graph.musicLibrary.addSongs(id, songs)
                        creating = false
                        onCompleted(trimmed)
                        onDismiss()
                    },
                ) {
                    Text(stringResource(Res.string.library_sheet_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { creating = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
        return
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.music_add_to_sheet)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item(key = "new-sheet") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .sharedPressable(onClick = { newName = ""; creating = true })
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
                                onClick = {
                                    graph.musicLibrary.addSongs(MusicLibrary.LikesId, songs)
                                    onCompleted(likesName)
                                    onDismiss()
                                },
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
                                text = liked.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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
                                onClick = {
                                    graph.musicLibrary.addSongs(sheet.id, songs)
                                    onCompleted(sheet.name)
                                    onDismiss()
                                },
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
                                text = sheet.songs.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}

/** 1:1 Online playback quality selector dialog for the currently playing song. */
@Composable
fun SharedSongQualityDialog(
    currentQualityKey: String?,
    onSelect: (MusicQuality) -> Unit,
    onDismiss: () -> Unit,
) {
    val active = MusicQuality.fromKey(currentQualityKey)
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.music_quality)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MusicQuality.entries.forEach { quality ->
                    val selected = quality == active
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surface,
                            )
                            .sharedQuietClickable {
                                onSelect(quality)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = sharedMusicQualityLabel(quality),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(
                                SharedIcons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}

/** 1:1 Online lyric search & apply dialog (`MusicLyrics.lyricSearchTargets` + `choose`). */
@Composable
fun SharedLyricSearchDialog(
    song: MusicItem,
    graph: AppGraph,
    onApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val targets = remember { graph.musicLyrics.lyricSearchTargets() }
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

    LaunchedEffect(selectedIdx) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        targets.take(5).forEachIndexed { idx, (platform, _) ->
                            SharedBrowseChip(
                                label = platform,
                                selected = idx == selectedIdx,
                                onClick = { selectedIdx = idx },
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedInlineTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(Res.string.music_search_hint),
                        imeAction = ImeAction.Search,
                        onImeAction = ::runSearch,
                        modifier = Modifier.weight(1f),
                    )
                    SharedInlineActionButton(
                        label = stringResource(Res.string.action_confirm),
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
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(results, key = { it.key }) { match ->
                            val isApplying = applyingKey == match.key
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .sharedQuietClickable(enabled = applyingKey == null) {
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
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_close))
            }
        },
    )
}
