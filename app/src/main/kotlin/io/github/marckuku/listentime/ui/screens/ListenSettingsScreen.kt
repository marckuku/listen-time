package io.github.marckuku.listentime.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.media.EpisodeMediaCache
import io.github.marckuku.listentime.core.media.HistoryUploader
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider

/** 我的 → 听书设置: the listening history upload and the space episodes may take. */
@Composable
internal fun ListenSettingsPage(uploader: HistoryUploader?, episodeCache: EpisodeMediaCache?, onBack: () -> Unit) {
    BrowsePage(stringResource(R.string.settings_listen_settings), onBack) {
        SettingsPage {
            if (uploader != null || episodeCache != null) {
                SettingsCard {
                    if (uploader != null) HistoryUploadSettings(uploader)
                    if (uploader != null && episodeCache != null) SettingsDivider()
                    if (episodeCache != null) EpisodeCacheSettings(episodeCache)
                }
            }
        }
    }
}
