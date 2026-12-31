package io.github.marckuku.listentime.shared.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import io.github.marckuku.listentime.core.media.HistoryUploadFeedback
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import io.github.marckuku.listentime.shared.generated.resources.history_upload_confirm_body
import io.github.marckuku.listentime.shared.generated.resources.history_upload_confirm_title
import io.github.marckuku.listentime.shared.generated.resources.history_upload_done
import io.github.marckuku.listentime.shared.generated.resources.history_upload_enable
import io.github.marckuku.listentime.shared.generated.resources.history_upload_failed
import io.github.marckuku.listentime.shared.generated.resources.history_upload_off_hint
import io.github.marckuku.listentime.shared.generated.resources.history_upload_on_hint
import io.github.marckuku.listentime.shared.generated.resources.history_upload_retry
import io.github.marckuku.listentime.shared.generated.resources.history_upload_sending
import io.github.marckuku.listentime.shared.generated.resources.history_upload_setting_error
import io.github.marckuku.listentime.shared.generated.resources.history_upload_sign_in
import io.github.marckuku.listentime.shared.generated.resources.history_upload_title
import io.github.marckuku.listentime.shared.generated.resources.music_cache_hint
import io.github.marckuku.listentime.shared.generated.resources.music_cache_limit_dialog_title
import io.github.marckuku.listentime.shared.generated.resources.music_cache_section_label
import io.github.marckuku.listentime.shared.generated.resources.music_cache_usage
import io.github.marckuku.listentime.shared.generated.resources.music_download_quality
import io.github.marckuku.listentime.shared.generated.resources.music_download_quality_hint
import io.github.marckuku.listentime.shared.generated.resources.music_play_quality
import io.github.marckuku.listentime.shared.generated.resources.music_play_quality_hint
import io.github.marckuku.listentime.shared.generated.resources.music_quality_high
import io.github.marckuku.listentime.shared.generated.resources.music_quality_low
import io.github.marckuku.listentime.shared.generated.resources.music_quality_standard
import io.github.marckuku.listentime.shared.generated.resources.music_quality_super
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.settings_action_clear
import io.github.marckuku.listentime.shared.generated.resources.settings_action_retry
import io.github.marckuku.listentime.shared.generated.resources.settings_action_sync_now
import io.github.marckuku.listentime.shared.generated.resources.settings_episode_cache
import io.github.marckuku.listentime.shared.generated.resources.settings_episode_cache_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_episode_cache_usage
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
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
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

    var showAccounts by rememberSaveable { mutableStateOf(false) }
    var showUploadConfirm by rememberSaveable { mutableStateOf(false) }
    var showCacheLimitDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var usedBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(showAccounts) {
        if (!showAccounts) {
            usedBytes = runCatching { graph.episodeStreamCache.totalBytes() }.getOrDefault(0L)
        }
    }

    AnimatedContent(
        targetState = showAccounts,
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
        label = "listenSettingsDrillIn",
    ) { inAccounts ->
        if (inAccounts) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Outlined.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                        onClick = { showAccounts = false },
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
        } else {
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
                        val quotaText = primary.quota?.let { "${it.remainingSeconds / 60L} min" } ?: "--"
                        stringResource(Res.string.settings_ximalaya_primary_summary, primary.uid, quotaText)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = LocalSharedBottomInset.current),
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
                            icon = SharedIcons.Outlined.Person,
                            tone = accountTone,
                            title = stringResource(Res.string.settings_ximalaya_account),
                            supporting = accountSummary,
                            showChevron = true,
                            onClick = { showAccounts = true },
                        )
                    }
                    item { shape ->
                        val uploadHint = when {
                            uploadState.consentError -> stringResource(Res.string.history_upload_setting_error)
                            uploadState.sending -> stringResource(Res.string.history_upload_sending)
                            uploadState.feedback == HistoryUploadFeedback.Uploaded -> stringResource(Res.string.history_upload_done)
                            uploadState.feedback == HistoryUploadFeedback.Failed -> stringResource(Res.string.history_upload_failed)
                            uploadState.feedback == HistoryUploadFeedback.SignIn -> stringResource(Res.string.history_upload_sign_in)
                            uploadState.enabled -> stringResource(Res.string.history_upload_on_hint)
                            else -> stringResource(Res.string.history_upload_off_hint)
                        }
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.CloudUpload,
                            tone = SharedSettingsTone.Listen,
                            title = stringResource(Res.string.history_upload_title),
                            supporting = uploadHint,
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
                                    onCheckedChange = { enable ->
                                        if (enable) showUploadConfirm = true else graph.historyUploader.setEnabled(false)
                                    },
                                )
                            },
                        )
                    }
                    if (uploadState.enabled || uploadState.consentError) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Sync,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.history_upload_retry),
                                enabled = !uploadState.sending && !uploadState.saving,
                                onClick = {
                                    if (uploadState.consentError) graph.historyUploader.retryConsent()
                                    else graph.historyUploader.retry()
                                },
                                trailing = {
                                    SharedSettingsPillButton(
                                        label = stringResource(
                                            if (uploadState.consentError) Res.string.settings_action_retry else Res.string.settings_action_sync_now,
                                        ),
                                        enabled = !uploadState.sending && !uploadState.saving,
                                        onClick = {
                                            if (uploadState.consentError) graph.historyUploader.retryConsent()
                                            else graph.historyUploader.retry()
                                        },
                                    )
                                },
                            )
                        }
                    }
                }

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_storage_cache)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Storage,
                            tone = SharedSettingsTone.Amber,
                            title = stringResource(Res.string.settings_episode_cache),
                            supporting = stringResource(
                                Res.string.settings_episode_cache_usage,
                                formatStorageSize(usedBytes),
                                formatStorageSize(limitBytes),
                            ) + " · " + stringResource(Res.string.settings_episode_cache_hint),
                            endValue = formatStorageSize(limitBytes),
                            showDropdownCaret = true,
                            onClick = { showCacheLimitDialog = true },
                        )
                    }
                    item { shape ->
                        val hasCache = usedBytes > 0L
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Delete,
                            tone = SharedSettingsTone.Danger,
                            title = stringResource(Res.string.settings_action_clear),
                            supporting = formatStorageSize(usedBytes),
                            enabled = hasCache,
                            onClick = if (hasCache) ({ showClearCacheDialog = true }) else null,
                            trailing = {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.settings_action_clear),
                                    danger = true,
                                    enabled = hasCache,
                                    onClick = { showClearCacheDialog = true },
                                )
                            },
                        )
                    }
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

    if (showCacheLimitDialog) {
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.settings_episode_cache),
            supporting = stringResource(Res.string.settings_episode_cache_hint),
            options = SharedCacheLimitsStore.LimitOptionsBytes.map { bytes ->
                SharedChoiceOption(value = bytes, label = formatStorageSize(bytes))
            },
            selected = limitBytes,
            tabular = true,
            onSelect = { bytes ->
                graph.cacheLimits.setEpisodeLimitBytes(bytes)
                scope.launch {
                    graph.episodeStreamCache.setLimitBytes(bytes)
                    usedBytes = runCatching { graph.episodeStreamCache.totalBytes() }.getOrDefault(0L)
                }
            },
            onDismiss = { showCacheLimitDialog = false },
        )
    }

    if (showClearCacheDialog) {
        XmAlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text(stringResource(Res.string.settings_episode_cache)) },
            text = {
                Text(
                    stringResource(
                        Res.string.settings_episode_cache_usage,
                        formatStorageSize(usedBytes),
                        formatStorageSize(limitBytes),
                    ),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { showClearCacheDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_clear),
                    danger = true,
                    onClick = {
                        showClearCacheDialog = false
                        scope.launch {
                            graph.episodeStreamCache.clear()
                            usedBytes = 0L
                        }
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
    var showCacheLimitDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var usedBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(showPlugins) {
        if (!showPlugins) {
            usedBytes = runCatching { graph.musicStreamCache.totalBytes() }.getOrDefault(0L)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = LocalSharedBottomInset.current),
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
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.GraphicEq,
                            tone = SharedSettingsTone.Music,
                            title = stringResource(Res.string.music_play_quality),
                            supporting = stringResource(Res.string.music_play_quality_hint),
                            trailing = {
                                Box(Modifier.width(260.dp)) {
                                    SharedSlidingSegments(
                                        labels = qualityLabels,
                                        selected = qualities.indexOf(playQuality).coerceAtLeast(0),
                                        onSelect = { idx -> graph.musicQuality.setPlay(qualities[idx]) },
                                    )
                                }
                            },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Download,
                            tone = SharedSettingsTone.Listen,
                            title = stringResource(Res.string.music_download_quality),
                            supporting = stringResource(Res.string.music_download_quality_hint),
                            trailing = {
                                Box(Modifier.width(260.dp)) {
                                    SharedSlidingSegments(
                                        labels = qualityLabels,
                                        selected = qualities.indexOf(downloadQuality).coerceAtLeast(0),
                                        onSelect = { idx -> graph.musicQuality.setDownload(qualities[idx]) },
                                    )
                                }
                            },
                        )
                    }
                }

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_storage_cache)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Storage,
                            tone = SharedSettingsTone.Amber,
                            title = stringResource(Res.string.music_cache_section_label),
                            supporting = stringResource(
                                Res.string.music_cache_usage,
                                formatStorageSize(usedBytes),
                                formatStorageSize(limitBytes),
                            ) + " · " + stringResource(Res.string.music_cache_hint),
                            endValue = formatStorageSize(limitBytes),
                            showDropdownCaret = true,
                            onClick = { showCacheLimitDialog = true },
                        )
                    }
                    item { shape ->
                        val hasCache = usedBytes > 0L
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Delete,
                            tone = SharedSettingsTone.Danger,
                            title = stringResource(Res.string.settings_action_clear),
                            supporting = formatStorageSize(usedBytes),
                            enabled = hasCache,
                            onClick = if (hasCache) ({ showClearCacheDialog = true }) else null,
                            trailing = {
                                SharedSettingsPillButton(
                                    label = stringResource(Res.string.settings_action_clear),
                                    danger = true,
                                    enabled = hasCache,
                                    onClick = { showClearCacheDialog = true },
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (showCacheLimitDialog) {
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.music_cache_limit_dialog_title),
            supporting = stringResource(Res.string.music_cache_hint),
            options = SharedCacheLimitsStore.LimitOptionsBytes.map { bytes ->
                SharedChoiceOption(value = bytes, label = formatStorageSize(bytes))
            },
            selected = limitBytes,
            tabular = true,
            onSelect = { bytes ->
                graph.cacheLimits.setMusicLimitBytes(bytes)
                scope.launch {
                    graph.musicStreamCache.setLimitBytes(bytes)
                    usedBytes = runCatching { graph.musicStreamCache.totalBytes() }.getOrDefault(0L)
                }
            },
            onDismiss = { showCacheLimitDialog = false },
        )
    }

    if (showClearCacheDialog) {
        XmAlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            title = { Text(stringResource(Res.string.music_cache_section_label)) },
            text = {
                Text(
                    stringResource(
                        Res.string.music_cache_usage,
                        formatStorageSize(usedBytes),
                        formatStorageSize(limitBytes),
                    ),
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { showClearCacheDialog = false },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_clear),
                    danger = true,
                    onClick = {
                        showClearCacheDialog = false
                        scope.launch {
                            graph.musicStreamCache.clear()
                            usedBytes = 0L
                        }
                    },
                )
            },
        )
    }
}
