package io.github.marckuku.listentime.shared.book

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.book.model.TtsEngineType
import io.github.marckuku.listentime.core.book.narration.BookCharacter
import io.github.marckuku.listentime.core.book.narration.ExtraVoiceMode
import io.github.marckuku.listentime.core.book.narration.RoleGender
import io.github.marckuku.listentime.core.book.narration.RoleTier
import io.github.marckuku.listentime.core.book.narration.SegmentKind
import io.github.marckuku.listentime.core.book.narration.VoiceRef
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.media.SystemTtsVoiceInfo
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_chapter_section
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_extra_section
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_all
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_chapter
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_filter_main
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_gender_female_short
import io.github.marckuku.listentime.shared.generated.resources.ai_cast_gender_male_short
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
import io.github.marckuku.listentime.shared.generated.resources.ai_field_unset
import io.github.marckuku.listentime.shared.generated.resources.ai_multi_role_title
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_http
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_http_other
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_selected_count
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_category_system
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_clear_slot
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_confirm_count
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_split_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_extra_unified_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_follow_default
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_follow_single_with_name
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_picker_empty
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_pool_short
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_female_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_female_main
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_male_extra
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_male_main
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_narrator
import io.github.marckuku.listentime.shared.generated.resources.ai_voice_slot_unified_extra
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_paste
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_url
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_http
import io.github.marckuku.listentime.shared.generated.resources.book_tts_engine_system
import io.github.marckuku.listentime.shared.generated.resources.book_tts_export_copied
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_add
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_clear_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_config_saved
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_copy_config
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_edit
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_export_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_done
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_none
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_more
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_new
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_pick_speaker
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_search
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_summary
import io.github.marckuku.listentime.shared.generated.resources.book_tts_import
import io.github.marckuku.listentime.shared.generated.resources.book_tts_mode_multi
import io.github.marckuku.listentime.shared.generated.resources.book_tts_mode_single
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_failed
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_sample
import io.github.marckuku.listentime.shared.generated.resources.book_tts_search_voice
import io.github.marckuku.listentime.shared.generated.resources.book_tts_source_library
import io.github.marckuku.listentime.shared.generated.resources.book_tts_source_library_empty_summary
import io.github.marckuku.listentime.shared.generated.resources.book_tts_source_library_summary
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_voice_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_system_voice_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_title
import io.github.marckuku.listentime.shared.generated.resources.purify_delete
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_manage
import io.github.marckuku.listentime.shared.generated.resources.transcript_glossary_manage_all
import io.github.marckuku.listentime.shared.ui.LocalSharedOpenAiSettings
import io.github.marckuku.listentime.shared.ui.SharedAiRequiredDialog
import io.github.marckuku.listentime.shared.ui.SharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedDialogCheckDot
import io.github.marckuku.listentime.shared.ui.SharedDialogCircleButton
import io.github.marckuku.listentime.shared.ui.SharedDialogFooter
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedDialogRadioDot
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSettingsToneBadge
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.isWideDesktopModal
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedAiRequirementReason
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import io.github.marckuku.listentime.shared.ui.sharedSplicedItemShape
import io.github.marckuku.listentime.shared.ui.sharedTabular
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

private enum class TtsManagerView { ModeHome, CastManager, SourceLibrary }

private const val CastPreviewChipLimit = 6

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
    val groupName: String? = null,
    val searchText: String = title,
    val previewKey: String,
)

private fun voiceRefLabel(
    ref: VoiceRef,
    systemDefaultLabel: String,
    followDefaultLabel: String,
): String = when {
    ref.label.isNotBlank() -> ref.label
    ref.engineType == TtsEngineType.System && ref.systemVoiceName.isBlank() -> systemDefaultLabel
    ref.engineType == TtsEngineType.System -> ref.systemVoiceName
    else -> followDefaultLabel
}

/** Compact gender + extra tier pills matching Android `CastGenderTag`. */
@Composable
private fun CastGenderBadges(
    gender: RoleGender,
    isExtra: Boolean,
) {
    val palette = rememberSharedSettingsPalette()
    if (isExtra) {
        Text(
            text = stringResource(Res.string.ai_cast_filter_extra),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
            fontWeight = FontWeight.Medium,
            color = palette.neutralFg,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(palette.neutralBg)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
    when (gender) {
        RoleGender.Male -> Text(
            text = stringResource(Res.string.ai_cast_gender_male_short),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
            fontWeight = FontWeight.SemiBold,
            color = palette.bookFg,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(palette.bookBg)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
        RoleGender.Female -> Text(
            text = stringResource(Res.string.ai_cast_gender_female_short),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
            fontWeight = FontWeight.SemiBold,
            color = palette.musicFg,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(palette.musicBg)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
        RoleGender.Unknown -> Unit
    }
}

@Composable
private fun TtsFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val bg = animateSharedColor(if (selected) scheme.primary else palette.softSurface, "ttsChipBg")
    val fg = animateSharedColor(if (selected) scheme.onPrimary else scheme.onSurfaceVariant, "ttsChipFg")
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(CircleShape)
            .background(bg)
            .sharedQuietSelectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.sharedTabular().copy(fontSize = 12.sp, lineHeight = 16.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
        )
    }
}

/**
 * Wide landscape-native Legado-compatible HTTP TTS `loginUi` / `loginUrl` dynamic configuration dialog.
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

    SharedFloatingDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        maxWidth = 560.dp,
        maxHeight = 620.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = source.name,
            supporting = stringResource(Res.string.book_tts_http_config),
            onDismiss = { if (!busy) onDismiss() },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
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
                                        VisualTransformation.None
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

        SharedDialogFooter(
            leading = if (busy) ({ CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) }) else null,
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    neutral = true,
                    enabled = !busy,
                    onClick = onDismiss,
                )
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
}

/**
 * Wide landscape-native Source-categorized voice picker modal matching Android `VoicePickerDialog` 1:1,
 * displaying a spacious 2-column grid of voice cards with live audition on desktop.
 */
@Composable
fun SharedVoiceSlotPickerDialog(
    title: String,
    multiSelect: Boolean,
    initialSingle: VoiceRef? = null,
    initialMulti: List<VoiceRef> = emptyList(),
    voices: List<SystemTtsVoiceInfo>,
    httpSources: List<HttpTtsSource>,
    narration: SharedBookNarrationCoordinator?,
    headerContent: (@Composable () -> Unit)? = null,
    onSaveSingle: (VoiceRef?) -> Unit = {},
    onSaveMulti: (List<VoiceRef>) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val wide = isWideDesktopModal()
    val narrationState = narration?.state?.collectAsState()?.value
    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)
    var previewError by remember { mutableStateOf<String?>(null) }

    val multiSpeakerSources = remember(httpSources) { httpSources.filter { it.speakers.isNotEmpty() } }
    val standaloneSources = remember(httpSources) { httpSources.filter { it.speakers.isEmpty() } }
    val categories = remember(multiSpeakerSources, standaloneSources) {
        buildList<VoicePickerCategory> {
            add(VoicePickerCategory.System)
            multiSpeakerSources.forEach { add(VoicePickerCategory.MultiSpeakerSource(it)) }
            if (standaloneSources.isNotEmpty()) add(VoicePickerCategory.StandaloneSources(standaloneSources))
        }
    }
    var selectedCategoryId by remember(categories, initialSingle, initialMulti) {
        val firstSelected = initialSingle ?: initialMulti.firstOrNull()
        val matched = when {
            firstSelected == null -> categories.firstOrNull { it !is VoicePickerCategory.System }?.id ?: VoicePickerCategory.System.id
            firstSelected.engineType == TtsEngineType.System -> VoicePickerCategory.System.id
            else -> categories.firstOrNull { cat ->
                when (cat) {
                    is VoicePickerCategory.MultiSpeakerSource -> cat.source.id == firstSelected.httpSourceId
                    is VoicePickerCategory.StandaloneSources -> cat.sources.any { it.id == firstSelected.httpSourceId }
                    VoicePickerCategory.System -> false
                }
            }?.id ?: categories.first().id
        }
        mutableStateOf(matched)
    }
    var selectedSubGroup by remember(selectedCategoryId) { mutableStateOf<String?>(null) }
    var query by remember(selectedCategoryId) { mutableStateOf("") }
    var selectedMulti by remember(initialMulti) {
        mutableStateOf(initialMulti.associateBy { it.storageKey })
    }
    val currentSingleKey = initialSingle?.storageKey
    val systemDefaultLabel = stringResource(Res.string.book_tts_system_voice_default)

    val activeCategory = categories.firstOrNull { it.id == selectedCategoryId } ?: VoicePickerCategory.System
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
                            searchText = "${v.displayName} ${v.localeTag} ${v.name}",
                            previewKey = "sys:${v.name}",
                        ),
                    )
                }
            }
            is VoicePickerCategory.MultiSpeakerSource -> {
                val src = activeCategory.source
                src.speakers.map { sp ->
                    val meta = (listOfNotNull(sp.groupName?.takeIf { it.isNotBlank() }) + sp.tags)
                        .distinct()
                        .joinToString(" · ") // ui-text: data
                        .takeIf { it.isNotBlank() }
                    VoicePickerEntry(
                        ref = VoiceRef(
                            engineType = TtsEngineType.Http,
                            httpSourceId = src.id,
                            httpToneId = sp.toneID,
                            label = "${src.name} · ${sp.speakerName}", // ui-text: data
                        ),
                        title = sp.speakerName,
                        subtitle = meta,
                        groupName = sp.groupName?.takeIf { it.isNotBlank() },
                        searchText = "${sp.speakerName} ${sp.toneID} ${sp.groupName.orEmpty()} ${sp.tags.joinToString(" ")}",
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
                    subtitle = src.url.substringAfter("://").substringBefore("/").takeIf { it.isNotBlank() },
                    searchText = src.name,
                    previewKey = "http:${src.id}:",
                )
            }
        }
    }

    val subGroups = remember(categoryItems) {
        categoryItems.mapNotNull { it.groupName }.distinct()
    }

    val filtered = remember(categoryItems, selectedSubGroup, query) {
        val q = query.trim()
        categoryItems.filter { item ->
            (selectedSubGroup == null || item.groupName == selectedSubGroup) &&
                (q.isEmpty() || item.searchText.contains(q, ignoreCase = true))
        }
    }

    SharedFloatingDialog(
        onDismissRequest = {
            narration?.stopPreview()
            onDismiss()
        },
        maxWidth = 640.dp,
        maxHeight = 640.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = title,
            countBadge = if (multiSelect) selectedMulti.size else null,
            onDismiss = {
                narration?.stopPreview()
                onDismiss()
            },
        )

        headerContent?.invoke()

        if (categories.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                categories.forEach { cat ->
                    val baseLabel = when (cat) {
                        VoicePickerCategory.System -> stringResource(Res.string.ai_voice_category_system)
                        is VoicePickerCategory.MultiSpeakerSource -> cat.source.name
                        is VoicePickerCategory.StandaloneSources -> when {
                            cat.sources.size == 1 && multiSpeakerSources.isNotEmpty() -> cat.sources.first().name
                            multiSpeakerSources.isNotEmpty() -> stringResource(Res.string.ai_voice_category_http_other)
                            else -> stringResource(Res.string.ai_voice_category_http)
                        }
                    }
                    val catCount = if (multiSelect) {
                        when (cat) {
                            VoicePickerCategory.System -> selectedMulti.values.count { it.engineType == TtsEngineType.System }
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
                    TtsFilterChip(
                        label = chipLabel,
                        selected = activeCategory.id == cat.id,
                        onClick = { selectedCategoryId = cat.id },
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

        if (subGroups.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TtsFilterChip(
                    label = stringResource(Res.string.book_tts_http_speaker_all),
                    selected = selectedSubGroup == null,
                    onClick = { selectedSubGroup = null },
                )
                subGroups.forEach { grp ->
                    TtsFilterChip(
                        label = grp,
                        selected = selectedSubGroup == grp,
                        onClick = { selectedSubGroup = grp },
                    )
                }
            }
        }

        previewError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.error,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = stringResource(
                        if (categoryItems.isEmpty()) Res.string.ai_voice_picker_empty else Res.string.book_tts_http_search_empty,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                val rows = remember(filtered, wide) {
                    if (wide) filtered.chunked(2) else filtered.map { listOf(it) }
                }
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { entry ->
                            val checked = if (multiSelect) {
                                entry.ref.storageKey in selectedMulti
                            } else {
                                currentSingleKey == entry.ref.storageKey
                            }
                            val previewing = narrationState?.previewing == true && narrationState.previewKey == entry.previewKey
                            val rowBg = animateSharedColor(
                                if (checked) scheme.primaryContainer.copy(alpha = 0.55f) else palette.cardSurface,
                                "voiceRowBg",
                            )
                            val previewBg = animateSharedColor(
                                if (checked) scheme.primaryContainer else palette.softSurface,
                                "voicePrevBg",
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .sharedQuietSelectable(
                                        selected = checked,
                                        role = if (multiSelect) Role.Checkbox else Role.RadioButton,
                                        onClick = {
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
                                    )
                                    .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (multiSelect) SharedDialogCheckDot(checked) else SharedDialogRadioDot(checked)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = entry.title,
                                        fontSize = 14.sp,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (checked) scheme.primary else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!entry.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = entry.subtitle,
                                            fontSize = 11.5.sp,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (narration != null) {
                                    SharedDialogCircleButton(
                                        icon = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                        contentDescription = stringResource(
                                            if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview,
                                        ),
                                        size = 30.dp,
                                        iconSize = 16.dp,
                                        containerColor = previewBg,
                                        contentColor = if (previewing || checked) scheme.primary else scheme.onSurfaceVariant,
                                        onClick = {
                                            previewError = null
                                            narration.previewVoiceRef(entry.ref, sampleText) { err ->
                                                previewError = "$previewFailedPrefix · $err" // ui-text: data
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        if (wide && pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        SharedDialogFooter(
            leading = {
                if (multiSelect && selectedMulti.isNotEmpty()) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.ai_voice_clear_slot),
                        neutral = true,
                        onClick = { selectedMulti = emptyMap() },
                    )
                } else if (!multiSelect && initialSingle != null) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.ai_voice_clear_slot),
                        neutral = true,
                        onClick = {
                            narration?.stopPreview()
                            onSaveSingle(null)
                        },
                    )
                }
            },
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = {
                        narration?.stopPreview()
                        onDismiss()
                    },
                )
                if (multiSelect) {
                    SharedSettingsPillButton(
                        label = if (selectedMulti.isNotEmpty()) {
                            stringResource(Res.string.ai_voice_confirm_count, selectedMulti.size)
                        } else {
                            stringResource(Res.string.action_confirm)
                        },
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
}

/**
 * Standalone wrapper around [CastManagerContent] for callers opening Cast Manager directly.
 */
@Composable
fun SharedBookCastManagerDialog(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    bookUrl: String,
    bookName: String,
    onDismiss: () -> Unit,
) {
    SharedFloatingDialog(
        onDismissRequest = {
            narration.stopPreview()
            onDismiss()
        },
        maxWidth = 640.dp,
        maxHeight = 640.dp,
        verticalSpacing = 12.dp,
    ) {
        CastManagerContent(
            graph = graph,
            narration = narration,
            bookUrl = bookUrl,
            bookName = bookName,
            onBack = null,
            onDismiss = {
                narration.stopPreview()
                onDismiss()
            },
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

/**
 * 1:1 Per-book AI Multi-Role Cast Manager matching Android `BookCastManagerSheetView`:
 * grouped sections (`本章角色` / `主要角色` / collapsible 2-column `龙套角色`),
 * wide 2-column cards on desktop, gender & extra badges, add character, search, filter pills,
 * live audition, and voice pinning with in-dialog `设为龙套` switch.
 */
@Composable
private fun CastManagerContent(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    bookUrl: String,
    bookName: String,
    onBack: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val wide = isWideDesktopModal()
    val casts by graph.books.casts.collectAsState()
    val voices by narration.availableVoices.collectAsState()
    val httpSources by graph.books.httpTtsSources.collectAsState()
    val readState by narration.state.collectAsState()
    val voicePool by graph.books.voicePool.collectAsState()
    val bookKey = remember(bookUrl) { graph.books.bookKeyFor(bookUrl) }
    val cast = casts[bookKey] ?: casts[bookUrl]
    val characters = cast?.characters.orEmpty()
    val chapterSpeakers = remember(readState.paragraphSpeakers) {
        readState.paragraphSpeakers.values.asSequence().flatten().map { it.speaker }.toCollection(LinkedHashSet())
    }

    var searchQuery by remember(bookUrl) { mutableStateOf("") }
    var filter by remember(bookUrl) { mutableStateOf(SharedCastFilter.All) }
    var extrasExpanded by remember(bookUrl) { mutableStateOf(false) }
    var newCharName by remember(bookUrl) { mutableStateOf("") }
    var pinningCharName by remember { mutableStateOf<String?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }

    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)
    val sysDefaultLabel = stringResource(Res.string.book_tts_system_default)
    val followDefaultLabel = stringResource(Res.string.ai_voice_follow_default)

    LaunchedEffect(Unit) { narration.refreshVoices() }
    LaunchedEffect(chapterSpeakers.isEmpty()) {
        if (chapterSpeakers.isEmpty() && filter == SharedCastFilter.Chapter) filter = SharedCastFilter.All
    }

    val isFiltered = filter != SharedCastFilter.All || searchQuery.isNotBlank()
    val inChapterChars = remember(characters, chapterSpeakers) {
        if (chapterSpeakers.isEmpty()) emptyList() else characters.filter { it.name in chapterSpeakers }
    }
    val otherMains = remember(characters, chapterSpeakers) {
        characters.filter { it.tier == RoleTier.Main && it.name !in chapterSpeakers }
    }
    val otherExtras = remember(characters, chapterSpeakers) {
        characters.filter { it.tier == RoleTier.Extra && it.name !in chapterSpeakers }
    }

    val filteredChars = remember(characters, searchQuery, filter, chapterSpeakers) {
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

    @Composable
    fun CharacterCard(
        character: BookCharacter,
        shape: RoundedCornerShape,
        modifier: Modifier = Modifier,
    ) {
        val resolvedVoice = remember(character, httpSources, voicePool) {
            character.pinnedVoice ?: graph.books.resolveVoiceForUtterance(
                bookUrl = bookUrl,
                kind = SegmentKind.Dialogue,
                speaker = character.name,
            )
        }
        val voiceLabel = resolvedVoice?.let { voiceRefLabel(it, sysDefaultLabel, followDefaultLabel) } ?: followDefaultLabel
        val supporting = if (character.pinnedVoice != null) {
            stringResource(Res.string.ai_cast_voice_locked, voiceLabel)
        } else {
            voiceLabel
        }
        Surface(
            shape = shape,
            color = palette.cardSurface,
            modifier = modifier,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedQuietClickable { pinningCharName = character.name }
                    .heightIn(min = 52.dp)
                    .padding(start = 13.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = character.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        CastGenderBadges(gender = character.gender, isExtra = character.tier == RoleTier.Extra)
                    }
                    Text(
                        text = supporting,
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (resolvedVoice != null) {
                    SharedDialogCircleButton(
                        icon = SharedIcons.Filled.PlayArrow,
                        contentDescription = stringResource(Res.string.book_tts_preview),
                        size = 28.dp,
                        iconSize = 15.dp,
                        onClick = {
                            previewError = null
                            narration.previewVoiceRef(resolvedVoice, sampleText) { err ->
                                previewError = "$previewFailedPrefix · $err" // ui-text: data
                            }
                        },
                    )
                }
                SharedDialogCircleButton(
                    icon = SharedIcons.Outlined.Delete,
                    contentDescription = stringResource(Res.string.purify_delete),
                    size = 26.dp,
                    iconSize = 15.dp,
                    containerColor = Color.Transparent,
                    onClick = {
                        graph.books.removeCharacter(bookUrl, character.name)
                        narration.refreshMultiRoleBindings(requeue = true)
                    },
                )
            }
        }
    }

    @Composable
    fun CharacterSectionGrid(list: List<BookCharacter>) {
        if (wide) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                list.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CharacterCard(
                            character = pair[0],
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        if (pair.size > 1) {
                            CharacterCard(
                                character = pair[1],
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                list.forEachIndexed { idx, ch ->
                    CharacterCard(
                        character = ch,
                        shape = sharedSplicedItemShape(idx, list.size),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SharedDialogHeader(
            title = stringResource(Res.string.ai_cast_title),
            countBadge = characters.size,
            supporting = bookName.takeIf { it.isNotBlank() },
            onBack = onBack,
            onDismiss = onDismiss,
        )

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
            SharedInlineActionButton(
                label = stringResource(Res.string.action_confirm),
                primary = true,
                enabled = newCharName.isNotBlank(),
                size = SharedFieldSize.Compact,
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
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TtsFilterChip(
                    label = stringResource(Res.string.ai_cast_filter_all),
                    selected = filter == SharedCastFilter.All,
                    onClick = { filter = SharedCastFilter.All },
                )
                if (chapterSpeakers.isNotEmpty()) {
                    TtsFilterChip(
                        label = stringResource(Res.string.ai_cast_filter_chapter),
                        selected = filter == SharedCastFilter.Chapter,
                        onClick = { filter = SharedCastFilter.Chapter },
                    )
                }
                TtsFilterChip(
                    label = stringResource(Res.string.ai_cast_filter_main),
                    selected = filter == SharedCastFilter.Main,
                    onClick = { filter = SharedCastFilter.Main },
                )
                TtsFilterChip(
                    label = stringResource(Res.string.ai_cast_filter_extra),
                    selected = filter == SharedCastFilter.Extra,
                    onClick = { filter = SharedCastFilter.Extra },
                )
            }
        }

        previewError?.let { err ->
            Text(err, style = MaterialTheme.typography.labelSmall, color = scheme.error)
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (characters.isEmpty()) {
                Text(
                    text = stringResource(Res.string.ai_cast_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else if (isFiltered) {
                if (filteredChars.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.ai_cast_search_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    CharacterSectionGrid(filteredChars)
                }
            } else {
                if (inChapterChars.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.ai_cast_chapter_section, inChapterChars.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    CharacterSectionGrid(inChapterChars)
                }
                if (otherMains.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.ai_cast_main_section, otherMains.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    CharacterSectionGrid(otherMains)
                }
                if (otherExtras.isNotEmpty()) {
                    val extraModeLabel = stringResource(
                        if (voicePool.extraVoiceMode == ExtraVoiceMode.Unified) {
                            Res.string.ai_voice_extra_unified_short
                        } else {
                            Res.string.ai_voice_extra_split_short
                        },
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(role = Role.Button) { extrasExpanded = !extrasExpanded }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.ai_cast_extra_section, otherExtras.size, extraModeLabel),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (extrasExpanded) SharedIcons.Filled.KeyboardArrowUp else SharedIcons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (extrasExpanded) {
                        val cols = if (wide) 3 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            otherExtras.chunked(cols).forEach { chunk ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    chunk.forEach { ch ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.cardSurface,
                                            modifier = Modifier.weight(1f).height(42.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .sharedQuietClickable(role = Role.Button) { pinningCharName = ch.name }
                                                    .padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = ch.name,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = scheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                CastGenderBadges(gender = ch.gender, isExtra = false)
                                            }
                                        }
                                    }
                                    repeat(cols - chunk.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pinningCharName?.let { targetName ->
        val target = characters.firstOrNull { it.name == targetName }
        if (target != null) {
            val isExtra = target.tier == RoleTier.Extra
            SharedVoiceSlotPickerDialog(
                title = target.name,
                multiSelect = false,
                initialSingle = target.pinnedVoice,
                voices = voices,
                httpSources = httpSources,
                narration = narration,
                headerContent = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable(role = Role.Switch) {
                                    val nextTier = if (isExtra) RoleTier.Main else RoleTier.Extra
                                    graph.books.setCharacterTier(bookUrl, bookName, target.name, nextTier)
                                    narration.refreshMultiRoleBindings(requeue = true)
                                    if (!isExtra) pinningCharName = null
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.ai_cast_mark_extra),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            SharedXmSwitch(checked = isExtra, onCheckedChange = null)
                        }
                    }
                },
                onSaveSingle = { picked ->
                    graph.books.pinCharacterVoice(bookUrl, bookName, target.name, picked)
                    narration.refreshMultiRoleBindings(requeue = true)
                    pinningCharName = null
                },
                onDismiss = { pinningCharName = null },
            )
        }
    }
}

/**
 * Wide landscape-native speaker reassignment dialog (matches Android `ReassignSpeakerSheet`).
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
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val casts by graph.books.casts.collectAsState()
    val readState by narration.state.collectAsState()
    val bookKey = remember(bookUrl) { graph.books.bookKeyFor(bookUrl) }
    val characters = (casts[bookKey] ?: casts[bookUrl])?.characters.orEmpty()
    val chapterSpeakers = remember(readState.paragraphSpeakers) {
        readState.paragraphSpeakers.values.asSequence().flatten().map { it.speaker }.toSet()
    }
    var query by remember { mutableStateOf("") }
    val sysDefaultLabel = stringResource(Res.string.book_tts_system_default)
    val followDefaultLabel = stringResource(Res.string.ai_voice_follow_default)

    val filtered = remember(characters, query, currentSpeaker, chapterSpeakers) {
        val q = query.trim()
        val matched = if (q.isEmpty()) characters else characters.filter { c ->
            c.name.contains(q, ignoreCase = true) || c.aliases.any { it.contains(q, ignoreCase = true) }
        }
        matched.sortedWith(
            compareByDescending<BookCharacter> { it.name == currentSpeaker }
                .thenByDescending { it.name in chapterSpeakers }
                .thenBy { if (it.tier == RoleTier.Main) 0 else 1 },
        )
    }

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 520.dp,
        maxHeight = 540.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(Res.string.ai_cast_reassign_title),
            onDismiss = onDismiss,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                modifier = Modifier.weight(1f),
            )
            SharedInlineActionButton(
                label = stringResource(Res.string.action_confirm),
                primary = true,
                enabled = query.isNotBlank(),
                size = SharedFieldSize.Compact,
                onClick = {
                    val clean = query.trim()
                    if (clean.isNotEmpty()) {
                        narration.reassignUtteranceSpeaker(utteranceIndex, clean)
                        onDismiss()
                    }
                },
            )
        }

        if (filtered.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
            ) {
                filtered.forEachIndexed { idx, ch ->
                    val selected = ch.name == currentSpeaker
                    val resolved = remember(ch) {
                        ch.pinnedVoice ?: graph.books.resolveVoiceForUtterance(
                            bookUrl = bookUrl,
                            kind = SegmentKind.Dialogue,
                            speaker = ch.name,
                        )
                    }
                    val voiceLabel = resolved?.let { voiceRefLabel(it, sysDefaultLabel, followDefaultLabel) }
                        ?: followDefaultLabel
                    Surface(
                        shape = sharedSplicedItemShape(idx, filtered.size),
                        color = palette.cardSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sharedQuietClickable {
                                    narration.reassignUtteranceSpeaker(utteranceIndex, ch.name)
                                    onDismiss()
                                }
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = ch.name,
                                        fontSize = 14.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) scheme.primary else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    CastGenderBadges(gender = ch.gender, isExtra = ch.tier == RoleTier.Extra)
                                }
                                Text(
                                    text = voiceLabel,
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (selected) {
                                Icon(
                                    SharedIcons.Outlined.Check,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1:1 Unified Voice, HTTP TTS & Multi-Role Manager modal matching Android `BookTtsManagerSheet`:
 * - Wide desktop-native `SharedFloatingDialog` (`640.dp`);
 * - Complete HTTP TTS management directly inside the modal (`+` Import URL / Paste JSON / New Source,
 *   `Refresh All`, `...` Export All / Clear All, per-row Config / Refresh / Edit / Copy / Delete, search,
 *   and direct Import & New buttons on empty state);
 * - In-place horizontal sliding transitions across `ModeHome` ↔ `CastManager` ↔ `SourceLibrary`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun SharedBookTtsManagerDialog(
    graph: AppGraph,
    narration: SharedBookNarrationCoordinator,
    onOpenAiSettings: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val clipboard = LocalClipboardManager.current
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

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
    val chapterSpeakerNames = remember(narrationState.paragraphSpeakers) {
        narrationState.paragraphSpeakers.values.asSequence().flatten().map { it.speaker }.toCollection(LinkedHashSet())
    }
    val previewCharacters = remember(castChars, chapterSpeakerNames) {
        castChars.sortedWith(
            compareByDescending<BookCharacter> { it.name in chapterSpeakerNames }
                .thenBy { if (it.tier == RoleTier.Main) 0 else 1 },
        ).take(CastPreviewChipLimit)
    }

    val aiReason = sharedAiRequirementReason(aiConfig)
    val multiRoleActive = aiReason == null && aiConfig.multiRoleEnabled
    val hasLinkedSources = remember(httpSources) { httpSources.any { it.hasImportUrl() } }
    var view by rememberSaveable { mutableStateOf(TtsManagerView.ModeHome) }
    var singleEngineTab by rememberSaveable {
        mutableIntStateOf(if (settings.ttsEngineType == TtsEngineType.Http && httpSources.isNotEmpty()) 0 else 1)
    }
    var voiceQuery by remember { mutableStateOf("") }
    var httpQuery by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var refreshingLinked by remember { mutableStateOf(false) }

    var showAddMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var importDialogTab by remember { mutableStateOf<Int?>(null) }
    var editingSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var creatingNewSource by remember { mutableStateOf(false) }
    var deletingSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    var aiPromptReason by remember { mutableStateOf<SharedAiRequirementReason?>(null) }
    var editingPoolSlot by remember { mutableStateOf<SharedVoicePoolSlot?>(null) }
    var loginConfigSource by remember { mutableStateOf<HttpTtsSource?>(null) }
    var speakerPickerSource by remember { mutableStateOf<HttpTtsSource?>(null) }

    val sampleText = stringResource(Res.string.book_tts_preview_sample)
    val previewFailedPrefix = stringResource(Res.string.book_tts_preview_failed)
    val copiedText = stringResource(Res.string.book_tts_export_copied)
    val sysDefaultLabel = stringResource(Res.string.book_tts_system_default)
    val followDefaultLabel = stringResource(Res.string.ai_voice_follow_default)
    val unsetLabel = stringResource(Res.string.ai_field_unset)

    val singleVoiceDisplay = remember(settings, httpSources, configVersion, sysDefaultLabel) {
        if (settings.ttsEngineType == TtsEngineType.Http) {
            val src = settings.ttsHttpSourceId?.let { id -> httpSources.firstOrNull { it.id == id } }
            if (src != null) {
                val sp = src.activeSpeaker()
                if (sp != null) "${src.name} · ${sp.speakerName}" else src.name
            } else {
                settings.ttsSystemVoiceName.ifBlank { sysDefaultLabel }
            }
        } else {
            settings.ttsSystemVoiceName.ifBlank { sysDefaultLabel }
        }
    }
    val narratorLabel = voicePool.narrator?.let { voiceRefLabel(it, sysDefaultLabel, followDefaultLabel) }
        ?: stringResource(Res.string.ai_voice_follow_single_with_name, singleVoiceDisplay)

    LaunchedEffect(Unit) { narration.refreshVoices() }
    LaunchedEffect(httpSources.size) {
        if (httpSources.size < 6 && httpQuery.isNotEmpty()) httpQuery = ""
    }

    fun refreshLinkedSources() {
        if (refreshingLinked || !hasLinkedSources) return
        scope.launch {
            refreshingLinked = true
            statusMsg = null
            statusIsError = false
            graph.books.refreshAllHttpTtsUrls().onSuccess { summary ->
                narration.onHttpTtsConfigChanged()
                statusIsError = false
                statusMsg = formatSharedHttpTtsRefreshMessage(summary)
            }.onFailure { err ->
                statusIsError = true
                statusMsg = err.message?.takeIf { it.isNotBlank() }
                    ?: getString(Res.string.book_tts_http_refresh_failed)
            }
            refreshingLinked = false
        }
    }

    fun refreshSingleSource(src: HttpTtsSource) {
        if (refreshingLinked || !src.hasImportUrl()) return
        scope.launch {
            refreshingLinked = true
            statusMsg = null
            statusIsError = false
            graph.books.refreshHttpTtsSource(src.id).onSuccess { summary ->
                narration.onHttpTtsConfigChanged()
                statusIsError = false
                statusMsg = formatSharedHttpTtsRefreshMessage(summary)
            }.onFailure { err ->
                statusIsError = true
                statusMsg = err.message?.takeIf { it.isNotBlank() }
                    ?: getString(Res.string.book_tts_http_refresh_failed)
            }
            refreshingLinked = false
        }
    }

    @Composable
    fun HttpHeaderActions() {
        if (hasLinkedSources) {
            SharedDialogCircleButton(
                icon = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.book_tts_http_refresh_all),
                busy = refreshingLinked,
                onClick = ::refreshLinkedSources,
            )
        }
        Box {
            SharedDialogCircleButton(
                icon = SharedIcons.Outlined.Add,
                contentDescription = stringResource(Res.string.book_tts_http_add),
                contentColor = scheme.primary,
                onClick = { showAddMenu = true },
            )
            SharedMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                SharedMenuItem(
                    text = stringResource(Res.string.book_sources_import_url),
                    icon = SharedIcons.Outlined.Link,
                    onClick = {
                        showAddMenu = false
                        importDialogTab = 0
                    },
                )
                SharedMenuItem(
                    text = stringResource(Res.string.book_sources_import_paste),
                    icon = SharedIcons.Outlined.ContentPaste,
                    onClick = {
                        showAddMenu = false
                        importDialogTab = 1
                    },
                )
                SharedMenuItem(
                    text = stringResource(Res.string.book_tts_http_new),
                    icon = SharedIcons.Outlined.Edit,
                    onClick = {
                        showAddMenu = false
                        creatingNewSource = true
                        editingSource = HttpTtsSource()
                    },
                )
            }
        }
        if (httpSources.isNotEmpty()) {
            Box {
                SharedDialogCircleButton(
                    icon = SharedIcons.Outlined.MoreHoriz,
                    contentDescription = stringResource(Res.string.book_tts_http_more),
                    onClick = { showOverflowMenu = true },
                )
                SharedMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                    if (hasLinkedSources) {
                        SharedMenuItem(
                            text = stringResource(Res.string.book_tts_http_refresh_all),
                            icon = SharedIcons.Outlined.Refresh,
                            onClick = {
                                showOverflowMenu = false
                                refreshLinkedSources()
                            },
                        )
                    }
                    SharedMenuItem(
                        text = stringResource(Res.string.book_tts_http_export_all),
                        icon = SharedIcons.Outlined.ContentPaste,
                        onClick = {
                            showOverflowMenu = false
                            val json = graph.books.exportHttpTtsSources()
                            clipboard.setText(AnnotatedString(json))
                            statusIsError = false
                            statusMsg = copiedText
                        },
                    )
                    SharedMenuItem(
                        text = stringResource(Res.string.book_tts_http_clear_all),
                        icon = SharedIcons.Outlined.Delete,
                        destructive = true,
                        onClick = {
                            showOverflowMenu = false
                            showClearAllConfirm = true
                        },
                    )
                }
            }
        }
    }

    @Composable
    fun SingleVoiceCatalogBody(libraryOnly: Boolean) {
        val allowSelect = !libraryOnly && !multiRoleActive
        val filteredHttp = remember(httpSources, httpQuery, configVersion) {
            val q = httpQuery.trim()
            if (q.isEmpty()) httpSources else httpSources.filter { src ->
                src.name.contains(q, ignoreCase = true) ||
                    src.speakers.any { sp -> sp.speakerName.contains(q, ignoreCase = true) }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SharedSlidingSegments(
                labels = listOf(
                    stringResource(Res.string.book_tts_engine_http),
                    stringResource(Res.string.book_tts_engine_system),
                ),
                selected = singleEngineTab,
                onSelect = { singleEngineTab = it },
            )

            statusMsg?.takeIf { it.isNotBlank() }?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (statusIsError) scheme.errorContainer.copy(alpha = 0.78f)
                    else scheme.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (statusIsError) scheme.onErrorContainer else scheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        SharedDialogCircleButton(
                            icon = SharedIcons.Outlined.Close,
                            contentDescription = stringResource(Res.string.action_close),
                            size = 24.dp,
                            iconSize = 14.dp,
                            containerColor = Color.Transparent,
                            onClick = { statusMsg = null },
                        )
                    }
                }
            }

            if (singleEngineTab == 0) {
                if (httpSources.size >= 6) {
                    SharedXmTextField(
                        value = httpQuery,
                        onValueChange = { httpQuery = it },
                        placeholder = stringResource(Res.string.book_tts_http_search),
                        leadingIcon = SharedIcons.Outlined.Search,
                        size = SharedFieldSize.Compact,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (httpSources.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.book_tts_http_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.book_tts_import),
                                    primary = true,
                                    onClick = { importDialogTab = 0 },
                                )
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.book_tts_http_new),
                                    neutral = true,
                                    onClick = {
                                        creatingNewSource = true
                                        editingSource = HttpTtsSource()
                                    },
                                )
                            }
                        }
                    }
                } else if (filteredHttp.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_tts_http_search_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                        filteredHttp.forEachIndexed { idx, src ->
                            val selected = allowSelect && settings.ttsEngineType == TtsEngineType.Http && settings.ttsHttpSourceId == src.id
                            val activeSpeaker = remember(src, configVersion) { src.activeSpeaker() }
                            val activeEmotion = remember(src, configVersion) { src.activeEmotion() }
                            val previewKey = "http:${src.id}:"
                            val previewing = narrationState.previewing && narrationState.previewKey == previewKey
                            var showRowMenu by remember(src.id) { mutableStateOf(false) }

                            Surface(
                                shape = sharedSplicedItemShape(idx, filteredHttp.size),
                                color = palette.cardSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (allowSelect) {
                                                Modifier.sharedQuietClickable { narration.selectHttpTtsSource(src.id) }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .heightIn(min = 56.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (allowSelect) {
                                        SharedDialogRadioDot(selected)
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = src.name,
                                            fontSize = 14.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) scheme.primary else scheme.onSurface,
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
                                                append(src.url.substringAfter("://").take(56))
                                            }
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                fontSize = 12.sp,
                                                color = scheme.onSurfaceVariant,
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
                                        SharedDialogCircleButton(
                                            icon = SharedIcons.Outlined.Tune,
                                            contentDescription = stringResource(Res.string.book_tts_http_config),
                                            size = 32.dp,
                                            iconSize = 16.dp,
                                            onClick = { loginConfigSource = src },
                                        )
                                    }
                                    SharedDialogCircleButton(
                                        icon = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                                        contentDescription = stringResource(
                                            if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview,
                                        ),
                                        size = 32.dp,
                                        iconSize = 16.dp,
                                        contentColor = if (previewing) scheme.primary else scheme.onSurfaceVariant,
                                        onClick = {
                                            statusMsg = null
                                            narration.previewHttpTts(src, sampleText) { err ->
                                                statusIsError = true
                                                statusMsg = "$previewFailedPrefix · $err" // ui-text: data
                                            }
                                        },
                                    )
                                    Box {
                                        SharedDialogCircleButton(
                                            icon = SharedIcons.Outlined.MoreVert,
                                            contentDescription = stringResource(Res.string.book_tts_http_more),
                                            size = 30.dp,
                                            iconSize = 16.dp,
                                            containerColor = Color.Transparent,
                                            onClick = { showRowMenu = true },
                                        )
                                        SharedMenu(
                                            expanded = showRowMenu,
                                            onDismissRequest = { showRowMenu = false },
                                        ) {
                                            if (src.hasLoginConfig()) {
                                                SharedMenuItem(
                                                    text = stringResource(Res.string.book_tts_http_config),
                                                    icon = SharedIcons.Outlined.Tune,
                                                    onClick = {
                                                        showRowMenu = false
                                                        loginConfigSource = src
                                                    },
                                                )
                                            }
                                            if (src.hasImportUrl()) {
                                                SharedMenuItem(
                                                    text = stringResource(Res.string.book_tts_http_refresh),
                                                    icon = SharedIcons.Outlined.Refresh,
                                                    onClick = {
                                                        showRowMenu = false
                                                        refreshSingleSource(src)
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
                                                    statusIsError = false
                                                    statusMsg = copiedText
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
                val defaultSelected = allowSelect && settings.ttsEngineType == TtsEngineType.System && settings.ttsSystemVoiceName.isBlank()
                val shownVoices = filteredVoices.take(40)
                val totalSystemRows = 1 + shownVoices.size
                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                    QuickSystemVoiceRow(
                        shape = sharedSplicedItemShape(0, totalSystemRows),
                        title = stringResource(Res.string.book_tts_system_default),
                        subtitle = null,
                        showRadio = allowSelect,
                        selected = defaultSelected,
                        previewing = narrationState.previewing && narrationState.previewKey == "sys:",
                        onSelect = { if (allowSelect) narration.selectSystemVoice("") },
                        onPreview = {
                            statusMsg = null
                            narration.previewSystemVoice("", sampleText) { err ->
                                statusIsError = true
                                statusMsg = "$previewFailedPrefix · $err" // ui-text: data
                            }
                        },
                    )
                    shownVoices.forEachIndexed { idx, voice ->
                        val selected = allowSelect && settings.ttsEngineType == TtsEngineType.System && settings.ttsSystemVoiceName == voice.name
                        QuickSystemVoiceRow(
                            shape = sharedSplicedItemShape(idx + 1, totalSystemRows),
                            title = voice.displayName,
                            subtitle = voice.localeTag.takeIf { it.isNotBlank() },
                            showRadio = allowSelect,
                            selected = selected,
                            previewing = narrationState.previewing && narrationState.previewKey == "sys:${voice.name}",
                            onSelect = { if (allowSelect) narration.selectSystemVoice(voice.name) },
                            onPreview = {
                                statusMsg = null
                                narration.previewSystemVoice(voice.name, sampleText) { err ->
                                    statusIsError = true
                                    statusMsg = "$previewFailedPrefix · $err" // ui-text: data
                                }
                            },
                        )
                    }
                }
                if (filteredVoices.isEmpty() && voices.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_tts_http_search_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                } else if (voices.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_tts_system_voice_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    SharedFloatingDialog(
        onDismissRequest = {
            narration.stopPreview()
            onDismiss()
        },
        maxWidth = 640.dp,
        maxHeight = 640.dp,
        verticalSpacing = 0.dp,
    ) {
        AnimatedContent(
            targetState = view,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                if (!animate) {
                    (EnterTransition.None togetherWith ExitTransition.None) using
                        SizeTransform(clip = true) { _, _ -> snap() }
                } else {
                    val forward = targetState != TtsManagerView.ModeHome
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
            label = "sharedTtsManagerView",
        ) { currentView ->
            when (currentView) {
                TtsManagerView.CastManager -> {
                    CastManagerContent(
                        graph = graph,
                        narration = narration,
                        bookUrl = bookUrl,
                        bookName = bookName,
                        onBack = { view = TtsManagerView.ModeHome },
                        onDismiss = {
                            narration.stopPreview()
                            onDismiss()
                        },
                    )
                }
                TtsManagerView.SourceLibrary -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedDialogHeader(
                            title = stringResource(Res.string.book_tts_source_library),
                            onBack = { view = TtsManagerView.ModeHome },
                            onDismiss = {
                                narration.stopPreview()
                                onDismiss()
                            },
                            actions = {
                                if (singleEngineTab == 0) {
                                    HttpHeaderActions()
                                }
                            },
                        )
                        SingleVoiceCatalogBody(libraryOnly = true)
                    }
                }
                TtsManagerView.ModeHome -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SharedDialogHeader(
                            title = stringResource(Res.string.book_tts_title),
                            onDismiss = {
                                narration.stopPreview()
                                onDismiss()
                            },
                            actions = {
                                if (!multiRoleActive && singleEngineTab == 0) {
                                    HttpHeaderActions()
                                } else if (multiRoleActive) {
                                    SharedDialogCircleButton(
                                        icon = SharedIcons.Outlined.Tune,
                                        contentDescription = stringResource(Res.string.book_tts_source_library),
                                        onClick = { view = TtsManagerView.SourceLibrary },
                                    )
                                }
                            },
                        )

                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.book_tts_mode_single),
                                stringResource(Res.string.book_tts_mode_multi),
                            ),
                            selected = if (multiRoleActive) 1 else 0,
                            onSelect = { idx ->
                                val wantMulti = idx == 1
                                if (wantMulti && aiReason != null) {
                                    aiPromptReason = aiReason
                                } else if (wantMulti != multiRoleActive) {
                                    graph.aiSettings.update { it.copy(multiRoleEnabled = wantMulti) }
                                    narration.refreshMultiRoleBindings(requeue = true)
                                }
                            },
                        )

                        if (!multiRoleActive) {
                            SingleVoiceCatalogBody(libraryOnly = false)
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 480.dp)
                                    .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (bookUrl.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = palette.cardSurface,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .sharedQuietClickable(role = Role.Button) {
                                                    view = TtsManagerView.CastManager
                                                }
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                SharedSettingsToneBadge(
                                                    icon = SharedIcons.Outlined.Person,
                                                    tone = SharedSettingsTone.Book,
                                                )
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = stringResource(Res.string.ai_cast_tab_roles),
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = scheme.onSurface,
                                                        )
                                                        if (castChars.isNotEmpty()) {
                                                            Text(
                                                                text = castChars.size.toString(),
                                                                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = scheme.onSurfaceVariant,
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .background(palette.softSurface)
                                                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                                                            )
                                                        }
                                                    }
                                                    if (castChars.isEmpty()) {
                                                        Text(
                                                            text = stringResource(Res.string.ai_cast_empty),
                                                            fontSize = 12.5.sp,
                                                            color = scheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    SharedIcons.Outlined.ChevronRight,
                                                    contentDescription = null,
                                                    tint = scheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            if (previewCharacters.isNotEmpty()) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    previewCharacters.forEach { c ->
                                                        val dotColor = when (c.gender) {
                                                            RoleGender.Male -> palette.bookFg
                                                            RoleGender.Female -> palette.musicFg
                                                            RoleGender.Unknown -> null
                                                        }
                                                        Row(
                                                            modifier = Modifier
                                                                .height(28.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(palette.softSurface)
                                                                .padding(horizontal = 9.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        ) {
                                                            if (dotColor != null) {
                                                                Box(
                                                                    Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(dotColor),
                                                                )
                                                            }
                                                            Text(
                                                                text = c.name,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = scheme.onSurface,
                                                                maxLines = 1,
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
                                                            text = if (castChars.size > CastPreviewChipLimit) {
                                                                stringResource(Res.string.transcript_glossary_manage_all, castChars.size)
                                                            } else {
                                                                stringResource(Res.string.transcript_glossary_manage)
                                                            },
                                                            style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = scheme.onPrimaryContainer,
                                                        )
                                                        Icon(
                                                            SharedIcons.Outlined.ChevronRight,
                                                            contentDescription = null,
                                                            tint = scheme.onPrimaryContainer,
                                                            modifier = Modifier.size(14.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.ai_voice_pool_short),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurfaceVariant,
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
                                        supporting = narratorLabel,
                                        showChevron = true,
                                        onClick = { editingPoolSlot = SharedVoicePoolSlot.Narrator },
                                    )
                                    SharedSplicedSettingsRow(
                                        shape = sharedSplicedItemShape(1, totalRows),
                                        icon = SharedIcons.Outlined.Person,
                                        tone = SharedSettingsTone.Book,
                                        title = stringResource(Res.string.ai_voice_slot_male_main),
                                        supporting = if (voicePool.maleMainVoices.isEmpty()) unsetLabel
                                        else voicePool.maleMainVoices.joinToString(" · ") { // ui-text: data
                                            voiceRefLabel(it, sysDefaultLabel, followDefaultLabel)
                                        },
                                        showChevron = true,
                                        onClick = { editingPoolSlot = SharedVoicePoolSlot.MaleMain },
                                    )
                                    SharedSplicedSettingsRow(
                                        shape = sharedSplicedItemShape(2, totalRows),
                                        icon = SharedIcons.Outlined.Person,
                                        tone = SharedSettingsTone.Amber,
                                        title = stringResource(Res.string.ai_voice_slot_female_main),
                                        supporting = if (voicePool.femaleMainVoices.isEmpty()) unsetLabel
                                        else voicePool.femaleMainVoices.joinToString(" · ") { // ui-text: data
                                            voiceRefLabel(it, sysDefaultLabel, followDefaultLabel)
                                        },
                                        showChevron = true,
                                        onClick = { editingPoolSlot = SharedVoicePoolSlot.FemaleMain },
                                    )
                                    if (voicePool.extraVoiceMode == ExtraVoiceMode.Unified) {
                                        SharedSplicedSettingsRow(
                                            shape = sharedSplicedItemShape(3, totalRows),
                                            icon = SharedIcons.Outlined.RecordVoiceOver,
                                            tone = SharedSettingsTone.Neutral,
                                            title = stringResource(Res.string.ai_voice_slot_unified_extra),
                                            supporting = voicePool.unifiedExtraVoice?.let {
                                                voiceRefLabel(it, sysDefaultLabel, followDefaultLabel)
                                            } ?: narratorLabel,
                                            showChevron = true,
                                            onClick = { editingPoolSlot = SharedVoicePoolSlot.UnifiedExtra },
                                        )
                                    } else {
                                        SharedSplicedSettingsRow(
                                            shape = sharedSplicedItemShape(3, totalRows),
                                            icon = SharedIcons.Outlined.Person,
                                            tone = SharedSettingsTone.Neutral,
                                            title = stringResource(Res.string.ai_voice_slot_male_extra),
                                            supporting = voicePool.maleExtraVoice?.let {
                                                voiceRefLabel(it, sysDefaultLabel, followDefaultLabel)
                                            } ?: narratorLabel,
                                            showChevron = true,
                                            onClick = { editingPoolSlot = SharedVoicePoolSlot.MaleExtra },
                                        )
                                        SharedSplicedSettingsRow(
                                            shape = sharedSplicedItemShape(4, totalRows),
                                            icon = SharedIcons.Outlined.Person,
                                            tone = SharedSettingsTone.Neutral,
                                            title = stringResource(Res.string.ai_voice_slot_female_extra),
                                            supporting = voicePool.femaleExtraVoice?.let {
                                                voiceRefLabel(it, sysDefaultLabel, followDefaultLabel)
                                            } ?: narratorLabel,
                                            showChevron = true,
                                            onClick = { editingPoolSlot = SharedVoicePoolSlot.FemaleExtra },
                                        )
                                    }
                                }

                                SharedSplicedSettingsRow(
                                    shape = sharedSplicedItemShape(0, 1),
                                    icon = SharedIcons.Outlined.Tune,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.book_tts_source_library),
                                    supporting = if (httpSources.isEmpty()) {
                                        stringResource(Res.string.book_tts_source_library_empty_summary)
                                    } else {
                                        stringResource(Res.string.book_tts_source_library_summary, httpSources.size)
                                    },
                                    showChevron = true,
                                    onClick = { view = TtsManagerView.SourceLibrary },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    importDialogTab?.let { startTab ->
        SharedHttpTtsImportDialog(
            initialTab = startTab,
            onDismiss = { importDialogTab = null },
            onImportText = { raw ->
                val res = graph.books.importHttpTtsFromText(raw)
                narration.onHttpTtsConfigChanged()
                scope.launch {
                    statusIsError = res.totalImported == 0
                    statusMsg = if (res.totalImported > 0) {
                        getString(Res.string.book_tts_http_import_done, res.totalImported, res.added, res.updated)
                    } else {
                        getString(Res.string.book_tts_http_import_none)
                    }
                }
                importDialogTab = null
            },
            onImportUrl = { url, onDone ->
                scope.launch {
                    val res = graph.books.importHttpTtsFromUrl(url)
                    res.onSuccess { outcome ->
                        narration.onHttpTtsConfigChanged()
                        statusIsError = outcome.totalImported == 0
                        statusMsg = if (outcome.totalImported > 0) {
                            getString(Res.string.book_tts_http_import_done, outcome.totalImported, outcome.added, outcome.updated)
                        } else {
                            getString(Res.string.book_tts_http_import_none)
                        }
                    }.onFailure { err ->
                        statusIsError = true
                        statusMsg = "${getString(Res.string.book_tts_http_refresh_failed)} · ${err.message.orEmpty()}" // ui-text: data
                    }
                    onDone()
                    importDialogTab = null
                }
            },
        )
    }

    editingSource?.let { initial ->
        SharedHttpTtsEditDialog(
            initial = initial,
            isNew = creatingNewSource,
            onDismiss = { editingSource = null },
            onSave = { updated ->
                graph.books.saveHttpTtsSource(updated)
                narration.onHttpTtsConfigChanged()
                editingSource = null
            },
        )
    }

    deletingSource?.let { target ->
        val usedByMultiRole = remember(target.id) { graph.books.isHttpTtsSourceUsedByMultiRole(target.id) }
        SharedHttpTtsDeleteDialog(
            sourceName = target.name,
            usedByMultiRole = usedByMultiRole,
            onConfirm = {
                graph.books.deleteHttpTtsSource(target.id)
                narration.onHttpTtsConfigChanged()
                deletingSource = null
            },
            onDismiss = { deletingSource = null },
        )
    }

    if (showClearAllConfirm) {
        SharedHttpTtsClearAllDialog(
            count = httpSources.size,
            onConfirm = {
                graph.books.clearHttpTtsSources()
                narration.onHttpTtsConfigChanged()
                showClearAllConfirm = false
            },
            onDismiss = { showClearAllConfirm = false },
        )
    }

    aiPromptReason?.let { reason ->
        SharedAiRequiredDialog(
            reason = reason,
            featureName = stringResource(Res.string.ai_multi_role_title),
            onDismiss = { aiPromptReason = null },
            onBeforeNavigate = onDismiss,
            onOpenSettings = onOpenAiSettings ?: LocalSharedOpenAiSettings.current,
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
        SharedHttpTtsSpeakerEmotionDialog(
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
            onPreviewError = { err ->
                statusIsError = true
                statusMsg = "$previewFailedPrefix · $err" // ui-text: data
            },
            onDismiss = { speakerPickerSource = null },
        )
    }
}

@Composable
private fun QuickSystemVoiceRow(
    shape: RoundedCornerShape,
    title: String,
    subtitle: String?,
    showRadio: Boolean,
    selected: Boolean,
    previewing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    Surface(
        shape = shape,
        color = palette.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (showRadio) Modifier.sharedQuietClickable(onClick = onSelect) else Modifier)
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showRadio) {
                SharedDialogRadioDot(selected)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            SharedDialogCircleButton(
                icon = if (previewing) SharedIcons.Filled.Pause else SharedIcons.Filled.PlayArrow,
                contentDescription = stringResource(if (previewing) Res.string.book_tts_stop else Res.string.book_tts_preview),
                size = 32.dp,
                iconSize = 16.dp,
                contentColor = if (previewing) scheme.primary else scheme.onSurfaceVariant,
                onClick = onPreview,
            )
        }
    }
}
