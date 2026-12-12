package io.github.marckuku.listentime.ui.screens

import android.os.SystemClock
import android.text.format.Formatter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.XmlyTranscript
import io.github.marckuku.listentime.core.speech.EpisodeTranscriptionState
import io.github.marckuku.listentime.core.speech.GlossaryCorrector
import io.github.marckuku.listentime.core.speech.GlossaryEntry
import io.github.marckuku.listentime.core.speech.ModelDownloadState
import io.github.marckuku.listentime.core.speech.TranscriptCue
import io.github.marckuku.listentime.core.speech.TranscriptError
import io.github.marckuku.listentime.core.speech.TranscriptManager
import io.github.marckuku.listentime.ui.components.InlineError
import io.github.marckuku.listentime.ui.components.XmTextField
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

private sealed interface OfficialTranscriptState {
    data object Loading : OfficialTranscriptState
    /** [text] is null when the episode has no official manuscript. */
    data class Ready(val text: String?) : OfficialTranscriptState
    data class Failed(val code: String) : OfficialTranscriptState
}

/**
 * 文稿, the player's second page: shows the official manuscript when present, or lets the listener generate a
 * synced on-device transcript when none exists (and optionally switch to on-device recognition from top-right settings).
 * Applying or editing the album's glossary updates every displayed line immediately without re-running recognition.
 */
@Composable
internal fun TranscriptPanel(
    albumId: String,
    albumTitle: String,
    trackId: String,
    positionMs: Long,
    transcript: XmlyTranscript,
    speech: TranscriptManager?,
    preferGenerated: Boolean,
    fetchOfficial: suspend (trackId: String, forceRefresh: Boolean) -> String? = { id, _ -> transcript.manuscript(id) },
    onOfficialLoaded: (Boolean) -> Unit,
    onRequestTranscribe: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var attempt by remember(trackId) { mutableIntStateOf(0) }
    val officialState by produceState<OfficialTranscriptState>(OfficialTranscriptState.Loading, trackId, attempt) {
        value = try {
            OfficialTranscriptState.Ready(fetchOfficial(trackId, attempt > 0))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: XmlyException) {
            OfficialTranscriptState.Failed(failure.code)
        } catch (_: Exception) {
            OfficialTranscriptState.Failed("unknown")
        }
    }

    LaunchedEffect(officialState) {
        if (officialState is OfficialTranscriptState.Ready) {
            onOfficialLoaded((officialState as OfficialTranscriptState.Ready).text != null)
        }
    }

    LaunchedEffect(trackId, speech) {
        speech?.loadCached(trackId)
    }

    val allStates = speech?.states?.collectAsStateWithLifecycle()?.value.orEmpty()
    val episodeSpeech = allStates[trackId] ?: EpisodeTranscriptionState.Idle
    val modelState = speech?.models?.state?.collectAsStateWithLifecycle()?.value ?: ModelDownloadState.NotInstalled
    val allGlossaries = speech?.glossaries?.glossaries?.collectAsStateWithLifecycle()?.value.orEmpty()
    val glossaryEntries = allGlossaries[albumId]?.entries.orEmpty()

    var showDownloadPrompt by remember { mutableStateOf(false) }
    var pendingAutoStart by remember(trackId) { mutableStateOf(false) }
    var quickFixCue by remember(trackId) { mutableStateOf<TranscriptCue?>(null) }

    // Once the offline speech pack finishes downloading after the listener requested transcription, start automatically.
    LaunchedEffect(modelState, pendingAutoStart) {
        if (pendingAutoStart && modelState is ModelDownloadState.Ready) {
            pendingAutoStart = false
            onRequestTranscribe()
        }
    }

    fun triggerTranscribe() {
        if (speech == null) return
        when (modelState) {
            is ModelDownloadState.Ready -> onRequestTranscribe()
            is ModelDownloadState.Downloading -> pendingAutoStart = true
            ModelDownloadState.NotInstalled, is ModelDownloadState.Failed -> showDownloadPrompt = true
        }
    }

    val officialText = (officialState as? OfficialTranscriptState.Ready)?.text
    val showGenerated = speech != null && (
        preferGenerated ||
            officialText == null ||
            episodeSpeech is EpisodeTranscriptionState.Running
        ) && (
        episodeSpeech !is EpisodeTranscriptionState.Idle ||
            officialText == null
        )

    Box(modifier) {
        when {
            officialState is OfficialTranscriptState.Loading && episodeSpeech is EpisodeTranscriptionState.Idle -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            officialState is OfficialTranscriptState.Failed && episodeSpeech is EpisodeTranscriptionState.Idle && !preferGenerated -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InlineError((officialState as OfficialTranscriptState.Failed).code, onRetry = { attempt += 1 })
                        if (speech != null) {
                            OutlinedButton(onClick = ::triggerTranscribe) {
                                Icon(XmIcons.Outlined.AutoAwesome, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.transcript_speech_start))
                            }
                        }
                    }
                }
            }
            showGenerated -> {
                GeneratedTranscriptContent(
                    trackId = trackId,
                    state = episodeSpeech,
                    modelState = modelState,
                    pendingAutoStart = pendingAutoStart,
                    glossaryEntries = glossaryEntries,
                    positionMs = positionMs,
                    onStart = ::triggerTranscribe,
                    onCancel = { speech.cancel(trackId) },
                    onCancelDownload = {
                        pendingAutoStart = false
                        speech.models.cancelDownload()
                    },
                    onSeek = onSeek,
                    onLongPressCue = { quickFixCue = it },
                )
            }
            officialText != null -> {
                val displayText = remember(officialText, glossaryEntries) {
                    GlossaryCorrector.apply(officialText, glossaryEntries)
                }
                Text(
                    displayText,
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = PlayerPagePadding, end = PlayerPagePadding, top = 8.dp, bottom = 24.dp),
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp),
                )
            }
            else -> {
                Box(Modifier.fillMaxSize().padding(horizontal = PlayerPagePadding), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.player_transcript_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showDownloadPrompt && speech != null) {
        val context = LocalContext.current
        val sizeText = Formatter.formatShortFileSize(context, speech.models.packSizeBytes)
        XmAlertDialog(
            onDismissRequest = { showDownloadPrompt = false },
            title = { Text(stringResource(R.string.transcript_speech_need_model_title)) },
            text = { Text(stringResource(R.string.transcript_speech_need_model_body, sizeText)) },
            dismissButton = {
                TextButton(onClick = { showDownloadPrompt = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(onClick = {
                    showDownloadPrompt = false
                    pendingAutoStart = true
                    speech.models.startDownload()
                }) {
                    Text(stringResource(R.string.transcript_speech_download_action))
                }
            },
        )
    }

    val targetCue = quickFixCue
    if (targetCue != null && speech != null) {
        QuickFixGlossaryDialog(
            cueText = targetCue.text,
            onDismiss = { quickFixCue = null },
            onSave = { wrong, right ->
                speech.glossaries.addAlias(albumId, albumTitle, wrong, right)
                quickFixCue = null
            },
        )
    }
}

@Composable
private fun GeneratedTranscriptContent(
    trackId: String,
    state: EpisodeTranscriptionState,
    modelState: ModelDownloadState,
    pendingAutoStart: Boolean,
    glossaryEntries: List<GlossaryEntry>,
    positionMs: Long,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onCancelDownload: () -> Unit,
    onSeek: (Long) -> Unit,
    onLongPressCue: (TranscriptCue) -> Unit,
) {
    val context = LocalContext.current

    if (pendingAutoStart && modelState is ModelDownloadState.Downloading) {
        Box(Modifier.fillMaxSize().padding(horizontal = PlayerPagePadding), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(
                        R.string.transcript_speech_downloading,
                        Formatter.formatShortFileSize(context, modelState.downloadedBytes),
                        Formatter.formatShortFileSize(context, modelState.totalBytes),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                LinearProgressIndicator(
                    progress = { modelState.progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onCancelDownload) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
        return
    }

    if (pendingAutoStart && modelState is ModelDownloadState.Failed) {
        Box(Modifier.fillMaxSize().padding(horizontal = PlayerPagePadding), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(modelErrorString(modelState.error)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onStart) {
                    Text(stringResource(R.string.transcript_speech_download_action))
                }
            }
        }
        return
    }

    when (state) {
        EpisodeTranscriptionState.Idle -> {
            Box(Modifier.fillMaxSize().padding(horizontal = PlayerPagePadding), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(R.string.player_transcript_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onStart) {
                        Icon(XmIcons.Outlined.AutoAwesome, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.transcript_speech_start))
                    }
                }
            }
        }
        is EpisodeTranscriptionState.Failed -> {
            val message = when (state.error) {
                TranscriptError.ModelMissing -> R.string.transcript_speech_need_model_title
                TranscriptError.AudioUnavailable -> R.string.transcript_speech_error_audio
                TranscriptError.DecodeFailed -> R.string.transcript_speech_error_decode
                TranscriptError.RecognitionFailed -> R.string.transcript_speech_error_failed
            }
            Box(Modifier.fillMaxSize().padding(horizontal = PlayerPagePadding), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = onStart) {
                        Text(stringResource(R.string.transcript_speech_retry))
                    }
                }
            }
        }
        is EpisodeTranscriptionState.Running -> {
            val correctedCues = remember(state.cues, glossaryEntries) {
                GlossaryCorrector.applyToCues(state.cues, glossaryEntries)
            }
            Column(Modifier.fillMaxSize()) {
                TranscriptStatusStrip(
                    running = true,
                    preparing = state.cues.isEmpty(),
                    progress = state.progress,
                    onCancel = onCancel,
                )
                if (state.cues.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    SyncedCueList(
                        trackId = trackId,
                        cues = correctedCues,
                        positionMs = positionMs,
                        onSeek = onSeek,
                        onLongPressCue = onLongPressCue,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
        is EpisodeTranscriptionState.Ready -> {
            val correctedCues = remember(state.transcript.cues, glossaryEntries) {
                GlossaryCorrector.applyToCues(state.transcript.cues, glossaryEntries)
            }
            if (correctedCues.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(horizontal = PlayerPagePadding), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            stringResource(R.string.transcript_speech_empty_result),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onStart) {
                            Text(stringResource(R.string.transcript_speech_retry))
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    TranscriptStatusStrip(
                        running = false,
                        preparing = false,
                        progress = 1f,
                        onCancel = onCancel,
                    )
                    SyncedCueList(
                        trackId = trackId,
                        cues = correctedCues,
                        positionMs = positionMs,
                        onSeek = onSeek,
                        onLongPressCue = onLongPressCue,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Fixed-height status header so finishing transcription never shifts the cues underneath. */
@Composable
private fun TranscriptStatusStrip(
    running: Boolean,
    preparing: Boolean,
    progress: Float,
    onCancel: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerPagePadding),
    ) {
        Row(
            Modifier.fillMaxWidth().height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (running) {
                val pct = (progress * 100f).toInt().coerceIn(0, 99)
                Text(
                    if (preparing) stringResource(R.string.transcript_speech_preparing)
                    else stringResource(R.string.transcript_speech_running, pct),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(
                    onClick = onCancel,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.transcript_speech_cancel))
                }
            } else {
                Text(
                    stringResource(R.string.transcript_speech_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp)) {
            if (running) {
                if (preparing) {
                    LinearProgressIndicator(Modifier.fillMaxSize())
                } else {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0.02f, 0.99f) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private data class KeyedCue(val key: Long, val cue: TranscriptCue)

private const val UserScrollPauseMs = 4_000L
private const val SeekHighlightHoldMs = 700L

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SyncedCueList(
    trackId: String,
    cues: List<TranscriptCue>,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    onLongPressCue: (TranscriptCue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    // Assign stable, unique keys based on startMs (never list index) so prepending earlier segments never scrambles items.
    val keyedCues = remember(cues) {
        var lastKey = Long.MIN_VALUE
        cues.map { cue ->
            val key = if (cue.startMs > lastKey) cue.startMs else lastKey + 1L
            lastKey = key
            KeyedCue(key, cue)
        }
    }

    // Track user drag gestures so auto-scroll never fights the listener's finger.
    var manualBrowseUntilMs by remember(trackId) { mutableLongStateOf(0L) }
    var isDragging by remember(trackId) { mutableStateOf(false) }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isDragging = true
                    manualBrowseUntilMs = SystemClock.elapsedRealtime() + UserScrollPauseMs
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    isDragging = false
                    manualBrowseUntilMs = SystemClock.elapsedRealtime() + UserScrollPauseMs
                }
            }
        }
    }

    // Optimistic seek target prevents a 1-frame highlight jump back to the old position while ExoPlayer completes seek.
    var optimisticSeekMs by remember(trackId) { mutableStateOf<Long?>(null) }
    LaunchedEffect(optimisticSeekMs) {
        if (optimisticSeekMs != null) {
            delay(SeekHighlightHoldMs)
            optimisticSeekMs = null
        }
    }
    LaunchedEffect(positionMs) {
        val target = optimisticSeekMs
        if (target != null && abs(positionMs - target) < 1_500L) {
            optimisticSeekMs = null
        }
    }

    // Keep the visible anchor cue stationary when background backfill prepends earlier cues above the viewport.
    var previousKeys by remember(trackId) { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(keyedCues) {
        val newKeys = keyedCues.map { it.key }
        if (previousKeys.isNotEmpty() && newKeys.size > previousKeys.size) {
            val anchorIdx = listState.firstVisibleItemIndex
            val anchorOffset = listState.firstVisibleItemScrollOffset
            val anchorKey = previousKeys.getOrNull(anchorIdx)
            if (anchorKey != null) {
                val movedTo = newKeys.indexOf(anchorKey)
                if (movedTo >= 0 && movedTo != anchorIdx) {
                    listState.scrollToItem(movedTo, anchorOffset)
                }
            }
        }
        previousKeys = newKeys
    }

    val effectivePositionMs = optimisticSeekMs ?: positionMs
    val activeKey = remember(keyedCues, effectivePositionMs) {
        keyedCues.lastOrNull { effectivePositionMs >= it.cue.startMs }?.key
    }

    // Only auto-follow when the active cue timestamp genuinely changes (not when earlier cues shift indices).
    LaunchedEffect(activeKey) {
        if (activeKey == null) return@LaunchedEffect
        val now = SystemClock.elapsedRealtime()
        if (isDragging || listState.isScrollInProgress || now < manualBrowseUntilMs) return@LaunchedEffect
        val index = keyedCues.indexOfFirst { it.key == activeKey }
        if (index < 0) return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo
        val itemInfo = visible.firstOrNull { it.index == index }
        val viewportHeight = listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset
        val comfortablyVisible = itemInfo != null &&
            itemInfo.offset >= viewportHeight / 6 &&
            itemInfo.offset + itemInfo.size <= viewportHeight * 5 / 6
        if (!comfortablyVisible) {
            listState.animateScrollToItem((index - 2).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(start = PlayerPagePadding, end = PlayerPagePadding, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(keyedCues, key = { it.key }) { item ->
            val isActive = item.key == activeKey
            // Keep identical font weight between active and inactive lines so text wrapping never shifts height.
            Text(
                text = item.cue.text,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                color = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else Color.Transparent,
                    )
                    .combinedClickable(
                        onClick = {
                            optimisticSeekMs = item.cue.startMs
                            manualBrowseUntilMs = SystemClock.elapsedRealtime() + UserScrollPauseMs
                            onSeek(item.cue.startMs)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressCue(item.cue)
                        },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun QuickFixGlossaryDialog(
    cueText: String,
    onDismiss: () -> Unit,
    onSave: (wrongWord: String, correctTerm: String) -> Unit,
) {
    var wrong by remember { mutableStateOf("") }
    var right by remember { mutableStateOf("") }
    val canSave = right.trim().isNotEmpty()
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.transcript_glossary_quick_fix_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    cueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                )
                XmTextField(
                    value = right,
                    onValueChange = { right = it },
                    label = stringResource(R.string.transcript_glossary_quick_fix_right),
                    placeholder = stringResource(R.string.transcript_glossary_input_placeholder),
                    imeAction = ImeAction.Next,
                    modifier = Modifier.fillMaxWidth(),
                )
                XmTextField(
                    value = wrong,
                    onValueChange = { wrong = it },
                    label = stringResource(R.string.transcript_glossary_quick_fix_wrong),
                    imeAction = ImeAction.Done,
                    onImeAction = { if (canSave) onSave(wrong, right) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.transcript_glossary_quick_fix_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(wrong, right) },
                enabled = canSave,
            ) {
                Text(stringResource(R.string.transcript_glossary_save))
            }
        },
    )
}
