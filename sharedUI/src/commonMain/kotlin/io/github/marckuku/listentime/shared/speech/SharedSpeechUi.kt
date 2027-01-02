package io.github.marckuku.listentime.shared.speech

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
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
import io.github.marckuku.listentime.shared.LocalSharedDetailPaneLayout
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.action_close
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
import io.github.marckuku.listentime.shared.generated.resources.comment_refresh
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete
import io.github.marckuku.listentime.shared.generated.resources.player_lyric_back_to_current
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
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_all_section
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_clear_album
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_clear_confirm
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_empty
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_input_placeholder
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_manage
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_manage_all
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nickname_remove
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nicknames_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nicknames_placeholder
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_nicknames_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_other_section
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_he
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_it
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_none
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_she
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_pronoun_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_protagonist_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_protagonist_section
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_protagonist_toggle
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_hint
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_right
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_title
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_quick_fix_wrong
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_save
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_strict_short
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
import io.github.marckuku.listentime.shared.ui.SharedDialogCircleButton
import io.github.marckuku.listentime.shared.ui.SharedDialogFooter
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedFrostedPill
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsPalette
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
import io.github.marckuku.listentime.shared.ui.sharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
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

private const val SummaryPreviewLimit = 6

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

private fun parseNicknameTokens(raw: String, excludeTerm: String = ""): List<String> = raw
    .split(',', '，', '、', ';', '；', '/', '|', '\n', '\r', ' ', '\t')
    .map { it.trim() }
    .filter { it.isNotEmpty() && it != excludeTerm }
    .distinct()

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
            icon = SharedIcons.Outlined.ErrorOutline,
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

    val detailLayout = LocalSharedDetailPaneLayout.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val startPad = detailLayout.startPadding
        val endPad = detailLayout.endPadding + detailLayout.extraEndPadding(maxWidth)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = startPad, end = endPad, top = detailLayout.topPadding),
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
                modifier = Modifier.weight(1f).fillMaxWidth().padding(start = startPad, end = endPad).padding(24.dp),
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
                    .fillMaxWidth()
                    .xmVerticalScroll(glossaryScroll, bottomPadding = glossaryBottom)
                    .padding(start = startPad, end = endPad.coerceAtLeast(10.dp), bottom = glossaryBottom),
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
    }

    val selectedId = editingAlbumId
    val selectedAlbum: AlbumGlossary? = selectedId?.let { glossaries[it] }
    if (selectedId != null && selectedAlbum != null) {
        val albumTitle = selectedAlbum.albumTitle.ifBlank {
            stringResource(Res.string.settings_speech_glossary_album_fallback, selectedAlbum.albumId)
        }
        var confirmClear by remember(selectedAlbum.albumId) { mutableStateOf(false) }

        SharedFloatingDialog(
            onDismissRequest = { editingAlbumId = null },
            maxWidth = 600.dp,
            maxHeight = 620.dp,
            verticalSpacing = 12.dp,
        ) {
            SharedDialogHeader(
                title = albumTitle,
                supporting = stringResource(Res.string.settings_speech_glossary_terms_count, selectedAlbum.entries.size),
                onDismiss = { editingAlbumId = null },
                actions = {
                    if (selectedAlbum.entries.isNotEmpty()) {
                        SharedDialogCircleButton(
                            icon = SharedIcons.Outlined.Delete,
                            contentDescription = stringResource(Res.string.transcript_glossary_clear_album),
                            onClick = {
                                if (selectedAlbum.entries.size >= 5) {
                                    confirmClear = true
                                } else {
                                    speech.clearAlbumGlossary(selectedAlbum.albumId)
                                }
                            },
                        )
                    }
                },
            )
            SharedAlbumGlossaryEditor(
                albumId = selectedAlbum.albumId,
                albumTitle = selectedAlbum.albumTitle,
                albumIntro = null,
                graph = graph,
                onDismissHostDialog = { editingAlbumId = null },
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (confirmClear) {
            GlossaryClearConfirmDialog(
                count = selectedAlbum.entries.size,
                onDismiss = { confirmClear = false },
                onConfirm = {
                    confirmClear = false
                    speech.clearAlbumGlossary(selectedAlbum.albumId)
                },
            )
        }
    } else if (selectedId != null) {
        LaunchedEffect(selectedId) { editingAlbumId = null }
    }
}

/**
 * Full 1:1 Audiobook Transcript & Live Subtitle Panel (matching Android `PlayerTranscript.kt`):
 * - Floating top-right refined/original view pill (`已精修` / `原始`) + minimal settings/refresh icons;
 * - Floating bottom-center frosted status & notice pills for transcribing, AI refining progress (`精修中 X/Y`),
 *   refine failure with Retry, 4s auto-dismissing refine completion, glossary extraction status, and audio-follow;
 * - Full wide `SharedFloatingDialog` for Transcript Settings & 2-column Album Glossary Manager.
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
    val extractStates by speech.glossaryExtractStates.collectAsState()
    val extractState = extractStates[albumId] ?: GlossaryExtractState.Idle
    val modelState by speech.modelState.collectAsState()
    val allGlossaries by speech.glossaries.collectAsState()
    val glossaryEntries = allGlossaries[albumId]?.entries.orEmpty()

    LaunchedEffect(extractState, albumId, speech) {
        if (extractState is GlossaryExtractState.Completed && speech.supported) {
            delay(4_000L)
            speech.dismissGlossaryExtractNotice(albumId)
        }
    }
    LaunchedEffect(refineState, trackId, speech) {
        if (refineState is TranscriptRefineState.Completed && speech.supported) {
            delay(4_000L)
            speech.dismissRefineNotice(trackId)
        }
    }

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

    fun triggerRefine(resetExisting: Boolean = true) {
        preferGenerated = true
        preferRefined = true
        speech.refineEpisode(
            albumId = albumId,
            albumTitle = albumTitle,
            trackId = trackId,
            episodeTitle = episode.track.title,
            albumIntro = episode.album.intro,
            resetExisting = resetExisting,
        )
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

    val isRunning = episodeSpeech is EpisodeTranscriptionState.Running
    val waitingForAudio = (episodeSpeech as? EpisodeTranscriptionState.Running)?.waitingForAudio == true
    val activelyDecoding = isRunning && !waitingForAudio
    val refineRunning = refineState as? TranscriptRefineState.Running
    val refineCompleted = refineState as? TranscriptRefineState.Completed
    val refineFailed = refineState as? TranscriptRefineState.Failed
    val isRefining = refineRunning != null
    val showCompletedPill = refineCompleted != null && !activelyDecoding && !isRefining
    val cueOverlayHandlesExtract = showGenerated &&
        (episodeSpeech is EpisodeTranscriptionState.Running || episodeSpeech is EpisodeTranscriptionState.Ready)

    Box(modifier = modifier.fillMaxSize()) {
        when {
            officialLoading && episodeSpeech is EpisodeTranscriptionState.Idle -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                }
            }
            officialError != null && episodeSpeech is EpisodeTranscriptionState.Idle && !preferGenerated -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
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
                    pendingAutoStart && modelState is ModelDownloadState.Downloading && displayedCues.isEmpty() -> {
                        val dl = modelState as ModelDownloadState.Downloading
                        val pct = (dl.progress * 100f).toInt().coerceIn(0, 100)
                        Column(
                            modifier = Modifier.fillMaxSize().padding(28.dp),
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
                            modifier = Modifier.fillMaxSize().padding(24.dp),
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
                            modifier = Modifier.fillMaxSize().padding(24.dp),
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
                    !isRunning && displayedCues.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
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
                        Box(Modifier.fillMaxSize()) {
                            if (displayedCues.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                }
                            } else {
                                SyncedTranscriptCueList(
                                    cues = displayedCues,
                                    progressFlow = progressFlow,
                                    isPlaying = isPlaying,
                                    pauseAutoFollow = quickFixCue != null,
                                    onSeekTo = onSeekTo,
                                    onQuickFix = { quickFixCue = it },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            val overlayModifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 14.dp)

                            when {
                                activelyDecoding -> SharedTranscriptStatusOverlay(
                                    running = true,
                                    label = stringResource(Res.string.transcript_speech_running),
                                    muted = false,
                                    showSpinner = true,
                                    onCancel = { speech.cancel(trackId) },
                                    modifier = overlayModifier,
                                )
                                refineRunning != null -> SharedTranscriptStatusOverlay(
                                    running = true,
                                    label = if (refineRunning.refinedCues > 0 && refineRunning.totalCues > 0) {
                                        stringResource(
                                            Res.string.ai_asr_refining_progress,
                                            refineRunning.refinedCues,
                                            refineRunning.totalCues,
                                        )
                                    } else {
                                        stringResource(Res.string.ai_asr_refining)
                                    },
                                    muted = false,
                                    showSpinner = true,
                                    onCancel = { speech.cancelRefine(trackId) },
                                    modifier = overlayModifier,
                                )
                                refineFailed != null -> SharedTranscriptNoticeOverlay(
                                    label = refineFailed.message?.takeIf { it.isNotBlank() }?.let {
                                        stringResource(Res.string.ai_asr_refine_failed_detail, it)
                                    } ?: stringResource(Res.string.ai_asr_refine_failed),
                                    isError = true,
                                    actionLabel = stringResource(Res.string.action_retry),
                                    onAction = { triggerRefine(resetExisting = false) },
                                    onDismiss = { speech.dismissRefineNotice(trackId) },
                                    modifier = overlayModifier,
                                )
                                showCompletedPill -> SharedTranscriptNoticeOverlay(
                                    label = stringResource(
                                        Res.string.ai_asr_refine_done,
                                        refineCompleted.refinedCues.coerceAtLeast(1),
                                    ),
                                    isError = false,
                                    actionLabel = null,
                                    onAction = null,
                                    onDismiss = { speech.dismissRefineNotice(trackId) },
                                    modifier = overlayModifier,
                                )
                                extractState !is GlossaryExtractState.Idle -> SharedGlossaryExtractOverlay(
                                    state = extractState,
                                    onDismiss = { speech.dismissGlossaryExtractNotice(albumId) },
                                    modifier = overlayModifier,
                                )
                                isRunning -> SharedTranscriptStatusOverlay(
                                    running = true,
                                    label = stringResource(Res.string.transcript_speech_following),
                                    muted = true,
                                    showSpinner = false,
                                    onCancel = { speech.cancel(trackId) },
                                    modifier = overlayModifier,
                                )
                            }
                        }
                    }
                }
            }
            hasOfficial -> {
                val displayOfficial = remember(officialText, glossaryEntries) {
                    GlossaryCorrector.apply(officialText.orEmpty(), glossaryEntries)
                }
                SelectionContainer(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .xmVerticalScroll(rememberScrollState(), topPadding = 44.dp, bottomPadding = 64.dp)
                            .padding(start = 20.dp, end = 20.dp, top = 46.dp, bottom = 68.dp),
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
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.player_transcript_empty),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Top-right floating action controls (Refined/Original toggle + Refresh/Settings) matching Android PlayerTranscript
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showGenerated && hasRefined) {
                SharedRefinedViewFloatingToggle(
                    preferRefined = preferRefined,
                    onToggle = { preferRefined = !preferRefined },
                )
            }
            if (!showGenerated) {
                SharedFrostedPill(cornerRadius = 18.dp) {
                    TranscriptIconAction(
                        icon = SharedIcons.Outlined.Refresh,
                        contentDescription = stringResource(Res.string.comment_refresh),
                        enabled = !officialLoading,
                        onClick = { attempt++ },
                    )
                }
            }
            if (speech.supported) {
                SharedFrostedPill(cornerRadius = 18.dp) {
                    TranscriptIconAction(
                        icon = SharedIcons.Outlined.Tune,
                        contentDescription = stringResource(Res.string.player_transcript_settings),
                        onClick = { showSettingsDialog = true },
                    )
                }
            }
        }

        // Surface album glossary extraction status even on official manuscripts
        if (!cueOverlayHandlesExtract && extractState !is GlossaryExtractState.Idle && speech.supported) {
            SharedGlossaryExtractOverlay(
                state = extractState,
                onDismiss = { speech.dismissGlossaryExtractNotice(albumId) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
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
            maxWidth = 440.dp,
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
        SharedTranscriptSettingsModal(
            albumId = albumId,
            albumTitle = albumTitle,
            episodeTitle = episode.track.title,
            albumIntro = episode.album.intro,
            trackId = trackId,
            hasOfficialTranscript = hasOfficial,
            preferGenerated = preferGenerated,
            onPreferGenerated = { preferGenerated = it },
            onPreferRefined = { preferRefined = it },
            graph = graph,
            onTranscribe = { reset -> triggerTranscribe(resetExisting = reset) },
            onDismiss = { showSettingsDialog = false },
        )
    }
}

/** Compact liquid-glass pill at top-right of transcript to switch between Refined and Raw views. */
@Composable
private fun SharedRefinedViewFloatingToggle(
    preferRefined: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (preferRefined) scheme.primary else scheme.onSurfaceVariant
    SharedFrostedPill(
        modifier = modifier
            .clip(CircleShape)
            .sharedQuietClickable(role = Role.Button, onClick = onToggle),
        cornerRadius = 20.dp,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 34.dp)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = SharedIcons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(if (preferRefined) Res.string.ai_asr_view_refined else Res.string.ai_asr_view_raw),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

/** Floating status pill shown while transcribing, refining, or following audio (matches Android `TranscriptStatusOverlay`). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedTranscriptStatusOverlay(
    running: Boolean,
    label: String,
    muted: Boolean,
    showSpinner: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animated = rememberPlatformAnimationsEnabled()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val scheme = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = running,
        enter = fadeIn(if (animated) effects else snap()),
        exit = fadeOut(if (animated) effects else snap()),
        modifier = modifier,
    ) {
        SharedFrostedPill(cornerRadius = 28.dp) {
            Row(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showSpinner) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = if (muted) scheme.onSurfaceVariant else scheme.primary,
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                    color = if (muted) scheme.onSurfaceVariant else scheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .sharedQuietClickable(role = Role.Button, onClick = onCancel)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.transcript_speech_cancel),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                    )
                }
            }
        }
    }
}

/** Floating completion / failure notice pill with optional Retry action and dismiss button (matches Android `TranscriptNoticeOverlay`). */
@Composable
private fun SharedTranscriptNoticeOverlay(
    label: String,
    isError: Boolean,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = if (isError) scheme.error else scheme.primary
    SharedFrostedPill(cornerRadius = 28.dp, modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 38.dp)
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (isError) SharedIcons.Outlined.ErrorOutline else SharedIcons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.sharedTabular(),
                color = if (isError) scheme.error else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (actionLabel != null && onAction != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .sharedQuietClickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                    )
                }
            }
            TranscriptIconAction(
                icon = SharedIcons.Outlined.Close,
                contentDescription = stringResource(Res.string.action_close),
                size = 28.dp,
                iconSize = 15.dp,
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun SharedGlossaryExtractOverlay(
    state: GlossaryExtractState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        GlossaryExtractState.Idle -> Unit
        GlossaryExtractState.Running -> SharedFrostedPill(cornerRadius = 28.dp, modifier = modifier) {
            Row(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(Res.string.ai_glossary_extracting),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        is GlossaryExtractState.Failed -> SharedTranscriptNoticeOverlay(
            label = stringResource(
                Res.string.ai_glossary_extract_failed,
                state.message?.takeIf { it.isNotBlank() } ?: "error",
            ),
            isError = true,
            actionLabel = null,
            onAction = null,
            onDismiss = onDismiss,
            modifier = modifier,
        )
        is GlossaryExtractState.Completed -> SharedTranscriptNoticeOverlay(
            label = if (state.addedCount > 0) {
                stringResource(Res.string.ai_glossary_extract_done, state.addedCount)
            } else {
                stringResource(Res.string.ai_glossary_extract_empty)
            },
            isError = false,
            actionLabel = null,
            onAction = null,
            onDismiss = onDismiss,
            modifier = modifier,
        )
    }
}

/**
 * Wide landscape-native Transcript Settings modal matching Android `PlayerTranscriptSettingsSheet` 1:1:
 * compact main settings with `AlbumGlossarySummaryCard` + Spliced action/AI/pack rows,
 * sliding smoothly in-place into the 2-column `SharedAlbumGlossaryEditor`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedTranscriptSettingsModal(
    albumId: String,
    albumTitle: String,
    episodeTitle: String,
    albumIntro: String?,
    trackId: String,
    hasOfficialTranscript: Boolean,
    preferGenerated: Boolean,
    onPreferGenerated: (Boolean) -> Unit,
    onPreferRefined: (Boolean) -> Unit,
    graph: AppGraph,
    onTranscribe: (resetExisting: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val speech = graph.speech
    val motion = MaterialTheme.motionScheme
    val animated = rememberPlatformAnimationsEnabled()

    var showGlossaryManager by rememberSaveable(albumId) { mutableStateOf(false) }
    var confirmClearGlossary by remember(albumId) { mutableStateOf(false) }

    val glossaries by speech.glossaries.collectAsState()
    val modelState by speech.modelState.collectAsState()
    val autoTranscribe by speech.autoTranscribe.collectAsState()
    val states by speech.states.collectAsState()
    val episodeState = states[trackId] ?: EpisodeTranscriptionState.Idle
    val refineStates by speech.refiningStates.collectAsState()
    val refineState = refineStates[trackId] ?: TranscriptRefineState.Idle
    val extractStates by speech.glossaryExtractStates.collectAsState()
    val extractState = extractStates[albumId] ?: GlossaryExtractState.Idle
    val aiConfig by graph.aiSettings.config.collectAsState()
    val aiReason = sharedAiRequirementReason(aiConfig)
    val aiReady = aiReason == null
    var aiPrompt by remember { mutableStateOf<Pair<SharedAiRequirementReason, String>?>(null) }

    val extractFeatureName = stringResource(Res.string.ai_glossary_extract_action)
    val autoRefineFeatureName = stringResource(Res.string.ai_asr_auto_title)
    val refineFeatureName = stringResource(Res.string.ai_asr_refine_now)
    val entries = glossaries[albumId]?.entries.orEmpty()

    val isRunning = episodeState is EpisodeTranscriptionState.Running
    val waitingForAudio = (episodeState as? EpisodeTranscriptionState.Running)?.waitingForAudio == true
    val canRefineNow = !isRunning || waitingForAudio
    val isRefining = refineState is TranscriptRefineState.Running
    val hasGenerated = when (episodeState) {
        is EpisodeTranscriptionState.Ready -> episodeState.transcript.cues.isNotEmpty()
        is EpisodeTranscriptionState.Running -> episodeState.cues.isNotEmpty()
        else -> false
    }
    val hasRefined = when (episodeState) {
        is EpisodeTranscriptionState.Ready -> episodeState.transcript.refinedCues.isNotEmpty()
        is EpisodeTranscriptionState.Running -> episodeState.refinedCues.isNotEmpty()
        else -> false
    }

    val startExtract: ((Boolean) -> Unit)? = if (albumId.isNotBlank()) ({ includeImages ->
        speech.startExtractGlossaryFromAlbum(
            albumId = albumId,
            albumTitle = albumTitle,
            albumIntro = albumIntro,
            includeImages = includeImages,
            fetchRichIntro = {
                runCatching { graph.album.introduction(albumId, graph.accounts.primaryCredentials()) }.getOrNull()
            },
        )
    }) else null
    val requireAiForExtract: (() -> Unit)? = if (!aiReady && albumId.isNotBlank()) ({
        aiPrompt = (aiReason ?: SharedAiRequirementReason.Unconfigured) to extractFeatureName
    }) else null

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 600.dp,
        maxHeight = 640.dp,
        verticalSpacing = 0.dp,
    ) {
        AnimatedContent(
            targetState = showGlossaryManager,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                if (!animated) {
                    (EnterTransition.None togetherWith ExitTransition.None) using
                        SizeTransform(clip = true) { _, _ -> snap() }
                } else {
                    val forward = targetState
                    val enter = slideInHorizontally(motion.defaultSpatialSpec()) { w ->
                        if (forward) w / 3 else -w / 4
                    } + fadeIn(motion.defaultEffectsSpec())
                    val exit = slideOutHorizontally(motion.defaultSpatialSpec()) { w ->
                        if (forward) -w / 4 else w / 3
                    } + fadeOut(motion.fastEffectsSpec())
                    (enter togetherWith exit) using
                        SizeTransform(clip = true) { _, _ -> motion.defaultSpatialSpec() }
                }
            },
            label = "sharedTranscriptSettingsView",
        ) { inGlossaryManager ->
            if (inGlossaryManager) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SharedDialogHeader(
                        title = stringResource(Res.string.transcript_glossary_title),
                        countBadge = entries.size,
                        supporting = albumTitle.takeIf { it.isNotBlank() },
                        onBack = { showGlossaryManager = false },
                        onDismiss = onDismiss,
                        actions = {
                            if (entries.isNotEmpty()) {
                                SharedDialogCircleButton(
                                    icon = SharedIcons.Outlined.Delete,
                                    contentDescription = stringResource(Res.string.transcript_glossary_clear_album),
                                    onClick = {
                                        if (entries.size >= 5) {
                                            confirmClearGlossary = true
                                        } else {
                                            speech.clearAlbumGlossary(albumId)
                                        }
                                    },
                                )
                            }
                        },
                    )
                    SharedAlbumGlossaryEditor(
                        albumId = albumId,
                        albumTitle = albumTitle,
                        albumIntro = albumIntro,
                        graph = graph,
                        onDismissHostDialog = onDismiss,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SharedDialogHeader(
                        title = stringResource(Res.string.player_transcript_settings),
                        supporting = albumTitle.takeIf { it.isNotBlank() },
                        onDismiss = onDismiss,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AlbumGlossarySummaryCard(
                            entries = entries,
                            extractState = extractState,
                            onStartExtract = startExtract,
                            onRequireAiForExtract = requireAiForExtract,
                            onOpenManager = { showGlossaryManager = true },
                        )

                        if (hasOfficialTranscript && (hasGenerated || isRunning)) {
                            SharedSlidingSegments(
                                labels = listOf(
                                    stringResource(Res.string.transcript_speech_use_official),
                                    stringResource(Res.string.transcript_speech_use_generated),
                                ),
                                selected = if (preferGenerated) 1 else 0,
                                onSelect = { idx -> onPreferGenerated(idx == 1) },
                            )
                        }

                        val rows = mutableListOf<@Composable (Shape) -> Unit>()

                        rows += { shape ->
                            if (isRunning) {
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    title = stringResource(Res.string.transcript_speech_cancel),
                                    icon = SharedIcons.Outlined.Cancel,
                                    tone = SharedSettingsTone.Danger,
                                    onClick = { speech.cancel(trackId) },
                                )
                            } else {
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    title = stringResource(
                                        if (hasGenerated) Res.string.transcript_speech_retry else Res.string.transcript_speech_start,
                                    ),
                                    icon = SharedIcons.Outlined.AutoAwesome,
                                    tone = SharedSettingsTone.Listen,
                                    showChevron = true,
                                    onClick = {
                                        onPreferGenerated(true)
                                        onTranscribe(hasGenerated)
                                        onDismiss()
                                    },
                                )
                            }
                        }

                        if (hasGenerated) {
                            rows += { shape ->
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    title = stringResource(Res.string.transcript_speech_delete),
                                    icon = SharedIcons.Outlined.Delete,
                                    tone = SharedSettingsTone.Danger,
                                    enabled = !isRunning,
                                    onClick = {
                                        speech.deleteTranscript(trackId)
                                        if (hasOfficialTranscript) onPreferGenerated(false)
                                    },
                                )
                            }
                        }

                        rows += { shape ->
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

                        val autoRefine = aiReady && aiConfig.asrRefineAutoEnabled
                        val refineRunning = refineState as? TranscriptRefineState.Running
                        val refineFailed = refineState as? TranscriptRefineState.Failed
                        val refinedCueCount = when (episodeState) {
                            is EpisodeTranscriptionState.Ready -> episodeState.transcript.refinedCues.size
                            is EpisodeTranscriptionState.Running -> episodeState.refinedCues.size
                            else -> 0
                        }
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
                            refinedCueCount > 0 -> stringResource(Res.string.ai_asr_refine_done, refinedCueCount)
                            else -> stringResource(Res.string.ai_asr_refine_now_hint)
                        }

                        rows += { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                title = stringResource(Res.string.ai_asr_auto_title),
                                icon = SharedIcons.Outlined.AutoAwesome,
                                tone = SharedSettingsTone.Book,
                                supporting = stringResource(Res.string.ai_asr_auto_hint),
                                checked = autoRefine,
                                onClick = {
                                    if (!aiReady) {
                                        aiPrompt = (aiReason ?: SharedAiRequirementReason.Unconfigured) to autoRefineFeatureName
                                        return@SharedSplicedSettingsRow
                                    }
                                    val nextEnabled = !autoRefine
                                    graph.aiSettings.update { it.copy(asrRefineAutoEnabled = nextEnabled) }
                                    if (nextEnabled && hasGenerated && !hasRefined && canRefineNow && !isRefining) {
                                        onPreferGenerated(true)
                                        onPreferRefined(true)
                                        speech.refineEpisode(
                                            albumId = albumId,
                                            albumTitle = albumTitle,
                                            trackId = trackId,
                                            episodeTitle = episodeTitle,
                                            albumIntro = albumIntro,
                                            resetExisting = false,
                                        )
                                    }
                                },
                                trailing = { SharedXmSwitch(checked = autoRefine, onCheckedChange = null) },
                            )
                        }

                        if (hasGenerated) {
                            rows += { shape ->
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
                                        icon = SharedIcons.Outlined.Refresh,
                                        tone = SharedSettingsTone.Book,
                                        supporting = refineSupporting,
                                        enabled = !aiReady || canRefineNow,
                                        showChevron = true,
                                        onClick = {
                                            if (!aiReady) {
                                                aiPrompt = (aiReason ?: SharedAiRequirementReason.Unconfigured) to refineFeatureName
                                                return@SharedSplicedSettingsRow
                                            }
                                            onPreferGenerated(true)
                                            onPreferRefined(true)
                                            speech.refineEpisode(
                                                albumId = albumId,
                                                albumTitle = albumTitle,
                                                trackId = trackId,
                                                episodeTitle = episodeTitle,
                                                albumIntro = albumIntro,
                                                resetExisting = true,
                                            )
                                            onDismiss()
                                        },
                                    )
                                }
                            }
                        }

                        rows += { shape ->
                            SharedSpeechPackStatusRow(
                                shape = shape,
                                modelState = modelState,
                                packSizeLabel = formatStorageSize(speech.packSizeBytes),
                                onDownload = { speech.startModelDownload() },
                                onCancel = { speech.cancelModelDownload() },
                                onDelete = { speech.deleteModel() },
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.5.dp),
                        ) {
                            val total = rows.size
                            rows.forEachIndexed { index, rowBlock ->
                                rowBlock(sharedSplicedItemShape(index, total))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClearGlossary) {
        GlossaryClearConfirmDialog(
            count = entries.size,
            onDismiss = { confirmClearGlossary = false },
            onConfirm = {
                confirmClearGlossary = false
                speech.clearAlbumGlossary(albumId)
            },
        )
    }

    aiPrompt?.let { (reason, featureName) ->
        SharedAiRequiredDialog(
            reason = reason,
            featureName = featureName,
            onDismiss = { aiPrompt = null },
            onBeforeNavigate = onDismiss,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumGlossarySummaryCard(
    entries: List<GlossaryEntry>,
    extractState: GlossaryExtractState,
    onStartExtract: ((Boolean) -> Unit)?,
    onRequireAiForExtract: (() -> Unit)?,
    onOpenManager: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = palette.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(role = Role.Button, onClick = onOpenManager)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedSettingsToneBadge(icon = SharedIcons.Outlined.Person, tone = SharedSettingsTone.Listen)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.transcript_glossary_title),
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (entries.isNotEmpty()) {
                            Text(
                                text = entries.size.toString(),
                                style = MaterialTheme.typography.labelSmall.sharedTabular().copy(fontSize = 11.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.softSurface)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    val statusLine = extractStatusText(extractState)
                    when {
                        statusLine != null -> Text(
                            text = statusLine.first,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = if (statusLine.second) scheme.error else scheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        entries.isEmpty() -> Text(
                            text = stringResource(Res.string.transcript_glossary_empty),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onStartExtract != null || onRequireAiForExtract != null) {
                    GlossaryExtractButton(
                        extractState = extractState,
                        onStartExtract = onStartExtract ?: {},
                        onRequireAi = onRequireAiForExtract,
                    )
                } else {
                    Icon(
                        imageVector = SharedIcons.Outlined.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = scheme.onSurfaceVariant,
                    )
                }
            }

            if (entries.isNotEmpty()) {
                val previewEntries = remember(entries) {
                    entries.sortedByDescending { it.protagonist }.take(SummaryPreviewLimit)
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    previewEntries.forEach { entry ->
                        val dotColor = pronounAccentColor(entry.pronoun, palette)
                        Row(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (entry.protagonist) scheme.primaryContainer.copy(alpha = 0.5f)
                                    else palette.softSurface,
                                )
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (entry.protagonist) {
                                Icon(
                                    imageVector = SharedIcons.Filled.Star,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(11.dp),
                                )
                            } else if (dotColor != null) {
                                Box(
                                    Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            }
                            Text(
                                text = entry.term,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = if (entry.protagonist) FontWeight.Medium else FontWeight.Normal,
                                ),
                                color = if (entry.protagonist) scheme.onPrimaryContainer else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(scheme.primaryContainer.copy(alpha = 0.72f))
                            .padding(start = 9.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (entries.size > SummaryPreviewLimit) {
                                stringResource(Res.string.transcript_glossary_manage_all, entries.size)
                            } else {
                                stringResource(Res.string.transcript_glossary_manage)
                            },
                            style = MaterialTheme.typography.labelMedium.sharedTabular().copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = scheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = SharedIcons.Outlined.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = scheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossaryExtractButton(
    extractState: GlossaryExtractState,
    onStartExtract: (includeImages: Boolean) -> Unit,
    onRequireAi: (() -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    if (extractState is GlossaryExtractState.Running) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(scheme.primaryContainer.copy(alpha = 0.7f))
                .heightIn(min = 32.dp)
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(13.dp),
                strokeWidth = 2.dp,
                color = scheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(Res.string.ai_glossary_extracting),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onPrimaryContainer,
                maxLines = 1,
            )
        }
    } else {
        Box {
            SharedSettingsPillButton(
                label = stringResource(Res.string.ai_glossary_extract_action),
                trailingIcon = if (onRequireAi == null) SharedIcons.Filled.ArrowDropDown else null,
                onClick = {
                    if (onRequireAi != null) {
                        onRequireAi()
                    } else {
                        menuExpanded = true
                    }
                },
            )
            SharedMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                SharedMenuItem(
                    text = stringResource(Res.string.ai_glossary_extract_text_only),
                    icon = SharedIcons.Outlined.Description,
                    onClick = {
                        menuExpanded = false
                        onStartExtract(false)
                    },
                )
                SharedMenuItem(
                    text = stringResource(Res.string.ai_glossary_extract_with_images),
                    icon = SharedIcons.Outlined.ViewCarousel,
                    onClick = {
                        menuExpanded = false
                        onStartExtract(true)
                    },
                )
            }
        }
    }
}

@Composable
private fun GlossaryClearConfirmDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.transcript_glossary_clear_album)) },
        text = { Text(stringResource(Res.string.transcript_glossary_clear_confirm, count)) },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.downloads_delete),
                danger = true,
                onClick = onConfirm,
            )
        },
    )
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 48.dp, bottom = 76.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .xmVerticalScrollbar(listState, topPadding = 44.dp, bottomPadding = 64.dp)
                .sharedTranscriptFade(),
        ) {
            itemsIndexed(cues, key = { idx, cue -> "${cue.startMs}-${cue.endMs}-$idx" }) { idx, cue ->
                val cueSpeakers = cue.allSpeakers
                val prevSpeakers = if (idx > 0) cues[idx - 1].allSpeakers else emptyList()
                val displaySpeakers = if (cueSpeakers.size == 1 && prevSpeakers == cueSpeakers) {
                    emptyList()
                } else {
                    cueSpeakers
                }
                val distance = if (activeIndex >= 0) abs(idx - activeIndex) else Int.MAX_VALUE
                SharedTranscriptCueRow(
                    text = cue.text,
                    speakers = displaySpeakers,
                    distance = distance,
                    hasActive = activeIndex >= 0,
                    browsing = userHoldAutoScroll,
                    animated = animated,
                    onClick = {
                        userHoldAutoScroll = false
                        onSeekTo(cue.startMs)
                    },
                    onQuickFix = { onQuickFix(cue) },
                )
            }
        }

        AnimatedVisibility(
            visible = userHoldAutoScroll && activeIndex >= 0,
            enter = if (animated) fadeIn(motion.fastEffectsSpec()) else fadeIn(snap()),
            exit = if (animated) fadeOut(motion.fastEffectsSpec()) else fadeOut(snap()),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 58.dp),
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedTranscriptCueRow(
    text: String,
    speakers: List<String>,
    distance: Int,
    hasActive: Boolean,
    browsing: Boolean,
    animated: Boolean,
    onClick: () -> Unit,
    onQuickFix: () -> Unit,
) {
    val active = hasActive && distance == 0
    val motion = MaterialTheme.motionScheme
    val targetAlpha = when {
        active -> 1f
        browsing -> 0.78f
        !hasActive -> 0.68f
        distance == 1 -> 0.66f
        distance == 2 -> 0.54f
        else -> 0.42f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = if (animated) motion.defaultEffectsSpec() else snap(),
        label = "sharedTranscriptAlpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1.02f else 1f,
        animationSpec = if (animated) motion.defaultSpatialSpec() else snap(),
        label = "sharedTranscriptScale",
    )
    val textColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = if (animated) motion.defaultEffectsSpec() else snap(),
        label = "sharedTranscriptColor",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .onSecondaryClick { onQuickFix() }
            .sharedQuietClickable(
                hoverShape = RoundedCornerShape(10.dp),
                onLongClick = onQuickFix,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (speakers.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.graphicsLayer { this.alpha = alpha },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                speakers.forEach { name ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (active) 0.9f else 0.6f),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp, lineHeight = 27.sp),
            color = textColor,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    this.alpha = alpha
                },
        )
    }
}

private fun Modifier.sharedTranscriptFade(): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.08f to Color.Black,
                    0.92f to Color.Black,
                    1f to Color.Transparent,
                ),
                blendMode = BlendMode.DstIn,
            )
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

/**
 * 1:1 Reusable two-column Album Glossary editor matching Android `AlbumGlossaryEditor`:
 * aligned add bar, section header + AI extract dropdown, pinned protagonist cards at top,
 * and rich per-term options dialog with interactive nickname chips & 2-char strict guard.
 */
@Composable
private fun SharedAlbumGlossaryEditor(
    albumId: String,
    albumTitle: String,
    albumIntro: String?,
    graph: AppGraph,
    onDismissHostDialog: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val speech = graph.speech
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val aiConfig by graph.aiSettings.config.collectAsState()
    val aiReason = sharedAiRequirementReason(aiConfig)
    val glossaries by speech.glossaries.collectAsState()
    val extractStates by speech.glossaryExtractStates.collectAsState()
    val entries = glossaries[albumId]?.entries.orEmpty()
    val extractState = extractStates[albumId] ?: GlossaryExtractState.Idle

    var input by remember(albumId) { mutableStateOf("") }
    var editingEntry by remember(albumId) { mutableStateOf<GlossaryEntry?>(null) }
    var aiPromptReason by remember(albumId) { mutableStateOf<SharedAiRequirementReason?>(null) }

    val protagonists = remember(entries) { entries.filter { it.protagonist } }
    val others = remember(entries) { entries.filterNot { it.protagonist } }
    val protagonistPairs = remember(protagonists) { protagonists.chunked(2) }
    val otherPairs = remember(others) { others.chunked(2) }
    val listState = rememberLazyListState()

    fun submitTerms() {
        val trimmed = input.trim()
        if (trimmed.isNotEmpty()) {
            speech.addTerms(albumId, albumTitle, trimmed)
            input = ""
        }
    }

    val startExtract: ((Boolean) -> Unit)? = if (albumId.isNotBlank()) ({ includeImages ->
        speech.startExtractGlossaryFromAlbum(
            albumId = albumId,
            albumTitle = albumTitle,
            albumIntro = albumIntro,
            includeImages = includeImages,
            fetchRichIntro = {
                runCatching { graph.album.introduction(albumId, graph.accounts.primaryCredentials()) }.getOrNull()
            },
        )
    }) else null
    val requireAi: (() -> Unit)? = if (aiReason != null && albumId.isNotBlank()) ({
        aiPromptReason = aiReason
    }) else null

    val statusLine = extractStatusText(extractState)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                primary = true,
                enabled = input.isNotBlank(),
                size = SharedFieldSize.Compact,
                onClick = ::submitTerms,
            )
        }

        if (startExtract != null || requireAi != null || entries.isNotEmpty() || statusLine != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val primarySectionTitle = when {
                        protagonists.isNotEmpty() -> stringResource(Res.string.transcript_glossary_protagonist_section, protagonists.size)
                        entries.isNotEmpty() -> stringResource(Res.string.transcript_glossary_all_section, entries.size)
                        else -> null
                    }
                    if (primarySectionTitle != null) {
                        Text(
                            text = primarySectionTitle,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (protagonists.isNotEmpty()) scheme.primary else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (statusLine != null) {
                        Text(
                            text = statusLine.first,
                            fontSize = 12.sp,
                            color = if (statusLine.second) scheme.error else scheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (startExtract != null || requireAi != null) {
                    GlossaryExtractButton(
                        extractState = extractState,
                        onStartExtract = startExtract ?: {},
                        onRequireAi = requireAi,
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
                border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Text(
                    text = stringResource(Res.string.transcript_glossary_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .xmVerticalScrollbar(listState),
                contentPadding = PaddingValues(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (protagonistPairs.isNotEmpty()) {
                    items(
                        items = protagonistPairs,
                        key = { pair -> "pro:" + pair.joinToString("\u0000") { it.term } },
                    ) { pair ->
                        GlossaryGridPairRow(
                            pair = pair,
                            cardBg = palette.cardSurface,
                            onSelect = { editingEntry = it },
                        )
                    }
                }
                if (protagonists.isNotEmpty() && others.isNotEmpty()) {
                    item(key = "hdr_others") {
                        Text(
                            text = stringResource(Res.string.transcript_glossary_other_section, others.size),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, top = 6.dp),
                        )
                    }
                }
                if (otherPairs.isNotEmpty()) {
                    items(
                        items = otherPairs,
                        key = { pair -> "oth:" + pair.joinToString("\u0000") { it.term } },
                    ) { pair ->
                        GlossaryGridPairRow(
                            pair = pair,
                            cardBg = palette.cardSurface,
                            onSelect = { editingEntry = it },
                        )
                    }
                }
            }
            Text(
                text = stringResource(Res.string.transcript_glossary_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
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

    editingEntry?.let { entry ->
        SharedGlossaryTermOptionsDialog(
            entry = entry,
            onDismiss = { editingEntry = null },
            onDelete = {
                speech.removeTerm(albumId, entry.term)
                editingEntry = null
            },
            onSave = { strict, pronoun, protagonist, nicknames ->
                speech.updateEntry(
                    albumId = albumId,
                    albumTitle = albumTitle,
                    term = entry.term,
                    strict = strict,
                    pronoun = pronoun,
                    protagonist = protagonist,
                    nicknames = nicknames,
                )
                editingEntry = null
            },
        )
    }
}

@Composable
private fun GlossaryGridPairRow(
    pair: List<GlossaryEntry>,
    cardBg: Color,
    onSelect: (GlossaryEntry) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlossaryTermGridCell(
            entry = pair[0],
            cardBg = cardBg,
            onClick = { onSelect(pair[0]) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        if (pair.size > 1) {
            GlossaryTermGridCell(
                entry = pair[1],
                cardBg = cardBg,
                onClick = { onSelect(pair[1]) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun GlossaryTermGridCell(
    entry: GlossaryEntry,
    cardBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val strictActive = entry.strict && entry.term.length == 2
    val pronounLabel = pronounShortLabel(entry.pronoun)
    val cellBg = if (entry.protagonist) scheme.primaryContainer.copy(alpha = 0.42f) else cardBg
    val cellBorder = BorderStroke(
        width = 0.5.dp,
        color = if (entry.protagonist) scheme.primary.copy(alpha = 0.30f) else scheme.outlineVariant.copy(alpha = 0.45f),
    )

    Surface(
        modifier = modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(12.dp),
        color = cellBg,
        border = cellBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .sharedQuietClickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (entry.protagonist) {
                    Icon(
                        imageVector = SharedIcons.Filled.Star,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = entry.term,
                    fontSize = 14.sp,
                    fontWeight = if (entry.protagonist) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (entry.protagonist) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (pronounLabel != null) {
                    val (bg, fg) = pronounBadgeColors(entry.pronoun, palette)
                    Text(
                        text = pronounLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                if (strictActive) {
                    Text(
                        text = stringResource(Res.string.transcript_glossary_strict_short),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = palette.amberFg,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.amberBg)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            if (entry.nicknames.isNotEmpty()) {
                Text(
                    text = entry.nicknames.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = if (entry.protagonist) scheme.onPrimaryContainer.copy(alpha = 0.72f) else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedGlossaryTermOptionsDialog(
    entry: GlossaryEntry,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (strict: Boolean, pronoun: GlossaryPronoun, protagonist: Boolean, nicknames: List<String>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    var protagonist by remember(entry) { mutableStateOf(entry.protagonist) }
    var pronoun by remember(entry) { mutableStateOf(entry.pronoun) }
    var strict by remember(entry) { mutableStateOf(entry.strict) }
    var nicknames by remember(entry) { mutableStateOf(entry.nicknames) }
    var nicknameInput by remember(entry) { mutableStateOf("") }
    val isTwoChar = entry.term.length == 2

    fun appendPendingNicknames(current: List<String>, raw: String): List<String> {
        val parsed = parseNicknameTokens(raw, excludeTerm = entry.term)
        return if (parsed.isEmpty()) current else (current + parsed).distinct()
    }

    fun addNicknamesFromInput() {
        if (nicknameInput.isBlank()) return
        nicknames = appendPendingNicknames(nicknames, nicknameInput)
        nicknameInput = ""
    }

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 500.dp,
        maxHeight = 580.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = entry.term,
            onDismiss = onDismiss,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.cardSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .sharedQuietClickable(role = Role.Switch) { protagonist = !protagonist },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(Res.string.transcript_glossary_protagonist_toggle),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            stringResource(Res.string.transcript_glossary_protagonist_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    SharedXmSwitch(checked = protagonist, onCheckedChange = null)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(Res.string.transcript_glossary_nicknames_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedXmTextField(
                        value = nicknameInput,
                        onValueChange = { nicknameInput = it },
                        placeholder = stringResource(Res.string.transcript_glossary_nicknames_placeholder),
                        size = SharedFieldSize.Compact,
                        imeAction = ImeAction.Done,
                        onImeAction = ::addNicknamesFromInput,
                        modifier = Modifier.weight(1f),
                    )
                    SharedInlineActionButton(
                        label = stringResource(Res.string.transcript_glossary_add),
                        primary = true,
                        enabled = nicknameInput.isNotBlank(),
                        size = SharedFieldSize.Compact,
                        onClick = ::addNicknamesFromInput,
                    )
                }
                if (nicknames.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        nicknames.forEach { nick ->
                            val removeDesc = stringResource(Res.string.transcript_glossary_nickname_remove, nick)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.softSurface)
                                    .sharedQuietClickable(
                                        role = Role.Button,
                                        onClickLabel = removeDesc,
                                    ) { nicknames = nicknames - nick }
                                    .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = nick,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = SharedIcons.Outlined.Close,
                                    contentDescription = removeDesc,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
                Text(
                    stringResource(Res.string.transcript_glossary_nicknames_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(Res.string.transcript_glossary_pronoun_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                )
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
                Text(
                    stringResource(Res.string.transcript_glossary_pronoun_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }

            if (isTwoChar) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .sharedQuietClickable(role = Role.Switch) { strict = !strict },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(Res.string.transcript_glossary_strict_toggle),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                stringResource(Res.string.transcript_glossary_strict_toggle_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        SharedXmSwitch(checked = strict, onCheckedChange = null)
                    }
                }
            }
        }

        SharedDialogFooter(
            leading = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.downloads_delete),
                    danger = true,
                    onClick = onDelete,
                )
            },
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = onDismiss,
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.transcript_glossary_save),
                    primary = true,
                    onClick = {
                        val finalNicknames = appendPendingNicknames(nicknames, nicknameInput)
                        onSave(if (isTwoChar) strict else false, pronoun, protagonist, finalNicknames)
                    },
                )
            },
        )
    }
}

@Composable
private fun extractStatusText(state: GlossaryExtractState): Pair<String, Boolean>? = when (state) {
    GlossaryExtractState.Idle, GlossaryExtractState.Running -> null
    is GlossaryExtractState.Completed -> {
        val text = if (state.addedCount > 0) {
            stringResource(Res.string.ai_glossary_extract_done, state.addedCount)
        } else {
            stringResource(Res.string.ai_glossary_extract_empty)
        }
        text to false
    }
    is GlossaryExtractState.Failed -> stringResource(
        Res.string.ai_glossary_extract_failed,
        state.message?.takeIf { it.isNotBlank() } ?: "error",
    ) to true
}

private fun pronounAccentColor(
    pronoun: GlossaryPronoun,
    palette: SharedSettingsPalette,
): Color? = when (pronoun) {
    GlossaryPronoun.None -> null
    GlossaryPronoun.He -> palette.bookFg
    GlossaryPronoun.She -> palette.musicFg
    GlossaryPronoun.It -> palette.neutralFg
}

private fun pronounBadgeColors(
    pronoun: GlossaryPronoun,
    palette: SharedSettingsPalette,
): Pair<Color, Color> = when (pronoun) {
    GlossaryPronoun.He -> palette.bookBg to palette.bookFg
    GlossaryPronoun.She -> palette.musicBg to palette.musicFg
    GlossaryPronoun.It, GlossaryPronoun.None -> palette.neutralBg to palette.neutralFg
}

@Composable
private fun pronounShortLabel(pronoun: GlossaryPronoun): String? = when (pronoun) {
    GlossaryPronoun.None -> null
    GlossaryPronoun.He -> stringResource(Res.string.transcript_glossary_pronoun_he)
    GlossaryPronoun.She -> stringResource(Res.string.transcript_glossary_pronoun_she)
    GlossaryPronoun.It -> stringResource(Res.string.transcript_glossary_pronoun_it)
}

@Composable
private fun TranscriptIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    size: androidx.compose.ui.unit.Dp = 34.dp,
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .sharedPressable(
                enabled = enabled,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(iconSize),
        )
    }
}
