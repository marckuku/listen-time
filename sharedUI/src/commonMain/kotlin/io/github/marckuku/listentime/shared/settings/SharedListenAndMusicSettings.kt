package io.github.marckuku.listentime.shared.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.media.HistoryUploadFeedback
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedDetailPaneLayout
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedDetailScrollColumn
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_quota_duration
import io.github.marckuku.listentime.shared.generated.resources.account_quota_less_minute
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.history_upload_confirm_body
import io.github.marckuku.listentime.shared.generated.resources.history_upload_confirm_title
import io.github.marckuku.listentime.shared.generated.resources.history_upload_done
import io.github.marckuku.listentime.shared.generated.resources.history_upload_enable
import io.github.marckuku.listentime.shared.generated.resources.history_upload_failed
import io.github.marckuku.listentime.shared.generated.resources.history_upload_off_hint
import io.github.marckuku.listentime.shared.generated.resources.history_upload_on_hint
import io.github.marckuku.listentime.shared.generated.resources.history_upload_sending
import io.github.marckuku.listentime.shared.generated.resources.history_upload_setting_error
import io.github.marckuku.listentime.shared.generated.resources.history_upload_sign_in
import io.github.marckuku.listentime.shared.generated.resources.history_upload_title
import io.github.marckuku.listentime.shared.generated.resources.history_upload_waiting
import io.github.marckuku.listentime.shared.generated.resources.music_cache_hint
import io.github.marckuku.listentime.shared.generated.resources.music_cache_limit_dialog_title
import io.github.marckuku.listentime.shared.generated.resources.music_cache_section_label
import io.github.marckuku.listentime.shared.generated.resources.music_download_quality
import io.github.marckuku.listentime.shared.generated.resources.music_download_quality_hint
import io.github.marckuku.listentime.shared.generated.resources.music_play_quality
import io.github.marckuku.listentime.shared.generated.resources.music_play_quality_hint
import io.github.marckuku.listentime.shared.generated.resources.music_quality_high
import io.github.marckuku.listentime.shared.generated.resources.music_quality_low
import io.github.marckuku.listentime.shared.generated.resources.music_quality_standard
import io.github.marckuku.listentime.shared.generated.resources.music_quality_super
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.settings_action_retry
import io.github.marckuku.listentime.shared.generated.resources.settings_action_sync_now
import io.github.marckuku.listentime.shared.generated.resources.settings_episode_cache
import io.github.marckuku.listentime.shared.generated.resources.settings_episode_cache_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_listen_account_sync
import io.github.marckuku.listentime.shared.generated.resources.settings_listen_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_me_plugins_empty
import io.github.marckuku.listentime.shared.generated.resources.settings_me_plugins_summary
import io.github.marckuku.listentime.shared.generated.resources.settings_music_section_quality
import io.github.marckuku.listentime.shared.generated.resources.settings_music_section_sources
import io.github.marckuku.listentime.shared.generated.resources.settings_music_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_storage_cache
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_account
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_error_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_expired_summary
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_loading_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_primary_summary
import io.github.marckuku.listentime.shared.generated.resources.settings_ximalaya_signed_out_hint
import io.github.marckuku.listentime.shared.listen.SharedXimalayaAccountPanel
import io.github.marckuku.listentime.shared.music.SharedPluginsScreen
import io.github.marckuku.listentime.shared.speech.SharedSpeechGlossariesPanel
import io.github.marckuku.listentime.shared.speech.SharedSpeechSettingsSection
import io.github.marckuku.listentime.shared.ui.SharedSegmentedSettingsCard
import io.github.marckuku.listentime.shared.ui.SharedSettingsAvatarBadge
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedStorageUsageSplicedCard
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.rememberSharedPageSlideSpec
import io.github.marckuku.listentime.shared.ui.sharedBackTransform
import io.github.marckuku.listentime.shared.ui.sharedOpenTransform
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Formats byte sizes cleanly with compact units (`0 B`, `12.4 MB`, `1.2 GB`). */
fun formatStorageSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        safe >= gb -> "${formatOneDecimal(safe / gb)} GB"
        safe >= mb -> "${formatOneDecimal(safe / mb)} MB"
        safe >= kb -> "${formatOneDecimal(safe / kb)} KB"
        else -> "$safe B"
    }
}

private fun formatOneDecimal(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0).toLong()
    val whole = rounded / 10L
    val frac = kotlin.math.abs(rounded % 10L)
    return if (frac == 0L) "$whole" else "$whole.$frac"
}

/**
 * Full Audiobook settings panel matching Android `ListenSettingsScreen`:
 * Ximalaya account drill-in, cloud listening progress upload consent + manual sync, and episode disk cache limits/clear.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedListenSettingsPanel(
    graph: AppGraph,
    onBeforeAccountMutation: suspend (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val accountsState by graph.accounts.state.collectAsState()
    val uploadState by graph.historyUploader.state.collectAsState()
    val limitBytes by graph.cacheLimits.episodeLimitBytes.collectAsState()
    val scope = rememberCoroutineScope()
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()

    var subPage by rememberSaveable { mutableStateOf(0) } // 0 = Main, 1 = Accounts, 2 = Glossaries
    var showUploadConfirm by rememberSaveable { mutableStateOf(false) }
    var usedBytes by remember { mutableLongStateOf(-1L) }

    SharedBackHandler(enabled = subPage != 0) { subPage = 0 }

    LaunchedEffect(subPage) {
        if (subPage == 0) {
            usedBytes = runCatching { graph.episodeStreamCache.totalBytes() }.getOrDefault(-1L)
        }
    }

    AnimatedContent(
        targetState = subPage,
        transitionSpec = {
            if (!animate) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else if (targetState > initialState) {
                sharedOpenTransform(1, slideSpec, motion.defaultEffectsSpec())
            } else {
                sharedBackTransform(1, slideSpec, motion.defaultEffectsSpec())
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "listenSettingsDrillIn",
    ) { activePage ->
        when (activePage) {
            1 -> {
                val detailLayout = LocalSharedDetailPaneLayout.current
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val extraEnd = detailLayout.extraEndPadding(maxWidth)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = detailLayout.startPadding,
                                    end = detailLayout.endPadding + extraEnd,
                                    top = detailLayout.topPadding,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SharedTopGlassIconButton(
                                icon = SharedIcons.Outlined.ArrowBack,
                                contentDescription = stringResource(Res.string.action_back),
                                onClick = { subPage = 0 },
                            )
                            Text(
                                text = stringResource(Res.string.settings_ximalaya_account),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        SharedXimalayaAccountPanel(
                            graph = graph,
                            onBeforeAccountMutation = onBeforeAccountMutation,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            2 -> SharedSpeechGlossariesPanel(
                graph = graph,
                onBack = { subPage = 0 },
            )
            else -> {
            val primary = (accountsState as? AccountsState.Ready)?.accounts?.firstOrNull { it.primary }
            val accountTone = if (accountsState is AccountsState.Unavailable || primary?.expired == true) {
                SharedSettingsTone.Danger
            } else {
                SharedSettingsTone.Listen
            }
            val accountSummary = when (accountsState) {
                AccountsState.Loading -> stringResource(Res.string.settings_ximalaya_loading_hint)
                AccountsState.Unavailable -> stringResource(Res.string.settings_ximalaya_error_hint)
                is AccountsState.Ready -> when {
                    primary == null -> stringResource(Res.string.settings_ximalaya_signed_out_hint)
                    primary.expired -> stringResource(Res.string.settings_ximalaya_expired_summary, primary.uid)
                    else -> {
                        val quotaText = primary.quota?.let { q ->
                            val remainingSec = q.remainingSeconds.coerceAtLeast(0L)
                            val totalMinutes = remainingSec / 60L
                            if (remainingSec in 1L..59L) {
                                stringResource(Res.string.account_quota_less_minute)
                            } else {
                                stringResource(
                                    Res.string.account_quota_duration,
                                    (totalMinutes / 60L).toString(),
                                    (totalMinutes % 60L).toString(),
                                )
                            }
                        } ?: "--"
                        stringResource(Res.string.settings_ximalaya_primary_summary, primary.uid, quotaText)
                    }
                }
            }
            val avatarInitial = primary?.uid?.takeLast(1)

            SharedDetailScrollColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.settings_listen_settings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_listen_account_sync)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            leading = {
                                SharedSettingsAvatarBadge(
                                    initial = avatarInitial,
                                    tone = accountTone,
                                )
                            },
                            title = stringResource(Res.string.settings_ximalaya_account),
                            supporting = accountSummary,
                            showChevron = true,
                            onClick = { subPage = 1 },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.CloudUpload,
                            tone = SharedSettingsTone.Listen,
                            title = stringResource(Res.string.history_upload_title),
                            supporting = stringResource(
                                if (uploadState.enabled) Res.string.history_upload_on_hint else Res.string.history_upload_off_hint,
                            ),
                            enabled = uploadState.ready && !uploadState.saving,
                            checked = uploadState.enabled,
                            onClick = {
                                if (uploadState.consentError) {
                                    graph.historyUploader.retryConsent()
                                } else if (uploadState.enabled) {
                                    graph.historyUploader.setEnabled(false)
                                } else {
                                    showUploadConfirm = true
                                }
                            },
                            trailing = {
                                SharedXmSwitch(
                                    checked = uploadState.enabled,
                                    enabled = uploadState.ready && !uploadState.saving,
                                    onCheckedChange = null,
                                )
                            },
                        )
                    }
                    if (uploadState.consentError) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Sync,
                                tone = SharedSettingsTone.Danger,
                                statusDotColor = MaterialTheme.colorScheme.error,
                                title = stringResource(Res.string.history_upload_setting_error),
                                enabled = !uploadState.saving,
                                onClick = { graph.historyUploader.retryConsent() },
                                trailing = {
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.settings_action_retry),
                                        enabled = !uploadState.saving,
                                        onClick = { graph.historyUploader.retryConsent() },
                                    )
                                },
                            )
                        }
                    } else if (uploadState.enabled) {
                        item { shape ->
                            val statusTitle = when {
                                uploadState.sending -> stringResource(Res.string.history_upload_sending)
                                uploadState.feedback == HistoryUploadFeedback.Uploaded -> stringResource(Res.string.history_upload_done)
                                uploadState.feedback == HistoryUploadFeedback.Failed -> stringResource(Res.string.history_upload_failed)
                                uploadState.feedback == HistoryUploadFeedback.SignIn -> stringResource(Res.string.history_upload_sign_in)
                                else -> stringResource(Res.string.history_upload_waiting)
                            }
                            val dotColor = when {
                                uploadState.feedback == HistoryUploadFeedback.Failed ||
                                    uploadState.feedback == HistoryUploadFeedback.SignIn -> MaterialTheme.colorScheme.error
                                uploadState.sending || uploadState.feedback == HistoryUploadFeedback.Uploaded -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline
                            }
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Sync,
                                tone = SharedSettingsTone.Neutral,
                                statusDotColor = dotColor,
                                title = statusTitle,
                                enabled = !uploadState.sending && !uploadState.saving,
                                onClick = { graph.historyUploader.retry() },
                                trailing = {
                                    SharedSettingsPillButton(
                                        label = stringResource(Res.string.settings_action_sync_now),
                                        enabled = !uploadState.sending && !uploadState.saving,
                                        onClick = { graph.historyUploader.retry() },
                                    )
                                },
                            )
                        }
                    }
                }

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_storage_cache)) {
                    item { shape ->
                        SharedStorageUsageSplicedCard(
                            shape = shape,
                            title = stringResource(Res.string.settings_episode_cache),
                            supporting = stringResource(Res.string.settings_episode_cache_hint),
                            dialogTitle = stringResource(Res.string.settings_episode_cache),
                            usedBytes = usedBytes,
                            limitBytes = limitBytes,
                            limits = SharedCacheLimitsStore.LimitOptionsBytes,
                            formatSize = ::formatStorageSize,
                            onSelectLimit = { bytes ->
                                graph.cacheLimits.setEpisodeLimitBytes(bytes)
                                scope.launch {
                                    graph.episodeStreamCache.setLimitBytes(bytes)
                                    usedBytes = runCatching { graph.episodeStreamCache.totalBytes() }.getOrDefault(-1L)
                                }
                            },
                            onClear = {
                                scope.launch {
                                    graph.episodeStreamCache.clear()
                                    usedBytes = 0L
                                }
                            },
                        )
                    }
                }

                SharedSpeechSettingsSection(
                    graph = graph,
                    onOpenGlossaries = { subPage = 2 },
                )
            }
        }
        }
    }

    if (showUploadConfirm) {
        XmAlertDialog(
            onDismissRequest = { showUploadConfirm = false },
            title = { Text(stringResource(Res.string.history_upload_confirm_title)) },
            text = { Text(stringResource(Res.string.history_upload_confirm_body)) },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    neutral = true,
                    onClick = { showUploadConfirm = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.history_upload_enable),
                    primary = true,
                    onClick = {
                        showUploadConfirm = false
                        graph.historyUploader.setEnabled(true)
                    },
                )
            },
        )
    }
}

/**
 * Full Music settings panel matching Android `MusicSettingsScreen`:
 * Plugin manager drill-in (with local `.js` import), Play & Download quality selectors, and Music stream cache management.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedMusicSettingsPanel(
    graph: AppGraph,
    onRequestImportPluginFile: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pluginsState by graph.plugins.plugins.collectAsState()
    val playQuality by graph.musicQuality.play.collectAsState()
    val downloadQuality by graph.musicQuality.download.collectAsState()
    val limitBytes by graph.cacheLimits.musicLimitBytes.collectAsState()
    val scope = rememberCoroutineScope()
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()

    var showPlugins by rememberSaveable { mutableStateOf(false) }
    var usedBytes by remember { mutableLongStateOf(-1L) }

    SharedBackHandler(enabled = showPlugins) { showPlugins = false }

    LaunchedEffect(showPlugins) {
        if (!showPlugins) {
            usedBytes = runCatching { graph.musicStreamCache.totalBytes() }.getOrDefault(-1L)
        }
    }

    val qualities = MusicQuality.entries
    val qualityLabels = listOf(
        stringResource(Res.string.music_quality_low),
        stringResource(Res.string.music_quality_standard),
        stringResource(Res.string.music_quality_high),
        stringResource(Res.string.music_quality_super),
    )

    AnimatedContent(
        targetState = showPlugins,
        transitionSpec = {
            if (!animate) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else if (targetState) {
                sharedOpenTransform(1, slideSpec, motion.defaultEffectsSpec())
            } else {
                sharedBackTransform(1, slideSpec, motion.defaultEffectsSpec())
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "musicSettingsDrillIn",
    ) { inPlugins ->
        if (inPlugins) {
            SharedPluginsScreen(
                graph = graph,
                onBack = { showPlugins = false },
                onRequestImportFile = onRequestImportPluginFile,
            )
        } else {
            val enabledCount = pluginsState.orEmpty().count { it.enabled }
            SharedDetailScrollColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.settings_music_settings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_music_section_sources)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Extension,
                            tone = SharedSettingsTone.Music,
                            title = stringResource(Res.string.plugins_title),
                            supporting = if (enabledCount > 0) {
                                stringResource(Res.string.settings_me_plugins_summary, enabledCount)
                            } else {
                                stringResource(Res.string.settings_me_plugins_empty)
                            },
                            showChevron = true,
                            onClick = { showPlugins = true },
                        )
                    }
                }

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_music_section_quality)) {
                    item { shape ->
                        SharedSegmentedSettingsCard(
                            shape = shape,
                            icon = SharedIcons.Outlined.GraphicEq,
                            tone = SharedSettingsTone.Music,
                            title = stringResource(Res.string.music_play_quality),
                            supporting = stringResource(Res.string.music_play_quality_hint),
                            labels = qualityLabels,
                            selected = qualities.indexOf(playQuality).coerceAtLeast(0),
                            onSelect = { idx -> graph.musicQuality.setPlay(qualities[idx]) },
                            wrapFourToTwoByTwo = true,
                        )
                    }
                    item { shape ->
                        SharedSegmentedSettingsCard(
                            shape = shape,
                            icon = SharedIcons.Outlined.Download,
                            tone = SharedSettingsTone.Listen,
                            title = stringResource(Res.string.music_download_quality),
                            supporting = stringResource(Res.string.music_download_quality_hint),
                            labels = qualityLabels,
                            selected = qualities.indexOf(downloadQuality).coerceAtLeast(0),
                            onSelect = { idx -> graph.musicQuality.setDownload(qualities[idx]) },
                            wrapFourToTwoByTwo = true,
                        )
                    }
                }

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_storage_cache)) {
                    item { shape ->
                        SharedStorageUsageSplicedCard(
                            shape = shape,
                            title = stringResource(Res.string.music_cache_section_label),
                            supporting = stringResource(Res.string.music_cache_hint),
                            dialogTitle = stringResource(Res.string.music_cache_limit_dialog_title),
                            usedBytes = usedBytes,
                            limitBytes = limitBytes,
                            limits = SharedCacheLimitsStore.LimitOptionsBytes,
                            formatSize = ::formatStorageSize,
                            onSelectLimit = { bytes ->
                                graph.cacheLimits.setMusicLimitBytes(bytes)
                                scope.launch {
                                    graph.musicStreamCache.setLimitBytes(bytes)
                                    usedBytes = runCatching { graph.musicStreamCache.totalBytes() }.getOrDefault(-1L)
                                }
                            },
                            onClear = {
                                scope.launch {
                                    graph.musicStreamCache.clear()
                                    usedBytes = 0L
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
