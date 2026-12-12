package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.account.AccountViewModel
import io.github.marckuku.listentime.core.account.*
import io.github.marckuku.listentime.core.designsystem.*
import io.github.marckuku.listentime.settings.AppLanguage
import io.github.marckuku.listentime.settings.ContentPreference
import io.github.marckuku.listentime.ui.Destination
import coil3.compose.AsyncImage

@Composable
fun MeScreen(
    viewModel: AccountViewModel?,
    onManage: () -> Unit,
    onLogin: () -> Unit,
    language: AppLanguage,
    preference: ContentPreference,
    onPreference: (ContentPreference) -> Unit,
    onLanguage: () -> Unit,
    onAppearance: () -> Unit,
    onDownloads: () -> Unit,
    onListen: () -> Unit,
    onMusic: () -> Unit,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
) {
    val state = viewModel?.accounts?.collectAsStateWithLifecycle()?.value ?: AccountsState.Ready(emptyList())
    val primary = (state as? AccountsState.Ready)?.accounts?.firstOrNull { it.primary }
    TabScaffold(Destination.Me.label) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = XmLayout.ContentWidth)
                .fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = XmLayout.ItemGap),
                verticalArrangement = Arrangement.spacedBy(XmLayout.SectionGap)) {
                if (state is AccountsState.Loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding))
                Box(Modifier.padding(horizontal = XmLayout.PagePadding)) { AccountOperationFeedback(viewModel?.busy == true, viewModel?.errorCode) }
                // 添加账号 only when the list is readable and empty; an unreadable list opens 账号, where Retry lives.
                val addable = state is AccountsState.Ready && primary == null
                SettingsGroups(
                    accountTitle = if (addable) R.string.account_add else R.string.account_manage,
                    accountName = primary?.let { accountName(it) },
                    language = language,
                    preference = preference,
                    onPreference = onPreference,
                    onAccounts = if (addable) onLogin else onManage,
                    onLanguage = onLanguage,
                    onDownloads = onDownloads,
                    onListen = onListen,
                    onMusic = onMusic,
                    onAppearance = onAppearance,
                    onBackup = onBackup,
                    onAbout = onAbout,
                )
            }
        }
    }
}

@Composable
internal fun AccountAvatar(url: String? = null) {
    // The default picture stays underneath, so it shows while the avatar loads and if it cannot be loaded.
    Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        Icon(XmIcons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        if (url != null) AsyncImage(url, contentDescription = null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
internal fun languageLabel(language: AppLanguage): String = stringResource(when (language) {
    AppLanguage.System -> R.string.language_system
    AppLanguage.Chinese -> R.string.language_zh
    AppLanguage.English -> R.string.language_en
})

/** 语言: the three choices in a radio dialog, applied as one is picked. */
@Composable
internal fun LanguageDialog(selected: AppLanguage, onSelect: (AppLanguage) -> Unit, onDismiss: () -> Unit) {
    XmAlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.setting_language)) },
        text = { Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
            AppLanguage.entries.forEach { option ->
                Row(Modifier.fillMaxWidth().selectable(option == selected, role = Role.RadioButton, onClick = { onSelect(option) })
                    .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = option == selected, onClick = null)
                    Spacer(Modifier.width(16.dp))
                    Text(languageLabel(option))
                }
            }
        } }, confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

@XmPreviews
@Composable
private fun MeScreenPreview() = XmPreview {
    MeScreen(
        null, onManage = {}, onLogin = {}, language = AppLanguage.System,
        preference = ContentPreference.Listen, onPreference = {}, onLanguage = {},
        onAppearance = {}, onDownloads = {}, onListen = {}, onMusic = {}, onBackup = {}, onAbout = {},
    )
}
