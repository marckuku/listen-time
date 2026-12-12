package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmPreview
import io.github.marckuku.listentime.core.designsystem.XmPreviews
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.components.openReleasePage
import io.github.marckuku.listentime.ui.components.openUrl
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.update.IssuesPage
import io.github.marckuku.listentime.update.ProjectPage
import io.github.marckuku.listentime.update.UpdateResult
import io.github.marckuku.listentime.update.UpdateService

/**
 * 关于: which version this is, and where a newer one comes from. The update card looks at the release page, downloads
 * what it finds and hands it to the system installer; the dialogs themselves belong to the app, so they show up
 * wherever the listener is. Licences open from the app card, in [LicensesPage].
 */
@Composable
internal fun AboutPage(updates: UpdateService, onLicenses: () -> Unit, onBack: () -> Unit) {
    val state by updates.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BrowsePage(stringResource(R.string.settings_about), onBack) {
        SettingsPage {
            SettingsGroup(R.string.settings_app) {
                SettingsCard {
                    SettingsRow(
                        stringResource(R.string.about_app_name),
                        supporting = stringResource(R.string.about_version, updates.versionLabel),
                    )
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.settings_licenses),
                        icon = XmIcons.Outlined.FileOpen,
                        onClick = onLicenses,
                    )
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.about_project_page),
                        icon = XmIcons.Outlined.Link,
                        onClick = { openUrl(context, ProjectPage) },
                    )
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.about_feedback),
                        icon = XmIcons.Outlined.ChatBubbleOutline,
                        onClick = { openUrl(context, IssuesPage) },
                    )
                }
            }
            SettingsGroup(R.string.settings_updates) {
                SettingsCard {
                    SettingsRow(
                        stringResource(R.string.about_update_check),
                        icon = XmIcons.Outlined.Refresh,
                        supporting = checkSummary(state.checking, state.result, state.release?.version),
                        enabled = !state.checking,
                        onClick = { updates.check(manual = true) },
                        trailing = if (state.checking) {
                            { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                        } else {
                            null
                        },
                    )
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.about_update_auto),
                        icon = XmIcons.Outlined.Sync,
                        supporting = stringResource(R.string.about_update_auto_hint),
                        role = Role.Switch,
                        onClick = { updates.setAutoCheck(!state.autoCheck) },
                        trailing = { Switch(checked = state.autoCheck, onCheckedChange = null) },
                    )
                    val ignored = state.ignored
                    if (ignored != null) {
                        SettingsDivider()
                        SettingsRow(
                            stringResource(R.string.about_update_ignored, ignored),
                            icon = XmIcons.Outlined.Cancel,
                            supporting = stringResource(R.string.about_update_restore),
                            onClick = updates::restoreIgnored,
                        )
                    }
                    if (state.result == UpdateResult.Failed || state.release != null) {
                        SettingsDivider()
                        SettingsRow(
                            stringResource(R.string.update_open_page),
                            icon = XmIcons.Outlined.Link,
                            onClick = { openReleasePage(context, state.release?.tag) },
                        )
                    }
                }
            }
        }
    }
}

/** What the last look found, if it has looked at all: an untouched row says nothing the title does not. */
@Composable
private fun checkSummary(checking: Boolean, result: UpdateResult?, version: String?): String? = when {
    checking -> stringResource(R.string.about_update_checking)
    result == UpdateResult.Latest -> stringResource(R.string.about_update_latest)
    result == UpdateResult.Failed -> stringResource(R.string.about_update_failed)
    result == UpdateResult.Available && version != null -> stringResource(R.string.about_update_available, version)
    else -> null
}

@XmPreviews
@Composable
private fun AboutPagePreview() = XmPreview {
    AboutPage(UpdateService(LocalContext.current), onLicenses = {}, onBack = {})
}
