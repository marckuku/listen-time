package io.github.marckuku.listentime.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.ai.AiConfig
import io.github.marckuku.listentime.core.ai.AiProviderType
import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.AiThinkingOffMode
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.LocalAppSnackbar
import io.github.marckuku.listentime.ui.components.SettingsChoiceDialog
import io.github.marckuku.listentime.ui.components.SettingsChoiceOption
import io.github.marckuku.listentime.ui.components.SettingsPillButton
import io.github.marckuku.listentime.ui.components.SettingsRadioDot
import io.github.marckuku.listentime.ui.components.SettingsTone
import io.github.marckuku.listentime.ui.components.SplicedSettingsGroup
import io.github.marckuku.listentime.ui.components.SplicedSettingsRow
import io.github.marckuku.listentime.ui.components.XmSwitch
import io.github.marckuku.listentime.ui.components.XmInlineActionButton
import io.github.marckuku.listentime.ui.components.XmInlineTextField
import io.github.marckuku.listentime.ui.components.XmTextField
import io.github.marckuku.listentime.ui.components.quietClickable
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.components.softPanelEdges
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.launch

@StringRes
internal fun AiProviderType.labelRes(): Int = when (this) {
    AiProviderType.OpenAI -> R.string.ai_provider_openai
    AiProviderType.Anthropic -> R.string.ai_provider_anthropic
}

@StringRes
private fun AiThinkingOffMode.labelRes(): Int = when (this) {
    AiThinkingOffMode.Auto -> R.string.ai_thinking_mode_auto
    AiThinkingOffMode.ReasoningEffortNone -> R.string.ai_thinking_mode_reasoning_none
    AiThinkingOffMode.ReasoningEffortOff -> R.string.ai_thinking_mode_reasoning_off
    AiThinkingOffMode.ThinkingDisabled -> R.string.ai_thinking_mode_thinking_disabled
    AiThinkingOffMode.EnableThinkingFalse -> R.string.ai_thinking_mode_enable_false
    AiThinkingOffMode.ReasoningEnabledFalse -> R.string.ai_thinking_mode_reasoning_disabled
    AiThinkingOffMode.None -> R.string.ai_thinking_mode_none
    AiThinkingOffMode.Custom -> R.string.ai_thinking_mode_custom
}

@Composable
internal fun aiSummaryText(config: AiConfig): String = when {
    !config.hasValidConnection -> stringResource(R.string.ai_summary_unconfigured)
    !config.enabled -> stringResource(R.string.ai_summary_disabled)
    else -> "${stringResource(config.provider.labelRes())} · ${config.effectiveModel}"
}

/**
 * 智能服务 settings page following Listen Time v4.0 Spliced M3E layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiSettingsPage(
    store: AiSettingsStore,
    client: LlmClient,
    voicePoolSummary: String,
    onOpenVoicePool: () -> Unit,
    onEnabledChanged: (Boolean) -> Unit = {},
    onBack: () -> Unit,
) {
    val config by store.config.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val snackbar = LocalAppSnackbar.current

    var showProviderDialog by rememberSaveable { mutableStateOf(false) }
    var showUrlDialog by rememberSaveable { mutableStateOf(false) }
    var showKeyDialog by rememberSaveable { mutableStateOf(false) }
    var showModelSheet by rememberSaveable { mutableStateOf(false) }
    var showThinkingSheet by rememberSaveable { mutableStateOf(false) }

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
        !config.hasValidConnection -> stringResource(R.string.ai_status_incomplete)
        testing -> stringResource(R.string.ai_status_testing)
        testError != null -> {
            val detail = testError.orEmpty().trim()
            if (detail.isNotEmpty()) stringResource(R.string.ai_test_failed_detail, detail)
            else stringResource(R.string.ai_status_failed)
        }
        !config.enabled -> stringResource(R.string.ai_status_disabled)
        config.lastTestLatencyMs != null -> {
            val ms = config.lastTestLatencyMs ?: 0L
            when {
                stillThinkingWarning && (lastTestReasoningTokens ?: 0) > 0 ->
                    stringResource(R.string.ai_status_connected_still_thinking_tokens, ms, lastTestReasoningTokens ?: 0)
                stillThinkingWarning ->
                    stringResource(R.string.ai_status_connected_still_thinking, ms)
                !config.thinkingEnabled && lastTestThinking == false ->
                    stringResource(R.string.ai_status_connected_no_thinking, ms)
                else ->
                    stringResource(R.string.ai_status_connected, ms)
            }
        }
        else -> stringResource(R.string.ai_status_untested)
    }

    fun runConnectionTest() {
        if (testing || !config.hasValidConnection) return
        val snapshot = config
        testing = true
        resetTestFeedback()
        scope.launch {
            val result = client.testConnection(snapshot)
            val current = store.config.value
            val sameTarget = current.provider == snapshot.provider &&
                current.effectiveBaseUrl == snapshot.effectiveBaseUrl &&
                current.apiKey.trim() == snapshot.apiKey.trim() &&
                current.effectiveModel == snapshot.effectiveModel &&
                current.thinkingEnabled == snapshot.thinkingEnabled &&
                current.effectiveThinkingOffMode == snapshot.effectiveThinkingOffMode &&
                current.thinkingCustomJson.trim() == snapshot.thinkingCustomJson.trim()
            testing = false
            if (!sameTarget) return@launch
            result.onSuccess { outcome ->
                testError = null
                lastTestThinking = outcome.thinkingDetected
                lastTestReasoningTokens = outcome.reasoningTokens
                store.update { it.copy(lastTestLatencyMs = outcome.latencyMs) }
                val message = when {
                    !snapshot.thinkingEnabled && outcome.thinkingDetected == true && (outcome.reasoningTokens ?: 0) > 0 ->
                        resources.getString(
                            R.string.ai_status_connected_still_thinking_tokens,
                            outcome.latencyMs,
                            outcome.reasoningTokens ?: 0,
                        )
                    !snapshot.thinkingEnabled && outcome.thinkingDetected == true ->
                        resources.getString(R.string.ai_status_connected_still_thinking, outcome.latencyMs)
                    !snapshot.thinkingEnabled && outcome.thinkingDetected == false ->
                        resources.getString(R.string.ai_status_connected_no_thinking, outcome.latencyMs)
                    else ->
                        resources.getString(R.string.ai_status_connected, outcome.latencyMs)
                }
                snackbar?.showSnackbar(message)
            }.onFailure { err ->
                val detail = err.message?.trim()?.take(80).orEmpty()
                testError = detail
                lastTestThinking = null
                lastTestReasoningTokens = null
                store.update { it.copy(lastTestLatencyMs = null) }
                snackbar?.showSnackbar(
                    if (detail.isNotBlank()) {
                        resources.getString(R.string.ai_test_failed_detail, detail)
                    } else {
                        resources.getString(R.string.ai_status_failed)
                    },
                )
            }
        }
    }

    BrowsePage(stringResource(R.string.settings_ai_service), onBack) {
        SettingsPage {
            SplicedSettingsGroup(R.string.ai_section_connection) {
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_master_enable_title),
                        icon = XmIcons.Outlined.AutoAwesome,
                        tone = SettingsTone.Listen,
                        supporting = stringResource(R.string.ai_master_enable_hint),
                        checked = config.enabled,
                        onClick = {
                            val next = !config.enabled
                            store.update { it.copy(enabled = next) }
                            onEnabledChanged(next)
                        },
                        trailing = { XmSwitch(checked = config.enabled, onCheckedChange = null) },
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_provider_title),
                        icon = XmIcons.Outlined.CloudUpload,
                        tone = SettingsTone.Neutral,
                        supporting = stringResource(config.provider.labelRes()),
                        showDropdownCaret = true,
                        onClick = { showProviderDialog = true },
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_base_url_title),
                        icon = XmIcons.Outlined.Link,
                        tone = SettingsTone.Neutral,
                        supporting = config.effectiveBaseUrl.ifBlank { stringResource(R.string.ai_field_unset) },
                        showChevron = true,
                        onClick = { showUrlDialog = true },
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_api_key_title),
                        icon = XmIcons.Outlined.Key,
                        tone = SettingsTone.Amber,
                        supporting = config.maskedKey().ifBlank {
                            stringResource(
                                if (config.requiresApiKey) R.string.ai_field_unset else R.string.ai_api_key_optional,
                            )
                        },
                        showChevron = true,
                        onClick = { showKeyDialog = true },
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_model_title),
                        icon = XmIcons.Outlined.Tune,
                        tone = SettingsTone.Neutral,
                        supporting = config.effectiveModel.ifBlank { stringResource(R.string.ai_field_unset) },
                        showChevron = true,
                        onClick = { showModelSheet = true },
                    )
                }
                item { shape ->
                    val thinkingSummary = if (config.thinkingEnabled) {
                        stringResource(R.string.ai_thinking_summary_on)
                    } else {
                        stringResource(
                            R.string.ai_thinking_summary_off,
                            stringResource(config.effectiveThinkingOffMode.labelRes()),
                        )
                    }
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_thinking_title),
                        icon = XmIcons.Outlined.AutoAwesome,
                        tone = SettingsTone.Book,
                        supporting = thinkingSummary,
                        showChevron = true,
                        onClick = { showThinkingSheet = true },
                    )
                }
                item { shape ->
                    val statusTone = when {
                        testError != null -> SettingsTone.Danger
                        stillThinkingWarning -> SettingsTone.Amber
                        config.hasValidConnection && config.lastTestLatencyMs != null -> SettingsTone.Listen
                        else -> SettingsTone.Neutral
                    }
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_status_title),
                        icon = if (testError != null) XmIcons.Outlined.ErrorOutline else XmIcons.Outlined.CloudUpload,
                        tone = statusTone,
                        supporting = connSupporting,
                        onClick = if (config.hasValidConnection && !testing) ({ runConnectionTest() }) else null,
                        trailing = {
                            if (testing) {
                                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                }
                            } else {
                                SettingsPillButton(
                                    label = stringResource(R.string.ai_action_test),
                                    enabled = config.hasValidConnection,
                                    onClick = ::runConnectionTest,
                                )
                            }
                        },
                    )
                }
            }

            SplicedSettingsGroup(R.string.ai_section_features) {
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_voice_pool_title),
                        icon = XmIcons.Outlined.RecordVoiceOver,
                        tone = SettingsTone.Book,
                        supporting = voicePoolSummary,
                        showChevron = true,
                        onClick = onOpenVoicePool,
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_asr_auto_title),
                        icon = XmIcons.Outlined.Lyrics,
                        tone = SettingsTone.Listen,
                        supporting = stringResource(R.string.ai_asr_auto_hint),
                        checked = config.asrRefineAutoEnabled,
                        onClick = { store.update { it.copy(asrRefineAutoEnabled = !it.asrRefineAutoEnabled) } },
                        trailing = { XmSwitch(checked = config.asrRefineAutoEnabled, onCheckedChange = null) },
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.ai_purify_feature_title),
                        icon = XmIcons.Outlined.AutoAwesome,
                        tone = SettingsTone.Amber,
                        supporting = stringResource(R.string.ai_purify_feature_hint),
                        checked = config.smartPurifyEnabled,
                        onClick = { store.update { it.copy(smartPurifyEnabled = !it.smartPurifyEnabled) } },
                        trailing = { XmSwitch(checked = config.smartPurifyEnabled, onCheckedChange = null) },
                    )
                }
            }
        }
    }

    if (showProviderDialog) {
        SettingsChoiceDialog(
            title = stringResource(R.string.ai_provider_title),
            options = AiProviderType.entries.map { type ->
                SettingsChoiceOption(
                    value = type,
                    label = stringResource(type.labelRes()),
                )
            },
            selected = config.provider,
            onSelect = { type ->
                resetTestFeedback()
                client.clearThinkingCache()
                store.update { it.withProvider(type) }
                showProviderDialog = false
            },
            onDismiss = { showProviderDialog = false },
        )
    }

    if (showUrlDialog) {
        AiTextInputDialog(
            title = stringResource(R.string.ai_base_url_title),
            label = stringResource(R.string.ai_base_url_label),
            placeholder = config.provider.exampleBaseUrl,
            initial = config.baseUrl,
            secret = false,
            onDismiss = { showUrlDialog = false },
            onSave = { value ->
                val trimmed = value.trim()
                resetTestFeedback()
                client.clearThinkingCache()
                store.update { cur ->
                    val changed = trimmed != cur.baseUrl.trim()
                    cur.copy(
                        baseUrl = trimmed,
                        cachedModels = if (changed) emptyList() else cur.cachedModels,
                        lastTestLatencyMs = if (changed) null else cur.lastTestLatencyMs,
                    )
                }
                showUrlDialog = false
            },
        )
    }

    if (showKeyDialog) {
        AiTextInputDialog(
            title = stringResource(R.string.ai_api_key_title),
            label = stringResource(config.provider.labelRes()),
            placeholder = stringResource(R.string.ai_api_key_placeholder),
            initial = config.apiKey,
            secret = true,
            onDismiss = { showKeyDialog = false },
            onSave = { value ->
                val trimmed = value.trim()
                resetTestFeedback()
                store.update { cur ->
                    val changed = trimmed != cur.apiKey.trim()
                    cur.copy(
                        apiKey = trimmed,
                        lastTestLatencyMs = if (changed) null else cur.lastTestLatencyMs,
                    )
                }
                showKeyDialog = false
            },
        )
    }

    if (showModelSheet) {
        AiModelPickerSheet(
            config = config,
            client = client,
            onSaveModels = { models ->
                store.update { it.copy(cachedModels = models) }
            },
            onDismiss = { showModelSheet = false },
            onSelect = { model ->
                val trimmed = model.trim()
                resetTestFeedback()
                client.clearThinkingCache()
                store.update { cur ->
                    val changed = trimmed != cur.model.trim()
                    cur.copy(
                        model = trimmed,
                        lastTestLatencyMs = if (changed) null else cur.lastTestLatencyMs,
                    )
                }
                showModelSheet = false
            },
        )
    }

    if (showThinkingSheet) {
        AiThinkingSheet(
            config = config,
            onDismiss = { showThinkingSheet = false },
            onSave = { enabled, offMode, customJson ->
                resetTestFeedback()
                client.clearThinkingCache()
                store.update { cur ->
                    cur.copy(
                        thinkingEnabled = enabled,
                        thinkingOffMode = offMode,
                        thinkingCustomJson = customJson.trim(),
                        lastTestLatencyMs = null,
                    )
                }
                showThinkingSheet = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiThinkingSheet(
    config: AiConfig,
    onDismiss: () -> Unit,
    onSave: (enabled: Boolean, offMode: AiThinkingOffMode, customJson: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animations = rememberAnimationsEnabled()

    var enabled by remember(config) { mutableStateOf(config.thinkingEnabled) }
    var offMode by remember(config) { mutableStateOf(config.effectiveThinkingOffMode) }
    var customJson by remember(config) { mutableStateOf(config.thinkingCustomJson) }

    val availableModes = remember(config.provider) {
        when (config.provider) {
            AiProviderType.OpenAI -> listOf(
                AiThinkingOffMode.Auto,
                AiThinkingOffMode.ReasoningEffortNone,
                AiThinkingOffMode.ReasoningEffortOff,
                AiThinkingOffMode.ThinkingDisabled,
                AiThinkingOffMode.EnableThinkingFalse,
                AiThinkingOffMode.ReasoningEnabledFalse,
                AiThinkingOffMode.None,
                AiThinkingOffMode.Custom,
            )
            AiProviderType.Anthropic -> listOf(
                AiThinkingOffMode.Auto,
                AiThinkingOffMode.ThinkingDisabled,
                AiThinkingOffMode.None,
                AiThinkingOffMode.Custom,
            )
        }
    }
    val customValid = AiConfig.parseCustomThinkingJson(customJson) != null
    val canSave = enabled || offMode != AiThinkingOffMode.Custom || customValid
    val scrollState = rememberScrollState()

    FloatingSheet(
        onDismiss = onDismiss,
        verticalSpacing = 12.dp,
    ) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.ai_thinking_title),
            onDismiss = dismiss,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .softPanelEdges(scrollState)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .quietClickable(role = Role.Switch) { enabled = !enabled },
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHigh,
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
                            text = stringResource(R.string.ai_thinking_title),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.ai_thinking_hint),
                            fontSize = 12.5.sp,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    XmSwitch(checked = enabled, onCheckedChange = null)
                }
            }

            AnimatedVisibility(
                visible = !enabled,
                enter = if (animations) {
                    fadeIn(motion.fastEffectsSpec()) + expandVertically(motion.defaultSpatialSpec())
                } else {
                    fadeIn(androidx.compose.animation.core.snap())
                },
                exit = if (animations) {
                    fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.defaultSpatialSpec())
                } else {
                    fadeOut(androidx.compose.animation.core.snap())
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ai_thinking_off_section),
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant,
                    )
                    availableModes.forEach { mode ->
                        val selected = offMode == mode
                        val subtitle = if (mode == AiThinkingOffMode.Auto) {
                            stringResource(R.string.ai_thinking_mode_auto_hint)
                        } else {
                            null
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .quietClickable(role = Role.RadioButton) { offMode = mode },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(mode.labelRes()),
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                    )
                                    if (subtitle != null) {
                                        Text(
                                            text = subtitle,
                                            fontSize = 12.sp,
                                            color = if (selected) {
                                                colors.onPrimaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                colors.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                                SettingsRadioDot(selected = selected)
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = offMode == AiThinkingOffMode.Custom,
                        enter = if (animations) {
                            fadeIn(motion.fastEffectsSpec()) + expandVertically(motion.defaultSpatialSpec())
                        } else {
                            fadeIn(androidx.compose.animation.core.snap())
                        },
                        exit = if (animations) {
                            fadeOut(motion.fastEffectsSpec()) + shrinkVertically(motion.defaultSpatialSpec())
                        } else {
                            fadeOut(androidx.compose.animation.core.snap())
                        },
                    ) {
                        val showInvalid = customJson.isNotBlank() && !customValid
                        XmTextField(
                            value = customJson,
                            onValueChange = { customJson = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            label = stringResource(R.string.ai_thinking_custom_label),
                            placeholder = stringResource(R.string.ai_thinking_custom_placeholder),
                            supportingText = stringResource(
                                if (showInvalid) R.string.ai_thinking_custom_invalid else R.string.ai_thinking_custom_hint,
                            ),
                            isError = showInvalid,
                            minLines = 3,
                            maxLines = 5,
                            autoCorrect = false,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsPillButton(
                label = stringResource(R.string.action_cancel),
                neutral = true,
                onClick = dismiss,
            )
            SettingsPillButton(
                label = stringResource(R.string.purify_save),
                primary = true,
                enabled = canSave,
                onClick = { onSave(enabled, offMode, customJson) },
            )
        }
    }
}

@Composable
private fun AiTextInputDialog(
    title: String,
    label: String,
    placeholder: String,
    initial: String,
    secret: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial) }
    var visible by remember { mutableStateOf(!secret) }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            XmTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                label = label,
                placeholder = placeholder,
                maxLines = 1,
                autoCorrect = false,
                imeAction = ImeAction.Done,
                onImeAction = { onSave(text) },
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = if (secret) ({
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            imageVector = if (visible) XmIcons.Outlined.VisibilityOff else XmIcons.Outlined.Visibility,
                            contentDescription = null,
                        )
                    }
                }) else null,
            )
        },
        dismissButton = {
            SettingsPillButton(
                label = stringResource(R.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SettingsPillButton(
                label = stringResource(R.string.purify_save),
                primary = true,
                onClick = { onSave(text) },
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiModelPickerSheet(
    config: AiConfig,
    client: LlmClient,
    onSaveModels: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val snackbar = LocalAppSnackbar.current
    val colors = MaterialTheme.colorScheme

    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val cachedModels = config.cachedModels

    val visibleModels = remember(cachedModels, input) {
        val q = input.trim()
        if (q.isEmpty()) cachedModels
        else cachedModels.filter { it.contains(q, ignoreCase = true) }
    }

    fun refreshModels() {
        if (loading || config.effectiveBaseUrl.isBlank()) return
        loading = true
        scope.launch {
            val res = client.listModels(config)
            loading = false
            res.onSuccess { list ->
                onSaveModels(list)
                if (list.isEmpty()) {
                    snackbar?.showSnackbar(resources.getString(R.string.ai_models_empty))
                } else {
                    snackbar?.showSnackbar(resources.getString(R.string.ai_models_fetched_count, list.size))
                }
            }.onFailure { err ->
                val detail = err.message?.trim()?.take(80).orEmpty()
                snackbar?.showSnackbar(
                    if (detail.isNotBlank()) {
                        resources.getString(R.string.ai_models_fetch_failed_detail, detail)
                    } else {
                        resources.getString(R.string.ai_models_fetch_failed)
                    },
                )
            }
        }
    }

    FloatingSheet(
        onDismiss = onDismiss,
        verticalSpacing = 12.dp,
    ) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.ai_model_picker_title),
            onDismiss = dismiss,
            action = {
                if (loading) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                } else {
                    IconButton(
                        enabled = config.effectiveBaseUrl.isNotBlank(),
                        onClick = ::refreshModels,
                    ) {
                        Icon(XmIcons.Outlined.Refresh, contentDescription = stringResource(R.string.ai_action_fetch_models))
                    }
                }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            XmInlineTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = stringResource(R.string.ai_model_input_placeholder),
                autoCorrect = false,
                imeAction = ImeAction.Done,
                onImeAction = { if (input.isNotBlank()) onSelect(input) },
            )
            XmInlineActionButton(
                label = stringResource(R.string.action_confirm),
                primary = true,
                enabled = input.isNotBlank(),
                onClick = { onSelect(input) },
            )
        }

        if (cachedModels.isEmpty() && config.effectiveBaseUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                SettingsPillButton(
                    label = stringResource(R.string.ai_action_fetch_models),
                    enabled = !loading,
                    onClick = ::refreshModels,
                )
            }
        } else if (visibleModels.isNotEmpty()) {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .softPanelEdges(listState),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(visibleModels, key = { it }) { modelId ->
                    val selected = modelId == config.effectiveModel
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .quietClickable(role = Role.RadioButton) { onSelect(modelId) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = modelId,
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            SettingsRadioDot(selected = selected)
                        }
                    }
                }
            }
        }
    }
}
