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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.downloads.formatHumanBytes
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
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
    onAfterRestore: () -> Unit = {},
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
            .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
            .padding(bottom = LocalSharedBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_backup),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )

        val palette = rememberSharedSettingsPalette()

        SharedSplicedSettingsGroup(label = stringResource(Res.string.backup_export)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Person,
                    tone = if (includeLogins) SharedSettingsTone.Danger else SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.backup_include_logins),
                    supporting = stringResource(
                        if (includeLogins) Res.string.backup_include_logins_warning else Res.string.backup_include_logins_hint,
                    ),
                    supportingMaxLines = 3,
                    checked = includeLogins,
                    enabled = !busy,
                    onClick = { includeLogins = !includeLogins },
                    trailing = {
                        SharedXmSwitch(
                            checked = includeLogins,
                            onCheckedChange = null,
                            enabled = !busy,
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.MenuBook,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.backup_include_local_books),
                    supporting = if (localStats.count > 0) {
                        stringResource(
                            Res.string.backup_include_local_books_stats,
                            localStats.count,
                            formatHumanBytes(localStats.totalBytes),
                        )
                    } else {
                        stringResource(Res.string.backup_include_local_books_hint)
                    },
                    checked = if (localStats.count > 0) includeLocalBooks else null,
                    enabled = !busy && localStats.count > 0,
                    onClick = if (localStats.count > 0) { { includeLocalBooks = !includeLocalBooks } } else null,
                    trailing = if (localStats.count > 0) {
                        {
                            SharedXmSwitch(
                                checked = includeLocalBooks,
                                onCheckedChange = null,
                                enabled = !busy,
                            )
                        }
                    } else null,
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.CloudUpload,
                    tone = SharedSettingsTone.Listen,
                    title = stringResource(Res.string.backup_export),
                    enabled = !busy,
                    onClick = {
                        if (includeLogins) {
                            showLoginWarningDialog = true
                        } else {
                            executeExport()
                        }
                    },
                    trailing = {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            SharedSettingsPillButton(
                                label = stringResource(Res.string.backup_export),
                                primary = true,
                                enabled = !busy,
                                onClick = {
                                    if (includeLogins) showLoginWarningDialog = true else executeExport()
                                },
                            )
                        }
                    },
                )
            }
        }

        // Restore Card
        SharedSplicedSettingsGroup(label = stringResource(Res.string.backup_restore)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Download,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.backup_restore),
                    supporting = stringResource(Res.string.backup_restore_hint),
                    supportingMaxLines = 3,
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
                    trailing = {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.backup_restore),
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
                        )
                    },
                )
            }
        }
    }

    if (showLoginWarningDialog) {
        XmAlertDialog(
            onDismissRequest = { showLoginWarningDialog = false },
            title = { Text(stringResource(Res.string.backup_export_logins_title)) },
            text = { Text(stringResource(Res.string.backup_export_logins_body)) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.backup_export_confirm),
                    primary = true,
                    onClick = {
                        showLoginWarningDialog = false
                        executeExport()
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showLoginWarningDialog = false },
                )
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
                        onAfterRestore()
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

    XmAlertDialog(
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
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.backup_restore_confirm),
                    primary = true,
                    onClick = onConfirmRestore,
                )
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                enabled = !busy,
                onClick = onDismiss,
            )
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
