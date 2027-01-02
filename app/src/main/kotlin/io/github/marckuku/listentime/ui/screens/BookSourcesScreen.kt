@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Checkbox
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.ui.components.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.ui.components.XmFieldSize
import io.github.marckuku.listentime.core.book.BookManager
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.SourceLink
import io.github.marckuku.listentime.core.book.SourceKind
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.ui.icons.XmIcons
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Book source management mirroring PluginsScreen's Material 3 Expressive visual rhythm:
 * clean single-line TopAppBar, unified import sheet, XmTextField dialogs and open rows.
 */
@Composable
fun BookSourcesScreen(
    bookManager: BookManager,
    onBack: () -> Unit,
) {
    val sources by bookManager.sources.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    var showImportSheet by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var request by remember { mutableStateOf<ImportRequest?>(null) }
    val importing = request != null
    var searching by rememberSaveable { mutableStateOf(false) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var testingUrl by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<BookSource?>(null) }
    var editingSource by remember { mutableStateOf<BookSource?>(null) }

    val groups = remember(sources) { sources.flatMap { it.groups() }.distinct().sorted() }
    LaunchedEffect(groups) {
        if (selectedGroup !in groups) selectedGroup = null
    }
    val filtered = remember(sources, filterQuery, selectedGroup) {
        val q = filterQuery.trim().lowercase()
        sources.filter { src ->
            val groupMatch = selectedGroup == null || selectedGroup in src.groups()
            val textMatch = q.isEmpty() ||
                src.bookSourceName.lowercase().contains(q) ||
                src.bookSourceGroup.orEmpty().lowercase().contains(q) ||
                src.bookSourceUrl.lowercase().contains(q)
            groupMatch && textMatch
        }
    }
    val urls = remember(filtered) { filtered.mapTo(linkedSetOf()) { it.bookSourceUrl } }
    val batch = rememberBatchSelection(urls, filterQuery to selectedGroup)
    val chosen = filtered.filter { it.bookSourceUrl in batch.keys }
    val focus = LocalFocusManager.current
    var deleting by remember { mutableStateOf<List<BookSource>?>(null) }
    var checking by remember { mutableStateOf<Job?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var checkTotal by remember { mutableIntStateOf(0) }
    val results = remember { mutableStateMapOf<String, String>() }
    LaunchedEffect(batch.active) {
        if (batch.active) focus.clearFocus() else checking?.cancel()
    }
    fun setEnabled(enabled: Boolean) {
        val targets = batch.keys
        batch.close()
        scope.applyLocalBatch(snackbar, resources.getString(R.string.library_action_failed)) { bookManager.setSourcesEnabled(targets, enabled) }
    }
    fun checkChosen() {
        val targets = chosen
        checkTotal = targets.size
        checking = scope.launch {
            var passed = 0
            try {
                for ((index, source) in targets.withIndex()) {
                    ensureActive()
                    progress = index + 1
                    testingUrl = source.bookSourceUrl
                    val result = bookManager.testSource(source)
                    ensureActive()
                    if (result.ok) passed++
                    results[source.bookSourceUrl] = when {
                        result.ok -> resources.getString(R.string.book_sources_test_ok, result.hitCount)
                        result.error == null -> resources.getString(R.string.book_sources_test_empty)
                        else -> resources.getString(R.string.book_sources_test_fail)
                    }
                }
            } finally {
                testingUrl = null
                checking = null
            }
            batch.close()
            snackbar?.showSnackbar(resources.getString(R.string.batch_check_result, passed, targets.size))
        }
    }
    val enabledCount = remember(sources) { sources.count { it.enabled && it.isTextSource() } }

    request?.let { SourceImportSheet(bookManager, it) { request = null } }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) request = ImportRequest {
            val raw = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
            SourceLink.parse(raw.trim()) ?: SourceLink(SourceKind.BOOK, raw)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(when {
                        checking != null -> stringResource(R.string.batch_check_progress, progress, checkTotal)
                        batch.active -> stringResource(R.string.history_selected, chosen.size)
                        else -> stringResource(R.string.book_sources_title)
                    })
                },
                navigationIcon = {
                    IconButton(onClick = { if (batch.active) batch.close() else onBack() }) {
                        Icon(if (batch.active) XmIcons.Outlined.Close else XmIcons.Outlined.ArrowBack,
                            stringResource(if (batch.active) R.string.action_cancel else R.string.action_back))
                    }
                },
                actions = {
                    if (checking == null) BatchButton(batch, urls, !importing && testingUrl == null)
                    if (!batch.active && sources.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searching = !searching
                                if (!searching) filterQuery = ""
                            },
                        ) {
                            Icon(
                                if (searching) XmIcons.Outlined.Close else XmIcons.Outlined.Search,
                                contentDescription = stringResource(R.string.book_sources_search_hint),
                            )
                        }
                    }
                    if (!batch.active) IconButton(onClick = { showImportSheet = true }, enabled = !importing) {
                        Icon(XmIcons.Outlined.Add, contentDescription = stringResource(R.string.book_import_sources))
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = XmLayout.ContentWidth)
                    .fillMaxSize(),
            ) {
                val motion = MaterialTheme.motionScheme
                AnimatedVisibility(
                    visible = searching && !batch.active && sources.isNotEmpty(),
                    enter = expandVertically(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                    exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    val filterFocus = remember { FocusRequester() }
                    LaunchedEffect(searching) { if (searching) runCatching { filterFocus.requestFocus() } }
                    XmTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = XmLayout.PagePadding, vertical = 6.dp)
                            .focusRequester(filterFocus),
                        placeholder = stringResource(R.string.book_sources_search_hint),
                        leadingIcon = XmIcons.Outlined.Search,
                        imeAction = ImeAction.Search,
                        size = XmFieldSize.Compact,
                    )
                }

                if (sources.isEmpty()) {
                    EmptyState(
                        text = stringResource(R.string.book_sources_empty),
                        icon = XmIcons.Outlined.LibraryBooks,
                        actionLabel = stringResource(R.string.book_import_sources),
                        onAction = { showImportSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    if (!batch.active && groups.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = XmLayout.PagePadding, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                shape = CircleShape,
                                selected = selectedGroup == null,
                                onClick = { selectedGroup = null },
                                label = { Text(stringResource(R.string.book_sources_all_groups)) },
                            )
                            groups.forEach { group ->
                                FilterChip(
                                    shape = CircleShape,
                                    selected = selectedGroup == group,
                                    onClick = { selectedGroup = if (selectedGroup == group) null else group },
                                    label = { Text(group) },
                                )
                            }
                        }
                    }
                    val dockHeight = LocalDockHeight.current
                    val list = rememberLazyListState()
                    LazyColumn(
                        state = list,
                        modifier = Modifier.weight(1f).softScrollEdges(list),
                        contentPadding = PaddingValues(bottom = dockHeight + if (batch.active) SelectionToolbarSpace else 28.dp),
                    ) {
                        item(key = "summary") {
                            Text(
                                text = stringResource(R.string.book_sources_count, enabledCount, sources.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = XmLayout.PagePadding, vertical = 8.dp),
                            )
                        }
                        if (filtered.isEmpty()) {
                            item(key = "empty_filter") {
                                EmptyState(
                                    text = stringResource(R.string.book_sources_none),
                                    icon = XmIcons.Outlined.Search,
                                    modifier = Modifier.fillMaxWidth().fillParentMaxHeight(0.72f),
                                    inList = true,
                                )
                            }
                        }
                        itemsIndexed(filtered, key = { _, src -> src.bookSourceUrl }) { index, src ->
                            BookSourceRow(
                                source = src,
                                batch = batch,
                                allowSelection = !importing && (testingUrl == null || batch.active) && checking == null,
                                testResult = results[src.bookSourceUrl],
                                first = index == 0,
                                last = index == filtered.lastIndex,
                                testing = testingUrl == src.bookSourceUrl,
                                onToggle = { bookManager.setSourceEnabled(src.bookSourceUrl, it) },
                                onEdit = { editingSource = src },
                                onTest = {
                                    results.remove(src.bookSourceUrl)
                                    testingUrl = src.bookSourceUrl
                                    scope.launch {
                                        val res = bookManager.testSource(src)
                                        testingUrl = null
                                        val msg = when {
                                            res.ok -> resources.getString(R.string.book_sources_test_ok, res.hitCount)
                                            res.error == null -> resources.getString(R.string.book_sources_test_empty)
                                            else -> resources.getString(R.string.book_sources_test_fail)
                                        }
                                        snackbar?.showSnackbar("${src.bookSourceName}: $msg")
                                    }
                                },
                                onDelete = { deleteCandidate = src },
                            )
                        }
                    }
                }
            }
            SelectionToolbar(batch.active) {
                if (checking != null) {
                    ToolbarAction(R.string.batch_stop, XmIcons.Outlined.Close, true, inlineLabel = true) { checking?.cancel() }
                } else {
                    ToolbarAction(R.string.plugin_enable, XmIcons.Outlined.ToggleOn, chosen.any { !it.enabled }) { setEnabled(true) }
                    ToolbarAction(R.string.plugin_disable, XmIcons.Outlined.ToggleOff, chosen.any { it.enabled }) { setEnabled(false) }
                    ToolbarAction(R.string.book_sources_test, XmIcons.Outlined.Check, chosen.isNotEmpty()) { checkChosen() }
                    ToolbarAction(R.string.book_sources_delete, XmIcons.Outlined.Delete, chosen.isNotEmpty()) { deleting = chosen }
                }
            }
        }
    }

    deleting?.let { targets ->
        BatchConfirmation(stringResource(R.string.batch_delete_sources, targets.size),
            batchNames(targets.map { it.bookSourceName }), stringResource(R.string.book_sources_delete),
            onDismiss = { deleting = null }) {
            deleting = null
            batch.close()
            targets.forEach { results.remove(it.bookSourceUrl) }
            scope.applyLocalBatch(snackbar, resources.getString(R.string.library_action_failed)) { bookManager.removeSources(targets.mapTo(hashSetOf()) { it.bookSourceUrl }) }
        }
    }

    if (showImportSheet) {
        BookActionSheet(
            title = stringResource(R.string.book_source_import_title),
            actions = listOf(
                BookSheetAction(
                    icon = XmIcons.Outlined.FileOpen,
                    label = stringResource(R.string.book_sources_import_file),
                    onClick = {
                        showImportSheet = false
                        filePicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                ),
                BookSheetAction(
                    icon = XmIcons.Outlined.Link,
                    label = stringResource(R.string.book_sources_import_url),
                    onClick = {
                        showImportSheet = false
                        showUrlDialog = true
                    },
                ),
                BookSheetAction(
                    icon = XmIcons.Outlined.ContentPaste,
                    label = stringResource(R.string.book_sources_import_paste),
                    onClick = {
                        showImportSheet = false
                        showPasteDialog = true
                    },
                ),
            ),
            onDismiss = { showImportSheet = false },
        )
    }

    if (showUrlDialog) {
        val clipboardUrl = remember {
            val cm = context.getSystemService(ClipboardManager::class.java)
            val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
            if (SourceLink.parse(clip) != null || clip.startsWith("http://", true) || clip.startsWith("https://", true)) clip else ""
        }
        var urlInput by remember { mutableStateOf(clipboardUrl) }
        val focus = remember { FocusRequester() }
        fun submitUrl() {
            val target = urlInput.trim()
            if (target.isEmpty()) return
            showUrlDialog = false
            request = ImportRequest(target, SourceKind.BOOK)
        }
        XmAlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text(stringResource(R.string.book_sources_import_url)) },
            text = {
                XmTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    placeholder = stringResource(R.string.book_sources_url_hint),
                    leadingIcon = XmIcons.Outlined.Link,
                    keyboardType = KeyboardType.Uri,
                    autoCorrect = false,
                    imeAction = ImeAction.Done,
                    onImeAction = ::submitUrl,
                )
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            },
            confirmButton = {
                SettingsPillButton(
                    label = stringResource(R.string.book_import_sources),
                    primary = true,
                    enabled = urlInput.isNotBlank() && !importing,
                    onClick = ::submitUrl,
                )
            },
            dismissButton = {
                SettingsPillButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = { showUrlDialog = false },
                )
            },
        )
    }

    if (showPasteDialog) {
        var textInput by remember { mutableStateOf("") }
        val focus = remember { FocusRequester() }
        XmAlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text(stringResource(R.string.book_sources_import_paste)) },
            text = {
                XmTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    placeholder = stringResource(R.string.book_sources_paste_hint),
                    leadingIcon = XmIcons.Outlined.ContentPaste,
                    minLines = 4,
                    maxLines = 8,
                    autoCorrect = false,
                )
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
            },
            confirmButton = {
                SettingsPillButton(
                    label = stringResource(R.string.book_import_sources),
                    primary = true,
                    enabled = textInput.isNotBlank() && !importing,
                    onClick = {
                        val raw = textInput
                        showPasteDialog = false
                        request = ImportRequest(raw, SourceKind.BOOK)
                    },
                )
            },
            dismissButton = {
                SettingsPillButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = { showPasteDialog = false },
                )
            },
        )
    }

    deleteCandidate?.let { target ->
        XmAlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(stringResource(R.string.book_sources_delete)) },
            text = { Text(stringResource(R.string.book_sources_delete_confirm, target.bookSourceName)) },
            confirmButton = {
                SettingsPillButton(
                    label = stringResource(R.string.book_sources_delete),
                    danger = true,
                    onClick = {
                        bookManager.removeSource(target.bookSourceUrl)
                        deleteCandidate = null
                    },
                )
            },
            dismissButton = {
                SettingsPillButton(
                    label = stringResource(R.string.action_cancel),
                    onClick = { deleteCandidate = null },
                )
            },
        )
    }

    editingSource?.let { source ->
        BookSourceEditorDialog(
            source = source,
            onDismiss = { editingSource = null },
            onSave = { name, group, comment ->
                bookManager.updateSourceDetails(source.bookSourceUrl, name, group, comment)
                editingSource = null
                scope.launch { snackbar?.showSnackbar(resources.getString(R.string.book_sources_saved)) }
            },
        )
    }
}

@Composable
private fun BookSourceEditorDialog(
    source: BookSource,
    onDismiss: () -> Unit,
    onSave: (name: String, group: String?, comment: String?) -> Unit,
) {
    var name by remember(source.bookSourceUrl) { mutableStateOf(source.bookSourceName) }
    var group by remember(source.bookSourceUrl) { mutableStateOf(source.bookSourceGroup.orEmpty()) }
    var comment by remember(source.bookSourceUrl) { mutableStateOf(source.bookSourceComment.orEmpty()) }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.book_sources_detail_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 420.dp).xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                XmTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.book_sources_edit_name),
                    modifier = Modifier.fillMaxWidth(),
                )
                XmTextField(
                    value = group,
                    onValueChange = { group = it },
                    label = stringResource(R.string.book_sources_edit_group),
                    modifier = Modifier.fillMaxWidth(),
                )
                XmTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = stringResource(R.string.book_sources_edit_comment),
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                XmTextField(
                    value = source.bookSourceUrl,
                    onValueChange = {},
                    label = stringResource(R.string.book_sources_detail_url),
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            SettingsPillButton(
                label = stringResource(R.string.book_preset_save),
                primary = true,
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim(), group.trim().ifEmpty { null }, comment.trim().ifEmpty { null })
                },
            )
        },
        dismissButton = {
            SettingsPillButton(
                label = stringResource(R.string.action_cancel),
                onClick = onDismiss,
            )
        },
    )
}

@Composable
private fun BookSourceRow(
    source: BookSource,
    batch: BatchSelection<String>,
    allowSelection: Boolean,
    testResult: String?,
    first: Boolean,
    last: Boolean,
    testing: Boolean,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onTest: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val host = remember(source.bookSourceUrl) {
        runCatching { URI(source.bookSourceUrl).host }.getOrNull()?.takeIf { it.isNotBlank() }
    }
    val subLine = remember(source.bookSourceGroup, host) {
        listOfNotNull(
            source.bookSourceGroup?.takeIf { it.isNotBlank() },
            host,
        ).joinToString(" · ")
    }

    val checked = source.bookSourceUrl in batch.keys
    val toggle = { batch.toggle(source.bookSourceUrl) }
    val interaction = when {
        !allowSelection && batch.active -> Modifier
        batch.active -> Modifier.batchCheck(checked, toggle)
        !allowSelection -> Modifier
        else -> Modifier.quietClickable(role = Role.Button, onLongClick = toggle) { onEdit() }
    }
    val top = if (first) 20.dp else 4.dp
    val bottom = if (last) 20.dp else 4.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = XmLayout.PagePadding, vertical = 1.dp)
            .clip(RoundedCornerShape(top, top, bottom, bottom))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(interaction)
            .heightIn(min = 72.dp)
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = source.bookSourceName,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyLarge,
                color = if (source.enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (testResult != null || subLine.isNotEmpty()) {
                Text(
                    text = testResult ?: subLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (source.enabled) 1f else 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (testing) {
            Spacer(Modifier.width(8.dp))
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        if (batch.active) {
            Checkbox(checked, null, Modifier.padding(12.dp))
            return@Row
        }
        Switch(checked = source.enabled, onCheckedChange = onToggle, enabled = allowSelection)
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    XmIcons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.action_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            XmMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                XmMenuItem(
                    text = stringResource(R.string.book_sources_detail_title),
                    icon = XmIcons.Outlined.Info,
                    index = 0,
                    count = 3,
                    onClick = {
                        menuOpen = false
                        onEdit()
                    },
                )
                XmMenuItem(
                    text = stringResource(R.string.book_sources_test),
                    icon = XmIcons.Outlined.Check,
                    index = 1,
                    count = 3,
                    onClick = {
                        menuOpen = false
                        onTest()
                    },
                )
                XmMenuItem(
                    text = stringResource(R.string.book_sources_delete),
                    icon = XmIcons.Outlined.Delete,
                    index = 2,
                    count = 3,
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}
