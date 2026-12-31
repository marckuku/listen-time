package io.github.marckuku.listentime.shared.music

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.plugin.InstallFailure
import io.github.marckuku.listentime.core.plugin.InstallResult
import io.github.marckuku.listentime.core.plugin.InstalledPlugin
import io.github.marckuku.listentime.core.plugin.PluginProtocol
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.ui.SharedInlineActionButton
import io.github.marckuku.listentime.shared.ui.SharedInlineTextField
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_plugins_hint
import io.github.marckuku.listentime.shared.generated.resources.plugin_already
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_desktop_only
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_link
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_lower
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_network
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_parse
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_protocol_disabled
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_unknown
import io.github.marckuku.listentime.shared.generated.resources.plugin_from_file
import io.github.marckuku.listentime.shared.generated.resources.plugin_from_link
import io.github.marckuku.listentime.shared.generated.resources.plugin_install
import io.github.marckuku.listentime.shared.generated.resources.plugin_install_summary
import io.github.marckuku.listentime.shared.generated.resources.plugin_installed
import io.github.marckuku.listentime.shared.generated.resources.plugin_link_hint
import io.github.marckuku.listentime.shared.generated.resources.plugin_policy_title
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_ceru
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_ceru_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_lx
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_lx_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_musicfree
import io.github.marckuku.listentime.shared.generated.resources.plugin_protocol_musicfree_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_auto_skip
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_auto_skip_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_cross_source
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_cross_source_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_fallback
import io.github.marckuku.listentime.shared.generated.resources.plugin_resolver_fallback_desc
import io.github.marckuku.listentime.shared.generated.resources.plugin_uninstall
import io.github.marckuku.listentime.shared.generated.resources.plugin_uninstall_title
import io.github.marckuku.listentime.shared.generated.resources.plugin_update
import io.github.marckuku.listentime.shared.generated.resources.plugin_update_all
import io.github.marckuku.listentime.shared.generated.resources.plugin_version
import io.github.marckuku.listentime.shared.generated.resources.plugins_empty
import io.github.marckuku.listentime.shared.generated.resources.plugins_title
import io.github.marckuku.listentime.shared.generated.resources.settings_music_section_protocols
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Shared cross-platform MusicFree / LX / Ceru plugin manager (strictly zero bundled plugins or source URLs).
 */
@Composable
fun SharedPluginsScreen(
    graph: AppGraph,
    onBack: (() -> Unit)? = null,
    onRequestImportFile: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pluginsState by graph.plugins.plugins.collectAsState()
    val protocols by graph.plugins.protocolSettings.collectAsState()
    val resolverConfig by graph.plugins.resolverConfig.collectAsState()
    val palette = rememberSharedSettingsPalette()
    val scope = rememberCoroutineScope()

    var installUrl by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var pendingUninstall by remember { mutableStateOf<InstalledPlugin?>(null) }

    suspend fun summarizeInstall(results: List<InstallResult>): String {
        if (results.size == 1) {
            return when (val r = results.first()) {
                is InstallResult.Installed -> getString(Res.string.plugin_installed, r.displayName)
                is InstallResult.AlreadyInstalled -> getString(Res.string.plugin_already, r.displayName)
                is InstallResult.Failed -> getString(
                    when (r.reason) {
                        InstallFailure.CannotParse -> Res.string.plugin_fail_parse
                        InstallFailure.LowerVersion -> Res.string.plugin_fail_lower
                        InstallFailure.BadLink -> Res.string.plugin_fail_link
                        InstallFailure.Network -> Res.string.plugin_fail_network
                        InstallFailure.UnsupportedDesktop -> Res.string.plugin_fail_desktop_only
                        InstallFailure.ProtocolDisabled -> Res.string.plugin_fail_protocol_disabled
                        InstallFailure.Unknown -> Res.string.plugin_fail_unknown
                    },
                )
            }
        }
        val ok = results.count { it is InstallResult.Installed }
        val fail = results.count { it is InstallResult.Failed }
        return getString(Res.string.plugin_install_summary, ok, fail)
    }

    fun submitInstallLink() {
        val link = installUrl.trim()
        if (busy || link.isBlank()) return
        scope.launch {
            busy = true
            statusBanner = null
            val results = runCatching { graph.plugins.installLink(link) }.getOrDefault(emptyList())
            statusBanner = if (results.isNotEmpty()) {
                summarizeInstall(results)
            } else {
                getString(Res.string.plugin_fail_unknown)
            }
            if (results.any { it is InstallResult.Installed || it is InstallResult.AlreadyInstalled }) {
                installUrl = ""
            }
            busy = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (onRequestImportFile != null) {
                OutlinedButton(
                    enabled = !busy,
                    onClick = onRequestImportFile,
                ) {
                    Icon(SharedIcons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.plugin_from_file))
                }
            }
            OutlinedButton(
                enabled = !busy && !pluginsState.isNullOrEmpty(),
                onClick = {
                    scope.launch {
                        busy = true
                        statusBanner = null
                        val results = runCatching { graph.plugins.updateAll() }.getOrDefault(emptyList())
                        if (results.isNotEmpty()) statusBanner = summarizeInstall(results)
                        busy = false
                    }
                },
            ) {
                Icon(SharedIcons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.plugin_update_all))
            }
        }

        // Install from link card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            modifier = Modifier.widthIn(max = XmLayout.FormWidth).fillMaxWidth(),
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedInlineTextField(
                        value = installUrl,
                        onValueChange = { installUrl = it },
                        placeholder = stringResource(Res.string.plugin_link_hint),
                        leadingIcon = SharedIcons.Outlined.Link,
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
                if (statusBanner != null) {
                    Text(
                        text = statusBanner!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Installed plugins list
        val installed = pluginsState
        if (installed == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (installed.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(Res.string.plugins_empty), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(Res.string.desktop_empty_plugins_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            SharedSplicedSettingsGroup {
                for (plugin in installed) {
                    item { shape ->
                        val protocolLabel = stringResource(
                            when (plugin.protocol) {
                                PluginProtocol.MusicFree -> Res.string.plugin_protocol_musicfree
                                PluginProtocol.Lx -> Res.string.plugin_protocol_lx
                                PluginProtocol.Ceru -> Res.string.plugin_protocol_ceru
                            },
                        )
                        val versionTag = plugin.info.version?.takeIf { it.isNotBlank() }?.let { ver ->
                            stringResource(Res.string.plugin_version, ver)
                        }
                        val sub = listOfNotNull(protocolLabel, versionTag).joinToString(" · ")
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Extension,
                            tone = SharedSettingsTone.Music,
                            title = plugin.displayName,
                            supporting = sub,
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (!plugin.info.srcUrl.isNullOrBlank()) {
                                        IconButton(
                                            enabled = !busy,
                                            onClick = {
                                                scope.launch {
                                                    busy = true
                                                    val res = runCatching { graph.plugins.update(plugin.platform) }.getOrNull()
                                                    if (res != null) statusBanner = summarizeInstall(listOf(res))
                                                    busy = false
                                                }
                                            },
                                        ) {
                                            Icon(
                                                SharedIcons.Outlined.Refresh,
                                                contentDescription = stringResource(Res.string.plugin_update),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    SharedXmSwitch(
                                        checked = !plugin.meta.disabled,
                                        enabled = !busy && plugin.protocolEnabled && plugin.info.usable,
                                        onCheckedChange = { enabled ->
                                            scope.launch { graph.plugins.setEnabled(plugin.platform, enabled) }
                                        },
                                    )
                                    IconButton(enabled = !busy, onClick = { pendingUninstall = plugin }) {
                                        Icon(
                                            SharedIcons.Outlined.Delete,
                                            contentDescription = stringResource(Res.string.plugin_uninstall),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

        // Compatible formats (MusicFree / LX / Ceru)
        SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_music_section_protocols)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.plugin_protocol_musicfree),
                    supporting = stringResource(Res.string.plugin_protocol_musicfree_desc),
                    checked = protocols.musicFree,
                    onClick = { scope.launch { graph.plugins.setProtocolEnabled(PluginProtocol.MusicFree, !protocols.musicFree) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = protocols.musicFree,
                            onCheckedChange = { on -> scope.launch { graph.plugins.setProtocolEnabled(PluginProtocol.MusicFree, on) } },
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.plugin_protocol_lx),
                    supporting = stringResource(Res.string.plugin_protocol_lx_desc),
                    checked = protocols.lx,
                    onClick = { scope.launch { graph.plugins.setProtocolEnabled(PluginProtocol.Lx, !protocols.lx) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = protocols.lx,
                            onCheckedChange = { on -> scope.launch { graph.plugins.setProtocolEnabled(PluginProtocol.Lx, on) } },
                        )
                    },
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.plugin_protocol_ceru),
                    supporting = stringResource(Res.string.plugin_protocol_ceru_desc),
                    checked = protocols.ceru,
                    onClick = { scope.launch { graph.plugins.setProtocolEnabled(PluginProtocol.Ceru, !protocols.ceru) } },
                    trailing = {
                        SharedXmSwitch(
                            checked = protocols.ceru,
                            onCheckedChange = { on -> scope.launch { graph.plugins.setProtocolEnabled(PluginProtocol.Ceru, on) } },
                        )
                    },
                )
            }
        }

        // Playback routing strategy
        SharedSplicedSettingsGroup(label = stringResource(Res.string.plugin_policy_title)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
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

        Spacer(Modifier.height(48.dp))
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
