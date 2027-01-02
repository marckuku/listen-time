package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.book.*
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.ui.components.*
import kotlinx.coroutines.*

internal class ImportRequest(val load: suspend () -> SourceLink) {
    constructor(link: SourceLink) : this({ link })
    constructor(text: String, kind: SourceKind) : this(SourceLink.parse(text.trim()) ?: SourceLink(kind, text))
}

private data class ImportRow(val key: String, val name: String, val exists: Boolean)

@Composable
internal fun SourceImportSheet(manager: BookManager, request: ImportRequest, dismiss: () -> Unit) = key(request) {
    var preview by remember { mutableStateOf<SourcePreview?>(null) }
    var link by remember { mutableStateOf<SourceLink?>(null) }
    var failure by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    val selected = remember { mutableStateMapOf<String, Boolean>() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val context = LocalContext.current
    val books by manager.sources.collectAsStateWithLifecycle()
    val feeds by manager.subscriptions.feeds.collectAsStateWithLifecycle()
    val rows = remember(preview, books, feeds) {
        val existing = books.mapTo(hashSetOf()) { it.bookSourceUrl }
        val subscribed = feeds.mapTo(hashSetOf()) { it.sourceUrl }
        preview?.let { data ->
            data.books.map { ImportRow(it.bookSourceUrl, it.bookSourceName, it.bookSourceUrl in existing) } +
                data.feeds.map { ImportRow(it.sourceUrl, it.sourceName, it.sourceUrl in subscribed) }
        }.orEmpty()
    }
    LaunchedEffect(retry) {
        failure = false
        try {
            val input = withContext(Dispatchers.IO) { request.load() }
            link = input
            val data = SourceImport.preview(input)
            selected.clear()
            data.books.forEach { selected[it.bookSourceUrl] = true }
            data.feeds.forEach { selected[it.sourceUrl] = true }
            preview = data
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failure = true }
    }
    val rss = link?.kind == SourceKind.RSS || preview?.feeds?.isNotEmpty() == true
    BookPanelSheet(onDismiss = { if (!saving) dismiss() }) {
        val origin = remember(link) {
            link?.target?.takeIf { it.startsWith("http", true) }?.let { android.net.Uri.parse(it).host }
        }
        BookSheetHeader(stringResource(when {
            rss -> R.string.rss_import
            link?.kind == SourceKind.AUTO && preview == null -> R.string.library_sheet_import
            else -> R.string.book_import_sources
        }), supporting = origin)
        val data = preview
        when {
            failure -> {
                Text(stringResource(R.string.book_sources_import_failed))
                SettingsPillButton(stringResource(R.string.action_retry), { preview = null; retry++ })
            }
            data == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            rows.isEmpty() -> Text(stringResource(if (rss) R.string.rss_invalid else R.string.book_sources_import_none))
            else -> {
                val updated = remember(rows) { rows.count { it.exists } }
                Text(stringResource(R.string.source_summary, rows.size - updated, updated, data.skipped),
                    style = MaterialTheme.typography.bodyMedium)
                val all = selected.size == rows.size
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).heightIn(min = 48.dp).toggleable(all, enabled = !saving, role = Role.Checkbox) {
                        selected.clear()
                        if (it) rows.forEach { row -> selected[row.key] = true }
                    }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(all, null, Modifier.padding(end = 10.dp))
                        Text(stringResource(R.string.history_select_all))
                    }
                    SettingsPillButton(stringResource(R.string.source_confirm, selected.size), primary = true,
                        enabled = selected.isNotEmpty() && !saving, onClick = {
                            saving = true
                            val keys = selected.keys.toSet()
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        if (rss) manager.subscriptions.importFeeds(data.feeds.filter { it.sourceUrl in keys })
                                        else manager.sourceStore.importSources(data.books.filter { it.bookSourceUrl in keys })
                                    }
                                    val message = resources.getString(
                                        if (rss) R.string.rss_imported else R.string.source_imported, keys.size)
                                    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                    dismiss()
                                } catch (e: CancellationException) { throw e }
                                catch (_: Exception) { failure = true }
                                finally { saving = false }
                            }
                        })
                }
                val importListState = rememberLazyListState()
                LazyColumn(
                    state = importListState,
                    modifier = Modifier.weight(1f, fill = false).xmVerticalScrollbar(importListState),
                    contentPadding = PaddingValues(end = 10.dp),
                ) {
                    items(rows, key = { it.key }) { row ->
                        val checked = selected.containsKey(row.key)
                        Row(Modifier.fillMaxWidth().toggleable(checked, enabled = !saving, role = Role.Checkbox) {
                            if (it) selected[row.key] = true else selected.remove(row.key)
                        }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked, null, Modifier.padding(end = 10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(row.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(row.key, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, overflow = TextOverflow.Ellipsis)
                            }
                            Text(resources.getString(if (row.exists) R.string.source_update else R.string.source_add),
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        SettingsPillButton(stringResource(R.string.action_cancel), dismiss, enabled = !saving)
    }
}
