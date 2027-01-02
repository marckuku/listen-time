package io.github.marckuku.listentime.shared.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.ai.AiConfig
import io.github.marckuku.listentime.core.ai.AiProviderType
import io.github.marckuku.listentime.core.ai.AiThinkingOffMode
import io.github.marckuku.listentime.core.book.narration.ExtraVoiceMode
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.ai_action_fetch_models
import io.github.marckuku.listentime.shared.generated.resources.ai_action_test
import io.github.marckuku.listentime.shared.generated.resources.ai_api_key_optional
import io.github.marckuku.listentime.shared.generated.resources.ai_api_key_placeholder
import io.github.marckuku.listentime.shared.generated.resources.ai_api_key_title
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_auto_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_asr_auto_title
import io.github.marckuku.listentime.shared.generated.resources.ai_base_url_label
import io.github.marckuku.listentime.shared.generated.resources.ai_base_url_title
import io.github.marckuku.listentime.shared.generated.resources.ai_field_unset
import io.github.marckuku.listentime.shared.generated.resources.ai_master_enable_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_master_enable_title
import io.github.marckuku.listentime.shared.generated.resources.ai_model_input_placeholder
import io.github.marckuku.listentime.shared.generated.resources.ai_model_picker_title
import io.github.marckuku.listentime.shared.generated.resources.ai_model_title
import io.github.marckuku.listentime.shared.generated.resources.ai_models_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_models_fetch_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_models_fetch_failed_detail
import io.github.marckuku.listentime.shared.generated.resources.ai_models_fetched_count
import io.github.marckuku.listentime.shared.generated.resources.ai_provider_anthropic
import io.github.marckuku.listentime.shared.generated.resources.ai_provider_openai
import io.github.marckuku.listentime.shared.generated.resources.ai_provider_title
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_feature_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_purify_feature_title
import io.github.marckuku.listentime.shared.generated.resources.ai_section_connection
import io.github.marckuku.listentime.shared.generated.resources.ai_section_features
import io.github.marckuku.listentime.shared.generated.resources.ai_status_connected
import io.github.marckuku.listentime.shared.generated.resources.ai_status_connected_no_thinking
import io.github.marckuku.listentime.shared.generated.resources.ai_status_connected_still_thinking
import io.github.marckuku.listentime.shared.generated.resources.ai_status_connected_still_thinking_tokens
import io.github.marckuku.listentime.shared.generated.resources.ai_status_disabled
import io.github.marckuku.listentime.shared.generated.resources.ai_status_failed
import io.github.marckuku.listentime.shared.generated.resources.ai_status_incomplete
import io.github.marckuku.listentime.shared.generated.resources.ai_status_testing
import io.github.marckuku.listentime.shared.generated.resources.ai_status_title
import io.github.marckuku.listentime.shared.generated.resources.ai_status_untested
import io.github.marckuku.listentime.shared.generated.resources.ai_summary_disabled
import io.github.marckuku.listentime.shared.generated.resources.ai_summary_unconfigured
import io.github.marckuku.listentime.shared.generated.resources.ai_test_failed_detail
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_custom_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_custom_invalid
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_custom_label
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_custom_placeholder
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_auto
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_auto_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_custom
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_enable_false
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_none
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_reasoning_disabled
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_reasoning_none
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_reasoning_off
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_mode_thinking_disabled
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_off_section
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_summary_off
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_summary_on
import io.github.marckuku.listentime.shared.generated.resources.ai_thinking_title
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_split_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_unified_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_empty_summary
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_summary
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_title
import io.github.marckuku.listentime.shared.generated.resources.purify_save
import io.github.marckuku.listentime.shared.generated.resources.settings_ai_service
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedDialogCircleButton
import io.github.marckuku.listentime.shared.ui.SharedDialogFooter
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedDialogRadioDot
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.isWideDesktopModal
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private fun AiProviderType.labelRes(): StringResource = when (this) {
    AiProviderType.OpenAI -> Res.string.ai_provider_openai
    AiProviderType.Anthropic -> Res.string.ai_provider_anthropic
}

private fun AiThinkingOffMode.labelRes(): StringResource = when (this) {
    AiThinkingOffMode.Auto -> Res.string.ai_thinking_mode_auto
    AiThinkingOffMode.ReasoningEffortNone -> Res.string.ai_thinking_mode_reasoning_none
    AiThinkingOffMode.ReasoningEffortOff -> Res.string.ai_thinking_mode_reasoning_off
    AiThinkingOffMode.ThinkingDisabled -> Res.string.ai_thinking_mode_thinking_disabled
    AiThinkingOffMode.EnableThinkingFalse -> Res.string.ai_thinking_mode_enable_false
    AiThinkingOffMode.ReasoningEnabledFalse -> Res.string.ai_thinking_mode_reasoning_disabled
    AiThinkingOffMode.None -> Res.string.ai_thinking_mode_none
    AiThinkingOffMode.Custom -> Res.string.ai_thinking_mode_custom
}

@Composable
fun sharedAiSummaryText(config: AiConfig): String = when {
    !config.hasValidConnection -> stringResource(Res.string.ai_summary_unconfigured)
    !config.enabled -> stringResource(Res.string.ai_summary_disabled)
    else -> "${stringResource(config.provider.labelRes())} · ${config.effectiveModel}"
}

/**
 * Shared Smart Service (AI) settings panel matching Android `AiSettingsScreen` 1:1,
 * with wide landscape-native desktop modals for Model Picker and Thinking configuration.
 */
@Composable
fun SharedAiSettingsPanel(
    graph: AppGraph,
    modifier: Modifier = Modifier,
    onOpenVoicePool: (() -> Unit)? = null,
    onEnabledChanged: (Boolean) -> Unit = {},
) {
    val config by graph.aiSettings.config.collectAsState()
    val voicePool by graph.books.voicePool.collectAsState()
    val scope = rememberCoroutineScope()

    val splitExtra = voicePool.extraVoiceMode == ExtraVoiceMode.SplitByGender
    val configuredPoolCount = remember(voicePool, splitExtra) {
        (if (voicePool.narrator != null) 1 else 0) +
            voicePool.maleMainVoices.size +
            voicePool.femaleMainVoices.size +
            if (splitExtra) {
                (if (voicePool.maleExtraVoice != null) 1 else 0) +
                    (if (voicePool.femaleExtraVoice != null) 1 else 0)
            } else {
                if (voicePool.unifiedExtraVoice != null) 1 else 0
            }
    }
    val extraModeLabel = stringResource(
        if (splitExtra) Res.string.ai_voice_extra_split_short else Res.string.ai_voice_extra_unified_short,
    )
    val voicePoolSummary = if (configuredPoolCount > 0) {
        stringResource(Res.string.ai_voice_pool_summary, configuredPoolCount, extraModeLabel)
    } else {
        stringResource(Res.string.ai_voice_pool_empty_summary, extraModeLabel)
    }

    var showProviderDialog by rememberSaveable { mutableStateOf(false) }
    var showUrlDialog by rememberSaveable { mutableStateOf(false) }
    var showKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showModelDialog by rememberSaveable { mutableStateOf(false) }
    var showThinkingDialog by rememberSaveable { mutableStateOf(false) }

    var testing by remember { mutableStateOf(false) }
    var testError by remember { mutableStateOf<String?>(null) }
    var lastTestThinking by remember { mutableStateOf<Boolean?>(null) }
    var lastTestReasoningTokens by remember { mutableStateOf<Int?>(null) }

    fun resetTestFeedback() {
        testError = null
        lastTestThinking = null
        lastTestReasoningTokens = null
    }

    val stillThinkingWarning = !config.thinkingEnabled && lastTestThinking == true
    val connSupporting = when {
        !config.hasValidConnection -> stringResource(Res.string.ai_status_incomplete)
        testing -> stringResource(Res.string.ai_status_testing)
        testError != null -> {
            val detail = testError.orEmpty().trim()
            if (detail.isNotEmpty()) stringResource(Res.string.ai_test_failed_detail, detail)
            else stringResource(Res.string.ai_status_failed)
        }
        !config.enabled -> stringResource(Res.string.ai_status_disabled)
        config.lastTestLatencyMs != null -> {
            val ms = config.lastTestLatencyMs ?: 0L
            when {
                stillThinkingWarning && (lastTestReasoningTokens ?: 0) > 0 ->
                    stringResource(Res.string.ai_status_connected_still_thinking_tokens, ms, lastTestReasoningTokens ?: 0)
                stillThinkingWarning ->
                    stringResource(Res.string.ai_status_connected_still_thinking, ms)
                !config.thinkingEnabled && lastTestThinking == false ->
                    stringResource(Res.string.ai_status_connected_no_thinking, ms)
                else ->
                    stringResource(Res.string.ai_status_connected, ms)
            }
        }
        else -> stringResource(Res.string.ai_status_untested)
    }

    val maskedKey = remember(config.apiKey) { config.maskedKey().ifBlank { null } }

    fun triggerConnectionTest() {
        if (testing || !config.hasValidConnection) return
        val snapshot = config
        scope.launch {
            testing = true
            resetTestFeedback()
            val res = graph.aiClient.testConnection(snapshot)
            testing = false
            val latest = graph.aiSettings.config.value
            val sameTarget = latest.provider == snapshot.provider &&
                latest.effectiveBaseUrl == snapshot.effectiveBaseUrl &&
                latest.effectiveModel == snapshot.effectiveModel &&
                latest.apiKey.trim() == snapshot.apiKey.trim() &&
                latest.thinkingEnabled == snapshot.thinkingEnabled &&
                latest.effectiveThinkingOffMode == snapshot.effectiveThinkingOffMode &&
                latest.thinkingCustomJson.trim() == snapshot.thinkingCustomJson.trim()
            if (!sameTarget) return@launch
            res.fold(
                onSuccess = { outcome ->
                    testError = null
                    lastTestThinking = outcome.thinkingDetected
                    lastTestReasoningTokens = outcome.reasoningTokens
                    graph.aiSettings.update { it.copy(lastTestLatencyMs = outcome.latencyMs) }
                },
                onFailure = { err ->
                    testError = err.message?.trim()?.take(80).orEmpty()
                    lastTestThinking = null
                    lastTestReasoningTokens = null
                    graph.aiSettings.update { it.copy(lastTestLatencyMs = null) }
                },
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
            .padding(bottom = LocalSharedBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_ai_service),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        SharedSplicedSettingsGroup(label = stringResource(Res.string.ai_section_connection)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Listen,
                    title = stringResource(Res.string.ai_master_enable_title),
                    supporting = stringResource(Res.string.ai_master_enable_hint),
                    checked = config.enabled,
                    onClick = {
                        val next = !config.enabled
                        graph.aiSettings.update { it.copy(enabled = next) }
                        onEnabledChanged(next)
                    },
                    trailing = {
                        SharedXmSwitch(
                            checked = config.enabled,
                            onCheckedChange = null,
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.CloudUpload,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.ai_provider_title),
                    supporting = stringResource(config.provider.labelRes()),
                    showDropdownCaret = true,
                    onClick = { showProviderDialog = true },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Link,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.ai_base_url_title),
                    supporting = config.effectiveBaseUrl.ifBlank { stringResource(Res.string.ai_field_unset) },
                    showChevron = true,
                    onClick = { showUrlDialog = true },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Key,
                    tone = SharedSettingsTone.Amber,
                    title = stringResource(Res.string.ai_api_key_title),
                    supporting = maskedKey ?: stringResource(
                        if (config.requiresApiKey) Res.string.ai_field_unset else Res.string.ai_api_key_optional,
                    ),
                    showChevron = true,
                    onClick = { showKeyDialog = true },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Tune,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.ai_model_title),
                    supporting = config.effectiveModel.ifBlank { stringResource(Res.string.ai_field_unset) },
                    showChevron = true,
                    onClick = { showModelDialog = true },
                )
            }
            item { shape ->
                val thinkingSummary = if (config.thinkingEnabled) {
                    stringResource(Res.string.ai_thinking_summary_on)
                } else {
                    stringResource(Res.string.ai_thinking_summary_off, stringResource(config.effectiveThinkingOffMode.labelRes()))
                }
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.ai_thinking_title),
                    supporting = thinkingSummary,
                    showChevron = true,
                    onClick = { showThinkingDialog = true },
                )
            }
            item { shape ->
                val statusTone = when {
                    testError != null -> SharedSettingsTone.Danger
                    stillThinkingWarning -> SharedSettingsTone.Amber
                    config.hasValidConnection && config.lastTestLatencyMs != null -> SharedSettingsTone.Listen
                    else -> SharedSettingsTone.Neutral
                }
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = if (testError != null) SharedIcons.Outlined.ErrorOutline else SharedIcons.Outlined.CloudUpload,
                    tone = statusTone,
                    title = stringResource(Res.string.ai_status_title),
                    supporting = connSupporting,
                    supportingMaxLines = 3,
                    enabled = config.hasValidConnection && !testing,
                    onClick = if (config.hasValidConnection && !testing) ::triggerConnectionTest else null,
                    trailing = {
                        if (testing) {
                            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            }
                        } else {
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.ai_action_test),
                                enabled = config.hasValidConnection,
                                onClick = ::triggerConnectionTest,
                            )
                        }
                    },
                )
            }
        }

        SharedSplicedSettingsGroup(label = stringResource(Res.string.ai_section_features)) {
            if (onOpenVoicePool != null) {
                item { shape ->
                    SharedSplicedSettingsRow(
                        shape = shape,
                        icon = SharedIcons.Outlined.RecordVoiceOver,
                        tone = SharedSettingsTone.Book,
                        title = stringResource(Res.string.ai_voice_pool_title),
                        supporting = voicePoolSummary,
                        showChevron = true,
                        onClick = onOpenVoicePool,
                    )
                }
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Lyrics,
                    tone = SharedSettingsTone.Listen,
                    title = stringResource(Res.string.ai_asr_auto_title),
                    supporting = stringResource(Res.string.ai_asr_auto_hint),
                    checked = config.asrRefineAutoEnabled,
                    onClick = { graph.aiSettings.update { it.copy(asrRefineAutoEnabled = !it.asrRefineAutoEnabled) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = config.asrRefineAutoEnabled,
                            onCheckedChange = null,
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Amber,
                    title = stringResource(Res.string.ai_purify_feature_title),
                    supporting = stringResource(Res.string.ai_purify_feature_hint),
                    checked = config.smartPurifyEnabled,
                    onClick = { graph.aiSettings.update { it.copy(smartPurifyEnabled = !it.smartPurifyEnabled) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = config.smartPurifyEnabled,
                            onCheckedChange = null,
                        )
                    },
                )
            }
        }
    }

    if (showProviderDialog) {
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.ai_provider_title),
            options = AiProviderType.entries.map { p ->
                SharedChoiceOption(value = p, label = stringResource(p.labelRes()))
            },
            selected = config.provider,
            onSelect = { provider ->
                resetTestFeedback()
                graph.aiClient.clearThinkingCache()
                graph.aiSettings.update { it.withProvider(provider) }
            },
            onDismiss = { showProviderDialog = false },
        )
    }

    if (showUrlDialog) {
        var draft by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }
        fun saveUrl() {
            val trimmed = draft.trim()
            resetTestFeedback()
            graph.aiClient.clearThinkingCache()
            graph.aiSettings.update { cur ->
                val changed = trimmed != cur.baseUrl.trim()
                cur.copy(
                    baseUrl = trimmed,
                    cachedModels = if (changed) emptyList() else cur.cachedModels,
                    lastTestLatencyMs = if (changed) null else cur.lastTestLatencyMs,
                )
            }
            showUrlDialog = false
        }
        XmAlertDialog(
            onDismissRequest = { showUrlDialog = false },
            maxWidth = 460.dp,
            title = { Text(stringResource(Res.string.ai_base_url_title)) },
            text = {
                SharedXmTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = stringResource(Res.string.ai_base_url_label),
                    placeholder = config.provider.exampleBaseUrl, // ui-text: data
                    imeAction = ImeAction.Done,
                    onImeAction = ::saveUrl,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showUrlDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_save),
                    primary = true,
                    onClick = ::saveUrl,
                )
            },
        )
    }

    if (showKeyDialog) {
        var draft by remember(config.apiKey) { mutableStateOf(config.apiKey) }
        var reveal by remember { mutableStateOf(false) }
        fun saveKey() {
            val trimmed = draft.trim()
            resetTestFeedback()
            graph.aiSettings.update { cur ->
                val changed = trimmed != cur.apiKey.trim()
                cur.copy(
                    apiKey = trimmed,
                    lastTestLatencyMs = if (changed) null else cur.lastTestLatencyMs,
                )
            }
            showKeyDialog = false
        }
        XmAlertDialog(
            onDismissRequest = { showKeyDialog = false },
            maxWidth = 460.dp,
            title = { Text(stringResource(Res.string.ai_api_key_title)) },
            text = {
                SharedXmTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = stringResource(config.provider.labelRes()),
                    placeholder = stringResource(Res.string.ai_api_key_placeholder),
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                imageVector = if (reveal) SharedIcons.Outlined.VisibilityOff else SharedIcons.Outlined.Visibility,
                                contentDescription = null,
                            )
                        }
                    },
                    imeAction = ImeAction.Done,
                    onImeAction = ::saveKey,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showKeyDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_save),
                    primary = true,
                    onClick = ::saveKey,
                )
            },
        )
    }

    if (showModelDialog) {
        SharedAiModelPickerModal(
            config = config,
            onFetchModels = { graph.aiClient.listModels(config) },
            onSaveModels = { models -> graph.aiSettings.update { it.copy(cachedModels = models) } },
            onSelect = { model ->
                val trimmed = model.trim()
                resetTestFeedback()
                graph.aiClient.clearThinkingCache()
                graph.aiSettings.update { cur ->
                    val changed = trimmed != cur.model.trim()
                    cur.copy(
                        model = trimmed,
                        lastTestLatencyMs = if (changed) null else cur.lastTestLatencyMs,
                    )
                }
                showModelDialog = false
            },
            onDismiss = { showModelDialog = false },
        )
    }

    if (showThinkingDialog) {
        SharedAiThinkingModal(
            config = config,
            onSave = { thinkingOn, offMode, customJson ->
                resetTestFeedback()
                graph.aiClient.clearThinkingCache()
                graph.aiSettings.update { cur ->
                    cur.copy(
                        thinkingEnabled = thinkingOn,
                        thinkingOffMode = offMode,
                        thinkingCustomJson = customJson.trim(),
                        lastTestLatencyMs = null,
                    )
                }
                showThinkingDialog = false
            },
            onDismiss = { showThinkingDialog = false },
        )
    }
}

/**
 * Wide landscape-native Model Picker modal aligned 1:1 with Android `AiModelPickerSheet`:
 * Refresh icon button in header, input + aligned Confirm button on one clean row,
 * centered fetch button when empty, and 2-column selectable model grid on desktop.
 */
@Composable
private fun SharedAiModelPickerModal(
    config: AiConfig,
    onFetchModels: suspend () -> Result<List<String>>,
    onSaveModels: (List<String>) -> Unit,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val wide = isWideDesktopModal()

    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val cachedModels = config.cachedModels
    val visibleModels = remember(cachedModels, input) {
        val q = input.trim()
        if (q.isEmpty()) cachedModels
        else cachedModels.filter { it.contains(q, ignoreCase = true) }
    }

    fun refreshModels() {
        if (loading || config.effectiveBaseUrl.isBlank()) return
        loading = true
        statusText = null
        statusIsError = false
        scope.launch {
            val res = onFetchModels()
            loading = false
            res.fold(
                onSuccess = { list ->
                    onSaveModels(list)
                    statusIsError = false
                    statusText = if (list.isEmpty()) {
                        getString(Res.string.ai_models_empty)
                    } else {
                        getString(Res.string.ai_models_fetched_count, list.size)
                    }
                },
                onFailure = { err ->
                    val detail = err.message?.trim()?.take(80).orEmpty()
                    statusIsError = true
                    statusText = if (detail.isNotEmpty()) {
                        getString(Res.string.ai_models_fetch_failed_detail, detail)
                    } else {
                        getString(Res.string.ai_models_fetch_failed)
                    }
                },
            )
        }
    }

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 580.dp,
        maxHeight = 560.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(Res.string.ai_model_picker_title),
            supporting = config.effectiveModel.takeIf { it.isNotBlank() },
            onDismiss = onDismiss,
            actions = {
                SharedDialogCircleButton(
                    icon = SharedIcons.Outlined.Refresh,
                    contentDescription = stringResource(Res.string.ai_action_fetch_models),
                    enabled = config.effectiveBaseUrl.isNotBlank(),
                    busy = loading,
                    onClick = ::refreshModels,
                )
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedXmTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = stringResource(Res.string.ai_model_input_placeholder),
                size = SharedFieldSize.Compact,
                imeAction = ImeAction.Done,
                onImeAction = { if (input.isNotBlank()) onSelect(input) },
                modifier = Modifier.weight(1f),
            )
            SharedInlineActionButton(
                label = stringResource(Res.string.action_confirm),
                size = SharedFieldSize.Compact,
                primary = true,
                enabled = input.isNotBlank(),
                onClick = { onSelect(input) },
            )
        }

        statusText?.takeIf { it.isNotBlank() }?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = if (statusIsError) scheme.error else scheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (cachedModels.isEmpty() && config.effectiveBaseUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.ai_action_fetch_models),
                    enabled = !loading,
                    onClick = ::refreshModels,
                )
            }
        } else if (visibleModels.isNotEmpty()) {
            val listState = rememberLazyListState()
            val rows = remember(visibleModels, wide) {
                if (wide) visibleModels.chunked(2) else visibleModels.map { listOf(it) }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 360.dp)
                    .xmVerticalScrollbar(listState),
                contentPadding = PaddingValues(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(rows, key = { pair -> pair.joinToString("\u0000") }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowItems.forEach { modelId ->
                            val selected = modelId == config.effectiveModel
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .sharedQuietClickable(role = Role.RadioButton) { onSelect(modelId) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) scheme.primaryContainer else palette.cardSurface,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = modelId,
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    SharedDialogRadioDot(selected = selected)
                                }
                            }
                        }
                        if (wide && rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Wide landscape-native Thinking configuration modal aligned 1:1 with Android `AiThinkingSheet`:
 * Top toggle card, smooth animated expansion, 2-column desktop radio grid for off-modes,
 * live-validated custom JSON editor, and pinned Cancel / Save footer.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SharedAiThinkingModal(
    config: AiConfig,
    onSave: (enabled: Boolean, offMode: AiThinkingOffMode, customJson: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val motion = MaterialTheme.motionScheme
    val animations = rememberPlatformAnimationsEnabled()
    val wide = isWideDesktopModal()

    var enabled by remember(config) { mutableStateOf(config.thinkingEnabled) }
    var offMode by remember(config) { mutableStateOf(config.effectiveThinkingOffMode) }
    var customJson by remember(config) { mutableStateOf(config.thinkingCustomJson) }

    val availableModes = remember(config.provider) {
        AiThinkingOffMode.entries.filter { it.isSupportedBy(config.provider) }
    }
    val customValid = AiConfig.parseCustomThinkingJson(customJson) != null
    val canSave = enabled || offMode != AiThinkingOffMode.Custom || customValid
    val scrollState = rememberScrollState()

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 580.dp,
        maxHeight = 600.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(Res.string.ai_thinking_title),
            onDismiss = onDismiss,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .xmVerticalScroll(scrollState, contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .sharedQuietClickable(role = Role.Switch) { enabled = !enabled },
                shape = RoundedCornerShape(16.dp),
                color = palette.cardSurface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.ai_thinking_title),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.ai_thinking_hint),
                            fontSize = 12.5.sp,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    SharedXmSwitch(checked = enabled, onCheckedChange = null)
                }
            }

            AnimatedVisibility(
                visible = !enabled,
                enter = if (animations) {
                    fadeIn(motion.fastEffectsSpec()) + expandVertically(motion.defaultSpatialSpec())
                } else {
                    fadeIn(snap())
                },
                exit = if (animations) {
                    fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.defaultSpatialSpec())
                } else {
                    fadeOut(snap())
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.ai_thinking_off_section),
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                    )

                    val autoMode = availableModes.firstOrNull { it == AiThinkingOffMode.Auto }
                    val otherModes = remember(availableModes) {
                        availableModes.filterNot { it == AiThinkingOffMode.Auto }
                    }

                    @Composable
                    fun ModeCard(
                        mode: AiThinkingOffMode,
                        subtitle: String? = null,
                        modifier: Modifier = Modifier,
                    ) {
                        val selected = offMode == mode
                        Surface(
                            modifier = modifier
                                .clip(RoundedCornerShape(14.dp))
                                .sharedQuietClickable(role = Role.RadioButton) { offMode = mode },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) scheme.primaryContainer else palette.cardSurface,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(mode.labelRes()),
                                        fontSize = 13.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (subtitle != null) {
                                        Text(
                                            text = subtitle,
                                            fontSize = 12.sp,
                                            color = if (selected) {
                                                scheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                scheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                                SharedDialogRadioDot(selected = selected)
                            }
                        }
                    }

                    if (autoMode != null) {
                        ModeCard(
                            mode = autoMode,
                            subtitle = stringResource(Res.string.ai_thinking_mode_auto_hint),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (wide) {
                        otherModes.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ModeCard(
                                    mode = pair[0],
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                )
                                if (pair.size > 1) {
                                    ModeCard(
                                        mode = pair[1],
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        otherModes.forEach { mode ->
                            ModeCard(mode = mode, modifier = Modifier.fillMaxWidth())
                        }
                    }

                    AnimatedVisibility(
                        visible = offMode == AiThinkingOffMode.Custom,
                        enter = if (animations) {
                            fadeIn(motion.fastEffectsSpec()) + expandVertically(motion.defaultSpatialSpec())
                        } else {
                            fadeIn(snap())
                        },
                        exit = if (animations) {
                            fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.defaultSpatialSpec())
                        } else {
                            fadeOut(snap())
                        },
                    ) {
                        val showInvalid = customJson.isNotBlank() && !customValid
                        SharedXmTextField(
                            value = customJson,
                            onValueChange = { customJson = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            label = stringResource(Res.string.ai_thinking_custom_label),
                            placeholder = stringResource(Res.string.ai_thinking_custom_placeholder),
                            supportingText = stringResource(
                                if (showInvalid) Res.string.ai_thinking_custom_invalid else Res.string.ai_thinking_custom_hint,
                            ),
                            isError = showInvalid,
                            minLines = 3,
                            maxLines = 5,
                        )
                    }
                }
            }
        }

        SharedDialogFooter(
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = onDismiss,
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_save),
                    primary = true,
                    enabled = canSave,
                    onClick = { onSave(enabled, offMode, customJson) },
                )
            },
        )
    }
}
