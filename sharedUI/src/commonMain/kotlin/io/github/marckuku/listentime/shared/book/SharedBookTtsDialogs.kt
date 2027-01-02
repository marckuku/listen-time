package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.book.narration.BookCharacter
import io.github.marckuku.listentime.core.book.narration.ExtraVoiceMode
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.RoleTier
import io.github.marckuku.listentime.core.book.narration.VoicePoolConfig
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.action_retry
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_chapter_section
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_extra_section
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_all
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_chapter
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_main
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_main_section
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_mark_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_new_name_placeholder
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_reassign_placeholder
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_reassign_title
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_search_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_search_placeholder
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_tab_roles
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_title
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_voice_locked
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_hint
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_title
import io.github.marckuku.listentime.shared.generated.resources.ai_required_go_configure
import io.github.marckuku.listentime.shared.generated.resources.ai_required_msg_unconfigured
import io.github.marckuku.listentime.shared.generated.resources.ai_required_title_unconfigured
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_http_other
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_selected_count
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_system
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_clear_slot
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_confirm_count
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_split_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_unified_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_follow_default
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_picker_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_female_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_female_main
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_male_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_male_main
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_narrator
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_unified_extra
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_http
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_system
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config_saved
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_emotion_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_emotion_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_pick_speaker
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_summary
import io.github.marckuku.listentime.shared.generated.resources.book_tts_manage_engines
import io.github.marckuku.listentime.shared.generated.resources.book_tts_mode_multi
import io.github.marckuku.listentime.shared.generated.resources.book_tts_mode_single
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_sample
import io.github.marckuku.listentime.shared.generated.resources.book_tts_search_voice
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_voice_empty
import io.github.marckuku.listentime.shared.generated.resources.purify_delete
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

enum class SharedVoicePoolSlot {
    Narrator,
    MaleMain,
    FemaleMain,
    MaleExtra,
    FemaleExtra,
    UnifiedExtra,
}

private enum class SharedCastFilter { All, Chapter, Main, Extra }

private sealed interface VoicePickerCategory {
    val id: String

    data object System : VoicePickerCategory {
        override val id: String = "__sys__"
    }

    data class MultiSpeakerSource(val source: HttpTtsSource) : VoicePickerCategory {
        override val id: String = "src:${source.id}"
    }

    data class StandaloneSources(val sources: List<HttpTtsSource>) : VoicePickerCategory {
        override val id: String = "__http_other__"
    }
}

private data class VoicePickerEntry(
    val ref: VoiceRef,
    val title: String,
    val subtitle: String? = null,
    val previewKey: String,
)

/**
 * Legado-compatible HTTP TTS `loginUi` / `loginUrl` dynamic configuration dialog
 * (supports `text`, `password`, `select`, `toggle`, and `button` rows with action execution and `login()`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedHttpTtsLoginUiDialog(
    graph: AppGraph,
    source: HttpTtsSource,
    onConfigUpdated: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var loading by remember(source.id) { mutableStateOf(true) }
    var busy by remember(source.id) { mutableStateOf(false) }
    var rows by remember(source.id) { mutableStateOf<List<SharedLoginUiRow>>(emptyList()) }
    var values by remember(source.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var statusText by remember(source.id) { mutableStateOf<String?>(null) }
    var errorText by remember(source.id) { mutableStateOf<String?>(null) }

    suspend fun reloadForm(keepStatus: Boolean = false) {
        loading = true
        errorText = null
        if (!keepStatus) statusText = null
        graph.books.loadHttpTtsLoginForm(source).fold(
            onSuccess = { form ->
                rows = form.rows
                values = form.values
                if (!form.toastMessage.isNullOrBlank()) statusText = form.toastMessage
                loading = false
            },
            onFailure = { err ->
                errorText = err.message?.takeIf { it.isNotBlank() } ?: getString(Res.string.book_tts_http_config_failed)
                loading = false
            },
        )
    }

    LaunchedEffect(source.id) { reloadForm() }

    fun triggerAction(row: SharedLoginUiRow, updatedValues: Map<String, String>) {
        if (busy) return
        busy = true
        errorText = null
        scope.launch {
            val out = graph.books.runHttpTtsLoginAction(source, row, updatedValues)
            busy = false
            if (out.ok) {
                if (!out.toastMessage.isNullOrBlank()) statusText = out.toastMessage
                onConfigUpdated()
                reloadForm(keepStatus = true)
            } else {
                errorText = out.errorMessage ?: out.toastMessage ?: getString(Res.string.book_tts_http_config_failed)
            }
        }
    }

    XmAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(source.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = stringResource(Res.string.book_tts_http_config),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                statusText?.takeIf { it.isNotBlank() }?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
                errorText?.takeIf { it.isNotBlank() }?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                when {
                    loading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        }
                    }
                    rows.isEmpty() -> {
                        Text(
                            text = stringResource(Res.string.book_tts_http_config_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        val buttonBatch = mutableListOf<SharedLoginUiRow>()

                        @Composable
                        fun FlushButtons() {
                            if (buttonBatch.isEmpty()) return
                            val snap = buttonBatch.toList()
                            buttonBatch.clear()
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                snap.forEach { btn ->
                                    SharedSettingsPillButton(
                                        label = btn.label.ifBlank { btn.name },
                                        enabled = !busy,
                                        onClick = { triggerAction(btn, values) },
                                    )
                                }
                            }
                        }

                        rows.forEach { row ->
                            when (row.type) {
                                "button" -> buttonBatch += row
                                "text", "password" -> {
                                    FlushButtons()
                                    val isSecret = row.type == "password"
                                    SharedXmTextField(
                                        value = values[row.name].orEmpty(),
                                        onValueChange = { next -> values = values + (row.name to next) },
                                        label = row.label.ifBlank { row.name },
                                        size = SharedFieldSize.Compact,
                                        visualTransformation = if (isSecret) {
                                            PasswordVisualTransformation()
                                        } else {
                                            androidx.compose.ui.text.input.VisualTransformation.None
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                "select" -> {
                                    FlushButtons()
                                    val currentVal = values[row.name].orEmpty()
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = row.label.ifBlank { row.name },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            row.chars.forEach { opt ->
                                                SharedBrowseChip(
                                                    label = opt,
                                                    selected = currentVal == opt,
                                                    onClick = {
                                                        val next = values + (row.name to opt)
                                                        values = next
                                                        if (!row.action.isNullOrBlank()) {
                                                            triggerAction(row, next)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                "toggle" -> {
                                    FlushButtons()
                                    val opts = row.chars.ifEmpty { listOf("false", "true") }
                                    val currentVal = values[row.name] ?: row.defaultValue ?: opts.first()
                                    val isTwoStateBool = opts.size == 2 &&
                                        opts.all { it.equals("true", true) || it.equals("false", true) || it == "0" || it == "1" }
                                    if (isTwoStateBool) {
                                        val checked = currentVal.equals("true", true) || currentVal == "1"
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = row.label.ifBlank { row.name },
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f),
                                            )
                                            SharedXmSwitch(
                                                checked = checked,
                                                onCheckedChange = { on ->
                                                    val nextVal = if (on) {
                                                        opts.firstOrNull { it.equals("true", true) || it == "1" } ?: "true"
                                                    } else {
                                                        opts.firstOrNull { it.equals("false", true) || it == "0" } ?: "false"
                                                    }
                                                    val next = values + (row.name to nextVal)
                                                    values = next
                                                    if (!row.action.isNullOrBlank()) triggerAction(row, next)
                                                },
                                            )
                                        }
                                    } else {
                                        val idx = opts.indexOf(currentVal).coerceAtLeast(0)
                                        val nextVal = opts[(idx + 1) % opts.size]
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = row.label.ifBlank { row.name },
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f),
                                            )
                                            SharedSettingsPillButton(
                                                label = currentVal,
                                                enabled = !busy,
                                                onClick = {
                                                    val next = values + (row.name to nextVal)
                                                    values = next
                                                    if (!row.action.isNullOrBlank()) triggerAction(row, next)
                                                },
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    FlushButtons()
                                    SharedXmTextField(
                                        value = values[row.name].orEmpty(),
                                        onValueChange = { next -> values = values + (row.name to next) },
                                        label = row.label.ifBlank { row.name },
                                        size = SharedFieldSize.Compact,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        FlushButtons()
                    }
                }
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                enabled = !busy,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            if (!loading && rows.isNotEmpty()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    enabled = !busy,
                    onClick = {
                        busy = true
                        errorText = null
                        scope.launch {
                            val out = graph.books.saveHttpTtsLoginAndRun(source, values)
                            busy = false
                            if (out.ok) {
                                statusText = out.toastMessage ?: getString(Res.string.book_tts_http_config_saved)
                                onConfigUpdated()
                                reloadForm(keepStatus = true)
                            } else {
                                errorText = out.errorMessage ?: out.toastMessage ?: getString(Res.string.book_tts_http_config_failed)
                            }
                        }
                    },
                )
            }
        },
    )
}

/**
 * Grouped, searchable voice picker with live audition and Clear/Follow Default support.
 * Used both for Global Multi-Role Voice Pool slots and per-character voice pinning.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedVoiceSlotPickerDialog(
    title: String,
    multiSelect: Boolean,
    initialSingle: VoiceRef? = null,
    initialMulti: List<VoiceRef> = emptyList(),
    voices: List<SystemTtsVoiceInfo>,
    httpSources: List<HttpTtsSource>,
    narration: SharedBookNarrationCoordinator?,
    onSaveSingle: (VoiceRef?) -> Unit = {},
    onSaveMulti: (List<VoiceRef>) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val narrationState = narration?.state?.collectAsState()?.value
    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)
    var previewError by remember { mutableStateOf<String?>(null) }

    val multiSpeakerSources = remember(httpSources) { httpSources.filter { it.speakers.isNotEmpty() } }
    val standaloneSources = remember(httpSources) { httpSources.filter { it.speakers.isEmpty() } }
    val categories = remember(multiSpeakerSources, standaloneSources) {
        buildList {
            multiSpeakerSources.forEach { add(VoicePickerCategory.MultiSpeakerSource(it)) }
            if (standaloneSources.isNotEmpty()) add(VoicePickerCategory.StandaloneSources(standaloneSources))
            add(VoicePickerCategory.System)
        }
    }
    var selectedCategoryId by remember(categories) {
        mutableStateOf(
            when {
                initialSingle?.engineType == TtsEngineType.Http -> {
                    val src = multiSpeakerSources.firstOrNull { it.id == initialSingle.httpSourceId }
                    if (src != null) VoicePickerCategory.MultiSpeakerSource(src).id
                    else categories.first().id
                }
                else -> categories.first().id
            },
        )
    }
    var query by remember { mutableStateOf("") }
    var selectedMulti by remember(initialMulti) {
        mutableStateOf(initialMulti.associateBy { it.storageKey })
    }
    val currentSingleKey = initialSingle?.storageKey
    val systemDefaultLabel = stringResource(Res.string.book_tts_system_default)

    val activeCategory = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.first()
    val categoryItems = remember(activeCategory, voices, systemDefaultLabel) {
        when (activeCategory) {
            is VoicePickerCategory.System -> buildList {
                add(
                    VoicePickerEntry(
                        ref = VoiceRef(engineType = TtsEngineType.System, systemVoiceName = "", label = systemDefaultLabel),
                        title = systemDefaultLabel,
                        subtitle = null,
                        previewKey = "sys:",
                    ),
                )
                voices.forEach { v ->
                    add(
                        VoicePickerEntry(
                            ref = VoiceRef(
                                engineType = TtsEngineType.System,
                                systemVoiceName = v.name,
                                label = v.displayName,
                            ),
                            title = v.displayName,
                            subtitle = v.localeTag.takeIf { it.isNotBlank() },
                            previewKey = "sys:${v.name}",
                        ),
                    )
                }
            }
            is VoicePickerCategory.MultiSpeakerSource -> {
                val src = activeCategory.source
                src.speakers.map { sp ->
                    VoicePickerEntry(
                        ref = VoiceRef(
                            engineType = TtsEngineType.Http,
                            httpSourceId = src.id,
                            httpToneId = sp.toneID,
                            label = "${src.name} · ${sp.speakerName}", // ui-text: data
                        ),
                        title = sp.speakerName,
                        subtitle = (listOfNotNull(sp.groupName) + sp.tags).joinToString(" · ").takeIf { it.isNotBlank() }, // ui-text: data
                        previewKey = "http:${src.id}:${sp.toneID}",
                    )
                }
            }
            is VoicePickerCategory.StandaloneSources -> activeCategory.sources.map { src ->
                VoicePickerEntry(
                    ref = VoiceRef(
                        engineType = TtsEngineType.Http,
                        httpSourceId = src.id,
                        label = src.name,
                    ),
                    title = src.name,
                    subtitle = src.url.take(48),
                    previewKey = "http:${src.id}:",
                )
            }
        }
    }

    val filtered = remember(categoryItems, query) {
        val q = query.trim()
        if (q.isEmpty()) categoryItems else categoryItems.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle?.contains(q, ignoreCase = true) == true
        }
    }

    XmAlertDialog(
        onDismissRequest = {
            narration?.stopPreview()
            onDismiss()
        },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (categories.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        categories.forEach { cat ->
                            val baseLabel = when (cat) {
                                is VoicePickerCategory.System -> stringResource(Res.string.ai_voice_category_system)
                                is VoicePickerCategory.MultiSpeakerSource -> cat.source.name
                                is VoicePickerCategory.StandaloneSources -> stringResource(Res.string.ai_voice_category_http_other)
                            }
                            val catCount = if (multiSelect) {
                                when (cat) {
                                    is VoicePickerCategory.System -> selectedMulti.values.count { it.engineType == TtsEngineType.System }
                                    is VoicePickerCategory.MultiSpeakerSource -> selectedMulti.values.count {
                                        it.engineType == TtsEngineType.Http && it.httpSourceId == cat.source.id
                                    }
                                    is VoicePickerCategory.StandaloneSources -> {
                                        val ids = cat.sources.map { it.id }.toSet()
                                        selectedMulti.values.count { it.engineType == TtsEngineType.Http && it.httpSourceId in ids }
                                    }
                                }
                            } else 0
                            val chipLabel = if (catCount > 0) {
                                stringResource(Res.string.ai_voice_category_selected_count, baseLabel, catCount)
                            } else {
                                baseLabel
                            }
                            SharedBrowseChip(
                                label = chipLabel,
                                selected = activeCategory.id == cat.id,
                                onClick = {
                                    selectedCategoryId = cat.id
                                    query = ""
                                },
                            )
                        }
                    }
                }

                if (categoryItems.size > 6) {
                    SharedXmTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = stringResource(Res.string.book_tts_search_voice),
                        leadingIcon = SharedIcons.Outlined.Search,
                        size = SharedFieldSize.Compact,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                previewError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (categoryItems.isEmpty()) Res.string.ai_voice_picker_empty else Res.string.book_tts_http_search_empty,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        filtered.forEach { entry ->
                            val checked = if (multiSelect) {
                                entry.ref.storageKey in selectedMulti
                            } else {
                                currentSingleKey == entry.ref.storageKey
                            }
                            val previewing = narrationState?.previewing == true && narrationState.previewKey == entry.previewKey
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (checked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable {
                                        if (multiSelect) {
                                            selectedMulti = if (checked) {
                                                selectedMulti - entry.ref.storageKey
                                            } else {
                                                selectedMulti + (entry.ref.storageKey to entry.ref)
                                            }
                                        } else {
                                            narration?.stopPreview()
                                            onSaveSingle(entry.ref)
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (!entry.subtitle.isNullOrBlank()) {
                                            Text(
                                                text = entry.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (narration != null) {
                                        IconButton(
                                            onClick = {
                                                previewError = null
                                                narration.previewVoiceRef(entry.ref, sampleText) { err ->
                                                    previewError = "$previewFailedPrefix · $err" // ui-text: data
                                                }
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                                contentDescription = stringResource(
                                                    if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview,
                                                ),
                                                tint = if (previewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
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
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!multiSelect && initialSingle != null) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.ai_voice_clear_slot),
                        danger = true,
                        onClick = {
                            narration?.stopPreview()
                            onSaveSingle(null)
                        },
                    )
                }
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = {
                        narration?.stopPreview()
                        onDismiss()
                    },
                )
            }
        },
        confirmButton = {
            if (multiSelect) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.ai_voice_confirm_count, selectedMulti.size),
                    primary = true,
                    onClick = {
                        narration?.stopPreview()
                        onSaveMulti(selectedMulti.values.toList())
                    },
                )
            }
        },
    )
}

/**
 * Per-book AI Multi-Role Cast Manager dialog (1:1 parity with Android `BookCastManagerSheetView`):
 * search, filter (`All`/`Chapter`/`Main`/`Extras`), pin/audition character voices, toggle Main/Extra, add/remove roles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedBookCastManagerDialog(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    bookUrl: String,
    bookName: String,
    onDismiss: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val casts by graph.books.casts.collectAsState()
    val voices by narration.availableVoices.collectAsState()
    val httpSources by graph.books.httpTtsSources.collectAsState()
    val readState by narration.state.collectAsState()
    val bookKey = remember(bookUrl) { graph.books.bookKeyFor(bookUrl) }
    val cast = casts[bookKey] ?: casts[bookUrl]
    val characters = cast?.characters.orEmpty()
    val chapterSpeakers = remember(readState.paragraphSpeakers) {
        readState.paragraphSpeakers.values.asSequence().flatten().map { it.speaker }.toSet()
    }

    var searchQuery by remember(bookUrl) { mutableStateOf("") }
    var filter by remember(bookUrl) { mutableStateOf(SharedCastFilter.All) }
    var newCharName by remember(bookUrl) { mutableStateOf("") }
    var pinningChar by remember { mutableStateOf<BookCharacter?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }

    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)

    LaunchedEffect(Unit) { narration.refreshVoices() }

    val filtered = remember(characters, searchQuery, filter, chapterSpeakers) {
        val q = searchQuery.trim()
        val base = when (filter) {
            SharedCastFilter.All -> characters
            SharedCastFilter.Chapter -> characters.filter { it.name in chapterSpeakers }
            SharedCastFilter.Main -> characters.filter { it.tier == RoleTier.Main }
            SharedCastFilter.Extra -> characters.filter { it.tier == RoleTier.Extra }
        }
        val matched = if (q.isEmpty()) base else base.filter { c ->
            c.name.contains(q, ignoreCase = true) || c.aliases.any { it.contains(q, ignoreCase = true) }
        }
        matched.sortedWith(
            compareByDescending<BookCharacter> { it.name in chapterSpeakers }
                .thenBy { if (it.tier == RoleTier.Main) 0 else 1 }
                .thenBy { it.name },
        )
    }

    XmAlertDialog(
        onDismissRequest = {
            narration.stopPreview()
            onDismiss()
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.ai_cast_title), modifier = Modifier.weight(1f))
                if (characters.isNotEmpty()) {
                    Text(
                        text = characters.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SharedXmTextField(
                        value = newCharName,
                        onValueChange = { newCharName = it },
                        placeholder = stringResource(Res.string.ai_cast_new_name_placeholder),
                        size = SharedFieldSize.Compact,
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            val clean = newCharName.trim()
                            if (clean.isNotEmpty()) {
                                graph.books.upsertManualCharacter(bookUrl, bookName, clean)
                                newCharName = ""
                                narration.refreshMultiRoleBindings(requeue = true)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.action_confirm),
                        primary = true,
                        enabled = newCharName.isNotBlank(),
                        onClick = {
                            val clean = newCharName.trim()
                            if (clean.isNotEmpty()) {
                                graph.books.upsertManualCharacter(bookUrl, bookName, clean)
                                newCharName = ""
                                narration.refreshMultiRoleBindings(requeue = true)
                            }
                        },
                    )
                }

                if (characters.size >= 4) {
                    SharedXmTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = stringResource(Res.string.ai_cast_search_placeholder),
                        leadingIcon = SharedIcons.Outlined.Search,
                        size = SharedFieldSize.Compact,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SharedBrowseChip(
                            label = stringResource(Res.string.ai_cast_filter_all),
                            selected = filter == SharedCastFilter.All,
                            onClick = { filter = SharedCastFilter.All },
                        )
                        if (chapterSpeakers.isNotEmpty()) {
                            SharedBrowseChip(
                                label = stringResource(Res.string.ai_cast_filter_chapter),
                                selected = filter == SharedCastFilter.Chapter,
                                onClick = { filter = SharedCastFilter.Chapter },
                            )
                        }
                        SharedBrowseChip(
                            label = stringResource(Res.string.ai_cast_filter_main),
                            selected = filter == SharedCastFilter.Main,
                            onClick = { filter = SharedCastFilter.Main },
                        )
                        SharedBrowseChip(
                            label = stringResource(Res.string.ai_cast_filter_extra),
                            selected = filter == SharedCastFilter.Extra,
                            onClick = { filter = SharedCastFilter.Extra },
                        )
                    }
                }

                previewError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(
                                if (characters.isEmpty()) Res.string.ai_cast_empty else Res.string.ai_cast_search_empty,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        filtered.forEach { character ->
                            val resolvedVoice = remember(character, httpSources) {
                                character.pinnedVoice ?: graph.books.resolveVoiceForUtterance(
                                    bookUrl = bookUrl,
                                    kind = io.github.marckuku.listentime.core.book.narration.SegmentKind.Dialogue,
                                    speaker = character.name,
                                )
                            }
                            val voiceSummary = when {
                                character.pinnedVoice != null -> stringResource(
                                    Res.string.ai_cast_voice_locked,
                                    character.pinnedVoice!!.label.ifBlank { character.pinnedVoice!!.systemVoiceName },
                                )
                                resolvedVoice != null -> resolvedVoice.label.ifBlank { resolvedVoice.systemVoiceName }
                                else -> stringResource(Res.string.ai_voice_follow_default)
                            }
                            val dotColor = when (character.gender) {
                                RoleGender.Male -> palette.bookFg
                                RoleGender.Female -> palette.musicFg
                                RoleGender.Unknown -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.cardSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sharedQuietClickable { pinningChar = character }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = character.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (character.name in chapterSpeakers) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                                ) {
                                                    Text(
                                                        text = stringResource(Res.string.ai_cast_filter_chapter),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = voiceSummary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (resolvedVoice != null) {
                                        IconButton(
                                            onClick = {
                                                previewError = null
                                                narration.previewVoiceRef(resolvedVoice, sampleText) { err ->
                                                    previewError = "$previewFailedPrefix · $err" // ui-text: data
                                                }
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                imageVector = SharedIcons.Filled.PlayArrow,
                                                contentDescription = stringResource(Res.string.book_tts_preview),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                    SharedSettingsPillButton(
                                        label = stringResource(
                                            if (character.tier == RoleTier.Main) Res.string.ai_cast_mark_extra else Res.string.ai_cast_filter_main,
                                        ),
                                        neutral = true,
                                        onClick = {
                                            val nextTier = if (character.tier == RoleTier.Main) RoleTier.Extra else RoleTier.Main
                                            graph.books.setCharacterTier(bookUrl, bookName, character.name, nextTier)
                                            narration.refreshMultiRoleBindings(requeue = true)
                                        },
                                    )
                                    IconButton(
                                        onClick = {
                                            graph.books.removeCharacter(bookUrl, character.name)
                                            narration.refreshMultiRoleBindings(requeue = true)
                                        },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = SharedIcons.Outlined.Delete,
                                            contentDescription = stringResource(Res.string.purify_delete),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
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
                primary = true,
                onClick = {
                    narration.stopPreview()
                    onDismiss()
                },
            )
        },
    )

    pinningChar?.let { target ->
        SharedVoiceSlotPickerDialog(
            title = target.name,
            multiSelect = false,
            initialSingle = target.pinnedVoice,
            voices = voices,
            httpSources = httpSources,
            narration = narration,
            onSaveSingle = { picked ->
                graph.books.pinCharacterVoice(bookUrl, bookName, target.name, picked)
                narration.refreshMultiRoleBindings(requeue = true)
                pinningChar = null
            },
            onDismiss = { pinningChar = null },
        )
    }
}

/**
 * Click any dialogue speaker chip in narration text to reassign its speaker and save as manual override.
 */
@Composable
fun SharedReassignSpeakerDialog(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    bookUrl: String,
    utteranceIndex: Int,
    currentSpeaker: String,
    onDismiss: () -> Unit,
) {
    val casts by graph.books.casts.collectAsState()
    val bookKey = remember(bookUrl) { graph.books.bookKeyFor(bookUrl) }
    val characters = (casts[bookKey] ?: casts[bookUrl])?.characters.orEmpty()
    var query by remember { mutableStateOf("") }
    val filtered = remember(characters, query) {
        val q = query.trim()
        if (q.isEmpty()) characters else characters.filter { c ->
            c.name.contains(q, ignoreCase = true) || c.aliases.any { it.contains(q, ignoreCase = true) }
        }
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.ai_cast_reassign_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SharedXmTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(Res.string.ai_cast_reassign_placeholder),
                    leadingIcon = SharedIcons.Outlined.Search,
                    size = SharedFieldSize.Compact,
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        val clean = query.trim()
                        if (clean.isNotEmpty()) {
                            narration.reassignUtteranceSpeaker(utteranceIndex, clean)
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filtered.forEach { ch ->
                        val selected = ch.name == currentSpeaker
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable {
                                    narration.reassignUtteranceSpeaker(utteranceIndex, ch.name)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = ch.name,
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
                }
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
            )
        },
        confirmButton = {
            if (query.isNotBlank()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    onClick = {
                        narration.reassignUtteranceSpeaker(utteranceIndex, query.trim())
                        onDismiss()
                    },
                )
            }
        },
    )
}

/**
 * Unified Voice & Multi-Role Manager dialog accessible directly from [SharedNarrationPlayerOverlay]
 * and [SharedBookReaderScreen] (1:1 parity with Android `BookTtsManagerSheet`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedBookTtsManagerDialog(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    onOpenAiSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val settings by graph.books.readerSettings.collectAsState()
    val httpSources by graph.books.httpTtsSources.collectAsState()
    val configVersion by graph.books.httpTtsConfigVersion.collectAsState()
    val voices by narration.availableVoices.collectAsState()
    val narrationState by narration.state.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()
    val voicePool by graph.books.voicePool.collectAsState()
    val casts by graph.books.casts.collectAsState()

    val bookUrl = narrationState.bookUrl
    val bookName = narrationState.bookName
    val bookKey = remember(bookUrl) { if (bookUrl.isNotBlank()) graph.books.bookKeyFor(bookUrl) else "" }
    val castChars = remember(casts, bookKey, bookUrl) {
        (casts[bookKey] ?: casts[bookUrl])?.characters.orEmpty()
    }

    var modeTab by remember { mutableStateOf(if (aiConfig.isConfigured && aiConfig.multiRoleEnabled) 1 else 0) }
    var singleEngineTab by remember { mutableStateOf(if (settings.ttsEngineType == TtsEngineType.Http && httpSources.isNotEmpty()) 0 else 1) }
    var voiceQuery by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    var showCastManager by remember { mutableStateOf(false) }
    var showAiRequiredDialog by remember { mutableStateOf(false) }
    var editingPoolSlot by remember { mutableStateOf<SharedVoicePoolSlot?>(null) }
    var loginConfigSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var speakerPickerSource by remember { mutableStateOf<HttpTtsSource?>(null) }

    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)
    val followDefaultLabel = stringResource(Res.string.ai_voice_follow_default)

    LaunchedEffect(Unit) { narration.refreshVoices() }

    XmAlertDialog(
        onDismissRequest = {
            narration.stopPreview()
            onDismiss()
        },
        title = { Text(stringResource(Res.string.book_tts_manage_engines)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedSlidingSegments(
                    labels = listOf(
                        stringResource(Res.string.book_tts_mode_single),
                        stringResource(Res.string.book_tts_mode_multi),
                    ),
                    selected = modeTab,
                    onSelect = { idx ->
                        modeTab = idx
                        if (idx == 0 && aiConfig.multiRoleEnabled) {
                            graph.aiSettings.update { it.copy(multiRoleEnabled = false) }
                            narration.refreshMultiRoleBindings(requeue = true)
                        } else if (idx == 1) {
                            if (!aiConfig.isConfigured) {
                                showAiRequiredDialog = true
                            } else if (!aiConfig.multiRoleEnabled) {
                                graph.aiSettings.update { it.copy(multiRoleEnabled = true) }
                                narration.refreshMultiRoleBindings(requeue = true)
                            }
                        }
                    },
                )

                statusMsg?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (modeTab == 0) {
                        // Single voice mode: HTTP TTS vs System voice
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.book_tts_engine_http),
                                stringResource(Res.string.book_tts_engine_system),
                            ),
                            selected = singleEngineTab,
                            onSelect = { singleEngineTab = it },
                        )

                        if (singleEngineTab == 0) {
                            if (httpSources.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.book_tts_http_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                httpSources.forEach { src ->
                                    val selected = settings.ttsEngineType == TtsEngineType.Http && settings.ttsHttpSourceId == src.id
                                    val activeSpeaker = remember(src, configVersion) { src.activeSpeaker() }
                                    val activeEmotion = remember(src, configVersion) { src.activeEmotion() }
                                    val previewKey = "http:${src.id}:"
                                    val previewing = narrationState.previewing && narrationState.previewKey == previewKey
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else palette.cardSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sharedQuietClickable { narration.selectHttpTtsSource(src.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (selected) SharedIcons.Outlined.Check else SharedIcons.Outlined.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = src.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (activeSpeaker != null) {
                                                    val sub = buildString {
                                                        append(stringResource(Res.string.book_tts_http_speaker_summary, activeSpeaker.speakerName))
                                                        if (activeEmotion != null) {
                                                            append(" · ") // ui-text: data
                                                            append(activeEmotion.emotionName)
                                                        }
                                                    }
                                                    Text(
                                                        text = sub,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (src.hasSpeakers() || src.emotions.isNotEmpty()) {
                                                SharedSettingsPillButton(
                                                    label = stringResource(Res.string.book_tts_http_pick_speaker),
                                                    neutral = true,
                                                    onClick = { speakerPickerSource = src },
                                                )
                                            }
                                            if (src.hasLoginConfig()) {
                                                IconButton(
                                                    onClick = { loginConfigSource = src },
                                                    modifier = Modifier.size(30.dp),
                                                ) {
                                                    Icon(
                                                        SharedIcons.Outlined.Tune,
                                                        contentDescription = stringResource(Res.string.book_tts_http_config),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(17.dp),
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    statusMsg = null
                                                    narration.previewHttpTts(src, sampleText) { err ->
                                                        statusMsg = "$previewFailedPrefix · $err" // ui-text: data
                                                    }
                                                },
                                                modifier = Modifier.size(30.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                                    contentDescription = stringResource(
                                                        if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview,
                                                    ),
                                                    tint = if (previewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            if (voices.size > 6) {
                                SharedXmTextField(
                                    value = voiceQuery,
                                    onValueChange = { voiceQuery = it },
                                    placeholder = stringResource(Res.string.book_tts_search_voice),
                                    leadingIcon = SharedIcons.Outlined.Search,
                                    size = SharedFieldSize.Compact,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            val filteredVoices = remember(voices, voiceQuery) {
                                val q = voiceQuery.trim()
                                if (q.isEmpty()) voices else voices.filter {
                                    it.displayName.contains(q, ignoreCase = true) ||
                                        it.localeTag.contains(q, ignoreCase = true)
                                }
                            }
                            val defaultSelected = settings.ttsEngineType == TtsEngineType.System && settings.ttsSystemVoiceName.isBlank()
                            QuickSystemVoiceRow(
                                title = stringResource(Res.string.book_tts_system_default),
                                subtitle = null,
                                selected = defaultSelected,
                                previewing = narrationState.previewing && narrationState.previewKey == "sys:",
                                onSelect = { narration.selectSystemVoice("") },
                                onPreview = {
                                    statusMsg = null
                                    narration.previewSystemVoice("", sampleText) { err ->
                                        statusMsg = "$previewFailedPrefix · $err" // ui-text: data
                                    }
                                },
                            )
                            if (filteredVoices.isEmpty()) {
                                Text(
                                    text = stringResource(
                                        if (voices.isEmpty()) Res.string.book_tts_system_voice_empty else Res.string.book_tts_http_search_empty,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                filteredVoices.take(40).forEach { voice ->
                                    val selected = settings.ttsEngineType == TtsEngineType.System && settings.ttsSystemVoiceName == voice.name
                                    QuickSystemVoiceRow(
                                        title = voice.displayName,
                                        subtitle = voice.localeTag.takeIf { it.isNotBlank() },
                                        selected = selected,
                                        previewing = narrationState.previewing && narrationState.previewKey == "sys:${voice.name}",
                                        onSelect = { narration.selectSystemVoice(voice.name) },
                                        onPreview = {
                                            statusMsg = null
                                            narration.previewSystemVoice(voice.name, sampleText) { err ->
                                                statusMsg = "$previewFailedPrefix · $err" // ui-text: data
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        // Multi-role mode: Cast summary + Global Voice Pool
                        if (bookUrl.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.cardSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sharedQuietClickable { showCastManager = true },
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(Res.string.ai_cast_tab_roles),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (castChars.isNotEmpty()) {
                                            Text(
                                                text = castChars.size.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            SharedIcons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    if (castChars.isEmpty()) {
                                        Text(
                                            text = stringResource(Res.string.ai_cast_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            castChars.take(8).forEach { c ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = palette.softSurface,
                                                ) {
                                                    Text(
                                                        text = c.name,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(Res.string.ai_voice_pool_short),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SharedSettingsPillButton(
                                label = stringResource(
                                    if (voicePool.extraVoiceMode == ExtraVoiceMode.Unified) {
                                        Res.string.ai_voice_extra_unified_short
                                    } else {
                                        Res.string.ai_voice_extra_split_short
                                    },
                                ),
                                neutral = true,
                                onClick = {
                                    val next = if (voicePool.extraVoiceMode == ExtraVoiceMode.Unified) {
                                        ExtraVoiceMode.SplitByGender
                                    } else {
                                        ExtraVoiceMode.Unified
                                    }
                                    graph.books.updateVoicePool { it.copy(extraVoiceMode = next) }
                                    narration.refreshMultiRoleBindings(requeue = true)
                                },
                            )
                        }

                        val totalRows = if (voicePool.extraVoiceMode == ExtraVoiceMode.Unified) 4 else 5
                        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                            SharedSplicedSettingsRow(
                                shape = sharedSplicedItemShape(0, totalRows),
                                icon = SharedIcons.Outlined.GraphicEq,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.ai_voice_slot_narrator),
                                endValue = voicePool.narrator?.label?.ifBlank { voicePool.narrator?.systemVoiceName.orEmpty() }
                                    ?: followDefaultLabel,
                                showChevron = true,
                                onClick = { editingPoolSlot = SharedVoicePoolSlot.Narrator },
                            )
                            SharedSplicedSettingsRow(
                                shape = sharedSplicedItemShape(1, totalRows),
                                icon = SharedIcons.Outlined.Person,
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.ai_voice_slot_male_main),
                                supporting = voicePool.maleMainVoices.joinToString(" / ") { it.label.ifBlank { it.systemVoiceName } }
                                    .ifBlank { followDefaultLabel },
                                showChevron = true,
                                onClick = { editingPoolSlot = SharedVoicePoolSlot.MaleMain },
                            )
                            SharedSplicedSettingsRow(
                                shape = sharedSplicedItemShape(2, totalRows),
                                icon = SharedIcons.Outlined.Person,
                                tone = SharedSettingsTone.Music,
                                title = stringResource(Res.string.ai_voice_slot_female_main),
                                supporting = voicePool.femaleMainVoices.joinToString(" / ") { it.label.ifBlank { it.systemVoiceName } }
                                    .ifBlank { followDefaultLabel },
                                showChevron = true,
                                onClick = { editingPoolSlot = SharedVoicePoolSlot.FemaleMain },
                            )
                            if (voicePool.extraVoiceMode == ExtraVoiceMode.Unified) {
                                SharedSplicedSettingsRow(
                                    shape = sharedSplicedItemShape(3, totalRows),
                                    icon = SharedIcons.Outlined.RecordVoiceOver,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.ai_voice_slot_unified_extra),
                                    endValue = voicePool.unifiedExtraVoice?.label?.ifBlank { voicePool.unifiedExtraVoice?.systemVoiceName.orEmpty() }
                                        ?: followDefaultLabel,
                                    showChevron = true,
                                    onClick = { editingPoolSlot = SharedVoicePoolSlot.UnifiedExtra },
                                )
                            } else {
                                SharedSplicedSettingsRow(
                                    shape = sharedSplicedItemShape(3, totalRows),
                                    icon = SharedIcons.Outlined.Person,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.ai_voice_slot_male_extra),
                                    endValue = voicePool.maleExtraVoice?.label?.ifBlank { voicePool.maleExtraVoice?.systemVoiceName.orEmpty() }
                                        ?: followDefaultLabel,
                                    showChevron = true,
                                    onClick = { editingPoolSlot = SharedVoicePoolSlot.MaleExtra },
                                )
                                SharedSplicedSettingsRow(
                                    shape = sharedSplicedItemShape(4, totalRows),
                                    icon = SharedIcons.Outlined.Person,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.ai_voice_slot_female_extra),
                                    endValue = voicePool.femaleExtraVoice?.label?.ifBlank { voicePool.femaleExtraVoice?.systemVoiceName.orEmpty() }
                                        ?: followDefaultLabel,
                                    showChevron = true,
                                    onClick = { editingPoolSlot = SharedVoicePoolSlot.FemaleExtra },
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
                onClick = {
                    narration.stopPreview()
                    onDismiss()
                },
            )
        },
    )

    if (showCastManager && bookUrl.isNotBlank()) {
        SharedBookCastManagerDialog(
            graph = graph,
            narration = narration,
            bookUrl = bookUrl,
            bookName = bookName,
            onDismiss = { showCastManager = false },
        )
    }

    if (showAiRequiredDialog) {
        XmAlertDialog(
            onDismissRequest = { showAiRequiredDialog = false },
            title = { Text(stringResource(Res.string.ai_required_title_unconfigured)) },
            text = {
                Text(
                    stringResource(
                        Res.string.ai_required_msg_unconfigured,
                        stringResource(Res.string.ai_multi_role_title),
                    ),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { showAiRequiredDialog = false },
                )
            },
            confirmButton = {
                if (onOpenAiSettings != null) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.ai_required_go_configure),
                        primary = true,
                        onClick = {
                            showAiRequiredDialog = false
                            onDismiss()
                            onOpenAiSettings()
                        },
                    )
                }
            },
        )
    }

    editingPoolSlot?.let { slot ->
        val isMulti = slot == SharedVoicePoolSlot.MaleMain || slot == SharedVoicePoolSlot.FemaleMain
        val titleRes = when (slot) {
            SharedVoicePoolSlot.Narrator -> Res.string.ai_voice_slot_narrator
            SharedVoicePoolSlot.MaleMain -> Res.string.ai_voice_slot_male_main
            SharedVoicePoolSlot.FemaleMain -> Res.string.ai_voice_slot_female_main
            SharedVoicePoolSlot.MaleExtra -> Res.string.ai_voice_slot_male_extra
            SharedVoicePoolSlot.FemaleExtra -> Res.string.ai_voice_slot_female_extra
            SharedVoicePoolSlot.UnifiedExtra -> Res.string.ai_voice_slot_unified_extra
        }
        SharedVoiceSlotPickerDialog(
            title = stringResource(titleRes),
            multiSelect = isMulti,
            initialSingle = when (slot) {
                SharedVoicePoolSlot.Narrator -> voicePool.narrator
                SharedVoicePoolSlot.MaleExtra -> voicePool.maleExtraVoice
                SharedVoicePoolSlot.FemaleExtra -> voicePool.femaleExtraVoice
                SharedVoicePoolSlot.UnifiedExtra -> voicePool.unifiedExtraVoice
                else -> null
            },
            initialMulti = when (slot) {
                SharedVoicePoolSlot.MaleMain -> voicePool.maleMainVoices
                SharedVoicePoolSlot.FemaleMain -> voicePool.femaleMainVoices
                else -> emptyList()
            },
            voices = voices,
            httpSources = httpSources,
            narration = narration,
            onSaveSingle = { picked ->
                graph.books.updateVoicePool { cur ->
                    when (slot) {
                        SharedVoicePoolSlot.Narrator -> cur.copy(narrator = picked)
                        SharedVoicePoolSlot.MaleExtra -> cur.copy(maleExtraVoice = picked)
                        SharedVoicePoolSlot.FemaleExtra -> cur.copy(femaleExtraVoice = picked)
                        SharedVoicePoolSlot.UnifiedExtra -> cur.copy(unifiedExtraVoice = picked)
                        else -> cur
                    }
                }
                narration.refreshMultiRoleBindings(requeue = true)
                editingPoolSlot = null
            },
            onSaveMulti = { pickedList ->
                when (slot) {
                    SharedVoicePoolSlot.MaleMain -> graph.books.updateVoicePool(syncGenderHint = RoleGender.Male) {
                        it.copy(maleMainVoices = pickedList)
                    }
                    SharedVoicePoolSlot.FemaleMain -> graph.books.updateVoicePool(syncGenderHint = RoleGender.Female) {
                        it.copy(femaleMainVoices = pickedList)
                    }
                    else -> Unit
                }
                narration.refreshMultiRoleBindings(requeue = true)
                editingPoolSlot = null
            },
            onDismiss = { editingPoolSlot = null },
        )
    }

    loginConfigSource?.let { src ->
        SharedHttpTtsLoginUiDialog(
            graph = graph,
            source = src,
            onConfigUpdated = { narration.onHttpTtsConfigChanged() },
            onDismiss = { loginConfigSource = null },
        )
    }

    speakerPickerSource?.let { src ->
        val fresh = httpSources.firstOrNull { it.id == src.id } ?: src
        SharedQuickSpeakerEmotionDialog(
            source = fresh,
            configVersion = configVersion,
            narration = narration,
            onSelectSpeaker = { toneId ->
                graph.books.selectHttpTtsSpeaker(fresh, toneId)
                narration.onHttpTtsConfigChanged()
            },
            onSelectEmotion = { tag ->
                graph.books.selectHttpTtsEmotion(fresh, tag)
                narration.onHttpTtsConfigChanged()
            },
            onDismiss = { speakerPickerSource = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedQuickSpeakerEmotionDialog(
    source: HttpTtsSource,
    configVersion: Int,
    narration: SharedBookNarrationCoordinator,
    onSelectSpeaker: (String?) -> Unit,
    onSelectEmotion: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeSpeaker = remember(source, configVersion) { source.activeSpeaker() }
    val activeEmotion = remember(source, configVersion) { source.activeEmotion() }
    val narrationState by narration.state.collectAsState()
    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val groups = remember(source) {
        source.speakers.mapNotNull { it.groupName?.takeIf { g -> g.isNotBlank() } }.distinct()
    }
    var selectedGroup by remember(source.id) { mutableStateOf<String?>(null) }
    var query by remember(source.id) { mutableStateOf("") }
    val visibleSpeakers = remember(source.speakers, selectedGroup, query) {
        val q = query.trim()
        source.speakers.filter { sp ->
            (selectedGroup == null || sp.groupName == selectedGroup) &&
                (q.isEmpty() || sp.speakerName.contains(q, ignoreCase = true))
        }
    }

    XmAlertDialog(
        onDismissRequest = {
            narration.stopPreview()
            onDismiss()
        },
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
                        SharedBrowseChip(
                            label = stringResource(Res.string.book_tts_http_emotion_default),
                            selected = activeEmotion == null,
                            onClick = { onSelectEmotion(null) },
                        )
                        source.emotions.forEach { emo ->
                            SharedBrowseChip(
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
                        size = SharedFieldSize.Compact,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (groups.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SharedBrowseChip(
                            label = stringResource(Res.string.book_tts_http_speaker_all),
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                        )
                        groups.forEach { grp ->
                            SharedBrowseChip(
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
                    val previewing = narrationState.previewing && narrationState.previewKey == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth().sharedQuietClickable { onSelectSpeaker(sp.toneID) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = sp.speakerName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { narration.previewHttpTts(source, sampleText, speaker = sp, emotion = activeEmotion) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                    contentDescription = stringResource(if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview),
                                    tint = if (previewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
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
                onClick = {
                    narration.stopPreview()
                    onDismiss()
                },
            )
        },
    )
}

@Composable
private fun QuickSystemVoiceRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    previewing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else palette.cardSurface,
        modifier = Modifier.fillMaxWidth().sharedQuietClickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (selected) SharedIcons.Outlined.Check else SharedIcons.Outlined.VolumeUp,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
            IconButton(onClick = onPreview, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                    contentDescription = stringResource(if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview),
                    tint = if (previewing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
