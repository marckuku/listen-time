package io.github.marckuku.listentime.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmSheet
import io.github.marckuku.listentime.core.speech.AlbumGlossaryStore
import io.github.marckuku.listentime.core.speech.EpisodeTranscriptionState
import io.github.marckuku.listentime.core.speech.GlossaryEntry
import io.github.marckuku.listentime.core.speech.ModelDownloadState
import io.github.marckuku.listentime.core.speech.ModelError
import io.github.marckuku.listentime.core.speech.TranscriptManager
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.components.SheetHeader
import io.github.marckuku.listentime.ui.components.SheetPresets
import io.github.marckuku.listentime.ui.components.XmTextField
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * Top-right settings sheet for the transcript page: manages the current album's character/term glossary
 * (shared across every episode of the album) as well as on-device transcription actions and offline pack status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerTranscriptSettingsSheet(
    albumId: String,
    albumTitle: String,
    trackId: String,
    hasOfficialTranscript: Boolean,
    preferGenerated: Boolean,
    onPreferGenerated: (Boolean) -> Unit,
    speech: TranscriptManager,
    onTranscribe: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded)
    val glossaries by speech.glossaries.glossaries.collectAsStateWithLifecycle()
    val modelState by speech.models.state.collectAsStateWithLifecycle()
    val states by speech.states.collectAsStateWithLifecycle()
    val episodeState = states[trackId] ?: EpisodeTranscriptionState.Idle
    val entries = glossaries[albumId]?.entries.orEmpty()
    val context = LocalContext.current

    val isRunning = episodeState is EpisodeTranscriptionState.Running
    val hasGenerated = episodeState is EpisodeTranscriptionState.Ready && episodeState.transcript.cues.isNotEmpty()

    XmSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets.safeDrawing },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = XmLayout.PagePadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetHeader(
                title = stringResource(R.string.player_transcript_settings),
                supporting = albumTitle.takeIf { it.isNotBlank() },
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AlbumGlossaryEditor(
                    albumId = albumId,
                    albumTitle = albumTitle,
                    entries = entries,
                    store = speech.glossaries,
                    modifier = Modifier.padding(16.dp),
                )
            }

            if (hasOfficialTranscript && (hasGenerated || isRunning)) {
                SheetPresets(
                    options = listOf(false, true),
                    selected = preferGenerated,
                    label = { generated ->
                        stringResource(
                            if (generated) R.string.transcript_speech_use_generated else R.string.transcript_speech_use_official,
                        )
                    },
                    onSelect = onPreferGenerated,
                )
            }

            SettingsCard {
                if (isRunning) {
                    SettingsRow(
                        title = stringResource(R.string.transcript_speech_cancel),
                        icon = XmIcons.Outlined.Cancel,
                        onClick = { speech.cancel(trackId) },
                    )
                } else {
                    SettingsRow(
                        title = stringResource(
                            if (hasGenerated) R.string.transcript_speech_retry else R.string.transcript_speech_start,
                        ),
                        icon = XmIcons.Outlined.AutoAwesome,
                        onClick = {
                            onPreferGenerated(true)
                            if (modelState is ModelDownloadState.Ready) {
                                onTranscribe()
                                onDismiss()
                            } else if (modelState !is ModelDownloadState.Downloading) {
                                speech.models.startDownload()
                            }
                        },
                    )
                }

                if (hasGenerated && !isRunning) {
                    SettingsDivider()
                    SettingsRow(
                        title = stringResource(R.string.transcript_speech_delete),
                        icon = XmIcons.Outlined.DeleteOutline,
                        onClick = {
                            speech.deleteTranscript(trackId)
                            if (hasOfficialTranscript) onPreferGenerated(false)
                        },
                    )
                }

                SettingsDivider()
                SpeechPackStatusRow(
                    modelState = modelState,
                    packSizeLabel = Formatter.formatShortFileSize(context, speech.models.packSizeBytes),
                    onDownload = { speech.models.startDownload() },
                    onCancel = { speech.models.cancelDownload() },
                    onDelete = { speech.deleteModel() },
                )
            }
        }
    }
}

/**
 * Reusable editor for one album's proper-noun glossary, shared by the player's transcript settings sheet
 * and the global album glossaries screen inside audiobook settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AlbumGlossaryEditor(
    albumId: String,
    albumTitle: String,
    entries: List<GlossaryEntry>,
    store: AlbumGlossaryStore,
    modifier: Modifier = Modifier,
) {
    var input by remember(albumId) { mutableStateOf("") }

    fun submit() {
        if (input.isBlank()) return
        store.addTerms(albumId, albumTitle, input)
        input = ""
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.transcript_glossary_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (entries.isNotEmpty()) {
                TextButton(
                    onClick = { store.clearAlbum(albumId) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(stringResource(R.string.transcript_glossary_clear_album))
                }
            }
        }

        Text(
            stringResource(R.string.transcript_glossary_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XmTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = stringResource(R.string.transcript_glossary_input_placeholder),
                imeAction = ImeAction.Done,
                onImeAction = ::submit,
            )
            Button(
                onClick = ::submit,
                enabled = input.isNotBlank(),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.heightIn(min = 52.dp),
                contentPadding = PaddingValues(horizontal = 18.dp),
            ) {
                Text(stringResource(R.string.transcript_glossary_add))
            }
        }

        if (entries.isEmpty()) {
            Text(
                stringResource(R.string.transcript_glossary_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        } else {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                entries.forEach { entry ->
                    val isTwoChar = entry.term.length == 2
                    val strictActive = entry.strict && isTwoChar
                    val labelText = if (strictActive) {
                        "${entry.term} · ${stringResource(R.string.transcript_glossary_strict_label)}"
                    } else {
                        entry.term
                    }
                    InputChip(
                        selected = strictActive,
                        onClick = {
                            if (isTwoChar) {
                                store.setStrict(albumId, albumTitle, entry.term, !entry.strict)
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = InputChipDefaults.inputChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                        border = null,
                        label = { Text(labelText) },
                        trailingIcon = {
                            IconButton(
                                onClick = { store.removeTerm(albumId, entry.term) },
                                modifier = Modifier.size(18.dp),
                            ) {
                                Icon(
                                    XmIcons.Outlined.Close,
                                    contentDescription = stringResource(R.string.transcript_glossary_remove_term, entry.term),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        },
                    )
                }
            }
            if (entries.any { it.term.length == 2 }) {
                Text(
                    stringResource(R.string.transcript_glossary_strict_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun SpeechPackStatusRow(
    modelState: ModelDownloadState,
    packSizeLabel: String,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        when (modelState) {
            ModelDownloadState.NotInstalled -> SettingsRow(
                title = stringResource(R.string.settings_speech_pack),
                icon = XmIcons.Outlined.Download,
                supporting = stringResource(R.string.settings_speech_pack_not_installed, packSizeLabel),
                onClick = onDownload,
            )
            is ModelDownloadState.Downloading -> {
                val pct = (modelState.progress * 100f).toInt().coerceIn(0, 100)
                SettingsRow(
                    title = stringResource(R.string.settings_speech_pack),
                    icon = XmIcons.Outlined.Downloading,
                    supporting = stringResource(
                        R.string.transcript_speech_downloading,
                        Formatter.formatShortFileSize(context, modelState.downloadedBytes),
                        Formatter.formatShortFileSize(context, modelState.totalBytes),
                    ),
                    trailing = {
                        TextButton(onClick = onCancel) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                    onClick = onCancel,
                )
                LinearProgressIndicator(
                    progress = { modelState.progress },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.settings_speech_pack_downloading, pct),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                )
            }
            is ModelDownloadState.Ready -> SettingsRow(
                title = stringResource(R.string.settings_speech_pack),
                icon = XmIcons.Outlined.DownloadDone,
                supporting = stringResource(
                    R.string.settings_speech_pack_ready,
                    Formatter.formatShortFileSize(context, modelState.sizeBytes),
                ),
                trailing = {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.settings_speech_pack_delete))
                    }
                },
            )
            is ModelDownloadState.Failed -> SettingsRow(
                title = stringResource(R.string.settings_speech_pack),
                icon = XmIcons.Outlined.ErrorOutline,
                supporting = stringResource(modelErrorString(modelState.error)),
                onClick = onDownload,
            )
        }
    }
}

internal fun modelErrorString(error: ModelError): Int = when (error) {
    ModelError.Network -> R.string.transcript_speech_download_failed_network
    ModelError.Storage -> R.string.transcript_speech_download_failed_storage
    ModelError.Checksum -> R.string.transcript_speech_download_failed_checksum
    ModelError.Unknown -> R.string.transcript_speech_download_failed_unknown
}
