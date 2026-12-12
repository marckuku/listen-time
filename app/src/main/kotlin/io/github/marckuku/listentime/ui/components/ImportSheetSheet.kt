@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.components

import android.content.ClipboardManager
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmSheet
import io.github.marckuku.listentime.core.media.MusicLibrary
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

/**
 * The link in [text]: what was shared is usually a sentence with the link inside it, so the first http(s) address is
 * taken, and its host is kept for choosing the plugin. Null when the text holds no link.
 */
private val UrlPattern = Regex("""https?://[^\s　"」』】》〉。，]+""", RegexOption.IGNORE_CASE)

private fun linkIn(text: String): String? = UrlPattern.find(text)?.value?.trimEnd('.', ',', ')', ']', '!')

/** The bare host of a link, without `www.`, lower case; null when it is not a link. */
private fun hostOf(link: String): String? = runCatching {
    java.net.URI(link).host?.lowercase()?.removePrefix("www.")
}.getOrNull()?.takeIf { it.isNotEmpty() }

/**
 * The plugin a [link] belongs to: the capable one whose platform name or installer package names the link's host or is
 * named by it, as `kuwo` matches `kuwo.cn` and `bilibili` matches `bilibili.com`. A host matching nothing leaves the
 * choice alone. A tie goes to the plugin already chosen.
 */
private fun pluginFor(link: String, capable: List<InstalledPlugin>, chosen: String?): InstalledPlugin? {
    val host = hostOf(link) ?: return null
    val hits = capable.filter { candidate ->
        val platform = candidate.info.platform.lowercase()
        platform.isNotEmpty() && (host.contains(platform) || platform.contains(host))
    }
    return hits.firstOrNull { it.platform == chosen } ?: hits.firstOrNull()
}

/** A plugin's hints for [method], as its `hints` field declares them. */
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
    // A shared message is pasted whole; the link inside it is what a plugin reads, and its host picks the plugin.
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
                    val found = onImportSheet(platform, value)
                    if (found.songs.isEmpty()) {
                        failed = true
                    } else {
                        val name = found.title
                            ?: found.songs.firstOrNull { it.album.isNotBlank() }?.album
                            ?: platform
                        val id = library.createSheet(name)
                        library.addSongs(id, found.songs)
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
        // One song: play it now or keep it in a playlist, then the import is over.
        if (adding) {
            AddToSheetSheet(listOf(song), onDismiss = { adding = false }, onDone = onDismiss)
            return
        }
        XmSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = { WindowInsets.safeDrawing },
        ) {
            Text(
                song.title.ifBlank { song.artist }, Modifier.padding(horizontal = XmLayout.PagePadding),
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            LazyColumn(Modifier.fillMaxWidth()) {
                item(key = "play") { PickedRow(XmIcons.Outlined.PlayArrow, R.string.action_play) { onDismiss(); onPlay(song) } }
                item(key = "sheet") { PickedRow(XmIcons.Outlined.PlaylistAdd, R.string.music_add_to_sheet) { adding = true } }
            }
        }
        return
    }

    if (capable.isEmpty()) {
        XmSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = { WindowInsets.safeDrawing },
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SheetHeader(stringResource(R.string.library_sheet_import))
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
                ) {
                    Text(
                        stringResource(R.string.music_import_none), style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onPlugins) { Text(stringResource(R.string.music_import_plugin)) }
                }
            }
        }
        return
    }

    XmSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets.safeDrawing },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SheetHeader(stringResource(R.string.library_sheet_import))
            SheetPresets(
                options = ImportMode.entries,
                selected = mode,
                label = { stringResource(it.label) },
                onSelect = { mode = it; failed = false },
            )
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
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
                        XmTextField(
                            value = url,
                            onValueChange = { url = it; failed = false },
                            modifier = Modifier.weight(1f),
                            enabled = !busy,
                            label = stringResource(R.string.music_import_link),
                            // A pasted message gets shorter as the link is found in it, so the field shows what will be read.
                            supportingText = found?.takeIf { it != link },
                            imeAction = ImeAction.Done,
                            onImeAction = ::run,
                        )
                        FilledTonalButton(
                            onClick = {
                                val text = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                                    ?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                                if (!text.isNullOrBlank()) url = text.trim()
                            },
                            enabled = !busy,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.heightIn(min = 52.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) { Text(stringResource(R.string.music_import_paste)) }
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        capable.forEach { candidate ->
                            FilterChip(
                                selected = candidate.platform == plugin?.platform,
                                onClick = { chosen = candidate.platform; failed = false },
                                shape = MaterialTheme.shapes.medium,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                ),
                                border = null,
                                label = { Text(candidate.platform, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                enabled = !busy,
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
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
            ) {
                if (failed) {
                    Text(
                        stringResource(R.string.music_import_failed), Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = ::run, enabled = !busy) { Text(stringResource(R.string.action_retry)) }
                } else {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            stringResource(R.string.music_importing), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Button(
                    onClick = ::run,
                    enabled = value.isNotEmpty() && !busy,
                    shape = MaterialTheme.shapes.large,
                ) { Text(stringResource(R.string.library_sheet_import)) }
            }
        }
    }
}

@Composable
private fun PickedRow(icon: androidx.compose.ui.graphics.vector.ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp)
            .padding(horizontal = XmLayout.PagePadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
    ) {
        Icon(icon, contentDescription = null)
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
    }
}
