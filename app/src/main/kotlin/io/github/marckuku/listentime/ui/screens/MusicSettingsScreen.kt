package io.github.marckuku.listentime.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.media.MusicMediaCache
import io.github.marckuku.listentime.core.media.MusicQualitySettings
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsTone
import io.github.marckuku.listentime.ui.components.SplicedSettingsGroup
import io.github.marckuku.listentime.ui.components.SplicedSettingsRow
import io.github.marckuku.listentime.ui.icons.XmIcons

/** 我的 → 音乐设置: plugins, M3E segmented quality pickers, and media cache card. */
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
            SplicedSettingsGroup(R.string.settings_music_section_sources) {
                item { shape ->
                    val summary = when {
                        pluginCount != null && pluginCount > 0 ->
                            stringResource(R.string.settings_me_plugins_summary, pluginCount)
                        else ->
                            stringResource(R.string.settings_me_plugins_empty)
                    }
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.plugins_title),
                        icon = XmIcons.Outlined.Extension,
                        tone = SettingsTone.Music,
                        supporting = summary,
                        showChevron = true,
                        onClick = onPlugins,
                    )
                }
            }
            if (quality != null) {
                SplicedSettingsGroup(R.string.settings_music_section_quality) {
                    musicPlaybackItems(quality)
                }
            }
            if (cache != null) {
                SplicedSettingsGroup(R.string.settings_storage_cache) {
                    musicCacheItem(cache)
                }
            }
        }
    }
}
