package io.github.marckuku.listentime.shared.speech

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.speech.AlbumGlossary
import io.github.marckuku.listentime.core.speech.EpisodeTranscriptionState
import io.github.marckuku.listentime.core.speech.GlossaryCorrector
import io.github.marckuku.listentime.core.speech.GlossaryEntry
import io.github.marckuku.listentime.core.speech.GlossaryExtractState
import io.github.marckuku.listentime.core.speech.GlossaryPronoun
import io.github.marckuku.listentime.core.speech.ModelDownloadState
import io.github.marckuku.listentime.core.speech.ModelError
import io.github.marckuku.listentime.core.speech.TranscriptCue
import io.github.marckuku.listentime.core.speech.TranscriptCueAlignment
import io.github.marckuku.listentime.core.speech.TranscriptError
import io.github.marckuku.listentime.core.speech.TranscriptRefineState
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_auto_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_auto_title
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_cancel_refine
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refine_again
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refine_done
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refine_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refine_failed_detail
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refine_now
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refine_now_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refining
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_refining_progress
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_view_raw
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_view_refined
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extract_action
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extract_done
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extract_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extract_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extract_text_only
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extract_with_images
import io.github.marckuku.listentime.shared.generated.resources.ai_glossary_extracting
import io.github.marckuku.listentime.shared.generated.resources.ai_required_msg_unconfigured
import io.github.marckuku.listentime.shared.generated.resources.ai_required_title_unconfigured
import io.github.marckuku.listentime.shared.generated.resources.comment_refresh
import io.github.marckuku.listentime.shared.generated.resources.player_lyric_back_to_current
import io.github.marckuku.listentime.shared.generated.resources.player_page_transcript
import io.github.marckuku.listentime.shared.generated.resources.player_transcript_empty
import io.github.marckuku.listentime.shared.generated.resources.player_transcript_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_action_clear
import io.github.marckuku.listentime.shared.generated.resources.settings_action_download
import io.github.marckuku.listentime.shared.generated.resources.settings_action_retry
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_auto_transcribe
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_auto_transcribe_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_cache
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_cache_empty
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_cache_summary
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossaries
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossaries_empty
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossaries_empty_page
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossaries_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossary_album_fallback
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossary_summary_short
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_glossary_terms_count
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_pack
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_pack_delete
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_pack_downloading
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_pack_not_installed
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_pack_ready
import io.github.marckuku.listentime.shared.generated.resources.settings_speech_section
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_add
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_clear_album
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_clear_confirm
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_empty
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_input_placeholder
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nicknames_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nicknames_placeholder
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nicknames_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_he
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_it
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_none
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_she
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_protagonist_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_protagonist_toggle
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_right
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_wrong
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_remove_term
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_save
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_strict_toggle
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_strict_toggle_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_tap_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_auto_prompt_body
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_auto_prompt_dismiss
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_auto_prompt_enable
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_auto_prompt_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_cancel
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_delete
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_download_action
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_download_failed_checksum
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_download_failed_network
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_download_failed_storage
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_download_failed_unknown
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_downloading
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_empty_result
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_error_audio
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_error_decode
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_error_failed
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_following
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_need_model_body
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_need_model_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_retry
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_running
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_start
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_use_generated
import io.github.marckuku.listentime.shared.generated.resources.transcript_speech_use_official
import io.github.marckuku.listentime.shared.listen.listenErrorRes
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.playback.SharedPlaybackProgress
import io.github.marckuku.listentime.shared.settings.formatStorageSize
import io.github.marckuku.listentime.shared.ui.LocalSharedRenderingPaused
import io.github.marckuku.listentime.shared.ui.SharedAiRequiredDialog
import io.github.marckuku.listentime.shared.ui.SharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.sharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun modelErrorRes(error: ModelError): StringResource = when (error) {
    ModelError.Network -> Res.string.transcript_speech_download_failed_network
    ModelError.Storage -> Res.string.transcript_speech_download_failed_storage
    ModelError.Checksum -> Res.string.transcript_speech_download_failed_checksum
    ModelError.Unknown -> Res.string.transcript_speech_download_failed_unknown
}

private fun transcriptErrorRes(error: TranscriptError): StringResource = when (error) {
    TranscriptError.ModelMissing -> Res.string.transcript_speech_need_model_title
    TranscriptError.AudioUnavailable -> Res.string.transcript_speech_error_audio
    TranscriptError.DecodeFailed -> Res.string.transcript_speech_error_decode
    TranscriptError.RecognitionFailed -> Res.string.transcript_speech_error_failed
}

/**
 * 1:1 Speech-to-text settings group inside `SharedListenSettingsPanel` (matching Android `SpeechSettingsSection`):
 * auto-transcribe, auto-AI-refine, on-demand offline ASR model pack download/progress/delete,
 * album glossaries drill-in, and generated transcript cache cleanup.
 */
@Composable
fun SharedSpeechSettingsSection(
    graph: AppGraph,
    onOpenGlossaries: () -> Unit,
) {
    val speech = graph.speech
    if (!speech.supported) return

    val modelState by speech.modelState.collectAsState()
    val autoTranscribe by speech.autoTranscribe.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()
    val glossaries by speech.glossaries.collectAsState()
    val modifiedCount = remember(glossaries) { glossaries.values.count { it.entries.isNotEmpty() } }

    var cacheBytes by rememberSaveable { mutableLongStateOf(0L) }
    var cacheCount by rememberSaveable { mutableIntStateOf(0) }
    var showClearCache by rememberSaveable { mutableStateOf(false) }
    var aiPromptReason by remember { mutableStateOf<SharedAiRequirementReason?>(null) }

    SharedBackHandler(enabled = showClearCache) { showClearCache = false }
    SharedBackHandler(enabled = aiPromptReason != null) { aiPromptReason = null }

    LaunchedEffect(showClearCache) {
        if (!showClearCache) {
            cacheBytes = speech.cacheUsedBytes()
            cacheCount = speech.cacheCount()
        }
    }

    SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_speech_section)) {
        item { shape ->
            SharedSplicedSettingsRow(
                shape = shape,
                title = stringResource(Res.string.settings_speech_auto_transcribe),
                icon = SharedIcons.Outlined.AutoAwesome,
                tone = SharedSettingsTone.Book,
                supporting = stringResource(Res.string.settings_speech_auto_transcribe_hint),
                checked = autoTranscribe,
                onClick = { speech.setAutoTranscribe(!autoTranscribe) },
                trailing = { SharedXmSwitch(checked = autoTranscribe, onCheckedChange = null) },
            )
        }
        item { shape ->
            val aiReason = sharedAiRequirementReason(aiConfig)
            val autoRefine = aiReason == null && aiConfig.asrRefineAutoEnabled
            SharedSplicedSettingsRow(
                shape = shape,
                title = stringResource(Res.string.ai_asr_auto_title),
                icon = SharedIcons.Outlined.Lyrics,
                tone = SharedSettingsTone.Listen,
                supporting = stringResource(Res.string.ai_asr_auto_hint),
                checked = autoRefine,
                onClick = {
                    if (aiReason != null) {
                        aiPromptReason = aiReason
                    } else {
                        graph.aiSettings.update { it.copy(asrRefineAutoEnabled = !it.asrRefineAutoEnabled) }
                    }
                },
                trailing = { SharedXmSwitch(checked = autoRefine, onCheckedChange = null) },
            )
        }
        item { shape ->
            SharedSpeechPackStatusRow(
                shape = shape,
                modelState = modelState,
                packSizeLabel = formatStorageSize(speech.packSizeBytes),
                onDownload = { speech.startModelDownload() },
                onCancel = { speech.cancelModelDownload() },
                onDelete = { speech.deleteModel() },
            )
        }
        item { shape ->
            SharedSplicedSettingsRow(
                shape = shape,
                title = stringResource(Res.string.settings_speech_glossaries),
                icon = SharedIcons.Outlined.MenuBook,
                tone = SharedSettingsTone.Neutral,
                supporting = stringResource(Res.string.settings_speech_glossaries_hint),
                endValue = if (modifiedCount > 0) {
                    stringResource(Res.string.settings_speech_glossary_summary_short, modifiedCount)
                } else {
                    stringResource(Res.string.settings_speech_cache_empty)
                },
                showChevron = true,
                onClick = onOpenGlossaries,
            )
        }
        item { shape ->
            val cacheSummary = if (cacheCount > 0) {
                stringResource(Res.string.settings_speech_cache_summary, cacheCount, formatStorageSize(cacheBytes))
            } else {
                stringResource(Res.string.settings_speech_cache_empty)
            }
            SharedSplicedSettingsRow(
                shape = shape,
                title = stringResource(Res.string.settings_speech_cache),
                icon = SharedIcons.Outlined.Lyrics,
                tone = SharedSettingsTone.Danger,
                supporting = cacheSummary,
                enabled = cacheCount > 0,
                onClick = if (cacheCount > 0) ({ showClearCache = true }) else null,
                trailing = {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.settings_action_clear),
                        danger = true,
                        enabled = cacheCount > 0,
                        onClick = { showClearCache = true },
                    )
                },
            )
        }
    }

    if (showClearCache) {
        XmAlertDialog(
            onDismissRequest = { showClearCache = false },
            title = { Text(stringResource(Res.string.settings_speech_cache)) },
            text = {
                Text(stringResource(Res.string.settings_speech_cache_summary, cacheCount, formatStorageSize(cacheBytes)))
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showClearCache = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_clear),
                    danger = true,
                    onClick = {
                        speech.clearAllTranscripts()
                        cacheBytes = 0L
                        cacheCount = 0
                        showClearCache = false
                    },
                )
            },
        )
    }

    aiPromptReason?.let { reason ->
        SharedAiRequiredDialog(
            reason = reason,
            featureName = stringResource(Res.string.ai_asr_auto_title),
            onDismiss = { aiPromptReason = null },
        )
    }
}

@Composable
private fun SharedSpeechPackStatusRow(
    shape: Shape,
    modelState: ModelDownloadState,
    packSizeLabel: String,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()

    when (modelState) {
        ModelDownloadState.NotInstalled -> SharedSplicedSettingsRow(
            shape = shape,
            title = stringResource(Res.string.settings_speech_pack),
            icon = SharedIcons.Outlined.Download,
            tone = SharedSettingsTone.Listen,
            supporting = stringResource(Res.string.settings_speech_pack_not_installed, packSizeLabel),
            onClick = onDownload,
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.settings_action_download),
                    onClick = onDownload,
                )
            },
        )
        is ModelDownloadState.Downloading -> {
            val pct = (modelState.progress * 100f).toInt().coerceIn(0, 100)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = palette.cardSurface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedSettingsToneBadge(icon = SharedIcons.Outlined.Downloading, tone = SharedSettingsTone.Listen)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(Res.string.settings_speech_pack),
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    Res.string.transcript_speech_downloading,
                                    formatStorageSize(modelState.downloadedBytes),
                                    formatStorageSize(modelState.totalBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall.sharedTabular(),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_cancel),
                            neutral = true,
                            onClick = onCancel,
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_speech_pack_downloading, pct),
                            style = MaterialTheme.typography.labelSmall.sharedTabular(),
                            color = scheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface),
                        ) {
                            val fraction = modelState.progress.coerceIn(0f, 1f)
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                                        .clip(CircleShape)
                                        .background(scheme.primary),
                                )
                            }
                        }
                    }
                }
            }
        }
        is ModelDownloadState.Ready -> SharedSplicedSettingsRow(
            shape = shape,
            title = stringResource(Res.string.settings_speech_pack),
            icon = SharedIcons.Outlined.DownloadDone,
            tone = SharedSettingsTone.Listen,
            supporting = stringResource(Res.string.settings_speech_pack_ready, formatStorageSize(modelState.sizeBytes)),
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.settings_speech_pack_delete),
                    neutral = true,
                    onClick = onDelete,
                )
            },
        )
        is ModelDownloadState.Failed -> SharedSplicedSettingsRow(
            shape = shape,
            title = stringResource(Res.string.settings_speech_pack),
            icon = SharedIcons.Outlined.Info,
            tone = SharedSettingsTone.Danger,
            supporting = stringResource(modelErrorRes(modelState.error)),
            onClick = onDownload,
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.settings_action_retry),
                    onClick = onDownload,
                )
            },
        )
    }
}

/** Drill-in management panel listing all albums with configured speech glossaries. */
@Composable
fun SharedSpeechGlossariesPanel(
    graph: AppGraph,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val speech = graph.speech
    val glossaries by speech.glossaries.collectAsState()
    val albums = remember(glossaries) {
        glossaries.values
            .filter { it.entries.isNotEmpty() }
            .sortedByDescending { it.updatedAtMs }
    }
    var editingAlbumId by rememberSaveable { mutableStateOf<String?>(null) }

    SharedBackHandler(enabled = editingAlbumId != null) { editingAlbumId = null }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
            Text(
                text = stringResource(Res.string.settings_speech_glossaries),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        if (albums.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Icon(
                    SharedIcons.Outlined.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = stringResource(Res.string.settings_speech_glossaries_empty),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(Res.string.settings_speech_glossaries_empty_page),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val glossaryScroll = rememberScrollState()
            val glossaryBottom = LocalSharedBottomInset.current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .xmVerticalScroll(glossaryScroll, bottomPadding = glossaryBottom, contentEndPadding = 10.dp)
                    .padding(bottom = glossaryBottom),
            ) {
                SharedSplicedSettingsGroup {
                    albums.forEach { glossary ->
                        val title = glossary.albumTitle.ifBlank {
                            stringResource(Res.string.settings_speech_glossary_album_fallback, glossary.albumId)
                        }
                        val preview = glossary.entries.take(4).joinToString(" · ") { it.term }
                        val countLabel = stringResource(Res.string.settings_speech_glossary_terms_count, glossary.entries.size)
                        val summary = if (preview.isNotEmpty()) "$countLabel · $preview" else countLabel
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                title = title,
                                icon = SharedIcons.Outlined.Album,
                                tone = SharedSettingsTone.Neutral,
                                supporting = summary,
                                showChevron = true,
                                onClick = { editingAlbumId = glossary.albumId },
                            )
                        }
                    }
                }
            }
        }
    }

    val selectedAlbum: AlbumGlossary? = editingAlbumId?.let { glossaries[it] }
    if (selectedAlbum != null) {
        val albumTitle = selectedAlbum.albumTitle.ifBlank {
            stringResource(Res.string.settings_speech_glossary_album_fallback, selectedAlbum.albumId)
        }
        XmAlertDialog(
            onDismissRequest = { editingAlbumId = null },
            title = { Text(albumTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                SharedAlbumGlossaryEditor(
                    albumId = selectedAlbum.albumId,
                    albumTitle = albumTitle,
                    albumIntro = null,
                    graph = graph,
                    onDismissHostDialog = { editingAlbumId = null },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    neutral = true,
                    onClick = { editingAlbumId = null },
                )
            },
        )
    }
}

/**
 * Full 1:1 Audiobook Transcript & Live Subtitle Panel (matching Android `PlayerTranscript.kt`):
 * - Displays official manuscript when available (with glossary correction & selectable typography);
 * - Supports on-demand offline Sherpa-ONNX ASR model download + live synced subtitles with click-to-seek,
 *   drag-paused auto-scroll + "Current line" pill, right-click/long-press quick-fix glossary alias,
 *   AI transcript refinement + raw/refined toggle, and album glossary settings dialog.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedLiveTranscriptPanel(
    episode: SharedPlaybackContent.Episode,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    isPlaying: Boolean,
    graph: AppGraph,
    onSeekTo: (Long) -> Unit,
    onRequestTranscribe: (resetExisting: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackId = episode.track.id
    val albumId = episode.album.id
    val albumTitle = episode.album.title.ifBlank { episode.track.albumTitle }
    val speech = graph.speech
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    var attempt by remember(trackId) { mutableIntStateOf(0) }
    var officialLoading by remember(trackId) { mutableStateOf(true) }
    var officialText by remember(trackId) { mutableStateOf<String?>(null) }
    var officialError by remember(trackId) { mutableStateOf<String?>(null) }

    var preferGenerated by rememberSaveable(trackId) { mutableStateOf(false) }
    var preferRefined by rememberSaveable(trackId) { mutableStateOf(true) }
    var showSettingsDialog by remember(trackId) { mutableStateOf(false) }
    var showDownloadPrompt by remember(trackId) { mutableStateOf(false) }
    var showAutoPrompt by remember(trackId) { mutableStateOf(false) }
    var pendingAutoStart by remember(trackId) { mutableStateOf(false) }
    var quickFixCue by remember(trackId) { mutableStateOf<TranscriptCue?>(null) }

    SharedBackHandler(enabled = showSettingsDialog) { showSettingsDialog = false }
    SharedBackHandler(enabled = showDownloadPrompt) { showDownloadPrompt = false }
    SharedBackHandler(enabled = showAutoPrompt) { showAutoPrompt = false }
    SharedBackHandler(enabled = quickFixCue != null) { quickFixCue = null }

    LaunchedEffect(trackId, attempt) {
        officialLoading = true
        officialError = null
        try {
            officialText = graph.transcript.manuscript(trackId)
        } catch (c: CancellationException) {
            throw c
        } catch (e: XmlyException) {
            officialError = e.code
        } catch (_: Throwable) {
            officialError = "network"
        } finally {
            officialLoading = false
        }
    }

    LaunchedEffect(trackId, speech) {
        if (speech.supported) speech.loadCached(trackId)
    }

    val allStates by speech.states.collectAsState()
    val episodeSpeech = allStates[trackId] ?: EpisodeTranscriptionState.Idle
    val refineStates by speech.refiningStates.collectAsState()
    val refineState = refineStates[trackId] ?: TranscriptRefineState.Idle
    val modelState by speech.modelState.collectAsState()
    val allGlossaries by speech.glossaries.collectAsState()
    val glossaryEntries = allGlossaries[albumId]?.entries.orEmpty()
    val aiConfig by graph.aiSettings.config.collectAsState()
    val autoTranscribe by speech.autoTranscribe.collectAsState()
    val aiReason = sharedAiRequirementReason(aiConfig)
    val aiReady = aiReason == null
    var transcriptAiPrompt by remember(trackId) { mutableStateOf<Pair<SharedAiRequirementReason, String>?>(null) }

    fun startManualTranscribe(resetExisting: Boolean = false) {
        preferGenerated = true
        onRequestTranscribe(resetExisting)
        if (speech.shouldPromptAutoTranscribe()) {
            speech.markAutoTranscribePrompted()
            showAutoPrompt = true
        }
    }

    LaunchedEffect(modelState, pendingAutoStart) {
        if (pendingAutoStart && modelState is ModelDownloadState.Ready) {
            pendingAutoStart = false
            startManualTranscribe(resetExisting = false)
        }
    }

    fun triggerTranscribe(resetExisting: Boolean = false) {
        if (!speech.supported) return
        when (modelState) {
            is ModelDownloadState.Ready -> startManualTranscribe(resetExisting)
            is ModelDownloadState.Downloading -> pendingAutoStart = true
            ModelDownloadState.NotInstalled, is ModelDownloadState.Failed -> showDownloadPrompt = true
        }
    }

    val hasOfficial = !officialText.isNullOrBlank()
    val showGenerated = speech.supported && (
        preferGenerated ||
            !hasOfficial ||
            episodeSpeech is EpisodeTranscriptionState.Running
        ) && (
        episodeSpeech !is EpisodeTranscriptionState.Idle || !hasOfficial
        )

    val rawCues = when (val st = episodeSpeech) {
        is EpisodeTranscriptionState.Ready -> st.transcript.cues
        is EpisodeTranscriptionState.Running -> st.cues
        else -> emptyList()
    }
    val refinedCues = when (val st = episodeSpeech) {
        is EpisodeTranscriptionState.Ready -> st.transcript.refinedCues
        is EpisodeTranscriptionState.Running -> st.refinedCues
        else -> emptyList()
    }
    val hasRefined = refinedCues.isNotEmpty()
    val displayedCues = remember(rawCues, refinedCues, preferRefined, glossaryEntries) {
        val merged = if (preferRefined && refinedCues.isNotEmpty()) {
            TranscriptCueAlignment.mergeForDisplay(rawCues, refinedCues)
        } else {
            rawCues
        }
        GlossaryCorrector.applyToCues(merged, glossaryEntries)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact contextual action header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (episodeSpeech is EpisodeTranscriptionState.Running) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = scheme.primary,
                )
                Text(
                    text = stringResource(
                        if (episodeSpeech.waitingForAudio) Res.string.transcript_speech_following else Res.string.transcript_speech_running,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_speech_cancel),
                    neutral = true,
                    onClick = { speech.cancel(trackId) },
                )
            } else if (refineState is TranscriptRefineState.Running) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = scheme.primary,
                )
                Text(
                    text = if (refineState.totalCues > 0) {
                        stringResource(Res.string.ai_asr_refining_progress, refineState.refinedCues, refineState.totalCues)
                    } else {
                        stringResource(Res.string.ai_asr_refining)
                    },
                    style = MaterialTheme.typography.labelLarge.sharedTabular(),
                    color = scheme.primary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.ai_asr_cancel_refine),
                    neutral = true,
                    onClick = { speech.cancelRefine(trackId) },
                )
            } else {
                Text(
                    text = stringResource(
                        if (showGenerated && displayedCues.isNotEmpty()) {
                            Res.string.transcript_speech_use_generated
                        } else {
                            Res.string.player_page_transcript
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (showGenerated && hasRefined) {
                    SharedBrowseChip(
                        label = stringResource(if (preferRefined) Res.string.ai_asr_view_refined else Res.string.ai_asr_view_raw),
                        selected = preferRefined,
                        onClick = { preferRefined = !preferRefined },
                    )
                }
            }

            if (!showGenerated) {
                TranscriptIconAction(
                    icon = SharedIcons.Outlined.Refresh,
                    contentDescription = stringResource(Res.string.comment_refresh),
                    enabled = !officialLoading,
                    onClick = { attempt++ },
                )
            }
            if (speech.supported) {
                TranscriptIconAction(
                    icon = SharedIcons.Outlined.Tune,
                    contentDescription = stringResource(Res.string.player_transcript_settings),
                    onClick = { showSettingsDialog = true },
                )
            }
        }

        // Optional refine result banner
        if (refineState is TranscriptRefineState.Completed || refineState is TranscriptRefineState.Failed) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (refineState is TranscriptRefineState.Failed) scheme.errorContainer else palette.softSurface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = when (refineState) {
                            is TranscriptRefineState.Completed -> stringResource(Res.string.ai_asr_refine_done, refineState.refinedCues)
                            is TranscriptRefineState.Failed -> if (!refineState.message.isNullOrBlank()) {
                                stringResource(Res.string.ai_asr_refine_failed_detail, refineState.message!!)
                            } else {
                                stringResource(Res.string.ai_asr_refine_failed)
                            }
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (refineState is TranscriptRefineState.Failed) scheme.onErrorContainer else scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TranscriptIconAction(
                        icon = SharedIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.action_close),
                        onClick = { speech.dismissRefineNotice(trackId) },
                    )
                }
            }
        }

        when {
            officialLoading && episodeSpeech is EpisodeTranscriptionState.Idle -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                }
            }
            officialError != null && episodeSpeech is EpisodeTranscriptionState.Idle && !preferGenerated -> {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                ) {
                    Text(stringResource(listenErrorRes(officialError)), color = scheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.action_retry),
                            neutral = true,
                            onClick = { attempt++ },
                        )
                        if (speech.supported) {
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.transcript_speech_start),
                                primary = true,
                                onClick = { triggerTranscribe(resetExisting = false) },
                            )
                        }
                    }
                }
            }
            showGenerated -> {
                when {
                    modelState is ModelDownloadState.Downloading && displayedCues.isEmpty() -> {
                        val dl = modelState as ModelDownloadState.Downloading
                        val pct = (dl.progress * 100f).toInt().coerceIn(0, 100)
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                text = stringResource(
                                    Res.string.transcript_speech_downloading,
                                    formatStorageSize(dl.downloadedBytes),
                                    formatStorageSize(dl.totalBytes),
                                ),
                                style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                                color = scheme.onSurface,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.softSurface),
                            ) {
                                if (dl.progress > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(dl.progress.coerceIn(0.02f, 1f))
                                            .clip(CircleShape)
                                            .background(scheme.primary),
                                    )
                                }
                            }
                            Text(
                                text = stringResource(Res.string.settings_speech_pack_downloading, pct),
                                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                color = scheme.onSurfaceVariant,
                            )
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.action_cancel),
                                neutral = true,
                                onClick = {
                                    pendingAutoStart = false
                                    speech.cancelModelDownload()
                                },
                            )
                        }
                    }
                    episodeSpeech is EpisodeTranscriptionState.Failed && displayedCues.isEmpty() -> {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                text = stringResource(transcriptErrorRes(episodeSpeech.error)),
                                color = scheme.onSurfaceVariant,
                            )
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.transcript_speech_retry),
                                primary = true,
                                onClick = { triggerTranscribe(resetExisting = false) },
                            )
                        }
                    }
                    episodeSpeech is EpisodeTranscriptionState.Idle -> {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                text = stringResource(Res.string.player_transcript_empty),
                                color = scheme.onSurfaceVariant,
                            )
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.transcript_speech_start),
                                primary = true,
                                onClick = { triggerTranscribe(resetExisting = false) },
                            )
                        }
                    }
                    displayedCues.isEmpty() && episodeSpeech is EpisodeTranscriptionState.Running -> {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = scheme.primary)
                            Text(
                                text = stringResource(
                                    if (episodeSpeech.waitingForAudio) Res.string.transcript_speech_following else Res.string.transcript_speech_running,
                                ),
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    displayedCues.isEmpty() -> {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                text = stringResource(Res.string.transcript_speech_empty_result),
                                color = scheme.onSurfaceVariant,
                            )
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.transcript_speech_retry),
                                neutral = true,
                                onClick = { triggerTranscribe(resetExisting = true) },
                            )
                        }
                    }
                    else -> {
                        SyncedTranscriptCueList(
                            cues = displayedCues,
                            progressFlow = progressFlow,
                            isPlaying = isPlaying,
                            pauseAutoFollow = quickFixCue != null,
                            onSeekTo = onSeekTo,
                            onQuickFix = { quickFixCue = it },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }
            hasOfficial -> {
                val displayOfficial = remember(officialText, glossaryEntries) {
                    GlossaryCorrector.apply(officialText.orEmpty(), glossaryEntries)
                }
                SelectionContainer(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .xmVerticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val paragraphs = remember(displayOfficial) {
                            displayOfficial.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        }
                        paragraphs.forEach { para ->
                            Text(
                                text = para,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 28.sp),
                                color = scheme.onSurface,
                            )
                        }
                    }
                }
            }
            else -> {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.player_transcript_empty),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showDownloadPrompt) {
        XmAlertDialog(
            onDismissRequest = { showDownloadPrompt = false },
            title = { Text(stringResource(Res.string.transcript_speech_need_model_title)) },
            text = {
                Text(stringResource(Res.string.transcript_speech_need_model_body, formatStorageSize(speech.packSizeBytes)))
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showDownloadPrompt = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_speech_download_action),
                    primary = true,
                    onClick = {
                        showDownloadPrompt = false
                        pendingAutoStart = true
                        preferGenerated = true
                        speech.startModelDownload()
                    },
                )
            },
        )
    }

    if (showAutoPrompt) {
        XmAlertDialog(
            onDismissRequest = { showAutoPrompt = false },
            title = { Text(stringResource(Res.string.transcript_speech_auto_prompt_title)) },
            text = { Text(stringResource(Res.string.transcript_speech_auto_prompt_body)) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_speech_auto_prompt_dismiss),
                    neutral = true,
                    onClick = { showAutoPrompt = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_speech_auto_prompt_enable),
                    primary = true,
                    onClick = {
                        showAutoPrompt = false
                        speech.setAutoTranscribe(true)
                    },
                )
            },
        )
    }

    quickFixCue?.let { cue ->
        var wrongWord by remember(cue) { mutableStateOf("") }
        var rightWord by remember(cue) { mutableStateOf("") }
        XmAlertDialog(
            onDismissRequest = { quickFixCue = null },
            title = { Text(stringResource(Res.string.transcript_glossary_quick_fix_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = cue.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SharedXmTextField(
                        value = wrongWord,
                        onValueChange = { wrongWord = it },
                        placeholder = stringResource(Res.string.transcript_glossary_quick_fix_wrong),
                        size = SharedFieldSize.Compact,
                    )
                    SharedXmTextField(
                        value = rightWord,
                        onValueChange = { rightWord = it },
                        placeholder = stringResource(Res.string.transcript_glossary_quick_fix_right),
                        size = SharedFieldSize.Compact,
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            if (rightWord.isNotBlank()) {
                                speech.addAlias(albumId, albumTitle, wrongWord, rightWord)
                                quickFixCue = null
                            }
                        },
                    )
                    Text(
                        text = stringResource(Res.string.transcript_glossary_quick_fix_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { quickFixCue = null },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_glossary_save),
                    primary = true,
                    enabled = rightWord.isNotBlank(),
                    onClick = {
                        speech.addAlias(albumId, albumTitle, wrongWord, rightWord)
                        quickFixCue = null
                    },
                )
            },
        )
    }

    if (showSettingsDialog) {
        val isTranscribing = episodeSpeech is EpisodeTranscriptionState.Running
        val waitingForAudio = (episodeSpeech as? EpisodeTranscriptionState.Running)?.waitingForAudio == true
        val canRefineNow = !isTranscribing || waitingForAudio
        val isRefining = refineState is TranscriptRefineState.Running
        val autoRefine = aiReady && aiConfig.asrRefineAutoEnabled
        val refineRunning = refineState as? TranscriptRefineState.Running
        val refineFailed = refineState as? TranscriptRefineState.Failed
        val autoRefineFeatureName = stringResource(Res.string.ai_asr_auto_title)
        val refineFeatureName = stringResource(Res.string.ai_asr_refine_now)
        val refineSupporting = when {
            refineRunning != null && refineRunning.refinedCues > 0 && refineRunning.totalCues > 0 -> stringResource(
                Res.string.ai_asr_refining_progress,
                refineRunning.refinedCues,
                refineRunning.totalCues,
            )
            refineRunning != null -> stringResource(Res.string.ai_asr_refining)
            refineFailed != null -> refineFailed.message?.takeIf { it.isNotBlank() }?.let {
                stringResource(Res.string.ai_asr_refine_failed_detail, it)
            } ?: stringResource(Res.string.ai_asr_refine_failed)
            refinedCues.isNotEmpty() -> stringResource(Res.string.ai_asr_refine_done, refinedCues.size)
            else -> stringResource(Res.string.ai_asr_refine_now_hint)
        }

        XmAlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(stringResource(Res.string.player_transcript_settings)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (hasOfficial) {
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.transcript_speech_use_official),
                                stringResource(Res.string.transcript_speech_use_generated),
                            ),
                            selected = if (preferGenerated) 1 else 0,
                            onSelect = { idx ->
                                preferGenerated = idx == 1
                                if (preferGenerated && episodeSpeech is EpisodeTranscriptionState.Idle) {
                                    showSettingsDialog = false
                                    triggerTranscribe(resetExisting = false)
                                }
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isTranscribing) {
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.transcript_speech_cancel),
                                danger = true,
                                onClick = { speech.cancel(trackId) },
                            )
                        } else {
                            SharedSettingsPillButton(
                                label = stringResource(
                                    if (rawCues.isNotEmpty()) Res.string.transcript_speech_retry else Res.string.transcript_speech_start,
                                ),
                                primary = true,
                                onClick = {
                                    showSettingsDialog = false
                                    triggerTranscribe(resetExisting = rawCues.isNotEmpty())
                                },
                            )
                        }
                        if (rawCues.isNotEmpty() && !isTranscribing) {
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.transcript_speech_delete),
                                danger = true,
                                onClick = {
                                    speech.deleteTranscript(trackId)
                                    if (hasOfficial) preferGenerated = false
                                    showSettingsDialog = false
                                },
                            )
                        }
                    }

                    // Auto-transcribe + AI Auto-refine + Manual AI refine (1:1 with Android PlayerTranscriptSettingsSheet)
                    SharedSplicedSettingsGroup {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                title = stringResource(Res.string.settings_speech_auto_transcribe),
                                icon = SharedIcons.Outlined.Sync,
                                tone = SharedSettingsTone.Neutral,
                                supporting = stringResource(Res.string.settings_speech_auto_transcribe_hint),
                                checked = autoTranscribe,
                                onClick = { speech.setAutoTranscribe(!autoTranscribe) },
                                trailing = { SharedXmSwitch(checked = autoTranscribe, onCheckedChange = null) },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                title = stringResource(Res.string.ai_asr_auto_title),
                                icon = SharedIcons.Outlined.AutoAwesome,
                                tone = SharedSettingsTone.Book,
                                supporting = stringResource(Res.string.ai_asr_auto_hint),
                                checked = autoRefine,
                                onClick = {
                                    if (!aiReady) {
                                        transcriptAiPrompt = (aiReason ?: SharedAiRequirementReason.Unconfigured) to autoRefineFeatureName
                                        return@SharedSplicedSettingsRow
                                    }
                                    val nextEnabled = !autoRefine
                                    graph.aiSettings.update { it.copy(asrRefineAutoEnabled = nextEnabled) }
                                    if (nextEnabled && rawCues.isNotEmpty() && !hasRefined && canRefineNow && !isRefining) {
                                        preferGenerated = true
                                        preferRefined = true
                                        speech.refineEpisode(
                                            albumId = albumId,
                                            albumTitle = albumTitle,
                                            trackId = trackId,
                                            episodeTitle = episode.track.title,
                                            albumIntro = episode.album.intro,
                                            resetExisting = false,
                                        )
                                    }
                                },
                                trailing = { SharedXmSwitch(checked = autoRefine, onCheckedChange = null) },
                            )
                        }
                        if (rawCues.isNotEmpty()) {
                            item { shape ->
                                if (isRefining) {
                                    SharedSplicedSettingsRow(
                                        shape = shape,
                                        title = stringResource(Res.string.ai_asr_cancel_refine),
                                        icon = SharedIcons.Outlined.Cancel,
                                        tone = SharedSettingsTone.Danger,
                                        supporting = refineSupporting,
                                        onClick = { speech.cancelRefine(trackId) },
                                    )
                                } else {
                                    SharedSplicedSettingsRow(
                                        shape = shape,
                                        title = stringResource(
                                            if (hasRefined) Res.string.ai_asr_refine_again else Res.string.ai_asr_refine_now,
                                        ),
                                        icon = SharedIcons.Outlined.Lyrics,
                                        tone = SharedSettingsTone.Listen,
                                        supporting = refineSupporting,
                                        enabled = !aiReady || canRefineNow,
                                        onClick = {
                                            if (!aiReady) {
                                                transcriptAiPrompt = (aiReason ?: SharedAiRequirementReason.Unconfigured) to refineFeatureName
                                                return@SharedSplicedSettingsRow
                                            }
                                            preferGenerated = true
                                            preferRefined = true
                                            speech.refineEpisode(
                                                albumId = albumId,
                                                albumTitle = albumTitle,
                                                trackId = trackId,
                                                episodeTitle = episode.track.title,
                                                albumIntro = episode.album.intro,
                                                resetExisting = hasRefined,
                                            )
                                            showSettingsDialog = false
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SharedAlbumGlossaryEditor(
                        albumId = albumId,
                        albumTitle = albumTitle,
                        albumIntro = episode.album.intro,
                        graph = graph,
                        onDismissHostDialog = { showSettingsDialog = false },
                    )
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    neutral = true,
                    onClick = { showSettingsDialog = false },
                )
            },
        )
    }

    transcriptAiPrompt?.let { (reason, featureName) ->
        SharedAiRequiredDialog(
            reason = reason,
            featureName = featureName,
            onDismiss = { transcriptAiPrompt = null },
            onBeforeNavigate = { showSettingsDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SyncedTranscriptCueList(
    cues: List<TranscriptCue>,
    progressFlow: StateFlow<SharedPlaybackProgress>,
    isPlaying: Boolean,
    pauseAutoFollow: Boolean,
    onSeekTo: (Long) -> Unit,
    onQuickFix: (TranscriptCue) -> Unit,
    modifier: Modifier = Modifier,
) {
    val renderingPaused = LocalSharedRenderingPaused.current
    val animated = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var userHoldAutoScroll by remember { mutableStateOf(false) }

    val activeIndexFlow = remember(cues) {
        progressFlow.map { findActiveCueIndex(cues, it.positionMs) }.distinctUntilChanged()
    }
    val activeIndex = if (!renderingPaused) {
        activeIndexFlow.collectAsState(initial = findActiveCueIndex(cues, progressFlow.value.positionMs)).value
    } else {
        findActiveCueIndex(cues, progressFlow.value.positionMs)
    }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            userHoldAutoScroll = true
        } else if (userHoldAutoScroll) {
            delay(3_200L)
            userHoldAutoScroll = false
        }
    }

    LaunchedEffect(activeIndex, userHoldAutoScroll, pauseAutoFollow, renderingPaused, isPlaying) {
        if (!renderingPaused && !userHoldAutoScroll && !pauseAutoFollow && activeIndex >= 0) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            if (animated) {
                listState.animateScrollToItem(target)
            } else {
                listState.scrollToItem(target)
            }
        }
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(listState, topPadding = 16.dp, bottomPadding = 56.dp),
        ) {
            itemsIndexed(cues, key = { idx, cue -> "${cue.startMs}-${cue.endMs}-$idx" }) { idx, cue ->
                val isCurrent = idx == activeIndex
                val distance = if (activeIndex >= 0) abs(idx - activeIndex) else 0
                val lineAlpha = when {
                    isCurrent -> 1f
                    distance == 1 -> 0.78f
                    distance == 2 -> 0.62f
                    else -> 0.48f
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .onSecondaryClick { onQuickFix(cue) }
                        .sharedQuietClickable(
                            hoverShape = RoundedCornerShape(10.dp),
                            onLongClick = { onQuickFix(cue) },
                            onClick = {
                                userHoldAutoScroll = false
                                onSeekTo(cue.startMs)
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val speakers = cue.allSpeakers
                    if (speakers.isNotEmpty()) {
                        Text(
                            text = speakers.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = lineAlpha),
                        )
                    }
                    Text(
                        text = cue.text,
                        style = if (isCurrent) {
                            MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp)
                        } else {
                            MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp, lineHeight = 24.sp)
                        },
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = lineAlpha)
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = userHoldAutoScroll && activeIndex >= 0,
            enter = if (animated) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
            exit = if (animated) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            SharedSettingsPillButton(
                label = stringResource(Res.string.player_lyric_back_to_current),
                primary = true,
                onClick = {
                    userHoldAutoScroll = false
                    scope.launch {
                        val target = (activeIndex - 2).coerceAtLeast(0)
                        if (animated) listState.animateScrollToItem(target) else listState.scrollToItem(target)
                    }
                },
            )
        }
    }
}

private fun findActiveCueIndex(cues: List<TranscriptCue>, positionMs: Long): Int {
    if (cues.isEmpty()) return -1
    var lo = 0
    var hi = cues.lastIndex
    var best = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (cues[mid].startMs <= positionMs) {
            best = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return best
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedAlbumGlossaryEditor(
    albumId: String,
    albumTitle: String,
    albumIntro: String?,
    graph: AppGraph,
    onDismissHostDialog: (() -> Unit)? = null,
) {
    val speech = graph.speech
    val scheme = MaterialTheme.colorScheme
    val aiConfig by graph.aiSettings.config.collectAsState()
    val aiReason = sharedAiRequirementReason(aiConfig)
    val glossaries by speech.glossaries.collectAsState()
    val extractStates by speech.glossaryExtractStates.collectAsState()
    val entries = glossaries[albumId]?.entries.orEmpty()
    val extractState = extractStates[albumId] ?: GlossaryExtractState.Idle

    var input by remember(albumId) { mutableStateOf("") }
    var editingEntry by remember(albumId) { mutableStateOf<GlossaryEntry?>(null) }
    var showExtractMenu by remember(albumId) { mutableStateOf(false) }
    var confirmClear by remember(albumId) { mutableStateOf(false) }
    var aiPromptReason by remember(albumId) { mutableStateOf<SharedAiRequirementReason?>(null) }

    fun submitTerms() {
        val trimmed = input.trim()
        if (trimmed.isNotEmpty()) {
            speech.addTerms(albumId, albumTitle, trimmed)
            input = ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.transcript_glossary_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (albumId.isNotBlank()) {
                Box {
                    SharedSettingsPillButton(
                        label = stringResource(
                            if (extractState is GlossaryExtractState.Running) Res.string.ai_glossary_extracting else Res.string.ai_glossary_extract_action,
                        ),
                        enabled = extractState !is GlossaryExtractState.Running,
                        onClick = {
                            if (aiReason != null) {
                                aiPromptReason = aiReason
                            } else {
                                showExtractMenu = true
                            }
                        },
                    )
                    SharedMenu(expanded = showExtractMenu, onDismissRequest = { showExtractMenu = false }) {
                        SharedMenuItem(
                            text = stringResource(Res.string.ai_glossary_extract_text_only),
                            onClick = {
                                showExtractMenu = false
                                speech.startExtractGlossaryFromAlbum(
                                    albumId = albumId,
                                    albumTitle = albumTitle,
                                    albumIntro = albumIntro,
                                    includeImages = false,
                                    fetchRichIntro = {
                                        runCatching {
                                            graph.album.introduction(albumId, graph.accounts.primaryCredentials())
                                        }.getOrNull()
                                    },
                                )
                            },
                        )
                        SharedMenuItem(
                            text = stringResource(Res.string.ai_glossary_extract_with_images),
                            onClick = {
                                showExtractMenu = false
                                speech.startExtractGlossaryFromAlbum(
                                    albumId = albumId,
                                    albumTitle = albumTitle,
                                    albumIntro = albumIntro,
                                    includeImages = true,
                                    fetchRichIntro = {
                                        runCatching {
                                            graph.album.introduction(albumId, graph.accounts.primaryCredentials())
                                        }.getOrNull()
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        aiPromptReason?.let { reason ->
            SharedAiRequiredDialog(
                reason = reason,
                featureName = stringResource(Res.string.ai_glossary_extract_action),
                onDismiss = { aiPromptReason = null },
                onBeforeNavigate = onDismissHostDialog,
            )
        }

        Text(
            text = stringResource(Res.string.transcript_glossary_hint),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
        )

        if (extractState is GlossaryExtractState.Completed || extractState is GlossaryExtractState.Failed) {
            val statusText = when (extractState) {
                is GlossaryExtractState.Completed -> if (extractState.addedCount > 0) {
                    stringResource(Res.string.ai_glossary_extract_done, extractState.addedCount)
                } else {
                    stringResource(Res.string.ai_glossary_extract_empty)
                }
                is GlossaryExtractState.Failed -> stringResource(
                    Res.string.ai_glossary_extract_failed,
                    extractState.message.orEmpty(),
                )
                else -> ""
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (extractState is GlossaryExtractState.Failed) scheme.error else scheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedXmTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = stringResource(Res.string.transcript_glossary_input_placeholder),
                size = SharedFieldSize.Compact,
                imeAction = ImeAction.Done,
                onImeAction = ::submitTerms,
                modifier = Modifier.weight(1f),
            )
            SharedInlineActionButton(
                label = stringResource(Res.string.transcript_glossary_add),
                enabled = input.isNotBlank(),
                size = SharedFieldSize.Compact,
                onClick = ::submitTerms,
            )
        }

        if (entries.isEmpty()) {
            Text(
                text = stringResource(Res.string.transcript_glossary_empty),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(Res.string.transcript_glossary_tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                entries.forEach { entry ->
                    val badge = buildString {
                        if (entry.protagonist) append("★ ") // ui-text: data
                        append(entry.term)
                        when (entry.pronoun) {
                            GlossaryPronoun.He -> append(" · ").append(stringResource(Res.string.transcript_glossary_pronoun_he)) // ui-text: data
                            GlossaryPronoun.She -> append(" · ").append(stringResource(Res.string.transcript_glossary_pronoun_she)) // ui-text: data
                            GlossaryPronoun.It -> append(" · ").append(stringResource(Res.string.transcript_glossary_pronoun_it)) // ui-text: data
                            GlossaryPronoun.None -> Unit
                        }
                    }
                    SharedBrowseChip(
                        label = badge,
                        selected = entry.protagonist,
                        onClick = { editingEntry = entry },
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_glossary_clear_album),
                    danger = true,
                    onClick = { confirmClear = true },
                )
            }
        }
    }

    editingEntry?.let { entry ->
        var strict by remember(entry) { mutableStateOf(entry.strict) }
        var protagonist by remember(entry) { mutableStateOf(entry.protagonist) }
        var pronoun by remember(entry) { mutableStateOf(entry.pronoun) }
        var nicknamesText by remember(entry) { mutableStateOf(entry.nicknames.joinToString(", ")) }
        XmAlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text(entry.term) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(Res.string.transcript_glossary_protagonist_toggle), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(Res.string.transcript_glossary_protagonist_hint), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                        SharedXmSwitch(checked = protagonist, onCheckedChange = { protagonist = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(Res.string.transcript_glossary_strict_toggle), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(Res.string.transcript_glossary_strict_toggle_hint), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                        SharedXmSwitch(checked = strict, onCheckedChange = { strict = it })
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(Res.string.transcript_glossary_pronoun_title), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(Res.string.transcript_glossary_pronoun_hint), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.transcript_glossary_pronoun_none),
                                stringResource(Res.string.transcript_glossary_pronoun_he),
                                stringResource(Res.string.transcript_glossary_pronoun_she),
                                stringResource(Res.string.transcript_glossary_pronoun_it),
                            ),
                            selected = pronoun.ordinal,
                            onSelect = { idx -> pronoun = GlossaryPronoun.entries.getOrElse(idx) { GlossaryPronoun.None } },
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(Res.string.transcript_glossary_nicknames_title), style = MaterialTheme.typography.bodyMedium)
                        SharedXmTextField(
                            value = nicknamesText,
                            onValueChange = { nicknamesText = it },
                            placeholder = stringResource(Res.string.transcript_glossary_nicknames_placeholder),
                            size = SharedFieldSize.Compact,
                        )
                        Text(stringResource(Res.string.transcript_glossary_nicknames_hint), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                }
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_glossary_remove_term, entry.term),
                    danger = true,
                    onClick = {
                        speech.removeTerm(albumId, entry.term)
                        editingEntry = null
                    },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_glossary_save),
                    primary = true,
                    onClick = {
                        val parsedNicks = nicknamesText.split(',', '，', '、', ';', '；', ' ')
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        speech.updateEntry(
                            albumId = albumId,
                            albumTitle = albumTitle,
                            term = entry.term,
                            strict = strict,
                            pronoun = pronoun,
                            protagonist = protagonist,
                            nicknames = parsedNicks,
                        )
                        editingEntry = null
                    },
                )
            },
        )
    }

    if (confirmClear) {
        XmAlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.transcript_glossary_clear_album)) },
            text = { Text(stringResource(Res.string.transcript_glossary_clear_confirm, entries.size)) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { confirmClear = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_clear),
                    danger = true,
                    onClick = {
                        speech.clearAlbumGlossary(albumId)
                        confirmClear = false
                    },
                )
            },
        )
    }
}

@Composable
private fun TranscriptIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(34.dp)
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
            tint = if (enabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(19.dp),
        )
    }
}
