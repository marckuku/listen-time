package io.github.marckuku.listentime.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.settings.AppLanguage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * What 我的 holds: the audiobook account sits with the audiobook settings, since it is that account and nothing else,
 * then one card of entries that apply to the whole app. Each entry leads to the page that owns its settings, so this
 * page stays a short list of where things are.
 */
@Composable
internal fun SettingsGroups(
    accountName: String?,
    language: AppLanguage,
    onAccounts: () -> Unit,
    onLanguage: () -> Unit,
    onDownloads: () -> Unit,
    onListen: () -> Unit,
    onMusic: () -> Unit,
    onAppearance: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(XmLayout.SectionGap)) {
        SettingsGroup(R.string.settings_listen) {
            SettingsCard {
                SettingsRow(
                    stringResource(if (accountName == null) R.string.account_add else R.string.account_manage),
                    icon = XmIcons.Outlined.Person, supporting = accountName, onClick = onAccounts,
                )
                SettingsDivider()
                SettingsRow(stringResource(R.string.settings_listen_settings), icon = XmIcons.Outlined.Headphones, onClick = onListen)
            }
        }
        SettingsGroup(R.string.settings_general) {
            SettingsCard {
                SettingsRow(stringResource(R.string.settings_appearance), icon = XmIcons.Outlined.AutoAwesome, onClick = onAppearance)
                SettingsDivider()
                SettingsRow(
                    stringResource(R.string.setting_language), icon = XmIcons.Outlined.Language,
                    supporting = languageLabel(language), onClick = onLanguage,
                )
                SettingsDivider()
                SettingsRow(stringResource(R.string.downloads_title), icon = XmIcons.Outlined.Download, onClick = onDownloads)
                SettingsDivider()
                SettingsRow(stringResource(R.string.settings_music_settings), icon = XmIcons.Outlined.QueueMusic, onClick = onMusic)
            }
        }
    }
}

/** One titled group of cards, headed the way 我的 heads its own rows. */
@Composable
internal fun SettingsGroup(@StringRes label: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
        Text(
            stringResource(label), style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = XmLayout.PagePadding),
        )
        content()
    }
}

/**
 * The body of a settings page: cards down one column, narrow enough to read and scrollable when they do not fit, so a
 * tablet does not stretch rows across the whole window.
 */
@Composable
internal fun SettingsPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(vertical = XmLayout.ItemGap),
            verticalArrangement = Arrangement.spacedBy(XmLayout.SectionGap),
            content = content,
        )
    }
}
