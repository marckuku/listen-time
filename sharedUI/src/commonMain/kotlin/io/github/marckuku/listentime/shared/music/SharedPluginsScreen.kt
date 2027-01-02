package io.github.marckuku.listentime.shared.music

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.platform.monotonicMillis
import io.github.marckuku.listentime.core.plugin.InstallFailure
import io.github.marckuku.listentime.core.plugin.InstallProgress
import io.github.marckuku.listentime.core.plugin.InstallResult
import io.github.marckuku.listentime.core.plugin.InstalledPlugin
import io.github.marckuku.listentime.core.plugin.PluginErrorReason
import io.github.marckuku.listentime.core.plugin.PluginProtocol
import io.github.marckuku.listentime.core.plugin.PluginRole
import io.github.marckuku.listentime.core.plugin.PluginSubscription
import io.github.marckuku.listentime.core.plugin.ResolverConfig
import io.github.marckuku.listentime.core.plugin.SearchType
import io.github.marckuku.listentime.core.plugin.inferPluginPlatformKeys
import io.github.marckuku.listentime.core.plugin.linkName
import io.github.marckuku.listentime.core.plugin.normalizePlatformKey
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_plugins_hint
import io.github.marckuku.listentime.shared.generated.resources.music_platform_bd
import io.github.marckuku.listentime.shared.generated.resources.music_platform_bili
import io.github.marckuku.listentime.shared.generated.resources.music_platform_kg
import io.github.marckuku.listentime.shared.generated.resources.music_platform_kw
import io.github.marckuku.listentime.shared.generated.resources.music_platform_maoer
import io.github.marckuku.listentime.shared.generated.resources.music_platform_mg
import io.github.marckuku.listentime.shared.generated.resources.music_platform_qs
import io.github.marckuku.listentime.shared.generated.resources.music_platform_tx
import io.github.marckuku.listentime.shared.generated.resources.music_platform_wy
import io.github.marckuku.listentime.shared.generated.resources.music_platform_xm
import io.github.marckuku.listentime.shared.generated.resources.music_platform_yt
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_down
import io.github.marckuku.listentime.shared.generated.resources.music_queue_move_up
import io.github.marckuku.listentime.shared.generated.resources.plugin_about
import io.github.marckuku.listentime.shared.generated.resources.plugin_already
import io.github.marckuku.listentime.shared.generated.resources.plugin_cap_browse
import io.github.marckuku.listentime.shared.generated.resources.plugin_cap_play
import io.github.marckuku.listentime.shared.generated.resources.plugin_cap_search
import io.github.marckuku.listentime.shared.generated.resources.plugin_cap_search_only
import io.github.marckuku.listentime.shared.generated.resources.plugin_check_all
import io.github.marckuku.listentime.shared.generated.resources.plugin_check_one
import io.github.marckuku.listentime.shared.generated.resources.plugin_checking
import io.github.marckuku.listentime.shared.generated.resources.plugin_copy_link
import io.github.marckuku.listentime.shared.generated.resources.plugin_error_parse
import io.github.marckuku.listentime.shared.generated.resources.plugin_error_version
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_desktop_only
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_link
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_lower
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_network
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_parse
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_protocol_disabled
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_unknown
import io.github.marckuku.listentime.shared.generated.resources.plugin_filter_all
import io.github.marckuku.listentime.shared.generated.resources.plugin_filter_catalog
import io.github.marckuku.listentime.shared.generated.resources.plugin_filter_resolver
import io.github.marckuku.listentime.shared.generated.resources.plugin_from_file
import io.github.marckuku.listentime.shared.generated.resources.plugin_from_link
import io.github.marckuku.listentime.shared.generated.resources.plugin_has_update
import io.github.marckuku.listentime.shared.generated.resources.plugin_install
import io.github.marckuku.listentime.shared.generated.resources.plugin_install_summary
import io.github.marckuku.listentime.shared.generated.resources.plugin_installed
import io.github.marckuku.listentime.shared.generated.resources.plugin_installing
import io.github.marckuku.listentime.shared.generated.resources.plugin_link_copied
import io.github.marckuku.listentime.shared.generated.resources.plugin_link_hint
import io.github.marckuku.listentime.shared.generated.resources.plugin_more
import io.github.marckuku.listentime.shared.generated.resources.plugin_policy_title
import io.github.marckuku.listentime.shared.generated.resources.plugin_probe_empty
import io.github.marckuku.listentime.shared.generated.resources.plugin_probe_error
import io.github.marckuku.listentime.shared.generated.resources.plugin_probe_network
import io.github.marckuku.listentime.shared.generated.resources.plugin_probe_ok
import io.github.marckuku.listentime.shared.generated.resources.plugin_probe_ready
import io.github.marckuku.listentime.shared.generated.resources.plugin_probe_timeout
import io.github.marckuku.listentime.shared.generated.resources.plugin_progress
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_ceru
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_lx
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_musicfree
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_paused
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_auto_skip
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_auto_skip_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_cross_source
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_cross_source_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_default
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_default_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_fallback
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_fallback_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_no_catalog
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_per_platform
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_per_platform_auto
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_per_platform_count
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_route_auto
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_route_default_with
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_route_own
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_source_tagged
import io.github.marckuku.listentime.shared.generated.resources.plugin_save
import io.github.marckuku.listentime.shared.generated.resources.plugin_save_subscription
import io.github.marckuku.listentime.shared.generated.resources.plugin_section_catalog
import io.github.marckuku.listentime.shared.generated.resources.plugin_section_resolver
import io.github.marckuku.listentime.shared.generated.resources.plugin_settings
import io.github.marckuku.listentime.shared.generated.resources.plugin_subscriptions
import io.github.marckuku.listentime.shared.generated.resources.plugin_uninstall
import io.github.marckuku.listentime.shared.generated.resources.plugin_uninstall_title
import io.github.marckuku.listentime.shared.generated.resources.plugin_update
import io.github.marckuku.listentime.shared.generated.resources.plugin_update_all
import io.github.marckuku.listentime.shared.generated.resources.plugin_updating
import io.github.marckuku.listentime.shared.generated.resources.plugin_version
import io.github.marckuku.listentime.shared.generated.resources.plugins_empty
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.subscription_add
import io.github.marckuku.listentime.shared.generated.resources.subscription_empty
import io.github.marckuku.listentime.shared.generated.resources.subscription_name
import io.github.marckuku.listentime.shared.generated.resources.subscription_update
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.onSecondaryClick
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class SharedPluginRoleFilter { All, Catalog, Resolver }

private sealed interface SharedPluginProbeStatus {
    data object Checking : SharedPluginProbeStatus
    data class Ok(val latencyMs: Long) : SharedPluginProbeStatus
    data object Ready : SharedPluginProbeStatus
    data object Empty : SharedPluginProbeStatus
    data object Timeout : SharedPluginProbeStatus
    data object NetworkError : SharedPluginProbeStatus
    data object SourceError : SharedPluginProbeStatus
}

private data class SharedPluginJobProgress(
    val update: Boolean,
    val done: Int,
    val total: Int,
    val current: String?,
)

private const val SharedProbeTimeoutMs = 10_000L
private const val SharedProbeQuery = "a"

/**
 * Cross-platform MusicFree / LX / Ceru plugin manager aligned 1:1 with Android `PluginsScreen`
 * (strictly zero bundled plugins or source URLs).
 */
@Suppress("DEPRECATION")
@Composable
fun SharedPluginsScreen(
    graph: AppGraph,
    onBack: (() -> Unit)? = null,
    onRequestImportFile: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pluginsState by graph.plugins.plugins.collectAsState()
    val subscriptions by graph.plugins.subscriptions.collectAsState()
    val resolverConfig by graph.plugins.resolverConfig.collectAsState()
    val palette = rememberSharedSettingsPalette()
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var installUrl by rememberSaveable { mutableStateOf("") }
    var saveAsSubscription by rememberSaveable { mutableStateOf(true) }
    var roleFilter by rememberSaveable { mutableStateOf(SharedPluginRoleFilter.All) }

    var jobProgress by remember { mutableStateOf<SharedPluginJobProgress?>(null) }
    val busy = jobProgress != null
    var probing by remember { mutableStateOf(false) }
    var probeResults by remember { mutableStateOf<Map<String, SharedPluginProbeStatus>>(emptyMap()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var failedDetails by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    var showSubscriptionsDialog by rememberSaveable { mutableStateOf(false) }
    var showRoutingDialog by rememberSaveable { mutableStateOf(false) }
    var variablesTarget by remember { mutableStateOf<InstalledPlugin?>(null) }
    var aboutTarget by remember { mutableStateOf<InstalledPlugin?>(null) }
    var pendingUninstall by remember { mutableStateOf<InstalledPlugin?>(null) }

    val list = pluginsState.orEmpty()
    val catalogList = remember(list) { list.filter { it.isCatalog } }
    val resolverList = remember(list) { list.filter { it.role == PluginRole.Resolver } }
    val hasBothRoles = catalogList.isNotEmpty() && resolverList.isNotEmpty()
    val hasMixedProtocols = remember(list) { list.map { it.protocol }.distinct().size > 1 }
    val isJsonLink = remember(installUrl) {
        installUrl.trim().substringBefore('?').substringBefore('#').lowercase().endsWith(".json")
    }

    suspend fun failureReasonText(reason: InstallFailure): String = getString(
        when (reason) {
            InstallFailure.CannotParse -> Res.string.plugin_fail_parse
            InstallFailure.LowerVersion -> Res.string.plugin_fail_lower
            InstallFailure.BadLink -> Res.string.plugin_fail_link
            InstallFailure.Network -> Res.string.plugin_fail_network
            InstallFailure.UnsupportedDesktop -> Res.string.plugin_fail_desktop_only
            InstallFailure.ProtocolDisabled -> Res.string.plugin_fail_protocol_disabled
            InstallFailure.Unknown -> Res.string.plugin_fail_unknown
        },
    )

    suspend fun reportResults(results: List<InstallResult>) {
        if (results.isEmpty()) {
            statusBanner = getString(Res.string.plugin_fail_unknown)
            statusIsError = true
            failedDetails = emptyList()
            return
        }
        val fails = results.filterIsInstance<InstallResult.Failed>()
        failedDetails = fails.map { linkName(it.source) to failureReasonText(it.reason) }
        if (results.size == 1) {
            when (val r = results.first()) {
                is InstallResult.Installed -> {
                    statusBanner = getString(Res.string.plugin_installed, r.displayName)
                    statusIsError = false
                }
                is InstallResult.AlreadyInstalled -> {
                    statusBanner = getString(Res.string.plugin_already, r.displayName)
                    statusIsError = false
                }
                is InstallResult.Failed -> {
                    statusBanner = failureReasonText(r.reason)
                    statusIsError = true
                }
            }
            return
        }
        val ok = results.count { it !is InstallResult.Failed }
        statusBanner = getString(Res.string.plugin_install_summary, ok, results.size - ok)
        statusIsError = ok == 0 && fails.isNotEmpty()
    }

    fun runBatchJob(update: Boolean, block: suspend (InstallProgress) -> List<InstallResult>) {
        if (busy) return
        scope.launch {
            statusBanner = null
            statusIsError = false
            failedDetails = emptyList()
            jobProgress = SharedPluginJobProgress(update = update, done = 0, total = 0, current = null)
            val progress = InstallProgress { done, total, current ->
                jobProgress = SharedPluginJobProgress(update = update, done = done, total = total, current = current)
            }
            val results = try {
                block(progress)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                listOf(InstallResult.Failed(InstallFailure.Unknown, ""))
            } finally {
                jobProgress = null
            }
            reportResults(results)
        }
    }

    fun submitInstallLink() {
        val link = installUrl.trim()
        if (busy || link.isBlank()) return
        val saveSub = isJsonLink && saveAsSubscription
        runBatchJob(update = false) { progress ->
            if (saveSub && subscriptions.none { it.url == link }) {
                graph.plugins.setSubscriptions(subscriptions + PluginSubscription(linkName(link), link))
            }
            val results = graph.plugins.installLink(link, progress)
            if (results.any { it !is InstallResult.Failed }) {
                installUrl = ""
            }
            results
        }
    }

    suspend fun probeOne(plugin: InstalledPlugin): SharedPluginProbeStatus {
        val start = monotonicMillis()
        return try {
            val status = withTimeoutOrNull(SharedProbeTimeoutMs) {
                when {
                    "search" in plugin.info.methods -> {
                        val page = graph.musicCatalog.search(plugin.platform, SharedProbeQuery, 1, SearchType.Music)
                        if (page.items.isNotEmpty()) SharedPluginProbeStatus.Ok(monotonicMillis() - start)
                        else SharedPluginProbeStatus.Empty
                    }
                    "getTopLists" in plugin.info.methods -> {
                        val lists = graph.musicCatalog.topLists(plugin.platform)
                        if (lists.isNotEmpty()) SharedPluginProbeStatus.Ok(monotonicMillis() - start)
                        else SharedPluginProbeStatus.Empty
                    }
                    plugin.role == PluginRole.Resolver -> {
                        val loaded = graph.plugins.host(plugin.platform)?.load()
                        if (loaded?.usable == true) SharedPluginProbeStatus.Ready else SharedPluginProbeStatus.SourceError
                    }
                    else -> SharedPluginProbeStatus.Ready
                }
            }
            status ?: SharedPluginProbeStatus.Timeout
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Throwable) {
            val msg = e.message.orEmpty().lowercase()
            when {
                "timeout" in msg || "econnaborted" in msg -> SharedPluginProbeStatus.Timeout
                "network" in msg || "err_network" in msg -> SharedPluginProbeStatus.NetworkError
                else -> SharedPluginProbeStatus.SourceError
            }
        }
    }

    fun probeTargets(targets: List<InstalledPlugin>) {
        if (probing || targets.isEmpty()) return
        scope.launch {
            probing = true
            probeResults = probeResults + targets.associate { it.platform to SharedPluginProbeStatus.Checking }
            try {
                val sem = Semaphore(4)
                coroutineScope {
                    targets.map { plugin ->
                        async {
                            val result = sem.withPermit { probeOne(plugin) }
                            probeResults = probeResults + (plugin.platform to result)
                        }
                    }.awaitAll()
                }
            } finally {
                probing = false
            }
        }
    }

    fun movePlugin(platform: String, delta: Int) {
        val currentOrder = list.map { it.platform }
        val index = currentOrder.indexOf(platform)
        val target = index + delta
        if (index < 0 || target !in currentOrder.indices) return
        val reordered = currentOrder.toMutableList().apply {
            add(target, removeAt(index))
        }
        scope.launch { graph.plugins.reorder(reordered) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
            .padding(bottom = LocalSharedBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header & compact action pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onBack != null) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                    onClick = onBack,
                )
            }
            Text(
                text = stringResource(Res.string.plugins_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (list.isNotEmpty()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.plugin_policy_title),
                    onClick = { showRoutingDialog = true },
                )
            }
            SharedSettingsPillButton(
                label = stringResource(Res.string.plugin_subscriptions),
                onClick = { showSubscriptionsDialog = true },
            )
            if (onRequestImportFile != null) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.plugin_from_file),
                    enabled = !busy,
                    onClick = onRequestImportFile,
                )
            }
            if (list.any { it.enabled }) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.Search,
                    contentDescription = stringResource(Res.string.plugin_check_all),
                    onClick = { probeTargets(list.filter { it.enabled }) },
                )
            }
            if (list.any { !it.info.srcUrl.isNullOrBlank() }) {
                SharedTopGlassIconButton(
                    icon = SharedIcons.Outlined.Refresh,
                    contentDescription = stringResource(Res.string.plugin_update_all),
                    onClick = { runBatchJob(update = true) { graph.plugins.updateAll(it) } },
                )
            }
        }

        // Install from link card (full aligned width)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.plugin_from_link),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedXmTextField(
                        value = installUrl,
                        onValueChange = { installUrl = it },
                        placeholder = stringResource(Res.string.plugin_link_hint),
                        leadingIcon = SharedIcons.Outlined.Link,
                        enabled = !busy,
                        keyboardType = KeyboardType.Uri,
                        autoCorrect = false,
                        imeAction = ImeAction.Done,
                        onImeAction = ::submitInstallLink,
                        modifier = Modifier.weight(1f),
                    )
                    SharedInlineActionButton(
                        label = stringResource(Res.string.plugin_install),
                        enabled = !busy && installUrl.isNotBlank(),
                        primary = true,
                        onClick = ::submitInstallLink,
                    )
                }

                if (isJsonLink) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .sharedQuietClickable(role = Role.Switch) { saveAsSubscription = !saveAsSubscription }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.plugin_save_subscription),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SharedXmSwitch(
                            checked = saveAsSubscription,
                            enabled = !busy,
                            onCheckedChange = { saveAsSubscription = it },
                        )
                    }
                }

                jobProgress?.let { progress ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = progress.current?.let { "${stringResource(if (progress.update) Res.string.plugin_updating else Res.string.plugin_installing)} · $it" }
                                    ?: stringResource(if (progress.update) Res.string.plugin_updating else Res.string.plugin_installing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (progress.total > 0) {
                                Text(
                                    text = stringResource(
                                        Res.string.plugin_progress,
                                        (progress.done + 1).coerceAtMost(progress.total),
                                        progress.total,
                                    ),
                                    style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        if (progress.total > 0) {
                            LinearProgressIndicator(
                                progress = { progress.done.toFloat() / progress.total.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                drawStopIndicator = {},
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                        }
                    }
                }

                if (statusBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (statusIsError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            palette.raisedSurface
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = statusBanner!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (statusIsError) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { statusBanner = null; failedDetails = emptyList() },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        SharedIcons.Outlined.Close,
                                        contentDescription = stringResource(Res.string.action_close),
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            failedDetails.take(4).forEach { (name, reason) ->
                                Text(
                                    text = "$name · $reason", // ui-text: data
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Installed plugins list (grouped by role with filter chips, matching Android PluginsScreen)
        if (pluginsState == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            }
        } else if (list.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(Res.string.plugins_empty), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = stringResource(Res.string.desktop_empty_plugins_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            if (hasBothRoles) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedBrowseChip(
                        label = stringResource(Res.string.plugin_filter_all, list.size),
                        selected = roleFilter == SharedPluginRoleFilter.All,
                        onClick = { roleFilter = SharedPluginRoleFilter.All },
                    )
                    SharedBrowseChip(
                        label = stringResource(Res.string.plugin_filter_catalog, catalogList.size),
                        selected = roleFilter == SharedPluginRoleFilter.Catalog,
                        onClick = { roleFilter = SharedPluginRoleFilter.Catalog },
                    )
                    SharedBrowseChip(
                        label = stringResource(Res.string.plugin_filter_resolver, resolverList.size),
                        selected = roleFilter == SharedPluginRoleFilter.Resolver,
                        onClick = { roleFilter = SharedPluginRoleFilter.Resolver },
                    )
                }
            }

            val effectiveFilter = if (hasBothRoles) roleFilter else SharedPluginRoleFilter.All
            val showGrouped = hasBothRoles && effectiveFilter == SharedPluginRoleFilter.All

            @Composable
            fun renderPluginGroup(label: String?, items: List<InstalledPlugin>) {
                SharedSplicedSettingsGroup(label = label) {
                    items.forEach { plugin ->
                        val globalIndex = list.indexOfFirst { it.platform == plugin.platform }
                        item { shape ->
                            SharedPluginRow(
                                plugin = plugin,
                                shape = shape,
                                showProtocolBadge = hasMixedProtocols,
                                probeStatus = probeResults[plugin.platform],
                                busy = busy || probing,
                                canMoveUp = globalIndex > 0,
                                canMoveDown = globalIndex in 0 until list.lastIndex,
                                onToggle = { enabled ->
                                    scope.launch { graph.plugins.setEnabled(plugin.platform, enabled) }
                                },
                                onCheck = { probeTargets(listOf(plugin)) },
                                onVariables = { variablesTarget = plugin },
                                onUpdate = {
                                    runBatchJob(update = true) { listOf(graph.plugins.update(plugin.platform)) }
                                },
                                onCopyLink = {
                                    plugin.info.srcUrl?.let { url ->
                                        clipboard.setText(AnnotatedString(url))
                                        scope.launch {
                                            statusBanner = getString(Res.string.plugin_link_copied)
                                            statusIsError = false
                                            failedDetails = emptyList()
                                        }
                                    }
                                },
                                onAbout = { aboutTarget = plugin },
                                onMoveUp = { movePlugin(plugin.platform, -1) },
                                onMoveDown = { movePlugin(plugin.platform, +1) },
                                onUninstall = { pendingUninstall = plugin },
                            )
                        }
                    }
                }
            }

            if (showGrouped) {
                renderPluginGroup(stringResource(Res.string.plugin_section_catalog), catalogList)
                renderPluginGroup(stringResource(Res.string.plugin_section_resolver), resolverList)
            } else {
                val shown = when (effectiveFilter) {
                    SharedPluginRoleFilter.Catalog -> catalogList
                    SharedPluginRoleFilter.Resolver -> resolverList
                    SharedPluginRoleFilter.All -> list
                }
                renderPluginGroup(null, shown)
            }
        }

        // Playback routing strategy (direct switches + advanced routing dialog)
        SharedSplicedSettingsGroup(label = stringResource(Res.string.plugin_policy_title)) {
            if (resolverList.any { it.enabled }) {
                item { shape ->
                    val enabledResolvers = resolverList.filter { it.enabled }
                    val defaultLabel = when (val def = resolverConfig.effectiveDefault) {
                        ResolverConfig.RouteAuto -> {
                            if (enabledResolvers.size == 1) enabledResolvers.first().displayName
                            else stringResource(Res.string.plugin_resolver_route_auto)
                        }
                        ResolverConfig.RouteOwn -> stringResource(Res.string.plugin_resolver_route_own)
                        else -> list.firstOrNull { it.platform == def }?.displayName
                            ?: stringResource(Res.string.plugin_resolver_route_auto)
                    }
                    SharedSplicedSettingsRow(
                        shape = shape,
                        icon = SharedIcons.Outlined.SwapVert,
                        tone = SharedSettingsTone.Listen,
                        title = stringResource(Res.string.plugin_resolver_default),
                        supporting = stringResource(Res.string.plugin_resolver_default_desc),
                        endValue = defaultLabel,
                        showChevron = true,
                        onClick = { showRoutingDialog = true },
                    )
                }
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Refresh,
                    tone = SharedSettingsTone.Music,
                    title = stringResource(Res.string.plugin_resolver_fallback),
                    supporting = stringResource(Res.string.plugin_resolver_fallback_desc),
                    checked = resolverConfig.fallbackOwn,
                    onClick = { scope.launch { graph.plugins.setResolverConfig { it.copy(fallbackOwn = !it.fallbackOwn) } } },
                    trailing = {
                        SharedXmSwitch(
                            checked = resolverConfig.fallbackOwn,
                            onCheckedChange = { on -> scope.launch { graph.plugins.setResolverConfig { it.copy(fallbackOwn = on) } } },
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.AutoAwesome,
                    tone = SharedSettingsTone.Book,
                    title = stringResource(Res.string.plugin_resolver_cross_source),
                    supporting = stringResource(Res.string.plugin_resolver_cross_source_desc),
                    checked = resolverConfig.crossSourceFallback,
                    onClick = { scope.launch { graph.plugins.setResolverConfig { it.copy(crossSourceFallback = !it.crossSourceFallback) } } },
                    trailing = {
                        SharedXmSwitch(
                            checked = resolverConfig.crossSourceFallback,
                            onCheckedChange = { on -> scope.launch { graph.plugins.setResolverConfig { it.copy(crossSourceFallback = on) } } },
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Filled.SkipNext,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.plugin_resolver_auto_skip),
                    supporting = stringResource(Res.string.plugin_resolver_auto_skip_desc),
                    checked = resolverConfig.autoSkipOnFail,
                    onClick = { scope.launch { graph.plugins.setResolverConfig { it.copy(autoSkipOnFail = !it.autoSkipOnFail) } } },
                    trailing = {
                        SharedXmSwitch(
                            checked = resolverConfig.autoSkipOnFail,
                            onCheckedChange = { on -> scope.launch { graph.plugins.setResolverConfig { it.copy(autoSkipOnFail = on) } } },
                        )
                    },
                )
            }
        }
    }

    if (showSubscriptionsDialog) {
        SharedSubscriptionsDialog(
            subscriptions = subscriptions,
            busy = busy,
            onDismiss = { showSubscriptionsDialog = false },
            onDelete = { target ->
                scope.launch { graph.plugins.setSubscriptions(subscriptions - target) }
            },
            onAddAndInstall = { sub ->
                showSubscriptionsDialog = false
                runBatchJob(update = false) { progress ->
                    val current = subscriptions
                    if (current.none { it.url == sub.url }) {
                        graph.plugins.setSubscriptions(current + sub)
                    }
                    graph.plugins.installLink(sub.url, progress)
                }
            },
            onUpdateAll = {
                showSubscriptionsDialog = false
                runBatchJob(update = false) { graph.plugins.updateSubscriptions(it) }
            },
        )
    }

    if (showRoutingDialog) {
        SharedResolverRoutingDialog(
            config = resolverConfig,
            resolvers = resolverList.filter { it.enabled },
            catalogs = catalogList.filter { it.enabled },
            onUpdate = { change -> scope.launch { graph.plugins.setResolverConfig(change) } },
            onDismiss = { showRoutingDialog = false },
        )
    }

    variablesTarget?.let { plugin ->
        SharedPluginVariablesDialog(
            plugin = plugin,
            onDismiss = { variablesTarget = null },
            onSave = { values ->
                variablesTarget = null
                scope.launch { graph.plugins.setVariables(plugin.platform, values) }
            },
        )
    }

    aboutTarget?.let { plugin ->
        val body = buildString {
            plugin.info.description?.takeIf { it.isNotBlank() }?.let { append(it) }
            plugin.info.updateAlert?.log?.takeIf { it.isNotBlank() }?.let { alertLog ->
                if (isNotEmpty()) append("\n\n")
                append(alertLog)
            }
        }
        XmAlertDialog(
            onDismissRequest = { aboutTarget = null },
            title = { Text(plugin.displayName) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = { aboutTarget = null }) {
                    Text(stringResource(Res.string.action_close))
                }
            },
        )
    }

    pendingUninstall?.let { target ->
        XmAlertDialog(
            onDismissRequest = { pendingUninstall = null },
            title = { Text(stringResource(Res.string.plugin_uninstall_title, target.displayName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUninstall = null
                        scope.launch { graph.plugins.uninstall(target.platform) }
                    },
                ) {
                    Text(stringResource(Res.string.plugin_uninstall), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUninstall = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SharedPluginRow(
    plugin: InstalledPlugin,
    shape: androidx.compose.ui.graphics.Shape,
    showProtocolBadge: Boolean,
    probeStatus: SharedPluginProbeStatus?,
    busy: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onCheck: () -> Unit,
    onVariables: () -> Unit,
    onUpdate: () -> Unit,
    onCopyLink: () -> Unit,
    onAbout: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUninstall: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val error = plugin.info.error ?: if (plugin.info.usable) null else PluginErrorReason.CannotParse
    val tone = when {
        error != null -> SharedSettingsTone.Danger
        !plugin.protocolEnabled || plugin.meta.disabled -> SharedSettingsTone.Neutral
        plugin.role == PluginRole.Resolver -> SharedSettingsTone.Listen
        plugin.protocol == PluginProtocol.Ceru -> SharedSettingsTone.Book
        else -> SharedSettingsTone.Music
    }
    val icon = when {
        plugin.role == PluginRole.Resolver -> SharedIcons.Outlined.SwapVert
        plugin.protocol == PluginProtocol.Ceru -> SharedIcons.Outlined.AutoAwesome
        else -> SharedIcons.Outlined.Extension
    }
    val supportingText = when {
        error != null -> stringResource(pluginErrorRes(error))
        !plugin.protocolEnabled -> stringResource(Res.string.plugin_protocol_paused)
        else -> sharedPluginMeta(plugin)
    }

    Box(modifier = Modifier.onSecondaryClick { menuOpen = true }) {
        SharedSplicedSettingsRow(
            shape = shape,
            icon = icon,
            tone = tone,
            title = plugin.displayName,
            supporting = supportingText,
            onClick = { menuOpen = true },
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showProtocolBadge) {
                        Text(
                            text = sharedProtocolLabel(plugin.protocol),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.raisedSurface)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (plugin.info.updateAlert != null) {
                        Text(
                            text = stringResource(Res.string.plugin_has_update),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(scheme.tertiaryContainer)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onTertiaryContainer,
                            maxLines = 1,
                        )
                    }
                    if (probeStatus != null && error == null && plugin.enabled) {
                        SharedPluginProbeBadge(probeStatus)
                    }
                    if (error == null) {
                        SharedXmSwitch(
                            checked = !plugin.meta.disabled && plugin.protocolEnabled,
                            enabled = !busy && plugin.protocolEnabled && plugin.info.usable,
                            onCheckedChange = onToggle,
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = SharedIcons.Outlined.MoreVert,
                                contentDescription = stringResource(Res.string.plugin_more),
                                modifier = Modifier.size(18.dp),
                                tint = scheme.onSurfaceVariant,
                            )
                        }
                        SharedMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (plugin.enabled) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.plugin_check_one),
                                    icon = SharedIcons.Outlined.Search,
                                    enabled = !busy,
                                    onClick = { menuOpen = false; onCheck() },
                                )
                            }
                            if (plugin.info.usable && plugin.info.variables.isNotEmpty()) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.plugin_settings),
                                    icon = SharedIcons.Outlined.Tune,
                                    onClick = { menuOpen = false; onVariables() },
                                )
                            }
                            if (!plugin.info.srcUrl.isNullOrBlank()) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.plugin_update),
                                    icon = SharedIcons.Outlined.Refresh,
                                    enabled = !busy,
                                    onClick = { menuOpen = false; onUpdate() },
                                )
                                SharedMenuItem(
                                    text = stringResource(Res.string.plugin_copy_link),
                                    icon = SharedIcons.Outlined.Link,
                                    onClick = { menuOpen = false; onCopyLink() },
                                )
                            }
                            if (!plugin.info.description.isNullOrBlank() || plugin.info.updateAlert != null) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.plugin_about),
                                    icon = SharedIcons.Outlined.AutoAwesome,
                                    onClick = { menuOpen = false; onAbout() },
                                )
                            }
                            if (canMoveUp) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.music_queue_move_up),
                                    icon = SharedIcons.Filled.KeyboardArrowUp,
                                    onClick = { menuOpen = false; onMoveUp() },
                                )
                            }
                            if (canMoveDown) {
                                SharedMenuItem(
                                    text = stringResource(Res.string.music_queue_move_down),
                                    icon = SharedIcons.Filled.KeyboardArrowDown,
                                    onClick = { menuOpen = false; onMoveDown() },
                                )
                            }
                            SharedMenuItem(
                                text = stringResource(Res.string.plugin_uninstall),
                                icon = SharedIcons.Outlined.Delete,
                                destructive = true,
                                enabled = !busy,
                                onClick = { menuOpen = false; onUninstall() },
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun sharedProtocolLabel(protocol: PluginProtocol): String = stringResource(
    when (protocol) {
        PluginProtocol.MusicFree -> Res.string.plugin_protocol_musicfree
        PluginProtocol.Lx -> Res.string.plugin_protocol_lx
        PluginProtocol.Ceru -> Res.string.plugin_protocol_ceru
    },
)

private fun pluginErrorRes(reason: PluginErrorReason): StringResource = when (reason) {
    PluginErrorReason.CannotParse -> Res.string.plugin_error_parse
    PluginErrorReason.VersionNotMatch -> Res.string.plugin_error_version
    PluginErrorReason.UnsupportedDesktop -> Res.string.plugin_fail_desktop_only
}

@Composable
private fun sharedPluginMeta(plugin: InstalledPlugin): String? {
    val methods = plugin.info.methods
    val capabilitySummary = if (plugin.role == PluginRole.Resolver && plugin.info.resolverSources.isNotEmpty()) {
        plugin.info.resolverSources.keys
            .mapNotNull(::normalizePlatformKey)
            .distinct()
            .take(5)
            .map { sharedPlatformKeyName(it, plugin.info.providerNames[it]) }
            .joinToString(" / ")
    } else {
        val hasBrowse = "getRecommendSheetsByTag" in methods || "getTopLists" in methods
        val hasSearch = "search" in methods
        val hasPlay = "getMediaSource" in methods
        buildList {
            if (hasBrowse) add(stringResource(Res.string.plugin_cap_browse))
            if (hasSearch) add(stringResource(if (hasBrowse) Res.string.plugin_cap_search else Res.string.plugin_cap_search_only))
            if (hasPlay) add(stringResource(Res.string.plugin_cap_play))
        }.joinToString(" · ").ifEmpty { null }
    }
    return listOfNotNull(
        capabilitySummary,
        plugin.info.version?.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.plugin_version, it) },
    ).joinToString(" · ").ifEmpty { null }
}

@Composable
private fun SharedPluginProbeBadge(status: SharedPluginProbeStatus) {
    val scheme = MaterialTheme.colorScheme
    val (label, bg, fg) = when (status) {
        SharedPluginProbeStatus.Checking -> Triple(
            stringResource(Res.string.plugin_checking),
            scheme.surfaceContainerHighest,
            scheme.onSurfaceVariant,
        )
        is SharedPluginProbeStatus.Ok -> Triple(
            stringResource(Res.string.plugin_probe_ok, status.latencyMs),
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
        )
        SharedPluginProbeStatus.Ready -> Triple(
            stringResource(Res.string.plugin_probe_ready),
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
        )
        SharedPluginProbeStatus.Empty -> Triple(
            stringResource(Res.string.plugin_probe_empty),
            scheme.surfaceContainerHighest,
            scheme.onSurfaceVariant,
        )
        SharedPluginProbeStatus.Timeout -> Triple(
            stringResource(Res.string.plugin_probe_timeout),
            scheme.errorContainer,
            scheme.onErrorContainer,
        )
        SharedPluginProbeStatus.NetworkError -> Triple(
            stringResource(Res.string.plugin_probe_network),
            scheme.errorContainer,
            scheme.onErrorContainer,
        )
        SharedPluginProbeStatus.SourceError -> Triple(
            stringResource(Res.string.plugin_probe_error),
            scheme.errorContainer,
            scheme.onErrorContainer,
        )
    }
    Text(
        text = label,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall.sharedTabular().copy(fontSize = 10.5.sp),
        fontWeight = FontWeight.Medium,
        color = fg,
        maxLines = 1,
    )
}

@Composable
private fun SharedPluginVariablesDialog(
    plugin: InstalledPlugin,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    val values = remember(plugin.platform) {
        mutableStateMapOf<String, String>().apply {
            plugin.info.variables.forEach { put(it.key, plugin.meta.variables[it.key].orEmpty()) }
        }
    }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.plugin_settings)) },
        text = {
            Column(
                modifier = Modifier.xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                plugin.info.variables.forEach { variable ->
                    SharedXmTextField(
                        value = values[variable.key].orEmpty(),
                        onValueChange = { values[variable.key] = it },
                        label = variable.name?.takeIf { it.isNotBlank() } ?: variable.key,
                        placeholder = variable.hint?.takeIf { it.isNotBlank() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.plugin_save),
                primary = true,
                onClick = { onSave(values.toMap().filterValues { it.isNotEmpty() }) },
            )
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
            )
        },
    )
}

@Composable
private fun SharedSubscriptionsDialog(
    subscriptions: List<PluginSubscription>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onDelete: (PluginSubscription) -> Unit,
    onAddAndInstall: (PluginSubscription) -> Unit,
    onUpdateAll: () -> Unit,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var subName by rememberSaveable { mutableStateOf("") }
    var subUrl by rememberSaveable { mutableStateOf("") }
    val palette = rememberSharedSettingsPalette()

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(Res.string.plugin_subscriptions))
                if (!adding) {
                    SharedSettingsPillButton(
                        label = stringResource(Res.string.subscription_add),
                        onClick = { subName = ""; subUrl = ""; adding = true },
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.widthIn(min = 360.dp).heightIn(max = 380.dp).xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (adding) {
                    SharedXmTextField(
                        value = subName,
                        onValueChange = { subName = it },
                        label = stringResource(Res.string.subscription_name),
                        imeAction = ImeAction.Next,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SharedXmTextField(
                        value = subUrl,
                        onValueChange = { subUrl = it },
                        label = stringResource(Res.string.plugin_link_hint),
                        leadingIcon = SharedIcons.Outlined.Link,
                        keyboardType = KeyboardType.Uri,
                        autoCorrect = false,
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            if (subUrl.isNotBlank()) {
                                onAddAndInstall(PluginSubscription(subName.trim(), subUrl.trim()))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (subscriptions.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.subscription_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Surface(shape = RoundedCornerShape(14.dp), color = palette.cardSurface) {
                        Column(Modifier.fillMaxWidth()) {
                            subscriptions.forEachIndexed { idx, sub ->
                                if (idx > 0) SharedMediaHairlineDivider(startIndent = 12.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = sub.name.ifBlank { sub.url },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (sub.name.isNotBlank()) {
                                            Text(
                                                text = sub.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDelete(sub) }, modifier = Modifier.size(32.dp)) {
                                        Icon(
                                            SharedIcons.Outlined.Delete,
                                            contentDescription = stringResource(Res.string.plugin_uninstall),
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (adding) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.plugin_save),
                    primary = true,
                    enabled = subUrl.isNotBlank() && !busy,
                    onClick = { onAddAndInstall(PluginSubscription(subName.trim(), subUrl.trim())) },
                )
            } else if (subscriptions.isNotEmpty()) {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.subscription_update),
                    primary = true,
                    enabled = !busy,
                    onClick = onUpdateAll,
                )
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(if (adding) Res.string.action_cancel else Res.string.action_close),
                onClick = { if (adding) adding = false else onDismiss() },
            )
        },
    )
}

@Composable
private fun SharedResolverRoutingDialog(
    config: ResolverConfig,
    resolvers: List<InstalledPlugin>,
    catalogs: List<InstalledPlugin>,
    onUpdate: ((ResolverConfig) -> ResolverConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val catalogsByPlatform = remember(catalogs) {
        val map = LinkedHashMap<String, MutableList<InstalledPlugin>>()
        catalogs.forEach { plugin ->
            inferPluginPlatformKeys(plugin).forEach { key ->
                map.getOrPut(key) { mutableListOf() }.add(plugin)
            }
        }
        map
    }
    val playableCatalogsByPlatform = remember(catalogs) {
        val map = LinkedHashMap<String, MutableList<InstalledPlugin>>()
        catalogs.filter { "getMediaSource" in it.info.methods }.forEach { plugin ->
            inferPluginPlatformKeys(plugin).forEach { key ->
                map.getOrPut(key) { mutableListOf() }.add(plugin)
            }
        }
        map
    }
    val allRouteCandidates = remember(resolvers, catalogs) {
        (resolvers + catalogs.filter { "getMediaSource" in it.info.methods }).distinctBy { it.platform }
    }
    val declaredProviderNames = remember(resolvers, catalogs) {
        buildMap {
            (resolvers + catalogs).forEach { plugin ->
                plugin.info.providerNames.forEach { (rawKey, name) ->
                    val norm = normalizePlatformKey(rawKey) ?: return@forEach
                    if (norm !in this && name.isNotBlank()) put(norm, name)
                }
            }
        }
    }
    val platformKeys = remember(resolvers, catalogsByPlatform, playableCatalogsByPlatform) {
        val resolverKeys = resolvers.flatMap { it.info.resolverSources.keys.mapNotNull(::normalizePlatformKey) }
        val multiCatalogKeys = playableCatalogsByPlatform.filterValues { it.size > 1 }.keys
        (resolverKeys + multiCatalogKeys).distinct()
            .sortedByDescending { !catalogsByPlatform[it].isNullOrEmpty() }
    }

    var pickingDefault by remember { mutableStateOf(false) }
    var pickingPlatform by remember { mutableStateOf<String?>(null) }

    val defaultLabel = when (val def = config.effectiveDefault) {
        ResolverConfig.RouteAuto -> {
            if (resolvers.size == 1) resolvers.first().displayName
            else stringResource(Res.string.plugin_resolver_route_auto)
        }
        ResolverConfig.RouteOwn -> stringResource(Res.string.plugin_resolver_route_own)
        else -> allRouteCandidates.firstOrNull { it.platform == def }?.displayName
            ?: if (resolvers.size == 1) resolvers.first().displayName else stringResource(Res.string.plugin_resolver_route_auto)
    }
    val followDefaultWithLabel = stringResource(Res.string.plugin_resolver_route_default_with, defaultLabel)
    val customRouteCount = config.platformRoutes.count { (k, v) -> k in platformKeys && v != ResolverConfig.RouteDefault }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.plugin_policy_title)) },
        text = {
            Column(
                modifier = Modifier.widthIn(min = 380.dp).heightIn(max = 460.dp).xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedSplicedSettingsGroup {
                    if (resolvers.isNotEmpty()) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                title = stringResource(Res.string.plugin_resolver_default),
                                supporting = stringResource(Res.string.plugin_resolver_default_desc),
                                endValue = defaultLabel,
                                showDropdownCaret = true,
                                onClick = { pickingDefault = true },
                            )
                        }
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            title = stringResource(Res.string.plugin_resolver_fallback),
                            supporting = stringResource(Res.string.plugin_resolver_fallback_desc),
                            checked = config.fallbackOwn,
                            onClick = { onUpdate { it.copy(fallbackOwn = !it.fallbackOwn) } },
                            trailing = {
                                SharedXmSwitch(
                                    checked = config.fallbackOwn,
                                    onCheckedChange = { on -> onUpdate { it.copy(fallbackOwn = on) } },
                                )
                            },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            title = stringResource(Res.string.plugin_resolver_cross_source),
                            supporting = stringResource(Res.string.plugin_resolver_cross_source_desc),
                            checked = config.crossSourceFallback,
                            onClick = { onUpdate { it.copy(crossSourceFallback = !it.crossSourceFallback) } },
                            trailing = {
                                SharedXmSwitch(
                                    checked = config.crossSourceFallback,
                                    onCheckedChange = { on -> onUpdate { it.copy(crossSourceFallback = on) } },
                                )
                            },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            title = stringResource(Res.string.plugin_resolver_auto_skip),
                            supporting = stringResource(Res.string.plugin_resolver_auto_skip_desc),
                            checked = config.autoSkipOnFail,
                            onClick = { onUpdate { it.copy(autoSkipOnFail = !it.autoSkipOnFail) } },
                            trailing = {
                                SharedXmSwitch(
                                    checked = config.autoSkipOnFail,
                                    onCheckedChange = { on -> onUpdate { it.copy(autoSkipOnFail = on) } },
                                )
                            },
                        )
                    }
                }

                if (platformKeys.isNotEmpty()) {
                    val sectionLabel = stringResource(Res.string.plugin_resolver_per_platform) + " · " +
                        if (customRouteCount > 0) {
                            stringResource(Res.string.plugin_resolver_per_platform_count, customRouteCount)
                        } else {
                            stringResource(Res.string.plugin_resolver_per_platform_auto)
                        }
                    SharedSplicedSettingsGroup(label = sectionLabel) {
                        platformKeys.forEach { key ->
                            item { shape ->
                                val route = config.platformRoutes[key] ?: ResolverConfig.RouteDefault
                                val routeLabel = when (route) {
                                    ResolverConfig.RouteDefault -> followDefaultWithLabel
                                    ResolverConfig.RouteAuto -> stringResource(Res.string.plugin_resolver_route_auto)
                                    ResolverConfig.RouteOwn -> stringResource(Res.string.plugin_resolver_route_own)
                                    else -> allRouteCandidates.firstOrNull { it.platform == route }?.displayName ?: followDefaultWithLabel
                                }
                                val matched = catalogsByPlatform[key].orEmpty()
                                val hasMixed = matched.map { it.protocol }.distinct().size > 1
                                val matchedSummary = if (matched.isEmpty()) {
                                    stringResource(Res.string.plugin_resolver_no_catalog)
                                } else {
                                    matched.map { plugin ->
                                        val dup = matched.count { it.displayName == plugin.displayName } > 1
                                        if ((hasMixed && plugin.protocol != PluginProtocol.MusicFree) || dup) {
                                            stringResource(Res.string.plugin_resolver_source_tagged, plugin.displayName, sharedProtocolLabel(plugin.protocol))
                                        } else {
                                            plugin.displayName
                                        }
                                    }.joinToString(" · ")
                                }
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    title = sharedPlatformKeyName(key, declaredProviderNames[key] ?: matched.firstOrNull()?.displayName),
                                    supporting = matchedSummary,
                                    endValue = routeLabel,
                                    showDropdownCaret = true,
                                    onClick = { pickingPlatform = key },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_close),
                primary = true,
                onClick = onDismiss,
            )
        },
    )

    if (pickingDefault) {
        val options = buildList {
            if (resolvers.size > 1) {
                add(SharedChoiceOption(ResolverConfig.RouteAuto, stringResource(Res.string.plugin_resolver_route_auto)))
            }
            resolvers.forEach { add(SharedChoiceOption(it.platform, it.displayName)) }
            add(SharedChoiceOption(ResolverConfig.RouteOwn, stringResource(Res.string.plugin_resolver_route_own)))
        }
        val effectiveSelected = if (resolvers.size == 1 && config.effectiveDefault == ResolverConfig.RouteAuto) {
            resolvers.first().platform
        } else config.effectiveDefault
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.plugin_resolver_default),
            options = options,
            selected = effectiveSelected,
            onSelect = { chosen ->
                pickingDefault = false
                onUpdate {
                    it.copy(
                        autoResolve = chosen != ResolverConfig.RouteOwn,
                        defaultResolver = chosen,
                    )
                }
            },
            onDismiss = { pickingDefault = false },
        )
    }

    pickingPlatform?.let { key ->
        val dedicatedMatching = resolvers.filter { plugin ->
            plugin.info.resolverSources.keys.any { normalizePlatformKey(it) == key }
        }
        val catalogMatching = playableCatalogsByPlatform[key].orEmpty()
        val matching = (dedicatedMatching + catalogMatching).distinctBy { it.platform }
        val options = buildList {
            add(SharedChoiceOption(ResolverConfig.RouteDefault, followDefaultWithLabel))
            if (matching.size > 1) {
                add(SharedChoiceOption(ResolverConfig.RouteAuto, stringResource(Res.string.plugin_resolver_route_auto)))
            }
            matching.forEach { add(SharedChoiceOption(it.platform, it.displayName)) }
            add(SharedChoiceOption(ResolverConfig.RouteOwn, stringResource(Res.string.plugin_resolver_route_own)))
        }
        val matchedLabel = declaredProviderNames[key] ?: catalogsByPlatform[key]?.firstOrNull()?.displayName
        SharedSettingsChoiceDialog(
            title = sharedPlatformKeyName(key, matchedLabel),
            options = options,
            selected = config.platformRoutes[key] ?: ResolverConfig.RouteDefault,
            onSelect = { chosen ->
                pickingPlatform = null
                onUpdate {
                    val nextRoutes = if (chosen == ResolverConfig.RouteDefault) it.platformRoutes - key
                    else it.platformRoutes + (key to chosen)
                    it.copy(platformRoutes = nextRoutes)
                }
            },
            onDismiss = { pickingPlatform = null },
        )
    }
}

@Composable
private fun sharedPlatformKeyName(key: String, fallbackName: String? = null): String = when (key.lowercase()) {
    "wy" -> stringResource(Res.string.music_platform_wy)
    "tx", "qq" -> stringResource(Res.string.music_platform_tx)
    "kg" -> stringResource(Res.string.music_platform_kg)
    "kw" -> stringResource(Res.string.music_platform_kw)
    "mg" -> stringResource(Res.string.music_platform_mg)
    "qs" -> stringResource(Res.string.music_platform_qs)
    "bili" -> stringResource(Res.string.music_platform_bili)
    "yt" -> stringResource(Res.string.music_platform_yt)
    "bd" -> stringResource(Res.string.music_platform_bd)
    "xm" -> stringResource(Res.string.music_platform_xm)
    "maoer" -> stringResource(Res.string.music_platform_maoer)
    else -> fallbackName?.takeIf { it.isNotBlank() } ?: key.uppercase()
}
