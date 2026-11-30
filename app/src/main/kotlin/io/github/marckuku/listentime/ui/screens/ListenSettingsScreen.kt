package io.github.marckuku.listentime.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.account.AccountViewModel
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.media.EpisodeMediaCache
import io.github.marckuku.listentime.core.media.HistoryUploader
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * 听书设置: the Ximalaya account these settings belong to, then where the listening history goes and how much of each
 * episode is kept for offline listening. The account lives here rather than in 我的 because it belongs to the audiobook
 * side alone — music needs no account at all.
 */
@Composable
internal fun ListenSettingsPage(
    accounts: AccountViewModel?,
    uploader: HistoryUploader?,
    episodeCache: EpisodeMediaCache?,
    onAccounts: () -> Unit,
    onLogin: () -> Unit,
    onBack: () -> Unit,
) {
    val state = accounts?.accounts?.collectAsStateWithLifecycle()?.value ?: AccountsState.Ready(emptyList())
    val primary = (state as? AccountsState.Ready)?.accounts?.firstOrNull { it.primary }
    BrowsePage(stringResource(R.string.settings_listen_settings), onBack) {
        SettingsPage {
            if (state is AccountsState.Unavailable) AccountReadError({ accounts?.retryLoad() }, accounts?.busy == true)
            SettingsCard {
                // 添加账号 only when the list is readable and empty; an unreadable list stays on 账号管理 with Retry.
                val addable = state is AccountsState.Ready && primary == null
                SettingsRow(
                    stringResource(if (addable) R.string.account_add else R.string.account_manage),
                    icon = XmIcons.Outlined.Person, supporting = primary?.let { accountName(it) },
                    onClick = if (addable) onLogin else onAccounts,
                )
                if (uploader != null) {
                    SettingsDivider()
                    HistoryUploadSettings(uploader)
                }
                if (episodeCache != null) {
                    SettingsDivider()
                    EpisodeCacheSettings(episodeCache)
                }
            }
        }
    }
}
