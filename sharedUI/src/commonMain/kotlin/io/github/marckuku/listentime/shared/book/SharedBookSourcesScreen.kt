package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_import_sources
import io.github.marckuku.listentime.shared.generated.resources.book_source_import_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_all_groups
import io.github.marckuku.listentime.shared.generated.resources.book_sources_count
import io.github.marckuku.listentime.shared.generated.resources.book_sources_delete
import io.github.marckuku.listentime.shared.generated.resources.book_sources_delete_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_sources_empty
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_done
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_failed
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_file
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_none
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_paste
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_url
import io.github.marckuku.listentime.shared.generated.resources.book_sources_none
import io.github.marckuku.listentime.shared.generated.resources.book_sources_paste_hint
import io.github.marckuku.listentime.shared.generated.resources.book_sources_search_hint
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test_empty
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test_fail
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test_ok
import io.github.marckuku.listentime.shared.generated.resources.book_sources_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_url_hint
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class SourceImportMode { Url, Paste }

/**
 * Shared Legado v3 book source manager. Never bundles any built-in source or URL;
 * users import sources via link, pasted JSON, local file picker, or window drag-and-drop.
 */
@Composable
fun SharedBookSourcesScreen(
    graph: AppGraph,
    onBack: (() -> Unit)? = null,
    onRequestImportFile: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val sources by graph.books.sources.collectAsState()
    val scope = rememberCoroutineScope()

    var filterQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importMode by remember { mutableStateOf(SourceImportMode.Url) }
    var importInput by remember { mutableStateOf("") }
    var importBusy by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<BookSource?>(null) }

    val testingUrls = remember { mutableStateMapOf<String, Boolean>() }
    val testResults = remember { mutableStateMapOf<String, SharedBookSourceTestResult>() }

    val allGroups = remember(sources) {
        sources.flatMap { it.groups() }.distinct().sorted()
    }
    val effectiveGroup = selectedGroup?.takeIf { it in allGroups }
    val enabledCount = remember(sources) { sources.count { it.enabled } }

    val filtered = remember(sources, filterQuery, effectiveGroup) {
        val q = filterQuery.trim().lowercase()
        sources.filter { src ->
            val groupMatch = effectiveGroup == null || effectiveGroup in src.groups()
            val queryMatch = q.isEmpty() ||
                src.bookSourceName.lowercase().contains(q) ||
                src.bookSourceUrl.lowercase().contains(q) ||
                src.bookSourceGroup.orEmpty().lowercase().contains(q)
            groupMatch && queryMatch
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = SharedIcons.Outlined.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.book_sources_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (sources.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.book_sources_count, enabledCount, sources.size),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onRequestImportFile != null) {
                FilledTonalButton(onClick = onRequestImportFile) {
                    Text(stringResource(Res.string.book_sources_import_file))
                }
            }
            Button(onClick = { showImportDialog = true }) {
                Icon(
                    imageVector = SharedIcons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.book_import_sources))
            }
        }

        statusNotice?.let { message ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { statusNotice = null }, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        if (sources.isNotEmpty()) {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text(stringResource(Res.string.book_sources_search_hint)) },
                leadingIcon = {
                    Icon(SharedIcons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (allGroups.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        BookFilterPill(
                            label = stringResource(Res.string.book_sources_all_groups),
                            selected = effectiveGroup == null,
                            onClick = { selectedGroup = null },
                        )
                    }
                    items(allGroups, key = { it }) { group ->
                        BookFilterPill(
                            label = group,
                            selected = effectiveGroup == group,
                            onClick = { selectedGroup = group },
                        )
                    }
                }
            }
        }

        if (sources.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.book_sources_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else if (filtered.isEmpty()) {
            Text(
                text = stringResource(Res.string.book_sources_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 84.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filtered, key = { it.bookSourceUrl }) { source ->
                    val testing = testingUrls[source.bookSourceUrl] == true
                    val testResult = testResults[source.bookSourceUrl]
                    BookSourceRow(
                        source = source,
                        testing = testing,
                        testResult = testResult,
                        onToggleEnabled = { enabled ->
                            graph.books.setSourceEnabled(source.bookSourceUrl, enabled)
                        },
                        onTest = {
                            if (testing) return@BookSourceRow
                            testingUrls[source.bookSourceUrl] = true
                            scope.launch {
                                val res = graph.books.testSource(source)
                                testingUrls.remove(source.bookSourceUrl)
                                testResults[source.bookSourceUrl] = res
                            }
                        },
                        onDelete = { deleteCandidate = source },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f))
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!importBusy) showImportDialog = false },
            title = { Text(stringResource(Res.string.book_source_import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BookFilterPill(
                            label = stringResource(Res.string.book_sources_import_url),
                            selected = importMode == SourceImportMode.Url,
                            onClick = { importMode = SourceImportMode.Url },
                        )
                        BookFilterPill(
                            label = stringResource(Res.string.book_sources_import_paste),
                            selected = importMode == SourceImportMode.Paste,
                            onClick = { importMode = SourceImportMode.Paste },
                        )
                    }
                    OutlinedTextField(
                        value = importInput,
                        onValueChange = { importInput = it },
                        placeholder = {
                            Text(
                                stringResource(
                                    if (importMode == SourceImportMode.Url) Res.string.book_sources_url_hint
                                    else Res.string.book_sources_paste_hint,
                                ),
                            )
                        },
                        minLines = if (importMode == SourceImportMode.Paste) 4 else 1,
                        maxLines = if (importMode == SourceImportMode.Paste) 8 else 2,
                        enabled = !importBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !importBusy && importInput.isNotBlank(),
                    onClick = {
                        importBusy = true
                        scope.launch {
                            val raw = importInput.trim()
                            val outcome = if (importMode == SourceImportMode.Url) {
                                graph.books.importSourcesFromUrl(raw)
                            } else {
                                runCatching { graph.books.importSourcesFromText(raw) }
                            }
                            importBusy = false
                            outcome.onSuccess { res ->
                                statusNotice = if (res.totalImported > 0) {
                                    getString(Res.string.book_sources_import_done, res.totalImported, res.added, res.updated)
                                } else {
                                    getString(Res.string.book_sources_import_none)
                                }
                                if (res.totalImported > 0) {
                                    importInput = ""
                                    showImportDialog = false
                                }
                            }.onFailure {
                                statusNotice = getString(Res.string.book_sources_import_failed)
                            }
                        }
                    },
                ) {
                    if (importBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(stringResource(Res.string.action_confirm))
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !importBusy, onClick = { showImportDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }

    deleteCandidate?.let { source ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(Res.string.book_sources_delete_confirm, source.bookSourceName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        graph.books.removeSource(source.bookSourceUrl)
                        deleteCandidate = null
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.book_sources_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun BookSourceRow(
    source: BookSource,
    testing: Boolean,
    testResult: SharedBookSourceTestResult?,
    onToggleEnabled: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = source.bookSourceName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = when {
                testResult != null && testResult.ok ->
                    stringResource(Res.string.book_sources_test_ok, testResult.hitCount)
                testResult != null && testResult.error == null ->
                    stringResource(Res.string.book_sources_test_empty)
                testResult != null ->
                    stringResource(Res.string.book_sources_test_fail)
                !source.bookSourceGroup.isNullOrBlank() -> source.bookSourceGroup.orEmpty()
                else -> source.bookSourceUrl
            }
            val subColor = when {
                testResult?.ok == true -> MaterialTheme.colorScheme.primary
                testResult != null && !testResult.ok -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        TextButton(onClick = onTest, enabled = !testing) {
            if (testing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(Res.string.book_sources_test))
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = SharedIcons.Outlined.Delete,
                contentDescription = stringResource(Res.string.book_sources_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = source.enabled, onCheckedChange = onToggleEnabled)
    }
}
