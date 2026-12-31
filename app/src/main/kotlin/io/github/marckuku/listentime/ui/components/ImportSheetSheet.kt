package io.github.marckuku.listentime.ui.components

import androidx.compose.foundation.lazy.rememberLazyListState
import android.content.ClipboardManager
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.media.MusicLibrary
import io.github.marckuku.listentime.core.media.SheetImportSource
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.plugin.ImportedSheet
import io.github.marckuku.listentime.core.plugin.InstalledPlugin
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** What a link brings back: a sheet's songs or one song, as MusicFree's two import methods. */
private enum class ImportMode(@StringRes val label: Int, val method: String) {
    Sheet(R.string.music_type_sheet, "importMusicSheet"),
    Song(R.string.music_tab_songs, "importMusicItem"),
}

private val UrlPattern = Regex("""https?://[^\s　"」』】》〉。，]+""", RegexOption.IGNORE_CASE)

private fun linkIn(text: String): String? = UrlPattern.find(text)?.value?.trimEnd('.', ',', ')', ']', '!')

private fun hostOf(link: String): String? = runCatching {
    java.net.URI(link).host?.lowercase()?.removePrefix("www.")
}.getOrNull()?.takeIf { it.isNotEmpty() }

private fun pluginFor(link: String, capable: List<InstalledPlugin>, chosen: String?): InstalledPlugin? {
    val host = hostOf(link) ?: return null
    val hits = capable.filter { candidate ->
        val platform = candidate.info.platform.lowercase()
        platform.isNotEmpty() && (host.contains(platform) || platform.contains(host))
    }
    return hits.firstOrNull { it.platform == chosen } ?: hits.firstOrNull()
}

private fun InstalledPlugin.hints(method: String): List<String> {
    val declared = info.declared["hints"] as? JsonObject ?: return emptyList()
    return (declared[method] as? JsonArray).orEmpty()
        .mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf { text -> text.isNotBlank() } }
}

/**
 * 从链接导入, as MusicFree's import panel: a link field with 粘贴, the plugins that can import (chips) and the chosen
 * plugin's hints, then 导入. A sheet's songs become a new playlist that opens; a single song is played or added to a
 * playlist. A plugin that finds nothing, or fails, is reported in one line with 重试 and nothing is created.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSheetSheet(
    plugins: List<InstalledPlugin>,
    library: MusicLibrary,
    onImportSheet: suspend (platform: String, url: String) -> ImportedSheet,
    onImportItem: suspend (platform: String, url: String) -> MusicItem?,
    onDismiss: () -> Unit,
    onCreated: (String) -> Unit,
    onPlay: (MusicItem) -> Unit,
    onPlugins: () -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(ImportMode.Sheet) }
    var url by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<MusicItem?>(null) }
    var adding by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val capable = plugins.filter { it.enabled && mode.method in it.info.methods }
    val plugin = capable.firstOrNull { it.platform == chosen } ?: capable.firstOrNull()
    val link = url.trim()
    val found = remember(link, capable) { linkIn(link) }
    val value = found ?: link
    LaunchedEffect(found, capable) {
        if (found != null) pluginFor(found, capable, chosen)?.let { chosen = it.platform }
    }

    fun run() {
        val platform = plugin?.platform ?: return
        if (value.isEmpty() || busy) return
        busy = true
        failed = false
        scope.launch {
            try {
                if (mode == ImportMode.Sheet) {
                    val sheet = onImportSheet(platform, value)
                    if (sheet.songs.isEmpty()) {
                        failed = true
                    } else {
                        val name = sheet.title
                            ?: sheet.songs.firstOrNull { it.album.isNotBlank() }?.album
                            ?: platform
                        val id = library.createSheet(
                            name = name,
                            importSource = SheetImportSource(
                                platform = platform,
                                url = value,
                                syncedAtMs = System.currentTimeMillis(),
                            ),
                        )
                        library.addSongs(id, sheet.songs)
                        onCreated(id)
                    }
                } else {
                    val song = onImportItem(platform, value)
                    if (song == null) failed = true else picked = song
                }
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
            }
        }
    }

    picked?.let { song ->
        if (adding) {
            AddToSheetSheet(listOf(song), onDismiss = { adding = false }, onDone = onDismiss)
            return
        }
        FloatingSheet(onDismiss = onDismiss, verticalSpacing = 12.dp) { dismiss ->
            FloatingSheetHeader(
                title = song.title.ifBlank { song.artist },
                supporting = song.artist.takeIf { it.isNotBlank() && it != song.title },
                onDismiss = dismiss,
            )
            Surface(shape = RoundedCornerShape(18.dp), color = sheetRaisedSurfaceColor()) {
                val edgeState = rememberLazyListState()
                LazyColumn(Modifier.fillMaxWidth().softPanelEdges(edgeState), state = edgeState) {
                    item(key = "play") { PickedRow(XmIcons.Outlined.PlayArrow, R.string.action_play) { onDismiss(); onPlay(song) } }
                    item(key = "sheet") {
                        MediaHairlineDivider(startIndent = 48.dp, endIndent = 14.dp)
                        PickedRow(XmIcons.Outlined.PlaylistAdd, R.string.music_add_to_sheet) { adding = true }
                    }
                }
            }
        }
        return
    }

    if (capable.isEmpty()) {
        FloatingSheet(onDismiss = onDismiss, verticalSpacing = 14.dp) { dismiss ->
            FloatingSheetHeader(title = stringResource(R.string.library_sheet_import), onDismiss = dismiss)
            Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
            ) {
                Text(
                    stringResource(R.string.music_import_none),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onPlugins) { Text(stringResource(R.string.music_import_plugin)) }
            }
        }
        return
    }

    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { it != SheetValue.Hidden || !busy },
    )
    FloatingSheet(
        onDismiss = { if (!busy) onDismiss() },
        sheetState = sheetState,
        verticalSpacing = 12.dp,
    ) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.library_sheet_import),
            onDismiss = if (busy) null else dismiss,
        )
        SheetPresets(
            options = ImportMode.entries,
            selected = mode,
            label = { stringResource(it.label) },
            onSelect = { mode = it; failed = false },
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = sheetRaisedSurfaceColor(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    XmInlineTextField(
                        value = url,
                        onValueChange = { url = it; failed = false },
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        placeholder = stringResource(R.string.music_import_link),
                        imeAction = ImeAction.Done,
                        onImeAction = ::run,
                    )
                    XmInlineActionButton(
                        label = stringResource(R.string.music_import_paste),
                        primary = false,
                        enabled = !busy,
                        onClick = {
                            val text = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                                ?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (!text.isNullOrBlank()) url = text.trim()
                        },
                    )
                }
                found?.takeIf { it != link }?.let { resolved ->
                    Text(
                        text = resolved,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    capable.forEach { candidate ->
                        BrowsePillChip(
                            label = candidate.platform,
                            selected = candidate.platform == plugin?.platform,
                            onClick = {
                                if (!busy) {
                                    chosen = candidate.platform
                                    failed = false
                                }
                            },
                            role = Role.RadioButton,
                        )
                    }
                }
                val hints = plugin?.hints(mode.method).orEmpty()
                if (hints.isNotEmpty()) {
                    Text(
                        hints.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
        ) {
            if (failed) {
                Text(
                    stringResource(R.string.music_import_failed),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = ::run, enabled = !busy) { Text(stringResource(R.string.action_retry)) }
            } else {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        stringResource(R.string.music_importing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            Button(
                onClick = ::run,
                enabled = value.isNotEmpty() && !busy,
                shape = RoundedCornerShape(14.dp),
            ) { Text(stringResource(R.string.library_sheet_import)) }
        }
    }
}

@Composable
private fun PickedRow(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .quietClickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            stringResource(label),
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Configures or updates the remote sync source (plugin + link) for an existing user playlist,
 * allowing both newly imported and legacy playlists to sync manually on demand.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SheetSyncSourceSheet(
    plugins: List<InstalledPlugin>,
    current: SheetImportSource?,
    onDismiss: () -> Unit,
    onSaveAndSync: (SheetImportSource) -> Unit,
    onUnlink: () -> Unit,
) {
    val capable = remember(plugins) { plugins.filter { it.enabled && ImportMode.Sheet.method in it.info.methods } }
    var url by rememberSaveable(current?.url) { mutableStateOf(current?.url.orEmpty()) }
    var chosen by rememberSaveable(current?.platform) { mutableStateOf(current?.platform) }
    val context = LocalContext.current
    val plugin = capable.firstOrNull { it.platform == chosen } ?: capable.firstOrNull()
    val link = url.trim()
    val found = remember(link, capable) { linkIn(link) }
    val value = found ?: link
    LaunchedEffect(found, capable) {
        if (found != null) pluginFor(found, capable, chosen)?.let { chosen = it.platform }
    }

    FloatingSheet(onDismiss = onDismiss, verticalSpacing = 12.dp) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.music_sheet_sync_link),
            onDismiss = dismiss,
        )
        if (capable.isEmpty()) {
            Text(
                text = stringResource(R.string.music_import_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            if (current != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    SettingsPillButton(
                        label = stringResource(R.string.music_sheet_sync_unlink),
                        danger = true,
                        onClick = { onUnlink(); dismiss() },
                    )
                }
            }
            return@FloatingSheet
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = sheetRaisedSurfaceColor(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    XmInlineTextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.weight(1f),
                        placeholder = stringResource(R.string.music_import_link),
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            val platform = plugin?.platform
                            if (platform != null && value.isNotEmpty()) {
                                onSaveAndSync(SheetImportSource(platform, value, current?.syncedAtMs))
                            }
                        },
                    )
                    XmInlineActionButton(
                        label = stringResource(R.string.music_import_paste),
                        primary = false,
                        onClick = {
                            val text = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                                ?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (!text.isNullOrBlank()) url = text.trim()
                        },
                    )
                }
                found?.takeIf { it != link }?.let { resolved ->
                    Text(
                        text = resolved,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    capable.forEach { candidate ->
                        BrowsePillChip(
                            label = candidate.platform,
                            selected = candidate.platform == plugin?.platform,
                            onClick = { chosen = candidate.platform },
                            role = Role.RadioButton,
                        )
                    }
                }
                val hints = plugin?.hints(ImportMode.Sheet.method).orEmpty()
                if (hints.isNotEmpty()) {
                    Text(
                        hints.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
        ) {
            if (current != null) {
                SettingsPillButton(
                    label = stringResource(R.string.music_sheet_sync_unlink),
                    danger = true,
                    onClick = { onUnlink(); dismiss() },
                )
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    val platform = plugin?.platform ?: return@Button
                    if (value.isNotEmpty()) {
                        onSaveAndSync(SheetImportSource(platform, value, current?.syncedAtMs))
                    }
                },
                enabled = value.isNotEmpty() && plugin != null,
                shape = RoundedCornerShape(14.dp),
            ) { Text(stringResource(R.string.music_sheet_sync_save)) }
        }
    }
}
