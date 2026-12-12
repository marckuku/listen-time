package io.github.marckuku.listentime.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.backup.BackupDraft
import io.github.marckuku.listentime.backup.BackupError
import io.github.marckuku.listentime.backup.BackupException
import io.github.marckuku.listentime.backup.BackupManager
import io.github.marckuku.listentime.backup.BackupPreview
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.icons.XmIcons
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 备份与恢复: exports and restores a ZIP archive containing settings, glossaries, library, download records, and
 * optionally account logins. Always previews archive contents before restoring and leaves playback/downloads paused.
 */
@Composable
internal fun BackupPage(
    backup: BackupManager,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var includeLogins by rememberSaveable { mutableStateOf(false) }
    var confirmExportLogins by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingDraft by remember { mutableStateOf<BackupDraft?>(null) }

    val exportSuccessText = stringResource(R.string.backup_export_saved)
    val restoreSuccessText = stringResource(R.string.backup_restore_done)
    val writeFailedText = stringResource(R.string.backup_error_write)
    val readFailedText = stringResource(R.string.backup_error_read)
    val restoreFailedText = stringResource(R.string.backup_error_restore)
    val tooLargeText = stringResource(R.string.backup_error_too_large)
    val invalidText = stringResource(R.string.backup_error_invalid)
    val unsupportedText = stringResource(R.string.backup_error_version)

    fun errorMessage(error: Throwable, fallback: String): String = when ((error as? BackupException)?.error) {
        BackupError.TooLarge -> tooLargeText
        BackupError.InvalidArchive -> invalidText
        BackupError.UnsupportedVersion -> unsupportedText
        BackupError.ReadFailed -> readFailedText
        BackupError.WriteFailed -> writeFailedText
        BackupError.RestoreFailed -> restoreFailedText
        null -> fallback
    }

    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            statusMessage = null
            try {
                val bytes = backup.export(includeAccounts = includeLogins)
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: throw BackupException(BackupError.WriteFailed)
                    output.use { it.write(bytes) }
                }
                statusMessage = exportSuccessText
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                statusMessage = errorMessage(error, writeFailedText)
            } finally {
                busy = false
            }
        }
    }

    val openDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            statusMessage = null
            try {
                val draft = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw BackupException(BackupError.ReadFailed)
                    input.use { backup.inspect(it) }
                }
                pendingDraft = draft
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                statusMessage = errorMessage(error, readFailedText)
            } finally {
                busy = false
            }
        }
    }

    fun launchExport() {
        val date = LocalDate.now().toString()
        val suffix = if (includeLogins) "-accounts" else ""
        createDocument.launch("ListenTime-$date$suffix.zip")
    }

    BrowsePage(stringResource(R.string.settings_backup), onBack) {
        SettingsPage {
            SettingsCard {
                SettingsRow(
                    title = stringResource(R.string.backup_include_logins),
                    icon = XmIcons.Outlined.Key,
                    supporting = stringResource(R.string.backup_include_logins_hint),
                    enabled = !busy,
                    role = Role.Switch,
                    onClick = { includeLogins = !includeLogins },
                    trailing = { Switch(checked = includeLogins, onCheckedChange = null, enabled = !busy) },
                )
                if (includeLogins) {
                    Text(
                        stringResource(R.string.backup_include_logins_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 56.dp, end = 16.dp, bottom = 12.dp),
                    )
                }
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.backup_export),
                    icon = XmIcons.Outlined.CloudUpload,
                    enabled = !busy,
                    onClick = {
                        if (includeLogins) confirmExportLogins = true else launchExport()
                    },
                )
                SettingsDivider()
                SettingsRow(
                    title = stringResource(R.string.backup_restore),
                    icon = XmIcons.Outlined.RestartAlt,
                    supporting = stringResource(R.string.backup_restore_hint),
                    enabled = !busy,
                    onClick = {
                        openDocument.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                    },
                )
            }

            if (busy) {
                LinearProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = XmLayout.PagePadding),
                )
            }

            statusMessage?.let { message ->
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = XmLayout.PagePadding)
                        .semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite },
                )
            }
        }
    }

    if (confirmExportLogins) {
        XmAlertDialog(
            onDismissRequest = { confirmExportLogins = false },
            title = { Text(stringResource(R.string.backup_export_logins_title)) },
            text = { Text(stringResource(R.string.backup_export_logins_body)) },
            dismissButton = {
                TextButton(onClick = { confirmExportLogins = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(onClick = {
                    confirmExportLogins = false
                    launchExport()
                }) {
                    Text(stringResource(R.string.backup_export_confirm))
                }
            },
        )
    }

    val draft = pendingDraft
    if (draft != null) {
        BackupPreviewDialog(
            preview = draft.preview,
            onDismiss = { pendingDraft = null },
            onConfirm = {
                pendingDraft = null
                scope.launch {
                    busy = true
                    statusMessage = null
                    try {
                        backup.restore(draft)
                        statusMessage = restoreSuccessText
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Throwable) {
                        statusMessage = errorMessage(error, restoreFailedText)
                    } finally {
                        busy = false
                    }
                }
            },
        )
    }
}

@Composable
private fun BackupPreviewDialog(
    preview: BackupPreview,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val lines = buildList {
        formatExportTime(preview.exportTime)?.let { time ->
            add(stringResource(R.string.backup_preview_time, time))
        }
        if (preview.hasSettings) {
            add(stringResource(R.string.backup_preview_settings))
        }
        if (preview.glossaryCount > 0) {
            add(stringResource(R.string.backup_preview_glossaries, preview.glossaryCount))
        }
        if (preview.historyCount > 0) {
            add(stringResource(R.string.backup_preview_history, preview.historyCount))
        }
        if (preview.bookmarkCount > 0) {
            add(stringResource(R.string.backup_preview_bookmarks, preview.bookmarkCount))
        }
        if (preview.likedSongCount > 0 || preview.sheetCount > 0 || preview.starredSheetCount > 0) {
            add(
                stringResource(
                    R.string.backup_preview_music,
                    preview.likedSongCount,
                    preview.sheetCount + preview.starredSheetCount,
                ),
            )
        }
        if (preview.downloadCount > 0) {
            add(stringResource(R.string.backup_preview_downloads, preview.downloadCount))
        }
        add(
            if (preview.includeLogins) {
                stringResource(R.string.backup_preview_accounts_included, preview.accountCount)
            } else {
                stringResource(R.string.backup_preview_accounts_omitted)
            },
        )
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_preview_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                lines.forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                }
                if (preview.remapsDownloadFolder) {
                    Text(
                        stringResource(R.string.backup_preview_remap_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    stringResource(R.string.backup_preview_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.backup_restore_confirm))
            }
        },
    )
}

private fun formatExportTime(iso: String): String? = runCatching {
    val instant = Instant.parse(iso)
    val local = instant.atZone(ZoneId.systemDefault())
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).format(local)
}.getOrNull()
