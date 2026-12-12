package io.github.marckuku.listentime.ui.screens

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmSheet
import io.github.marckuku.listentime.core.speech.AlbumGlossary
import io.github.marckuku.listentime.core.speech.TranscriptManager
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.EmptyState
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.components.SheetHeader
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * 语音转文字 settings card inside 听书设置: offline speech pack download/removal,
 * generated transcript cache cleanup, and entry to all modified album glossaries.
 */
@Composable
internal fun SpeechSettingsSection(
    speech: TranscriptManager,
    onOpenGlossaries: () -> Unit,
) {
    val context = LocalContext.current
    val modelState by speech.models.state.collectAsStateWithLifecycle()
    val autoTranscribe by speech.autoTranscribe.collectAsStateWithLifecycle()
    val glossaries by speech.glossaries.glossaries.collectAsStateWithLifecycle()
    val modifiedCount = remember(glossaries) { glossaries.values.count { it.entries.isNotEmpty() } }

    var cacheBytes by rememberSaveable { mutableLongStateOf(0L) }
    var cacheCount by rememberSaveable { mutableIntStateOf(0) }
    var showClearCache by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(showClearCache) {
        if (!showClearCache) {
            cacheBytes = speech.store.usedBytes()
            cacheCount = speech.store.count()
        }
    }

    SettingsGroup(R.string.settings_speech_section) {
        SettingsCard {
            SettingsRow(
                title = stringResource(R.string.settings_speech_auto_transcribe),
                icon = XmIcons.Outlined.AutoAwesome,
                supporting = stringResource(R.string.settings_speech_auto_transcribe_hint),
                role = Role.Switch,
                onClick = { speech.setAutoTranscribe(!autoTranscribe) },
                trailing = { Switch(checked = autoTranscribe, onCheckedChange = null) },
            )
            SettingsDivider()
            SpeechPackStatusRow(
                modelState = modelState,
                packSizeLabel = Formatter.formatShortFileSize(context, speech.models.packSizeBytes),
                onDownload = { speech.models.startDownload() },
                onCancel = { speech.models.cancelDownload() },
                onDelete = { speech.deleteModel() },
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_speech_glossaries),
                icon = XmIcons.Outlined.Edit,
                supporting = if (modifiedCount > 0) {
                    stringResource(R.string.settings_speech_glossaries_summary, modifiedCount)
                } else {
                    stringResource(R.string.settings_speech_glossaries_empty)
                },
                onClick = onOpenGlossaries,
            )
            SettingsDivider()
            SettingsRow(
                title = stringResource(R.string.settings_speech_cache),
                icon = XmIcons.Outlined.Lyrics,
                supporting = if (cacheCount > 0) {
                    stringResource(
                        R.string.settings_speech_cache_summary,
                        cacheCount,
                        Formatter.formatShortFileSize(context, cacheBytes),
                    )
                } else {
                    stringResource(R.string.settings_speech_cache_empty)
                },
                enabled = cacheCount > 0,
                onClick = { showClearCache = true },
            )
        }
    }

    if (showClearCache) {
        XmAlertDialog(
            onDismissRequest = { showClearCache = false },
            title = { Text(stringResource(R.string.settings_speech_cache)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_speech_cache_summary,
                        cacheCount,
                        Formatter.formatShortFileSize(context, cacheBytes),
                    ),
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearCache = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    speech.clearAllTranscripts()
                    cacheBytes = 0L
                    cacheCount = 0
                    showClearCache = false
                }) {
                    Text(stringResource(R.string.action_clear))
                }
            },
        )
    }
}

/**
 * 专辑角色词表管理: lists every album that has modified glossary settings and lets the listener
 * inspect, edit, add/remove terms, or clear any album directly from settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpeechGlossariesPage(
    speech: TranscriptManager,
    onBack: () -> Unit,
) {
    val glossaries by speech.glossaries.glossaries.collectAsStateWithLifecycle()
    val albums = remember(glossaries) {
        glossaries.values
            .filter { it.entries.isNotEmpty() }
            .sortedByDescending { it.updatedAtMs }
    }
    var editingAlbumId by rememberSaveable { mutableStateOf<String?>(null) }

    BrowsePage(stringResource(R.string.settings_speech_glossaries), onBack) {
        if (albums.isEmpty()) {
            EmptyState(
                text = stringResource(R.string.settings_speech_glossaries_empty),
                detail = stringResource(R.string.settings_speech_glossaries_empty_page),
                icon = XmIcons.Outlined.Edit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            SettingsPage {
                SettingsCard {
                    albums.forEachIndexed { index, glossary ->
                        if (index > 0) SettingsDivider()
                        val title = glossary.albumTitle.ifBlank {
                            stringResource(R.string.settings_speech_glossary_album_fallback, glossary.albumId)
                        }
                        val preview = glossary.entries.take(4).joinToString(" · ") { it.term }
                        val countLabel = stringResource(R.string.settings_speech_glossary_terms_count, glossary.entries.size)
                        SettingsRow(
                            title = title,
                            icon = XmIcons.Outlined.Album,
                            supporting = "$countLabel · $preview",
                            onClick = { editingAlbumId = glossary.albumId },
                        )
                    }
                }
            }
        }
    }

    val selectedId = editingAlbumId
    val selectedAlbum: AlbumGlossary? = selectedId?.let { glossaries[it] }
    if (selectedId != null && selectedAlbum != null) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        val title = selectedAlbum.albumTitle.ifBlank {
            stringResource(R.string.settings_speech_glossary_album_fallback, selectedAlbum.albumId)
        }
        XmSheet(
            onDismissRequest = { editingAlbumId = null },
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
                SheetHeader(title)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AlbumGlossaryEditor(
                        albumId = selectedAlbum.albumId,
                        albumTitle = selectedAlbum.albumTitle,
                        entries = selectedAlbum.entries,
                        store = speech.glossaries,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    } else if (selectedId != null) {
        // Close the sheet cleanly once the last term in the album is cleared.
        LaunchedEffect(selectedId) { editingAlbumId = null }
    }
}
