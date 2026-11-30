package io.github.marckuku.listentime.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.update.ReleasesPage
import io.github.marckuku.listentime.update.UpdateDownload
import io.github.marckuku.listentime.update.UpdateService
import java.io.File

/**
 * The update dialogs, hosted by the app rather than by 关于: a check finds a release whether or not that page is open,
 * and a download in progress has to stay visible wherever the listener goes.
 */
@Composable
fun UpdateDialogs(updates: UpdateService) {
    val state by updates.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var installFailed by rememberSaveable { mutableStateOf(false) }

    // Allowing installs happens in a system screen; the download runs meanwhile, so coming back lands on 安装.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val ready = state.download as? UpdateDownload.Ready
        if (ready != null && canInstall(context)) {
            updates.onInstallStarted()
            install(context, ready.file) { installFailed = true }
        }
    }

    val askPermission = remember(permission) { { permission.launch(unknownSources(context)) } }

    val release = state.release
    if (release != null && state.download == null) {
        AlertDialog(
            onDismissRequest = updates::dismiss,
            title = { Text(stringResource(R.string.update_available_title, release.version)) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
                ) {
                    Text(stringResource(R.string.update_available_body, updates.versionLabel))
                    if (release.notes.isNotBlank()) Text(release.notes)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    // Asked before the download so the system screen is out of the way by the time it finishes.
                    if (!canInstall(context)) askPermission()
                    updates.download()
                }) { Text(stringResource(R.string.update_download)) }
            },
            dismissButton = {
                Column {
                    TextButton(onClick = updates::ignore) { Text(stringResource(R.string.update_ignore)) }
                    TextButton(onClick = updates::dismiss) { Text(stringResource(R.string.update_later)) }
                }
            },
        )
    }

    when (val download = state.download) {
        is UpdateDownload.Running -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_available_title, download.release.version)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
                    val progress = download.progress
                    Text(stringResource(R.string.update_downloading, ((progress ?: 0f) * 100).toInt()))
                    if (progress == null) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = updates::closeDownload) { Text(stringResource(R.string.update_cancel)) }
            },
        )
        is UpdateDownload.Verifying -> AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_available_title, download.release.version)) },
            text = { Text(stringResource(R.string.update_verifying)) },
            confirmButton = {},
        )
        is UpdateDownload.Ready -> AlertDialog(
            onDismissRequest = updates::dismiss,
            title = { Text(stringResource(R.string.update_ready_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
                    Text(stringResource(R.string.update_ready_body))
                    if (installFailed) Text(stringResource(R.string.update_install_failed))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    installFailed = false
                    if (canInstall(context)) {
                        updates.onInstallStarted()
                        install(context, download.file) { installFailed = true }
                    } else {
                        askPermission()
                    }
                }) { Text(stringResource(R.string.update_install)) }
            },
            dismissButton = {
                TextButton(onClick = { openReleasePage(context, download.release.tag) }) {
                    Text(stringResource(R.string.update_open_page))
                }
            },
        )
        is UpdateDownload.Failed -> AlertDialog(
            onDismissRequest = updates::dismiss,
            title = { Text(stringResource(R.string.update_available_title, download.release.version)) },
            text = {
                Text(
                    stringResource(
                        if (download.mismatch) R.string.update_failed_verify else R.string.update_failed,
                    ),
                )
            },
            confirmButton = { TextButton(onClick = updates::retry) { Text(stringResource(R.string.action_retry)) } },
            dismissButton = { TextButton(onClick = updates::dismiss) { Text(stringResource(R.string.action_cancel)) } },
        )
        null -> Unit
    }
}

/** Whether this app may hand an APK to the installer, asked of the system each time because it can be revoked. */
private fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

/** The system screen that allows installing apps from this one, opened for this package. */
private fun unknownSources(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

/**
 * Hands the APK to the system installer. The file goes through the app's FileProvider because the installer is another
 * process; without it the install cannot start on any Android version this app supports.
 */
private fun install(context: Context, file: File, onFailure: () -> Unit) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, ApkMime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: IllegalArgumentException) {
        onFailure()
    } catch (_: ActivityNotFoundException) {
        onFailure()
    }
}

/** The release page in the browser: the way out when the check or the installer cannot run. */
internal fun openReleasePage(context: Context, tag: String?) {
    val url = if (tag != null) "$ReleasesPage/tag/$tag" else ReleasesPage
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Unit
    }
}

private const val ApkMime = "application/vnd.android.package-archive"
