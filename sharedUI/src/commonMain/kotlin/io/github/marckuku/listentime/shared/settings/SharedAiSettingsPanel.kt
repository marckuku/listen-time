package io.github.marckuku.listentime.shared.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.ai.AiConfig
import io.github.marckuku.listentime.core.ai.AiProviderType
import io.github.marckuku.listentime.core.ai.AiThinkingOffMode
import io.github.marckuku.listentime.core.book.narration.ExtraVoiceMode
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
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
import io.github.marckuku.listentime.shared.generated.resources.settings_ai_service
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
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
 * Shared Smart Service (AI) settings panel matching Android `AiSettingsScreen`:
 * OpenAI/Anthropic provider selection, Base URL, API key masking, model fetching & picker,
 * thinking suppression controls, live connection test with latency, and feature toggles.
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
                    lastTestThinking = outcome.thinkingDetected
                    lastTestReasoningTokens = outcome.reasoningTokens
                    graph.aiSettings.update { it.copy(lastTestLatencyMs = outcome.latencyMs) }
                },
                onFailure = { err ->
                    testError = err.message ?: ""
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
                    icon = SharedIcons.Outlined.Tune,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.ai_provider_title),
                    endValue = stringResource(config.provider.labelRes()),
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
                    icon = SharedIcons.Outlined.VisibilityOff,
                    tone = SharedSettingsTone.Neutral,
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
                    icon = SharedIcons.Outlined.Extension,
                    tone = SharedSettingsTone.Book,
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
                    icon = SharedIcons.Outlined.Speed,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.ai_thinking_title),
                    supporting = thinkingSummary,
                    showChevron = true,
                    onClick = { showThinkingDialog = true },
                )
            }
            item { shape ->
                val statusTone = when {
                    testError != null -> SharedSettingsTone.Danger
                    stillThinkingWarning -> SharedSettingsTone.Book
                    config.hasValidConnection && config.lastTestLatencyMs != null -> SharedSettingsTone.Listen
                    else -> SharedSettingsTone.Neutral
                }
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Sync,
                    tone = statusTone,
                    title = stringResource(Res.string.ai_status_title),
                    supporting = connSupporting,
                    supportingMaxLines = 3,
                    enabled = config.hasValidConnection && !testing,
                    onClick = if (config.hasValidConnection && !testing) ::triggerConnectionTest else null,
                    trailing = {
                        if (testing) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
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
                    tone = SharedSettingsTone.Book,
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
            graph.aiSettings.update {
                if (trimmed != it.baseUrl) {
                    it.copy(baseUrl = trimmed, cachedModels = emptyList(), lastTestLatencyMs = null)
                } else {
                    it
                }
            }
            showUrlDialog = false
        }
        XmAlertDialog(
            onDismissRequest = { showUrlDialog = false },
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
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    onClick = ::saveUrl,
                )
            },
        )
    }

    if (showKeyDialog) {
        var draft by remember(config.apiKey) { mutableStateOf(config.apiKey) }
        var reveal by remember { mutableStateOf(false) }
        XmAlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text(stringResource(Res.string.ai_api_key_title)) },
            text = {
                SharedXmTextField(
                    value = draft,
                    onValueChange = { draft = it },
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
                    onImeAction = {
                        resetTestFeedback()
                        graph.aiSettings.update { it.copy(apiKey = draft.trim(), lastTestLatencyMs = null) }
                        showKeyDialog = false
                    },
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
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    onClick = {
                        resetTestFeedback()
                        graph.aiSettings.update { it.copy(apiKey = draft.trim(), lastTestLatencyMs = null) }
                        showKeyDialog = false
                    },
                )
            },
        )
    }

    if (showModelDialog) {
        var draft by remember(config.model) { mutableStateOf(config.model) }
        var fetching by remember { mutableStateOf(false) }
        var fetchHint by remember { mutableStateOf<String?>(null) }
        val filtered = remember(config.cachedModels, draft) {
            val q = draft.trim()
            if (q.isEmpty()) config.cachedModels
            else config.cachedModels.filter { it.contains(q, ignoreCase = true) }
        }
        XmAlertDialog(
            onDismissRequest = { showModelDialog = false },
            title = { Text(stringResource(Res.string.ai_model_picker_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        SharedXmTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = stringResource(Res.string.ai_model_input_placeholder),
                            size = SharedFieldSize.Compact,
                            imeAction = ImeAction.Done,
                            onImeAction = {
                                resetTestFeedback()
                                graph.aiClient.clearThinkingCache()
                                graph.aiSettings.update { it.copy(model = draft.trim(), lastTestLatencyMs = null) }
                                showModelDialog = false
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SharedInlineActionButton(
                            label = stringResource(Res.string.ai_action_fetch_models),
                            size = SharedFieldSize.Compact,
                            primary = false,
                            enabled = config.effectiveBaseUrl.isNotBlank() && !fetching,
                            onClick = {
                                scope.launch {
                                    fetching = true
                                    fetchHint = null
                                    val res = graph.aiClient.listModels()
                                    fetching = false
                                    res.fold(
                                        onSuccess = { list ->
                                            graph.aiSettings.update { it.copy(cachedModels = list) }
                                            fetchHint = if (list.isEmpty()) {
                                                getString(Res.string.ai_models_empty)
                                            } else {
                                                getString(Res.string.ai_models_fetched_count, list.size)
                                            }
                                        },
                                        onFailure = { err ->
                                            val msg = err.message.orEmpty().trim()
                                            fetchHint = if (msg.isNotEmpty()) {
                                                getString(Res.string.ai_models_fetch_failed_detail, msg)
                                            } else {
                                                getString(Res.string.ai_models_fetch_failed)
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    }
                    if (!fetchHint.isNullOrBlank()) {
                        Text(
                            text = fetchHint.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (filtered.isNotEmpty()) {
                        val modelsListState = rememberLazyListState()
                        LazyColumn(
                            state = modelsListState,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).xmVerticalScrollbar(modelsListState),
                            contentPadding = PaddingValues(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(filtered, key = { it }) { modelId ->
                                SharedSettingsChoiceRow(
                                    label = modelId,
                                    selected = draft.trim() == modelId,
                                    onClick = { draft = modelId },
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showModelDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    onClick = {
                        resetTestFeedback()
                        graph.aiClient.clearThinkingCache()
                        graph.aiSettings.update { it.copy(model = draft.trim(), lastTestLatencyMs = null) }
                        showModelDialog = false
                    },
                )
            },
        )
    }

    if (showThinkingDialog) {
        var thinkingOn by remember(config.thinkingEnabled) { mutableStateOf(config.thinkingEnabled) }
        var offMode by remember(config.effectiveThinkingOffMode) { mutableStateOf(config.effectiveThinkingOffMode) }
        var customJson by remember(config.thinkingCustomJson) { mutableStateOf(config.thinkingCustomJson) }
        val supportedModes = remember(config.provider) {
            AiThinkingOffMode.entries.filter { it.isSupportedBy(config.provider) }
        }
        val customValid = offMode != AiThinkingOffMode.Custom ||
            (customJson.isNotBlank() && AiConfig.parseCustomThinkingJson(customJson) != null)

        XmAlertDialog(
            onDismissRequest = { showThinkingDialog = false },
            title = { Text(stringResource(Res.string.ai_thinking_title)) },
            text = {
                Column(
                    modifier = Modifier.xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(Res.string.ai_thinking_title),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = stringResource(Res.string.ai_thinking_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SharedXmSwitch(checked = thinkingOn, onCheckedChange = { thinkingOn = it })
                    }
                    if (!thinkingOn) {
                        Text(
                            text = stringResource(Res.string.ai_thinking_off_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        supportedModes.forEach { mode ->
                            SharedSettingsChoiceRow(
                                label = stringResource(mode.labelRes()),
                                supporting = if (mode == AiThinkingOffMode.Auto) {
                                    stringResource(Res.string.ai_thinking_mode_auto_hint)
                                } else null,
                                selected = offMode == mode,
                                onClick = { offMode = mode },
                            )
                        }
                        if (offMode == AiThinkingOffMode.Custom) {
                            SharedXmTextField(
                                value = customJson,
                                onValueChange = { customJson = it },
                                label = stringResource(Res.string.ai_thinking_custom_label),
                                placeholder = stringResource(Res.string.ai_thinking_custom_placeholder),
                                supportingText = stringResource(
                                    if (customValid) Res.string.ai_thinking_custom_hint else Res.string.ai_thinking_custom_invalid,
                                ),
                                isError = !customValid,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showThinkingDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    enabled = customValid,
                    onClick = {
                        resetTestFeedback()
                        graph.aiClient.clearThinkingCache()
                        graph.aiSettings.update {
                            it.copy(
                                thinkingEnabled = thinkingOn,
                                thinkingOffMode = offMode,
                                thinkingCustomJson = customJson.trim(),
                            )
                        }
                        showThinkingDialog = false
                    },
                )
            },
        )
    }
}
