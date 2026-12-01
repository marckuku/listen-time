package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.core.media.HistoryUploadFeedback
import io.github.marckuku.listentime.core.media.HistoryUploader

@Composable
internal fun HistoryUploadSettings(uploader: HistoryUploader) {
    val state by uploader.state.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    val canChange = state.ready && !state.saving && !state.consentError
    SettingsRow(
        stringResource(R.string.history_upload_title),
        icon = XmIcons.Outlined.CloudUpload,
        supporting = stringResource(if (state.enabled) R.string.history_upload_on_hint else R.string.history_upload_off_hint),
        enabled = canChange,
        role = Role.Switch,
        onClick = { if (state.enabled) uploader.setEnabled(false) else confirm = true },
        trailing = { Switch(checked = state.enabled, onCheckedChange = null, enabled = canChange) },
    )

    if (state.consentError) {
        SettingsRow(
            stringResource(R.string.action_retry), supporting = stringResource(R.string.history_upload_setting_error),
            onClick = uploader::retryConsent,
        )
    } else if (state.enabled) {
        val feedback = when {
            state.sending -> R.string.history_upload_sending
            state.feedback == HistoryUploadFeedback.Uploaded -> R.string.history_upload_done
            state.feedback == HistoryUploadFeedback.Failed -> R.string.history_upload_failed
            state.feedback == HistoryUploadFeedback.SignIn -> R.string.history_upload_sign_in
            else -> R.string.history_upload_waiting
        }
        SettingsRow(
            stringResource(R.string.history_upload_retry), icon = XmIcons.Outlined.Sync,
            supporting = stringResource(feedback), enabled = !state.sending, onClick = uploader::retry,
        )
    }

    if (confirm && canChange && !state.enabled) {
        XmAlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.history_upload_confirm_title)) },
            text = { Text(stringResource(R.string.history_upload_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { confirm = false; uploader.setEnabled(true) }) {
                    Text(stringResource(R.string.history_upload_enable))
                }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}
