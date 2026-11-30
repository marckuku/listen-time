package io.github.marckuku.listentime.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.media.MusicMediaCache
import io.github.marckuku.listentime.core.media.MusicQualitySettings
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.icons.XmIcons

/** 我的 → 音乐设置: where songs come from, how they play and how much space they may take. */
@Composable
internal fun MusicSettingsPage(
    pluginCount: Int?,
    quality: MusicQualitySettings?,
    cache: MusicMediaCache?,
    onPlugins: () -> Unit,
    onBack: () -> Unit,
) {
    BrowsePage(stringResource(R.string.settings_music_settings), onBack) {
        SettingsPage {
            SettingsCard {
                SettingsRow(
                    stringResource(R.string.plugins_title), icon = XmIcons.Outlined.QueueMusic,
                    supporting = pluginCount?.takeIf { it > 0 }?.toString(),
                    onClick = onPlugins,
                )
                if (quality != null) {
                    SettingsDivider()
                    MusicPlaybackSettings(quality)
                }
                if (cache != null) {
                    SettingsDivider()
                    MusicCacheSettings(cache)
                }
            }
        }
    }
}
