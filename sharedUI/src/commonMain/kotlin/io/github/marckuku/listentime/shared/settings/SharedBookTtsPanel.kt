package io.github.marckuku.listentime.shared.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.ReaderSettings
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.book.narration.ExtraVoiceMode
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.VoicePoolConfig
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.book.SharedBookNarrationCoordinator
import io.github.marckuku.listentime.shared.book.SharedHttpTtsRefreshSummary
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_title
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_http
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_system
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_clear_slot
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_confirm_count
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_section
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_split
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_unified
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_follow_default
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_picker_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_title
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_female_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_female_main
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_male_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_male_main
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_narrator
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_unified_extra
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_paste
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_url
import io.github.marckuku.listentime.shared.generated.resources.book_tts_ai_unconfigured_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_auto_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_http
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_system
import io.github.marckuku.listentime.shared.generated.resources.book_tts_export_copied
import io.github.marckuku.listentime.shared.generated.resources.book_tts_follow_page
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_clear_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_clear_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_content_type_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_content_type_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_copy_config
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_delete_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_delete_used_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_edit
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_emotion_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_emotion_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_export_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_header_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_header_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_done
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_none
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_paste_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_url_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_url_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_url_optional_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_more
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_name_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_name_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_new
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_pick_speaker
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_rate_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_rate_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_diff
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_diff_reset
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_no_change
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_updated
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_search
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_section
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_section_count
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_summary
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_url_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_url_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_import
import io.github.marckuku.listentime.shared.generated.resources.book_tts_pitch
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_sample
import io.github.marckuku.listentime.shared.generated.resources.book_tts_search_voice
import io.github.marckuku.listentime.shared.generated.resources.book_tts_settings_title
import io.github.marckuku.listentime.shared.generated.resources.book_tts_speed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_voice
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_voice_empty
import io.github.marckuku.listentime.shared.generated.resources.purify_delete
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class VoicePoolSlot {
    Narrator,
    MaleMain,
    FemaleMain,
    MaleExtra,
    FemaleExtra,
    UnifiedExtra,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SharedBookTtsSubPage(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator?,
    settings: ReaderSettings,
    httpSources: List<HttpTtsSource>,
    onBack: () -> Unit,
    onUpdateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val voicesState = narration?.availableVoices?.collectAsState()
    val voices = voicesState?.value.orEmpty()
    val narrationState = narration?.state?.collectAsState()?.value
    val configVersion by graph.books.httpTtsConfigVersion.collectAsState()
    val voicePool by graph.books.voicePool.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var voiceQuery by rememberSaveable { mutableStateOf("") }
    var httpQuery by rememberSaveable { mutableStateOf("") }
    var busyRefresh by remember { mutableStateOf(false) }

    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var creatingNewSource by remember { mutableStateOf(false) }
    var speakerPickerSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var deletingSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }
    var editingPoolSlot by remember { mutableStateOf<VoicePoolSlot?>(null) }

    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)
    val copiedText = stringResource(Res.string.book_tts_export_copied)
    val hasLinkedSources = remember(httpSources) { httpSources.any { it.hasImportUrl() } }

    LaunchedEffect(narration) {
        narration?.refreshVoices()
    }

    val filteredVoices = remember(voices, voiceQuery) {
        val q = voiceQuery.trim()
        if (q.isEmpty()) voices else voices.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                it.name.contains(q, ignoreCase = true) ||
                it.localeTag.contains(q, ignoreCase = true)
        }
    }

    val filteredHttpSources = remember(httpSources, httpQuery, configVersion) {
        val q = httpQuery.trim()
        if (q.isEmpty()) httpSources else httpSources.filter { src ->
            src.name.contains(q, ignoreCase = true) ||
                src.speakers.any { sp -> sp.speakerName.contains(q, ignoreCase = true) }
        }
    }

    suspend fun formatRefreshMessage(summary: SharedHttpTtsRefreshSummary): String = when {
        !summary.changed -> getString(Res.string.book_tts_http_refresh_no_change)
        summary.resetBindings > 0 -> getString(
            Res.string.book_tts_http_refresh_diff_reset,
            summary.addedVoices,
            summary.removedVoices,
            summary.resetBindings,
        )
        summary.addedVoices > 0 || summary.removedVoices > 0 -> getString(
            Res.string.book_tts_http_refresh_diff,
            summary.addedVoices,
            summary.removedVoices,
        )
        else -> getString(Res.string.book_tts_http_refresh_updated)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = LocalSharedBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                text = stringResource(Res.string.book_tts_settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (narrationState?.previewing == true) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_tts_stop),
                    onClick = { narration.stopPreview() },
                )
            }
        }

        statusBanner?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { statusBanner = null }, modifier = Modifier.size(26.dp)) {
                        Icon(
                            SharedIcons.Outlined.Close,
                            contentDescription = stringResource(Res.string.action_close),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // 1. Engine mode + Rate/Pitch + Read-aloud toggles
        SharedSplicedSettingsGroup {
            item { shape ->
                Surface(shape = shape, color = palette.cardSurface, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.padding(14.dp)) {
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.book_tts_engine_system),
                                stringResource(Res.string.book_tts_engine_http),
                            ),
                            selected = if (settings.ttsEngineType == TtsEngineType.System) 0 else 1,
                            onSelect = { idx ->
                                val nextType = if (idx == 0) TtsEngineType.System else TtsEngineType.Http
                                if (narration != null) {
                                    narration.setEngineType(nextType)
                                } else {
                                    onUpdateSettings { it.copy(ttsEngineType = nextType) }
                                }
                            },
                        )
                    }
                }
            }
            item { shape ->
                Surface(shape = shape, color = palette.cardSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val ttsSpeedLabel = stringResource(Res.string.book_tts_speed)
                        val ttsSpeedValue = "${formatOneDecimalTts(settings.ttsSpeechRate.toDouble())}×" // ui-text: data
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = ttsSpeedLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(text = ttsSpeedValue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        SharedThinSlider(
                            value = settings.ttsSpeechRate,
                            onValueChange = { r ->
                                if (narration != null) {
                                    narration.setSpeechRate(r)
                                } else {
                                    onUpdateSettings { it.copy(ttsSpeechRate = r.coerceIn(0.5f, 3.0f)) }
                                }
                            },
                            valueRange = 0.5f..3.0f,
                            label = ttsSpeedLabel,
                        )
                        val ttsPitchLabel = stringResource(Res.string.book_tts_pitch)
                        val ttsPitchValue = "${formatOneDecimalTts(settings.ttsPitch.toDouble())}×" // ui-text: data
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = ttsPitchLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(text = ttsPitchValue, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        SharedThinSlider(
                            value = settings.ttsPitch,
                            onValueChange = { p -> onUpdateSettings { it.copy(ttsPitch = p.coerceIn(0.5f, 2.0f)) } },
                            valueRange = 0.5f..2.0f,
                            label = ttsPitchLabel,
                        )
                    }
                }
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Tune,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.book_tts_auto_next_chapter),
                    checked = settings.ttsAutoNextChapter,
                    onClick = { onUpdateSettings { it.copy(ttsAutoNextChapter = !it.ttsAutoNextChapter) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = settings.ttsAutoNextChapter,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(ttsAutoNextChapter = on) } },
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.MenuBook,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.book_tts_follow_page),
                    checked = settings.ttsFollowPage,
                    onClick = { onUpdateSettings { it.copy(ttsFollowPage = !it.ttsFollowPage) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = settings.ttsFollowPage,
                            onCheckedChange = { on -> onUpdateSettings { it.copy(ttsFollowPage = on) } },
                        )
                    },
                )
            }
        }

        // 2. System TTS voice list + search + audition
        if (settings.ttsEngineType == TtsEngineType.System) {
            SharedSplicedSettingsGroup(label = stringResource(Res.string.book_tts_system_voice)) {
                if (voices.size > 6) {
                    item { shape ->
                        Surface(shape = shape, color = palette.cardSurface, modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                SharedXmTextField(
                                    value = voiceQuery,
                                    onValueChange = { voiceQuery = it },
                                    placeholder = stringResource(Res.string.book_tts_search_voice),
                                    leadingIcon = SharedIcons.Outlined.Search,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                item { shape ->
                    val defaultSelected = settings.ttsSystemVoiceName.isBlank()
                    val isPreviewingDefault = narrationState?.previewing == true && narrationState.previewKey == "sys:"
                    SystemVoiceSelectableRow(
                        shape = shape,
                        title = stringResource(Res.string.book_tts_system_default),
                        subtitle = null,
                        selected = defaultSelected,
                        previewing = isPreviewingDefault,
                        canPreview = narration != null,
                        onSelect = {
                            if (narration != null) narration.selectSystemVoice("")
                            else onUpdateSettings { it.copy(ttsEngineType = TtsEngineType.System, ttsSystemVoiceName = "") }
                        },
                        onPreview = {
                            narration?.previewSystemVoice("", sampleText) { err ->
                                statusBanner = "$previewFailedPrefix · $err" // ui-text: data
                            }
                        },
                    )
                }
                if (filteredVoices.isEmpty()) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            title = stringResource(
                                if (voices.isEmpty()) Res.string.book_tts_system_voice_empty else Res.string.book_tts_http_search_empty,
                            ),
                        )
                    }
                } else {
                    filteredVoices.take(40).forEach { voice ->
                        item { shape ->
                            val isSelected = settings.ttsSystemVoiceName == voice.name
                            val isPreviewingThis = narrationState?.previewing == true && narrationState.previewKey == "sys:${voice.name}"
                            SystemVoiceSelectableRow(
                                shape = shape,
                                title = voice.displayName,
                                subtitle = voice.localeTag.takeIf { it.isNotBlank() },
                                selected = isSelected,
                                previewing = isPreviewingThis,
                                canPreview = narration != null,
                                onSelect = {
                                    if (narration != null) narration.selectSystemVoice(voice.name)
                                    else onUpdateSettings { it.copy(ttsEngineType = TtsEngineType.System, ttsSystemVoiceName = voice.name) }
                                },
                                onPreview = {
                                    narration?.previewSystemVoice(voice.name, sampleText) { err ->
                                        statusBanner = "$previewFailedPrefix · $err" // ui-text: data
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        // 3. HTTP TTS sources management (import, new, refresh, export, clear, speaker picker, audition)
        val httpSectionTitle = if (httpSources.isNotEmpty()) {
            stringResource(Res.string.book_tts_http_section_count, httpSources.size)
        } else {
            stringResource(Res.string.book_tts_http_section)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_tts_import),
                    primary = true,
                    onClick = { showImportDialog = true },
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_tts_http_new),
                    onClick = {
                        creatingNewSource = true
                        editingSource = HttpTtsSource()
                    },
                )
                if (hasLinkedSources) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.book_tts_http_refresh_all),
                        enabled = !busyRefresh,
                        onClick = {
                            busyRefresh = true
                            scope.launch {
                                val res = graph.books.refreshAllHttpTtsUrls()
                                busyRefresh = false
                                statusBanner = res.fold(
                                    onSuccess = { summary -> formatRefreshMessage(summary) },
                                    onFailure = { err ->
                                        "${getString(Res.string.book_tts_http_refresh_failed)} · ${err.message.orEmpty()}" // ui-text: data
                                    },
                                )
                                narration?.onHttpTtsConfigChanged()
                            }
                        },
                    )
                }
                if (httpSources.isNotEmpty()) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.book_tts_http_export_all),
                        onClick = {
                            val json = graph.books.exportHttpTtsSources()
                            clipboard.setText(AnnotatedString(json))
                            statusBanner = copiedText
                        },
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.book_tts_http_clear_all),
                        onClick = { showClearAllDialog = true },
                    )
                }
            }

            SharedSplicedSettingsGroup(label = httpSectionTitle) {
                if (httpSources.size > 4) {
                    item { shape ->
                        Surface(shape = shape, color = palette.cardSurface, modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                SharedXmTextField(
                                    value = httpQuery,
                                    onValueChange = { httpQuery = it },
                                    placeholder = stringResource(Res.string.book_tts_http_search),
                                    leadingIcon = SharedIcons.Outlined.Search,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                if (filteredHttpSources.isEmpty()) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            title = stringResource(
                                if (httpSources.isEmpty()) Res.string.book_tts_http_empty else Res.string.book_tts_http_search_empty,
                            ),
                        )
                    }
                } else {
                    filteredHttpSources.forEach { src ->
                        item { shape ->
                            val isSelected = settings.ttsEngineType == TtsEngineType.Http && settings.ttsHttpSourceId == src.id
                            val activeSpeaker = remember(src, configVersion) { src.activeSpeaker() }
                            val activeEmotion = remember(src, configVersion) { src.activeEmotion() }
                            val previewKey = "http:${src.id}:"
                            val isPreviewingThis = narrationState?.previewing == true && narrationState.previewKey == previewKey
                            var showRowMenu by remember(src.id) { mutableStateOf(false) }

                            Surface(
                                shape = shape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else palette.cardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable {
                                        if (narration != null) {
                                            narration.selectHttpTtsSource(src.id)
                                        } else {
                                            onUpdateSettings {
                                                it.copy(ttsEngineType = TtsEngineType.Http, ttsHttpSourceId = src.id)
                                            }
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) SharedIcons.Outlined.Check else SharedIcons.Outlined.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = src.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sub = buildString {
                                            if (activeSpeaker != null) {
                                                append(stringResource(Res.string.book_tts_http_speaker_summary, activeSpeaker.speakerName))
                                                if (activeEmotion != null) {
                                                    append(" · ") // ui-text: data
                                                    append(activeEmotion.emotionName)
                                                }
                                            } else {
                                                append(src.url.take(56))
                                            }
                                        }
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    if (src.hasSpeakers() || src.emotions.isNotEmpty()) {
                                        SharedSettingsPillButton(
                                            label = stringResource(Res.string.book_tts_http_pick_speaker),
                                            onClick = { speakerPickerSource = src },
                                        )
                                    }

                                    if (narration != null) {
                                        IconButton(
                                            onClick = {
                                                narration.previewHttpTts(
                                                    source = src,
                                                    sampleText = sampleText,
                                                    onError = { err ->
                                                        statusBanner = "$previewFailedPrefix · $err" // ui-text: data
                                                    },
                                                )
                                            },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewingThis) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                                contentDescription = stringResource(
                                                    if (isPreviewingThis) Res.string.book_tts_stop else Res.string.book_tts_preview,
                                                ),
                                                tint = if (isPreviewingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }

                                    Box {
                                        IconButton(
                                            onClick = { showRowMenu = true },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                SharedIcons.Outlined.MoreVert,
                                                contentDescription = stringResource(Res.string.book_tts_http_more),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        SharedMenu(
                                            expanded = showRowMenu,
                                            onDismissRequest = { showRowMenu = false },
                                        ) {
                                            if (src.hasImportUrl()) {
                                                SharedMenuItem(
                                                    text = stringResource(Res.string.book_tts_http_refresh),
                                                    icon = SharedIcons.Outlined.Refresh,
                                                    onClick = {
                                                        showRowMenu = false
                                                        busyRefresh = true
                                                        scope.launch {
                                                            val res = graph.books.refreshHttpTtsSource(src.id)
                                                            busyRefresh = false
                                                            statusBanner = res.fold(
                                                                onSuccess = { summary -> formatRefreshMessage(summary) },
                                                                onFailure = { err ->
                                                                    "${getString(Res.string.book_tts_http_refresh_failed)} · ${err.message.orEmpty()}" // ui-text: data
                                                                },
                                                            )
                                                            narration?.onHttpTtsConfigChanged()
                                                        }
                                                    },
                                                )
                                            }
                                            SharedMenuItem(
                                                text = stringResource(Res.string.book_tts_http_edit),
                                                icon = SharedIcons.Outlined.Edit,
                                                onClick = {
                                                    showRowMenu = false
                                                    creatingNewSource = false
                                                    editingSource = src
                                                },
                                            )
                                            SharedMenuItem(
                                                text = stringResource(Res.string.book_tts_http_copy_config),
                                                icon = SharedIcons.Outlined.ContentPaste,
                                                onClick = {
                                                    showRowMenu = false
                                                    val json = graph.books.exportHttpTtsSources(setOf(src.id))
                                                    clipboard.setText(AnnotatedString(json))
                                                    statusBanner = copiedText
                                                },
                                            )
                                            SharedMenuItem(
                                                text = stringResource(Res.string.purify_delete),
                                                icon = SharedIcons.Outlined.Delete,
                                                destructive = true,
                                                onClick = {
                                                    showRowMenu = false
                                                    deletingSource = src
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. AI Multi-role narration + Global Voice Pool
        SharedSplicedSettingsGroup(label = stringResource(Res.string.ai_voice_pool_title)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.ai_multi_role_title),
                    supporting = if (aiConfig.isConfigured) {
                        stringResource(Res.string.ai_multi_role_hint)
                    } else {
                        stringResource(Res.string.book_tts_ai_unconfigured_hint)
                    },
                    checked = aiConfig.multiRoleEnabled,
                    onClick = {
                        graph.aiSettings.update { it.copy(multiRoleEnabled = !it.multiRoleEnabled) }
                    },
                    trailing = {
                        SharedXmSwitch(
                            checked = aiConfig.multiRoleEnabled,
                            onCheckedChange = { enabled ->
                                graph.aiSettings.update { it.copy(multiRoleEnabled = enabled) }
                            },
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.RecordVoiceOver,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.ai_voice_slot_narrator),
                    endValue = voiceRefDisplay(voicePool.narrator, stringResource(Res.string.ai_voice_follow_default)),
                    showChevron = true,
                    onClick = { editingPoolSlot = VoicePoolSlot.Narrator },
                )
            }
            item { shape ->
                val countLabel = if (voicePool.maleMainVoices.isEmpty()) {
                    stringResource(Res.string.ai_voice_follow_default)
                } else {
                    voicePool.maleMainVoices.joinToString(" / ") { it.label.ifBlank { it.systemVoiceName } }
                }
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Person,
                    tone = SharedSettingsTone.Listen,
                    title = stringResource(Res.string.ai_voice_slot_male_main),
                    supporting = countLabel,
                    showChevron = true,
                    onClick = { editingPoolSlot = VoicePoolSlot.MaleMain },
                )
            }
            item { shape ->
                val countLabel = if (voicePool.femaleMainVoices.isEmpty()) {
                    stringResource(Res.string.ai_voice_follow_default)
                } else {
                    voicePool.femaleMainVoices.joinToString(" / ") { it.label.ifBlank { it.systemVoiceName } }
                }
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Person,
                    tone = SharedSettingsTone.Music,
                    title = stringResource(Res.string.ai_voice_slot_female_main),
                    supporting = countLabel,
                    showChevron = true,
                    onClick = { editingPoolSlot = VoicePoolSlot.FemaleMain },
                )
            }
            item { shape ->
                Surface(shape = shape, color = palette.cardSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.ai_voice_extra_section),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.ai_voice_extra_split),
                                stringResource(Res.string.ai_voice_extra_unified),
                            ),
                            selected = if (voicePool.extraVoiceMode == ExtraVoiceMode.SplitByGender) 0 else 1,
                            onSelect = { idx ->
                                val mode = if (idx == 0) ExtraVoiceMode.SplitByGender else ExtraVoiceMode.Unified
                                graph.books.updateVoicePool { it.copy(extraVoiceMode = mode) }
                            },
                        )
                    }
                }
            }
            if (voicePool.extraVoiceMode == ExtraVoiceMode.SplitByGender) {
                item { shape ->
                    SharedSplicedSettingsRow(
                        shape = shape,
                        title = stringResource(Res.string.ai_voice_slot_male_extra),
                        endValue = voiceRefDisplay(voicePool.maleExtraVoice, stringResource(Res.string.ai_voice_follow_default)),
                        showChevron = true,
                        onClick = { editingPoolSlot = VoicePoolSlot.MaleExtra },
                    )
                }
                item { shape ->
                    SharedSplicedSettingsRow(
                        shape = shape,
                        title = stringResource(Res.string.ai_voice_slot_female_extra),
                        endValue = voiceRefDisplay(voicePool.femaleExtraVoice, stringResource(Res.string.ai_voice_follow_default)),
                        showChevron = true,
                        onClick = { editingPoolSlot = VoicePoolSlot.FemaleExtra },
                    )
                }
            } else {
                item { shape ->
                    SharedSplicedSettingsRow(
                        shape = shape,
                        title = stringResource(Res.string.ai_voice_slot_unified_extra),
                        endValue = voiceRefDisplay(voicePool.unifiedExtraVoice, stringResource(Res.string.ai_voice_follow_default)),
                        showChevron = true,
                        onClick = { editingPoolSlot = VoicePoolSlot.UnifiedExtra },
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        HttpTtsImportDialog(
            onDismiss = { showImportDialog = false },
            onImportText = { raw ->
                val res = graph.books.importHttpTtsFromText(raw)
                scope.launch {
                    statusBanner = if (res.totalImported > 0) {
                        getString(Res.string.book_tts_http_import_done, res.totalImported, res.added, res.updated)
                    } else {
                        getString(Res.string.book_tts_http_import_none)
                    }
                }
                showImportDialog = false
            },
            onImportUrl = { url, onDone ->
                scope.launch {
                    val res = graph.books.importHttpTtsFromUrl(url)
                    statusBanner = res.fold(
                        onSuccess = { outcome ->
                            if (outcome.totalImported > 0) {
                                getString(Res.string.book_tts_http_import_done, outcome.totalImported, outcome.added, outcome.updated)
                            } else {
                                getString(Res.string.book_tts_http_import_none)
                            }
                        },
                        onFailure = { err ->
                            "${getString(Res.string.book_tts_http_refresh_failed)} · ${err.message.orEmpty()}" // ui-text: data
                        },
                    )
                    onDone()
                    showImportDialog = false
                }
            },
        )
    }

    editingSource?.let { initial ->
        HttpTtsEditDialog(
            initial = initial,
            isNew = creatingNewSource,
            onDismiss = { editingSource = null },
            onSave = { updated ->
                graph.books.saveHttpTtsSource(updated)
                narration?.onHttpTtsConfigChanged()
                editingSource = null
            },
        )
    }

    speakerPickerSource?.let { src ->
        val freshSrc = httpSources.firstOrNull { it.id == src.id } ?: src
        HttpTtsSpeakerPickerDialog(
            source = freshSrc,
            configVersion = configVersion,
            narration = narration,
            sampleText = sampleText,
            onSelectSpeaker = { toneId ->
                graph.books.selectHttpTtsSpeaker(freshSrc, toneId)
                narration?.onHttpTtsConfigChanged()
            },
            onSelectEmotion = { tag ->
                graph.books.selectHttpTtsEmotion(freshSrc, tag)
                narration?.onHttpTtsConfigChanged()
            },
            onPreviewError = { err ->
                statusBanner = "$previewFailedPrefix · $err" // ui-text: data
            },
            onDismiss = { speakerPickerSource = null },
        )
    }

    deletingSource?.let { target ->
        val usedByMultiRole = remember(target.id) { graph.books.isHttpTtsSourceUsedByMultiRole(target.id) }
        XmAlertDialog(
            onDismissRequest = { deletingSource = null },
            title = { Text(stringResource(Res.string.purify_delete)) },
            text = {
                Text(
                    stringResource(
                        if (usedByMultiRole) Res.string.book_tts_http_delete_used_confirm else Res.string.book_tts_http_delete_confirm,
                        target.name,
                    ),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { deletingSource = null },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_delete),
                    primary = true,
                    onClick = {
                        graph.books.deleteHttpTtsSource(target.id)
                        narration?.onHttpTtsConfigChanged()
                        deletingSource = null
                    },
                )
            },
        )
    }

    if (showClearAllDialog) {
        XmAlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text(stringResource(Res.string.book_tts_http_clear_all)) },
            text = { Text(stringResource(Res.string.book_tts_http_clear_confirm, httpSources.size)) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { showClearAllDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_clear),
                    primary = true,
                    onClick = {
                        graph.books.clearHttpTtsSources()
                        narration?.onHttpTtsConfigChanged()
                        showClearAllDialog = false
                    },
                )
            },
        )
    }

    editingPoolSlot?.let { slot ->
        VoicePoolSlotPickerDialog(
            slot = slot,
            pool = voicePool,
            voices = voices,
            httpSources = httpSources,
            onDismiss = { editingPoolSlot = null },
            onSaveSingle = { picked ->
                graph.books.updateVoicePool { cur ->
                    when (slot) {
                        VoicePoolSlot.Narrator -> cur.copy(narrator = picked)
                        VoicePoolSlot.MaleExtra -> cur.copy(maleExtraVoice = picked)
                        VoicePoolSlot.FemaleExtra -> cur.copy(femaleExtraVoice = picked)
                        VoicePoolSlot.UnifiedExtra -> cur.copy(unifiedExtraVoice = picked)
                        else -> cur
                    }
                }
                editingPoolSlot = null
            },
            onSaveMulti = { pickedList ->
                when (slot) {
                    VoicePoolSlot.MaleMain -> graph.books.updateVoicePool(syncGenderHint = RoleGender.Male) {
                        it.copy(maleMainVoices = pickedList)
                    }
                    VoicePoolSlot.FemaleMain -> graph.books.updateVoicePool(syncGenderHint = RoleGender.Female) {
                        it.copy(femaleMainVoices = pickedList)
                    }
                    else -> Unit
                }
                editingPoolSlot = null
            },
        )
    }
}

@Composable
private fun SystemVoiceSelectableRow(
    shape: androidx.compose.ui.graphics.Shape,
    title: String,
    subtitle: String?,
    selected: Boolean,
    previewing: Boolean,
    canPreview: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else palette.cardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .sharedQuietClickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (selected) SharedIcons.Outlined.Check else SharedIcons.Outlined.VolumeUp,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canPreview) {
                IconButton(onClick = onPreview, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                        contentDescription = stringResource(if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview),
                        tint = if (previewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HttpTtsImportDialog(
    onDismiss: () -> Unit,
    onImportText: (String) -> Unit,
    onImportUrl: (String, () -> Unit) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(0) } // 0 = URL, 1 = Paste JSON
    var urlText by rememberSaveable { mutableStateOf("") }
    var rawJson by rememberSaveable { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }

    XmAlertDialog(
        onDismissRequest = { if (!importing) onDismiss() },
        title = { Text(stringResource(Res.string.book_tts_import)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SharedSlidingSegments(
                    labels = listOf(
                        stringResource(Res.string.book_sources_import_url),
                        stringResource(Res.string.book_sources_import_paste),
                    ),
                    selected = mode,
                    onSelect = { if (!importing) mode = it },
                )
                if (mode == 0) {
                    SharedXmTextField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        label = stringResource(Res.string.book_tts_http_import_url_label),
                        placeholder = stringResource(Res.string.book_tts_http_import_url_hint),
                        leadingIcon = SharedIcons.Outlined.Link,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    SharedXmTextField(
                        value = rawJson,
                        onValueChange = { rawJson = it },
                        placeholder = stringResource(Res.string.book_tts_http_import_paste_hint),
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                enabled = !importing,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            val canConfirm = !importing && if (mode == 0) urlText.isNotBlank() else rawJson.isNotBlank()
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_confirm),
                primary = true,
                enabled = canConfirm,
                onClick = {
                    if (mode == 0) {
                        importing = true
                        onImportUrl(urlText.trim()) { importing = false }
                    } else {
                        onImportText(rawJson)
                    }
                },
            )
        },
    )
}

@Composable
private fun HttpTtsEditDialog(
    initial: HttpTtsSource,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (HttpTtsSource) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var url by remember(initial) { mutableStateOf(initial.url) }
    var contentType by remember(initial) { mutableStateOf(initial.contentType.orEmpty()) }
    var header by remember(initial) { mutableStateOf(initial.header.orEmpty()) }
    var concurrentRate by remember(initial) { mutableStateOf(initial.concurrentRate.orEmpty()) }
    var importUrl by remember(initial) { mutableStateOf(initial.importUrl.orEmpty()) }
    val valid = name.isNotBlank() && url.isNotBlank()

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) Res.string.book_tts_http_new else Res.string.book_tts_http_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SharedXmTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(Res.string.book_tts_http_name_label),
                    placeholder = stringResource(Res.string.book_tts_http_name_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = stringResource(Res.string.book_tts_http_url_label),
                    placeholder = stringResource(Res.string.book_tts_http_url_hint),
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = contentType,
                    onValueChange = { contentType = it },
                    label = stringResource(Res.string.book_tts_http_content_type_label),
                    placeholder = stringResource(Res.string.book_tts_http_content_type_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = header,
                    onValueChange = { header = it },
                    label = stringResource(Res.string.book_tts_http_header_label),
                    placeholder = stringResource(Res.string.book_tts_http_header_hint),
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = concurrentRate,
                    onValueChange = { concurrentRate = it },
                    label = stringResource(Res.string.book_tts_http_rate_label),
                    placeholder = stringResource(Res.string.book_tts_http_rate_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = importUrl,
                    onValueChange = { importUrl = it },
                    label = stringResource(Res.string.book_tts_http_import_url_label),
                    placeholder = stringResource(Res.string.book_tts_http_import_url_optional_hint),
                    imeAction = ImeAction.Done,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            SharedSettingsPillButton(label = stringResource(Res.string.action_cancel), onClick = onDismiss)
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_confirm),
                primary = true,
                enabled = valid,
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            url = url.trim(),
                            contentType = contentType.trim().takeIf { it.isNotEmpty() },
                            header = header.trim().takeIf { it.isNotEmpty() },
                            concurrentRate = concurrentRate.trim().ifEmpty { "0" },
                            importUrl = importUrl.trim().takeIf { it.isNotEmpty() },
                        ),
                    )
                },
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HttpTtsSpeakerPickerDialog(
    source: HttpTtsSource,
    configVersion: Int,
    narration: SharedBookNarrationCoordinator?,
    sampleText: String,
    onSelectSpeaker: (String?) -> Unit,
    onSelectEmotion: (String?) -> Unit,
    onPreviewError: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val groups = remember(source) {
        source.speakers.mapNotNull { it.groupName?.takeIf { g -> g.isNotBlank() } }.distinct()
    }
    var selectedGroup by remember(source.id) { mutableStateOf<String?>(null) }
    var query by remember(source.id) { mutableStateOf("") }
    val activeSpeaker = remember(source, configVersion) { source.activeSpeaker() }
    val activeEmotion = remember(source, configVersion) { source.activeEmotion() }
    val narrationState = narration?.state?.collectAsState()?.value

    val visibleSpeakers = remember(source.speakers, selectedGroup, query) {
        val q = query.trim()
        source.speakers.filter { sp ->
            (selectedGroup == null || sp.groupName == selectedGroup) &&
                (q.isEmpty() || sp.speakerName.contains(q, ignoreCase = true) || sp.tags.any { it.contains(q, ignoreCase = true) })
        }
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(source.name) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (source.emotions.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_tts_http_emotion_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TtsSelectChip(
                            label = stringResource(Res.string.book_tts_http_emotion_default),
                            selected = activeEmotion == null,
                            onClick = { onSelectEmotion(null) },
                        )
                        source.emotions.forEach { emo ->
                            TtsSelectChip(
                                label = emo.emotionName,
                                selected = activeEmotion?.emotionTag == emo.emotionTag,
                                onClick = { onSelectEmotion(emo.emotionTag) },
                            )
                        }
                    }
                }

                if (source.speakers.size > 6) {
                    SharedXmTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(Res.string.book_tts_search_voice),
                        leadingIcon = SharedIcons.Outlined.Search,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (groups.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TtsSelectChip(
                            label = stringResource(Res.string.book_tts_http_speaker_all),
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                        )
                        groups.forEach { grp ->
                            TtsSelectChip(
                                label = grp,
                                selected = selectedGroup == grp,
                                onClick = { selectedGroup = grp },
                            )
                        }
                    }
                }

                visibleSpeakers.forEach { sp ->
                    val selected = activeSpeaker?.toneID == sp.toneID
                    val key = "http:${source.id}:${sp.toneID}"
                    val previewing = narrationState?.previewing == true && narrationState.previewKey == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sharedQuietClickable { onSelectSpeaker(sp.toneID) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = sp.speakerName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                val meta = (listOfNotNull(sp.groupName) + sp.tags).joinToString(" · ") // ui-text: data
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (narration != null) {
                                IconButton(
                                    onClick = {
                                        narration.previewHttpTts(
                                            source = source,
                                            sampleText = sampleText,
                                            speaker = sp,
                                            emotion = activeEmotion,
                                            onError = onPreviewError,
                                        )
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(
                                        imageVector = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                        contentDescription = stringResource(if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview),
                                        tint = if (previewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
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
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                primary = true,
                onClick = onDismiss,
            )
        },
    )
}

@Composable
private fun VoicePoolSlotPickerDialog(
    slot: VoicePoolSlot,
    pool: VoicePoolConfig,
    voices: List<SystemTtsVoiceInfo>,
    httpSources: List<HttpTtsSource>,
    onDismiss: () -> Unit,
    onSaveSingle: (VoiceRef?) -> Unit,
    onSaveMulti: (List<VoiceRef>) -> Unit,
) {
    val isMulti = slot == VoicePoolSlot.MaleMain || slot == VoicePoolSlot.FemaleMain
    val titleRes = when (slot) {
        VoicePoolSlot.Narrator -> Res.string.ai_voice_slot_narrator
        VoicePoolSlot.MaleMain -> Res.string.ai_voice_slot_male_main
        VoicePoolSlot.FemaleMain -> Res.string.ai_voice_slot_female_main
        VoicePoolSlot.MaleExtra -> Res.string.ai_voice_slot_male_extra
        VoicePoolSlot.FemaleExtra -> Res.string.ai_voice_slot_female_extra
        VoicePoolSlot.UnifiedExtra -> Res.string.ai_voice_slot_unified_extra
    }

    val candidates = remember(voices, httpSources) {
        buildList {
            httpSources.forEach { src ->
                if (src.speakers.isNotEmpty()) {
                    src.speakers.forEach { sp ->
                        add(
                            VoiceRef(
                                engineType = TtsEngineType.Http,
                                httpSourceId = src.id,
                                httpToneId = sp.toneID,
                                label = "${src.name} · ${sp.speakerName}", // ui-text: data
                            ),
                        )
                    }
                } else {
                    add(
                        VoiceRef(
                            engineType = TtsEngineType.Http,
                            httpSourceId = src.id,
                            label = src.name,
                        ),
                    )
                }
            }
            voices.forEach { v ->
                add(
                    VoiceRef(
                        engineType = TtsEngineType.System,
                        systemVoiceName = v.name,
                        label = v.displayName,
                    ),
                )
            }
        }
    }

    var selectedMulti by remember(slot, pool) {
        mutableStateOf(
            when (slot) {
                VoicePoolSlot.MaleMain -> pool.maleMainVoices.associateBy { it.storageKey }
                VoicePoolSlot.FemaleMain -> pool.femaleMainVoices.associateBy { it.storageKey }
                else -> emptyMap()
            },
        )
    }
    val currentSingleKey = when (slot) {
        VoicePoolSlot.Narrator -> pool.narrator?.storageKey
        VoicePoolSlot.MaleExtra -> pool.maleExtraVoice?.storageKey
        VoicePoolSlot.FemaleExtra -> pool.femaleExtraVoice?.storageKey
        VoicePoolSlot.UnifiedExtra -> pool.unifiedExtraVoice?.storageKey
        else -> null
    }

    var query by remember(slot) { mutableStateOf("") }
    val filtered = remember(candidates, query) {
        val q = query.trim()
        if (q.isEmpty()) candidates else candidates.filter { it.label.contains(q, ignoreCase = true) }
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (candidates.size > 6) {
                    SharedXmTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(Res.string.book_tts_search_voice),
                        leadingIcon = SharedIcons.Outlined.Search,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.ai_voice_picker_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    filtered.take(80).forEach { ref ->
                        val checked = if (isMulti) ref.storageKey in selectedMulti else currentSingleKey == ref.storageKey
                        val catLabel = stringResource(
                            if (ref.engineType == TtsEngineType.Http) Res.string.ai_voice_category_http
                            else Res.string.ai_voice_category_system,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable {
                                    if (isMulti) {
                                        selectedMulti = if (checked) {
                                            selectedMulti - ref.storageKey
                                        } else {
                                            selectedMulti + (ref.storageKey to ref)
                                        }
                                    } else {
                                        onSaveSingle(ref)
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = ref.label.ifBlank { ref.systemVoiceName },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = catLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (checked) {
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
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = {
                        if (isMulti) onSaveMulti(emptyList()) else onSaveSingle(null)
                    },
                ) {
                    Text(stringResource(Res.string.ai_voice_clear_slot))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.action_cancel))
                }
            }
        },
        confirmButton = {
            if (isMulti) {
                Button(onClick = { onSaveMulti(selectedMulti.values.toList()) }) {
                    Text(stringResource(Res.string.ai_voice_confirm_count, selectedMulti.size))
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.action_close))
                }
            }
        },
    )
}

@Composable
private fun TtsSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) else null,
        modifier = Modifier.sharedQuietClickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

private fun voiceRefDisplay(ref: VoiceRef?, fallback: String): String {
    if (ref == null) return fallback
    return ref.label.ifBlank { ref.systemVoiceName.ifBlank { fallback } }
}

private fun formatOneDecimalTts(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0).toLong()
    val whole = rounded / 10L
    val frac = kotlin.math.abs(rounded % 10L)
    return "$whole.$frac"
}
