package io.github.marckuku.listentime.shared.book

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedDetailPaneLayout
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.batch_check_progress
import io.github.marckuku.listentime.shared.generated.resources.batch_check_result
import io.github.marckuku.listentime.shared.generated.resources.batch_clear_selection
import io.github.marckuku.listentime.shared.generated.resources.batch_delete_sources
import io.github.marckuku.listentime.shared.generated.resources.batch_invert_selection
import io.github.marckuku.listentime.shared.generated.resources.book_import_sources
import io.github.marckuku.listentime.shared.generated.resources.book_shelf_manage
import io.github.marckuku.listentime.shared.generated.resources.book_source_import_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_all_groups
import io.github.marckuku.listentime.shared.generated.resources.book_sources_count
import io.github.marckuku.listentime.shared.generated.resources.book_sources_delete
import io.github.marckuku.listentime.shared.generated.resources.book_sources_delete_confirm
import io.github.marckuku.listentime.shared.generated.resources.book_sources_edit
import io.github.marckuku.listentime.shared.generated.resources.book_sources_edit_comment
import io.github.marckuku.listentime.shared.generated.resources.book_sources_edit_group
import io.github.marckuku.listentime.shared.generated.resources.book_sources_edit_name
import io.github.marckuku.listentime.shared.generated.resources.book_sources_empty
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_done
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_failed
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_file
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_none
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_paste
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_url
import io.github.marckuku.listentime.shared.generated.resources.book_sources_none
import io.github.marckuku.listentime.shared.generated.resources.book_sources_paste_hint
import io.github.marckuku.listentime.shared.generated.resources.book_sources_remove_failed
import io.github.marckuku.listentime.shared.generated.resources.book_sources_search_hint
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test_empty
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test_fail
import io.github.marckuku.listentime.shared.generated.resources.book_sources_test_ok
import io.github.marckuku.listentime.shared.generated.resources.book_sources_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_url_hint
import io.github.marckuku.listentime.shared.generated.resources.history_selected
import io.github.marckuku.listentime.shared.generated.resources.purify_delete
import io.github.marckuku.listentime.shared.generated.resources.purify_disable
import io.github.marckuku.listentime.shared.generated.resources.purify_enable
import io.github.marckuku.listentime.shared.generated.resources.purify_save
import io.github.marckuku.listentime.shared.generated.resources.purify_select_all
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.SharedSearchFieldRow
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private enum class SourceImportMode { Url, Paste }

/**
 * Shared Legado v3 book source manager with single-source editor and full batch operations
 * (select all/invert, batch test with progress & one-tap failed cleanup, batch enable/disable/delete).
 * Never bundles any built-in source or URL.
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
    var editingSource by remember { mutableStateOf<BookSource?>(null) }

    // Batch management & testing state
    var batchMode by remember { mutableStateOf(false) }
    var selectedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchDeleteConfirm by remember { mutableStateOf<Set<String>?>(null) }
    var batchCheckJob by remember { mutableStateOf<Job?>(null) }
    var checkProgress by remember { mutableIntStateOf(0) }
    var checkTotal by remember { mutableIntStateOf(0) }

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
    val filteredUrlSet = remember(filtered) { filtered.mapTo(linkedSetOf()) { it.bookSourceUrl } }
    val failedUrls = remember(sources, testResults.size) {
        sources.map { it.bookSourceUrl }.filter { url -> testResults[url]?.ok == false }.toSet()
    }

    fun startBatchTest(targets: List<BookSource>) {
        if (targets.isEmpty() || batchCheckJob != null) return
        checkProgress = 0
        checkTotal = targets.size
        batchCheckJob = scope.launch {
            var passed = 0
            try {
                for ((idx, src) in targets.withIndex()) {
                    ensureActive()
                    checkProgress = idx + 1
                    testingUrls[src.bookSourceUrl] = true
                    val res = graph.books.testSource(src)
                    testingUrls.remove(src.bookSourceUrl)
                    testResults[src.bookSourceUrl] = res
                    if (res.ok) passed++
                }
                statusNotice = getString(Res.string.batch_check_result, passed, targets.size)
            } finally {
                testingUrls.clear()
                batchCheckJob = null
            }
        }
    }

    val detailLayout = LocalSharedDetailPaneLayout.current
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val startPad = detailLayout.startPadding
        val endPad = detailLayout.endPadding + detailLayout.extraEndPadding(maxWidth)
        val headerPad = Modifier.padding(start = startPad, end = endPad)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(headerPad)
                .padding(top = detailLayout.topPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        if (batchMode) {
            val allSelected = filteredUrlSet.isNotEmpty() && filteredUrlSet.all { it in selectedUrls }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TextButton(
                    onClick = {
                        batchCheckJob?.cancel()
                        batchMode = false
                        selectedUrls = emptySet()
                    },
                ) {
                    Text(stringResource(Res.string.action_cancel))
                }
                Text(
                    text = if (batchCheckJob != null) {
                        stringResource(Res.string.batch_check_progress, checkProgress, checkTotal)
                    } else {
                        stringResource(Res.string.history_selected, selectedUrls.size)
                    },
                    style = MaterialTheme.typography.titleMedium.sharedTabular(),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    enabled = filteredUrlSet.isNotEmpty() && batchCheckJob == null,
                    onClick = {
                        selectedUrls = if (allSelected) emptySet() else filteredUrlSet
                    },
                ) {
                    Text(
                        stringResource(
                            if (allSelected) Res.string.batch_clear_selection else Res.string.purify_select_all,
                        ),
                    )
                }
                TextButton(
                    enabled = filteredUrlSet.isNotEmpty() && batchCheckJob == null,
                    onClick = {
                        selectedUrls = filteredUrlSet.filterNot { it in selectedUrls }.toSet()
                    },
                ) {
                    Text(stringResource(Res.string.batch_invert_selection))
                }
            }

            if (batchCheckJob != null && checkTotal > 0) {
                LinearProgressIndicator(
                    progress = { (checkProgress.toFloat() / checkTotal.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val chosenSources = filtered.filter { it.bookSourceUrl in selectedUrls }
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_sources_test),
                    primary = true,
                    enabled = chosenSources.isNotEmpty() && batchCheckJob == null,
                    onClick = { startBatchTest(chosenSources) },
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_enable),
                    enabled = selectedUrls.isNotEmpty() && batchCheckJob == null,
                    onClick = {
                        graph.books.setSourcesEnabled(selectedUrls, true)
                        selectedUrls = emptySet()
                    },
                )
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_disable),
                    enabled = selectedUrls.isNotEmpty() && batchCheckJob == null,
                    onClick = {
                        graph.books.setSourcesEnabled(selectedUrls, false)
                        selectedUrls = emptySet()
                    },
                )
                Spacer(Modifier.weight(1f))
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_delete),
                    danger = true,
                    enabled = selectedUrls.isNotEmpty() && batchCheckJob == null,
                    onClick = { batchDeleteConfirm = selectedUrls },
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (onBack != null) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Outlined.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                        onClick = onBack,
                    )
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
                            style = MaterialTheme.typography.bodySmall.sharedTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (sources.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            batchMode = true
                            selectedUrls = emptySet()
                        },
                    ) {
                        Text(stringResource(Res.string.book_shelf_manage))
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
        }

        if (statusNotice != null || failedUrls.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = statusNotice ?: stringResource(Res.string.book_sources_remove_failed, failedUrls.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (failedUrls.isNotEmpty() && batchCheckJob == null) {
                        SharedSettingsPillButton(
                            label = stringResource(Res.string.book_sources_remove_failed, failedUrls.size),
                            danger = true,
                            onClick = { batchDeleteConfirm = failedUrls },
                        )
                    }
                    if (statusNotice != null) {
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
        }

        if (sources.isNotEmpty()) {
            SharedSearchFieldRow(
                query = filterQuery,
                onQueryChange = { filterQuery = it },
                placeholder = stringResource(Res.string.book_sources_search_hint),
                onSubmit = {},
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
        }

        val palette = rememberSharedSettingsPalette()

        if (sources.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                modifier = Modifier.fillMaxWidth().then(headerPad),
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
                modifier = Modifier.then(headerPad).padding(vertical = 12.dp),
            )
        } else {
            val sourcesListState = rememberLazyListState()
            val bottomInset = LocalSharedBottomInset.current
            LazyColumn(
                state = sourcesListState,
                contentPadding = PaddingValues(start = startPad, end = endPad.coerceAtLeast(10.dp), bottom = bottomInset),
                modifier = Modifier.weight(1f).fillMaxWidth().xmVerticalScrollbar(sourcesListState, bottomPadding = bottomInset),
            ) {
                items(filtered, key = { it.bookSourceUrl }) { source ->
                    val testing = testingUrls[source.bookSourceUrl] == true
                    val testResult = testResults[source.bookSourceUrl]
                    val isSelected = source.bookSourceUrl in selectedUrls
                    BookSourceRow(
                        source = source,
                        batchMode = batchMode,
                        selected = isSelected,
                        testing = testing,
                        testResult = testResult,
                        onRowClick = {
                            if (batchMode) {
                                selectedUrls = if (isSelected) selectedUrls - source.bookSourceUrl else selectedUrls + source.bookSourceUrl
                            } else {
                                editingSource = source
                            }
                        },
                        onEdit = { editingSource = source },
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
                    SharedMediaHairlineDivider()
                }
            }
        }
    }
    }

    editingSource?.let { src ->
        var name by remember(src.bookSourceUrl) { mutableStateOf(src.bookSourceName) }
        var group by remember(src.bookSourceUrl) { mutableStateOf(src.bookSourceGroup.orEmpty()) }
        var comment by remember(src.bookSourceUrl) { mutableStateOf(src.bookSourceComment.orEmpty()) }
        XmAlertDialog(
            onDismissRequest = { editingSource = null },
            title = { Text(stringResource(Res.string.book_sources_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = src.bookSourceUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SharedXmTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = stringResource(Res.string.book_sources_edit_name),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SharedXmTextField(
                        value = group,
                        onValueChange = { group = it },
                        label = stringResource(Res.string.book_sources_edit_group),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SharedXmTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = stringResource(Res.string.book_sources_edit_comment),
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { editingSource = null },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.purify_save),
                    primary = true,
                    enabled = name.isNotBlank(),
                    onClick = {
                        graph.books.updateSourceDetails(
                            sourceUrl = src.bookSourceUrl,
                            name = name.trim(),
                            group = group.trim().takeIf { it.isNotEmpty() },
                            comment = comment.trim().takeIf { it.isNotEmpty() },
                        )
                        editingSource = null
                    },
                )
            },
        )
    }

    if (showImportDialog) {
        fun submitSourceImport() {
            if (importBusy || importInput.isBlank()) return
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
        }
        XmAlertDialog(
            onDismissRequest = { if (!importBusy) showImportDialog = false },
            title = { Text(stringResource(Res.string.book_source_import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SharedSlidingSegments(
                        labels = listOf(
                            stringResource(Res.string.book_sources_import_url),
                            stringResource(Res.string.book_sources_import_paste),
                        ),
                        selected = if (importMode == SourceImportMode.Url) 0 else 1,
                        onSelect = { importMode = if (it == 0) SourceImportMode.Url else SourceImportMode.Paste },
                    )
                    SharedXmTextField(
                        value = importInput,
                        onValueChange = { importInput = it },
                        placeholder = stringResource(
                            if (importMode == SourceImportMode.Url) Res.string.book_sources_url_hint
                            else Res.string.book_sources_paste_hint,
                        ),
                        minLines = if (importMode == SourceImportMode.Paste) 4 else 1,
                        maxLines = if (importMode == SourceImportMode.Paste) 8 else 1,
                        imeAction = if (importMode == SourceImportMode.Url) ImeAction.Done else ImeAction.Default,
                        onImeAction = if (importMode == SourceImportMode.Url) ::submitSourceImport else null,
                        enabled = !importBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !importBusy && importInput.isNotBlank(),
                    onClick = ::submitSourceImport,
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

    batchDeleteConfirm?.let { urls ->
        XmAlertDialog(
            onDismissRequest = { batchDeleteConfirm = null },
            title = { Text(stringResource(Res.string.batch_delete_sources, urls.size)) },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.book_sources_delete),
                    danger = true,
                    onClick = {
                        graph.books.removeSources(urls)
                        urls.forEach { testResults.remove(it) }
                        selectedUrls = selectedUrls - urls
                        batchDeleteConfirm = null
                    },
                )
            },
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_cancel),
                    onClick = { batchDeleteConfirm = null },
                )
            },
        )
    }

    deleteCandidate?.let { source ->
        XmAlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(Res.string.book_sources_delete_confirm, source.bookSourceName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        graph.books.removeSource(source.bookSourceUrl)
                        testResults.remove(source.bookSourceUrl)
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
    batchMode: Boolean,
    selected: Boolean,
    testing: Boolean,
    testResult: SharedBookSourceTestResult?,
    onRowClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sharedQuietClickable(
                hoverShape = RoundedCornerShape(10.dp),
                onClick = onRowClick,
            )
            .padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (batchMode) {
            Surface(
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(22.dp),
            ) {
                if (selected) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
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

        if (!batchMode) {
            IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = SharedIcons.Outlined.Edit,
                    contentDescription = stringResource(Res.string.book_sources_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            TextButton(onClick = onTest, enabled = !testing) {
                if (testing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(Res.string.book_sources_test))
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = SharedIcons.Outlined.Delete,
                    contentDescription = stringResource(Res.string.book_sources_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            SharedXmSwitch(checked = source.enabled, onCheckedChange = onToggleEnabled)
        }
    }
}
