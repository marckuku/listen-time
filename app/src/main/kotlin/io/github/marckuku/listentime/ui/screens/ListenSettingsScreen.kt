package io.github.marckuku.listentime.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.media.EpisodeMediaCache
import io.github.marckuku.listentime.core.media.HistoryUploader
import io.github.marckuku.listentime.core.speech.TranscriptManager
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider

/**
 * 听书设置: where the listening history goes, how much of each episode is kept for offline listening,
 * and on-device speech-to-text settings including all modified album glossaries.
 */
@Composable
internal fun ListenSettingsPage(
    uploader: HistoryUploader?,
    episodeCache: EpisodeMediaCache?,
    speech: TranscriptManager? = null,
    onOpenGlossaries: () -> Unit = {},
    onBack: () -> Unit,
) {
    BrowsePage(stringResource(R.string.settings_listen_settings), onBack) {
        SettingsPage {
            if (uploader != null || episodeCache != null) {
                SettingsCard {
                    if (uploader != null) HistoryUploadSettings(uploader)
                    if (uploader != null && episodeCache != null) SettingsDivider()
                    if (episodeCache != null) EpisodeCacheSettings(episodeCache)
                }
            }
            if (speech != null) {
                SpeechSettingsSection(speech, onOpenGlossaries)
            }
        }
    }
}
