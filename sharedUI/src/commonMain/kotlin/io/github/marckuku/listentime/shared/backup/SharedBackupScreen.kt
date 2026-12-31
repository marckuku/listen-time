package io.github.marckuku.listentime.shared.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.downloads.formatHumanBytes
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.backup_error_invalid
import io.github.marckuku.listentime.shared.generated.resources.backup_error_read
import io.github.marckuku.listentime.shared.generated.resources.backup_error_restore
import io.github.marckuku.listentime.shared.generated.resources.backup_error_too_large
import io.github.marckuku.listentime.shared.generated.resources.backup_error_version
import io.github.marckuku.listentime.shared.generated.resources.backup_error_write
import io.github.marckuku.listentime.shared.generated.resources.backup_export
import io.github.marckuku.listentime.shared.generated.resources.backup_export_confirm
import io.github.marckuku.listentime.shared.generated.resources.backup_export_logins_body
import io.github.marckuku.listentime.shared.generated.resources.backup_export_logins_title
import io.github.marckuku.listentime.shared.generated.resources.backup_export_saved
import io.github.marckuku.listentime.shared.generated.resources.backup_include_local_books
import io.github.marckuku.listentime.shared.generated.resources.backup_include_local_books_hint
import io.github.marckuku.listentime.shared.generated.resources.backup_include_local_books_stats
import io.github.marckuku.listentime.shared.generated.resources.backup_include_logins
import io.github.marckuku.listentime.shared.generated.resources.backup_include_logins_hint
import io.github.marckuku.listentime.shared.generated.resources.backup_include_logins_warning
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_accounts_included
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_accounts_omitted
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books_rss
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books_rules
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books_sep
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books_shelf
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books_sources
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_books_tts
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_downloads
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_footer
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_history
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_local_books
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_music
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_plugin_subs_only
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_plugins
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_plugins_with_subs
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_remap_note
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_settings
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_time
import io.github.marckuku.listentime.shared.generated.resources.backup_preview_title
import io.github.marckuku.listentime.shared.generated.resources.backup_restore
import io.github.marckuku.listentime.shared.generated.resources.backup_restore_confirm
import io.github.marckuku.listentime.shared.generated.resources.backup_restore_done
import io.github.marckuku.listentime.shared.generated.resources.backup_restore_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_backup
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Cross-platform Backup & Restore panel following `harness/rules/ui.md` §4.3 & §6.1:
 * - Export and Restore are separated into clean spliced cards;
 * - Including account logins displays an explicit unencrypted warning and confirmation dialog;
 * - Restoring always previews archive contents and download path remapping before touching live state.
 */
@Composable
fun SharedBackupScreen(
    graph: AppGraph,
    appVersionName: String,
    onPickExportPath: suspend () -> String?,
    onPickImportPath: suspend () -> String?,
    onBeforeRestore: suspend () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    var includeLogins by remember { mutableStateOf(false) }
    var includeLocalBooks by remember { mutableStateOf(false) }
    var localStats by remember { mutableStateOf(SharedLocalBooksStats()) }
    var busy by remember { mutableStateOf(false) }
    var showLoginWarningDialog by remember { mutableStateOf(false) }
    var previewDraft by remember { mutableStateOf<SharedBackupDraft?>(null) }

    LaunchedEffect(Unit) {
        localStats = runCatching { graph.backup.localBooksStats() }.getOrDefault(SharedLocalBooksStats())
    }

    fun executeExport() {
        if (busy) return
        scope.launch {
            val targetPath = onPickExportPath() ?: return@launch
            busy = true
            val result = runCatching {
                graph.backup.exportToFile(
                    targetPath = targetPath,
                    versionName = appVersionName,
                    includeAccounts = includeLogins,
                    includeLocalBooks = includeLocalBooks,
                )
            }
            busy = false
            result.onSuccess {
                onShowMessage(getString(Res.string.backup_export_saved))
            }.onFailure { err ->
                onShowMessage(resolveBackupErrorMessage(err))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_backup),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )

        // Export Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.backup_include_logins_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.backup_include_logins),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (includeLogins) {
                            Text(
                                text = stringResource(Res.string.backup_include_logins_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Switch(checked = includeLogins, onCheckedChange = { includeLogins = it }, enabled = !busy)
                }

                if (localStats.count > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.backup_include_local_books),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = stringResource(
                                    Res.string.backup_include_local_books_stats,
                                    localStats.count,
                                    formatHumanBytes(localStats.totalBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = includeLocalBooks,
                            onCheckedChange = { includeLocalBooks = it },
                            enabled = !busy,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(Res.string.backup_include_local_books_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    enabled = !busy,
                    onClick = {
                        if (includeLogins) {
                            showLoginWarningDialog = true
                        } else {
                            executeExport()
                        }
                    },
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(SharedIcons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.backup_export))
                }
            }
        }

        // Restore Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.backup_restore),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(Res.string.backup_restore_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    enabled = !busy,
                    onClick = {
                        scope.launch {
                            val sourcePath = onPickImportPath() ?: return@launch
                            busy = true
                            val inspected = runCatching { graph.backup.inspectFile(sourcePath) }
                            busy = false
                            inspected.onSuccess { draft ->
                                previewDraft?.cleanup()
                                previewDraft = draft
                            }.onFailure { err ->
                                onShowMessage(resolveBackupErrorMessage(err))
                            }
                        }
                    },
                ) {
                    Icon(SharedIcons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.backup_restore))
                }
            }
        }
    }

    if (showLoginWarningDialog) {
        AlertDialog(
            onDismissRequest = { showLoginWarningDialog = false },
            title = { Text(stringResource(Res.string.backup_export_logins_title)) },
            text = { Text(stringResource(Res.string.backup_export_logins_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showLoginWarningDialog = false
                        executeExport()
                    },
                ) {
                    Text(stringResource(Res.string.backup_export_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLoginWarningDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    previewDraft?.let { draft ->
        SharedBackupRestorePreviewDialog(
            draft = draft,
            busy = busy,
            onDismiss = {
                draft.cleanup()
                previewDraft = null
            },
            onConfirmRestore = {
                if (busy) return@SharedBackupRestorePreviewDialog
                busy = true
                scope.launch {
                    val result = runCatching {
                        graph.backup.restore(draft, onBeforeRestore = onBeforeRestore)
                    }
                    busy = false
                    previewDraft = null
                    result.onSuccess {
                        onShowMessage(getString(Res.string.backup_restore_done))
                    }.onFailure { err ->
                        onShowMessage(resolveBackupErrorMessage(err))
                    }
                }
            },
        )
    }
}

/**
 * Reusable solid confirmation dialog previewing a validated `.zip` backup archive before restoring.
 * Used by both [SharedBackupScreen] and Desktop window drag-and-drop.
 */
@Composable
fun SharedBackupRestorePreviewDialog(
    draft: SharedBackupDraft,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmRestore: () -> Unit,
) {
    val p = draft.preview
    val sep = stringResource(Res.string.backup_preview_books_sep)
    val bookParts = buildList {
        if (p.bookCount > 0) add(stringResource(Res.string.backup_preview_books_shelf, p.bookCount))
        if (p.bookSourceCount > 0) add(stringResource(Res.string.backup_preview_books_sources, p.bookSourceCount))
        if (p.bookRssCount > 0) add(stringResource(Res.string.backup_preview_books_rss, p.bookRssCount))
        if (p.bookReplaceRuleCount > 0) add(stringResource(Res.string.backup_preview_books_rules, p.bookReplaceRuleCount))
        if (p.bookHttpTtsCount > 0) add(stringResource(Res.string.backup_preview_books_tts, p.bookHttpTtsCount))
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(Res.string.backup_preview_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (p.exportTime.isNotBlank()) {
                    Text(
                        text = stringResource(Res.string.backup_preview_time, p.exportTime.take(19).replace('T', ' ')),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (p.hasSettings) {
                    Text(stringResource(Res.string.backup_preview_settings), style = MaterialTheme.typography.bodySmall)
                }
                if (p.historyCount > 0) {
                    Text(stringResource(Res.string.backup_preview_history, p.historyCount), style = MaterialTheme.typography.bodySmall)
                }
                if (p.bookmarkCount > 0) {
                    Text(stringResource(Res.string.backup_preview_bookmarks, p.bookmarkCount), style = MaterialTheme.typography.bodySmall)
                }
                if (p.likedSongCount > 0 || p.sheetCount > 0 || p.starredSheetCount > 0) {
                    Text(
                        text = stringResource(Res.string.backup_preview_music, p.likedSongCount, p.sheetCount + p.starredSheetCount),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (p.hasPluginsSection) {
                    val pluginLine = when {
                        p.pluginCount > 0 && p.pluginSubscriptionCount > 0 ->
                            stringResource(Res.string.backup_preview_plugins_with_subs, p.pluginCount, p.pluginSubscriptionCount)
                        p.pluginCount > 0 -> stringResource(Res.string.backup_preview_plugins, p.pluginCount)
                        p.pluginSubscriptionCount > 0 ->
                            stringResource(Res.string.backup_preview_plugin_subs_only, p.pluginSubscriptionCount)
                        else -> null
                    }
                    pluginLine?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                if (p.hasBooksSection && bookParts.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.backup_preview_books, bookParts.joinToString(sep)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (p.localBookCount > 0) {
                    Text(
                        text = stringResource(Res.string.backup_preview_local_books, p.localBookCount),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (p.downloadCount > 0) {
                    Text(
                        text = stringResource(Res.string.backup_preview_downloads, p.downloadCount),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = if (p.includeLogins) {
                        stringResource(Res.string.backup_preview_accounts_included, p.accountCount)
                    } else {
                        stringResource(Res.string.backup_preview_accounts_omitted)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (p.includeLogins) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (p.remapsDownloadFolder) {
                    Text(
                        text = stringResource(Res.string.backup_preview_remap_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.backup_preview_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(enabled = !busy, onClick = onConfirmRestore) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(Res.string.backup_restore_confirm))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    )
}

suspend fun resolveBackupErrorMessage(error: Throwable): String {
    val kind = (error as? SharedBackupException)?.error
    return when (kind) {
        SharedBackupError.TooLarge -> getString(Res.string.backup_error_too_large)
        SharedBackupError.InvalidArchive -> getString(Res.string.backup_error_invalid)
        SharedBackupError.UnsupportedVersion -> getString(Res.string.backup_error_version)
        SharedBackupError.ReadFailed -> getString(Res.string.backup_error_read)
        SharedBackupError.WriteFailed -> getString(Res.string.backup_error_write)
        SharedBackupError.RestoreFailed, null -> getString(Res.string.backup_error_restore)
    }
}
