package io.github.marckuku.listentime.shared.book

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.book.model.HttpTtsSource
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_paste
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_url
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_clear_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_clear_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_content_type_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_content_type_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_delete_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_delete_used_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_edit
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_emotion_default
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_emotion_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_header_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_header_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_paste_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_url_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_url_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_import_url_optional_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_name_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_name_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_new
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_rate_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_rate_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_diff
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_diff_reset
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_no_change
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_refresh_updated
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_search_empty
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_speaker_all
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_url_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_http_url_label
import io.github.marckuku.listentime.shared.generated.resources.book_tts_import
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview
import io.github.marckuku.listentime.shared.generated.resources.book_tts_preview_sample
import io.github.marckuku.listentime.shared.generated.resources.book_tts_search_voice
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.purify_delete
import io.github.marckuku.listentime.shared.ui.SharedDialogCircleButton
import io.github.marckuku.listentime.shared.ui.SharedDialogFooter
import io.github.marckuku.listentime.shared.ui.SharedDialogHeader
import io.github.marckuku.listentime.shared.ui.SharedDialogRadioDot
import io.github.marckuku.listentime.shared.ui.SharedFieldSize
import io.github.marckuku.listentime.shared.ui.SharedFloatingDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.isWideDesktopModal
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

internal suspend fun formatSharedHttpTtsRefreshMessage(summary: SharedHttpTtsRefreshSummary): String = when {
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

/**
 * Wide landscape-native HTTP TTS Import modal (URL or Paste JSON) shared between
 * Reading Settings and the Narration Player / Reader TTS Voice Manager.
 */
@Composable
fun SharedHttpTtsImportDialog(
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onImportText: (String) -> Unit,
    onImportUrl: (String, () -> Unit) -> Unit,
) {
    var mode by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var urlText by rememberSaveable { mutableStateOf("") }
    var rawJson by rememberSaveable { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }

    SharedFloatingDialog(
        onDismissRequest = { if (!importing) onDismiss() },
        maxWidth = 540.dp,
        maxHeight = 520.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(Res.string.book_tts_import),
            onDismiss = { if (!importing) onDismiss() },
        )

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
                onImeAction = {
                    if (!importing && urlText.isNotBlank()) {
                        importing = true
                        onImportUrl(urlText.trim()) { importing = false }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            SharedXmTextField(
                value = rawJson,
                onValueChange = { rawJson = it },
                placeholder = stringResource(Res.string.book_tts_http_import_paste_hint),
                minLines = 5,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val canConfirm = !importing && if (mode == 0) urlText.isNotBlank() else rawJson.isNotBlank()
        SharedDialogFooter(
            leading = if (importing) ({
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }) else null,
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    enabled = !importing,
                    onClick = onDismiss,
                )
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
}

/**
 * Wide landscape-native HTTP TTS Create / Edit modal (2-column paired optional fields on wide desktop).
 */
@Composable
fun SharedHttpTtsEditDialog(
    initial: HttpTtsSource,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (HttpTtsSource) -> Unit,
) {
    val wide = isWideDesktopModal()
    var name by remember(initial) { mutableStateOf(initial.name) }
    var url by remember(initial) { mutableStateOf(initial.url) }
    var contentType by remember(initial) { mutableStateOf(initial.contentType.orEmpty()) }
    var header by remember(initial) { mutableStateOf(initial.header.orEmpty()) }
    var concurrentRate by remember(initial) { mutableStateOf(initial.concurrentRate.orEmpty()) }
    var importUrl by remember(initial) { mutableStateOf(initial.importUrl.orEmpty()) }
    val valid = name.isNotBlank() && url.isNotBlank()

    SharedFloatingDialog(
        onDismissRequest = onDismiss,
        maxWidth = 580.dp,
        maxHeight = 620.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = stringResource(if (isNew) Res.string.book_tts_http_new else Res.string.book_tts_http_edit),
            onDismiss = onDismiss,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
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
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SharedXmTextField(
                        value = contentType,
                        onValueChange = { contentType = it },
                        label = stringResource(Res.string.book_tts_http_content_type_label),
                        placeholder = stringResource(Res.string.book_tts_http_content_type_hint),
                        modifier = Modifier.weight(1f),
                    )
                    SharedXmTextField(
                        value = concurrentRate,
                        onValueChange = { concurrentRate = it },
                        label = stringResource(Res.string.book_tts_http_rate_label),
                        placeholder = stringResource(Res.string.book_tts_http_rate_hint),
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                SharedXmTextField(
                    value = contentType,
                    onValueChange = { contentType = it },
                    label = stringResource(Res.string.book_tts_http_content_type_label),
                    placeholder = stringResource(Res.string.book_tts_http_content_type_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
                SharedXmTextField(
                    value = concurrentRate,
                    onValueChange = { concurrentRate = it },
                    label = stringResource(Res.string.book_tts_http_rate_label),
                    placeholder = stringResource(Res.string.book_tts_http_rate_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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
                value = importUrl,
                onValueChange = { importUrl = it },
                label = stringResource(Res.string.book_tts_http_import_url_label),
                placeholder = stringResource(Res.string.book_tts_http_import_url_optional_hint),
                imeAction = ImeAction.Done,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SharedDialogFooter(
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = onDismiss,
                )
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
}

@Composable
fun SharedHttpTtsDeleteDialog(
    sourceName: String,
    usedByMultiRole: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.purify_delete)) },
        text = {
            Text(
                stringResource(
                    if (usedByMultiRole) Res.string.book_tts_http_delete_used_confirm else Res.string.book_tts_http_delete_confirm,
                    sourceName,
                ),
            )
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.purify_delete),
                danger = true,
                onClick = onConfirm,
            )
        },
    )
}

@Composable
fun SharedHttpTtsClearAllDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.book_tts_http_clear_all)) },
        text = { Text(stringResource(Res.string.book_tts_http_clear_confirm, count)) },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_clear),
                danger = true,
                onClick = onConfirm,
            )
        },
    )
}

/**
 * Wide landscape-native Speaker & Emotion picker for multi-speaker HTTP TTS sources
 * (2-column speaker cards on wide desktop with live audition).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedHttpTtsSpeakerEmotionDialog(
    source: HttpTtsSource,
    configVersion: Int,
    narration: SharedBookNarrationCoordinator?,
    onSelectSpeaker: (String?) -> Unit,
    onSelectEmotion: (String?) -> Unit,
    onPreviewError: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val wide = isWideDesktopModal()
    val activeSpeaker = remember(source, configVersion) { source.activeSpeaker() }
    val activeEmotion = remember(source, configVersion) { source.activeEmotion() }
    val narrationState = narration?.state?.collectAsState()?.value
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
                (q.isEmpty() || sp.speakerName.contains(q, ignoreCase = true) || sp.tags.any { it.contains(q, ignoreCase = true) })
        }
    }

    @Composable
    fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
        val bg = animateSharedColor(if (selected) scheme.primary else palette.softSurface, "spChipBg")
        val fg = animateSharedColor(if (selected) scheme.onPrimary else scheme.onSurfaceVariant, "spChipFg")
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

    SharedFloatingDialog(
        onDismissRequest = {
            narration?.stopPreview()
            onDismiss()
        },
        maxWidth = 620.dp,
        maxHeight = 620.dp,
        verticalSpacing = 12.dp,
    ) {
        SharedDialogHeader(
            title = source.name,
            countBadge = source.speakers.size.takeIf { it > 0 },
            onDismiss = {
                narration?.stopPreview()
                onDismiss()
            },
        )

        if (source.emotions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(Res.string.book_tts_http_emotion_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterPill(
                        label = stringResource(Res.string.book_tts_http_emotion_default),
                        selected = activeEmotion == null,
                        onClick = { onSelectEmotion(null) },
                    )
                    source.emotions.forEach { emo ->
                        FilterPill(
                            label = emo.emotionName,
                            selected = activeEmotion?.emotionTag == emo.emotionTag,
                            onClick = { onSelectEmotion(emo.emotionTag) },
                        )
                    }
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
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterPill(
                    label = stringResource(Res.string.book_tts_http_speaker_all),
                    selected = selectedGroup == null,
                    onClick = { selectedGroup = null },
                )
                groups.forEach { grp ->
                    FilterPill(
                        label = grp,
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (visibleSpeakers.isEmpty()) {
                Text(
                    text = stringResource(Res.string.book_tts_http_search_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                val rows = remember(visibleSpeakers, wide) {
                    if (wide) visibleSpeakers.chunked(2) else visibleSpeakers.map { listOf(it) }
                }
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pair.forEach { sp ->
                            val selected = activeSpeaker?.toneID == sp.toneID
                            val key = "http:${source.id}:${sp.toneID}"
                            val previewing = narrationState?.previewing == true && narrationState.previewKey == key
                            val rowBg = animateSharedColor(
                                if (selected) scheme.primaryContainer.copy(alpha = 0.55f) else palette.cardSurface,
                                "speakerRowBg",
                            )
                            val meta = (listOfNotNull(sp.groupName?.takeIf { it.isNotBlank() }) + sp.tags)
                                .distinct()
                                .joinToString(" · ") // ui-text: data
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .sharedQuietSelectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { onSelectSpeaker(sp.toneID) },
                                    )
                                    .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SharedDialogRadioDot(selected)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = sp.speakerName,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) scheme.primary else scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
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
                                        containerColor = if (selected) scheme.primaryContainer else palette.softSurface,
                                        contentColor = if (previewing || selected) scheme.primary else scheme.onSurfaceVariant,
                                        onClick = {
                                            narration.previewHttpTts(
                                                source = source,
                                                sampleText = sampleText,
                                                speaker = sp,
                                                emotion = activeEmotion,
                                                onError = onPreviewError,
                                            )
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
            trailing = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_close),
                    neutral = true,
                    onClick = {
                        narration?.stopPreview()
                        onDismiss()
                    },
                )
            },
        )
    }
}
