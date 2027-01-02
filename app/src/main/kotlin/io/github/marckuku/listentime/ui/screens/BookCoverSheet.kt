package io.github.marckuku.listentime.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.book.BookManager
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.book.model.BookSource
import io.github.marckuku.listentime.core.book.model.SearchBook
import io.github.marckuku.listentime.core.book.store.CoverAlbum
import io.github.marckuku.listentime.core.book.store.CoverScope
import io.github.marckuku.listentime.core.book.store.addImage
import io.github.marckuku.listentime.core.book.store.pin
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.ui.components.*
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.*
import java.io.File

private suspend fun Context.decodeCover(uri: Uri): Bitmap {
    val request = ImageRequest.Builder(this).data(uri).size(1200, 1600).allowHardware(false).build()
    val result = imageLoader.execute(request) as SuccessResult
    currentCoroutineContext().ensureActive()
    return result.image.toBitmap()
}

@Composable
internal fun BookCoverSheet(
    book: Book,
    manager: BookManager,
    onSelect: (String?) -> Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = manager.covers
    val sources = remember(manager) { manager.coverSources() }
    var filter by remember { mutableStateOf<CoverScope?>(null) }
    var candidates by remember { mutableStateOf(emptyList<SearchBook>()) }
    var search by remember { mutableStateOf<Job?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var albums by remember { mutableStateOf(emptyList<CoverAlbum>()) }
    var albumId by rememberSaveable { mutableStateOf<String?>(null) }
    val album = albums.find { it.id == albumId }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableIntStateOf(0) }
    var showScope by remember { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var rename by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<File?>(null) }
    var deleteAlbum by remember { mutableStateOf(false) }

    fun start(range: CoverScope, refresh: Boolean) {
        search?.cancel()
        if (filter != range) candidates = emptyList()
        filter = range
        if (refresh) revision++
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                manager.coverOptions(book, range, refresh).collect { candidates = it }
            } finally {
                if (search == coroutineContext.job) search = null
            }
        }
        search = job
        job.start()
    }

    LaunchedEffect(book.bookUrl) {
        albums = withContext(Dispatchers.IO) { store.listAlbums() }
        start(withContext(Dispatchers.IO) { store.scope() }, false)
    }

    fun select(path: String?) {
        if (onSelect(path)) onDismiss() else error = R.string.book_cover_write_error
    }

    fun runAction(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = 0
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = R.string.book_cover_write_error
            } finally {
                busy = false
            }
        }
    }

    fun editAlbums(change: () -> String?) = runAction {
        val (id, updated) = withContext(Dispatchers.IO) { change() to store.listAlbums() }
        albums = updated
        albumId = id
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runAction {
            select(withContext(Dispatchers.IO) { store.pin(context.decodeCover(uri)) })
        }
    }
    var importId by rememberSaveable { mutableStateOf<String?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val id = importId ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) runAction {
            val failures = withContext(Dispatchers.IO) {
                uris.count { uri ->
                    ensureActive()
                    runCatching { store.addImage(id, context.decodeCover(uri)) }.isFailure
                }
            }
            albums = withContext(Dispatchers.IO) { store.listAlbums() }
            albumId = id
            if (failures > 0) error = R.string.book_cover_error
        }
    }

    BookPanelSheet(onDismiss = onDismiss) {
        BookSheetHeader(stringResource(R.string.book_cover_change), book.name) {
            if (sources.isNotEmpty()) {
                IconButton(onClick = {
                    if (search != null) {
                        search?.cancel()
                        search = null
                    } else filter?.let { start(it, true) }
                }, enabled = filter != null) {
                    if (search != null) Icon(XmIcons.Outlined.Cancel, stringResource(R.string.book_cover_stop))
                    else Icon(XmIcons.Outlined.Refresh, stringResource(R.string.book_cover_search))
                }
            }
        }
        if (busy || search != null) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error != 0) Text(stringResource(error), color = MaterialTheme.colorScheme.error)

        val coverGridState = rememberLazyGridState()
        LazyVerticalGrid(
            state = coverGridState,
            columns = GridCells.Adaptive(88.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 490.dp).xmVerticalScrollbar(coverGridState),
            contentPadding = PaddingValues(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val home = stringResource(R.string.book_cover_presets)
                    if (albums.isEmpty()) {
                        Text(home, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { rename = false; naming = true }, enabled = !busy) {
                            Icon(XmIcons.Outlined.Add, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.book_cover_create))
                        }
                    } else {
                        if (albums.size <= 2) {
                            SlidingSegments(
                                labels = listOf(home) + albums.map { it.name },
                                selected = albums.indexOf(album) + 1,
                                modifier = Modifier.weight(1f),
                            ) { albumId = albums.getOrNull(it - 1)?.id }
                        } else {
                            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrowsePillChip(home, album == null, { albumId = null })
                                albums.forEach { option ->
                                    BrowsePillChip(option.name, albumId == option.id, { albumId = option.id })
                                }
                            }
                        }
                        IconButton(onClick = { rename = false; naming = true }, enabled = !busy) {
                            Icon(XmIcons.Outlined.Add, stringResource(R.string.book_cover_create))
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (album == null) {
                        FilledTonalButton(onClick = { picker.launch(arrayOf("image/*")) }, enabled = !busy) {
                            Text(stringResource(R.string.book_cover_pick))
                        }
                    } else {
                        FilledTonalButton(onClick = {
                            importId = album.id
                            importer.launch(arrayOf("image/*"))
                        }, enabled = !busy) { Text(stringResource(R.string.book_cover_add)) }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { rename = true; naming = true }, enabled = !busy) {
                            Icon(XmIcons.Outlined.Edit, stringResource(R.string.book_cover_rename))
                        }
                        IconButton(onClick = { deleteAlbum = true }, enabled = !busy) {
                            Icon(XmIcons.Outlined.Delete, stringResource(R.string.book_cover_delete_album))
                        }
                    }
                }
            }
            val extra = candidates.filter { it.coverUrl != book.coverUrl }
            if (album == null) {
                item(key = "original") {
                    CoverTile(book, book.coverUrl, stringResource(R.string.book_cover_original),
                        selected = book.customCoverUrl == null, enabled = !busy, onSelect = { select(null) })
                }
                item(key = "default") {
                    CoverTile(book, null, stringResource(R.string.book_cover_default),
                        selected = book.customCoverUrl == Book.DEFAULT_COVER, enabled = !busy,
                        onSelect = { select(Book.DEFAULT_COVER) })
                }
                val custom = book.customCoverUrl
                if (custom != null && custom != Book.DEFAULT_COVER && extra.none { it.coverUrl == custom }) {
                    item(key = "current") {
                        CoverTile(book, custom, stringResource(R.string.book_cover_current), true, !busy, onSelect = onDismiss)
                    }
                }
            } else {
                if (album.images.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.book_cover_album_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(album.images, key = { it.path }) { image ->
                    CoverTile(book, image.path, null, false, !busy,
                        onSelect = { runAction { select(withContext(Dispatchers.IO) { store.pin(album.id, image) }) } },
                        onRemove = { deleting = image }, requireLoaded = true)
                }
            }
            if (sources.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.book_cover_online), Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { showScope = true }, enabled = !busy && filter != null) {
                            Icon(XmIcons.Outlined.Tune, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.book_cover_range, sources.count { filter?.includes(it) == true }))
                        }
                    }
                }
                items(extra, key = { "web:${it.coverUrl}" }) { option ->
                    key(revision) {
                        CoverTile(book, option.coverUrl, option.originName, book.customCoverUrl == option.coverUrl, !busy,
                            onSelect = { select(option.coverUrl) }, requireLoaded = true)
                    }
                }
                if (search == null && filter != null && extra.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(stringResource(R.string.book_cover_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (showScope) {
        CoverScopeDialog(sources, filter ?: CoverScope(), { showScope = false }) { value ->
            showScope = false
            runAction {
                withContext(Dispatchers.IO) { store.saveScope(value) }
                start(value, true)
            }
        }
    }
    if (naming) {
        var name by rememberSaveable { mutableStateOf(if (rename) album?.name.orEmpty() else "") }
        XmAlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(if (rename) R.string.book_cover_rename else R.string.book_cover_create)) },
            text = { XmTextField(name, { name = it }, label = stringResource(R.string.book_cover_album_name)) },
            dismissButton = { TextButton(onClick = { naming = false }) { Text(stringResource(R.string.action_cancel)) } },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && albums.none { it.name == name.trim() }, onClick = {
                    naming = false
                    editAlbums { store.nameAlbum(if (rename) album?.id else null, name) }
                }) { Text(stringResource(R.string.settings_action_done)) }
            },
        )
    }
    if (album != null && (deleteAlbum || deleting != null)) {
        val image = deleting
        val close = { deleteAlbum = false; deleting = null }
        XmAlertDialog(
            onDismissRequest = close,
            title = { Text(stringResource(if (image == null) R.string.book_cover_delete_album else R.string.book_cover_delete_image)) },
            text = { Text(stringResource(R.string.book_cover_remove_confirm, album.name)) },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.action_cancel)) } },
            confirmButton = {
                TextButton(onClick = {
                    close()
                    editAlbums {
                        if (image == null) {
                            store.removeAlbum(album.id)
                            null
                        } else {
                            store.removeImage(album.id, image)
                            album.id
                        }
                    }
                }) { Text(stringResource(R.string.book_sources_delete), color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

@Composable
private fun CoverTile(
    book: Book,
    url: String?,
    label: String?,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onRemove: (() -> Unit)? = null,
    requireLoaded: Boolean = false,
) {
    var loaded by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f)
            .pressable(onClick = onSelect, enabled = enabled && (!requireLoaded || loaded),
                onClickLabel = stringResource(R.string.book_cover_change))
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .padding(3.dp), contentAlignment = Alignment.Center) {
            if (requireLoaded) {
                AsyncImage(
                    url, label ?: book.name, Modifier.matchParentSize().clip(shape),
                    contentScale = ContentScale.Crop,
                    onSuccess = { loaded = true; failed = false },
                    onError = { failed = true; loaded = false },
                )
                if (failed) Icon(XmIcons.Outlined.ErrorOutline, stringResource(R.string.book_cover_error))
            } else {
                BookCover(book.name, url, Modifier.matchParentSize(), author = book.author)
            }
            if (selected) {
                Surface(Modifier.align(Alignment.TopEnd).padding(4.dp), shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary) {
                    Icon(XmIcons.Outlined.Check, stringResource(R.string.book_cover_current), Modifier.padding(4.dp).size(16.dp))
                }
            }
            if (onRemove != null) {
                FilledTonalIconButton(onClick = onRemove, enabled = enabled, modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(XmIcons.Outlined.Delete, stringResource(R.string.book_cover_delete_image), Modifier.size(18.dp))
                }
            }
        }
        if (label != null) Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CoverScopeDialog(
    sources: List<BookSource>,
    initial: CoverScope,
    onDismiss: () -> Unit,
    onApply: (CoverScope) -> Unit,
) {
    val groups = remember(sources) { sources.flatMap { it.groups() }.distinct().sorted() }
    var byGroup by rememberSaveable { mutableStateOf(initial.byGroup && groups.isNotEmpty()) }
    var selected by rememberSaveable {
        val available = if (byGroup) groups else sources.map { it.bookSourceUrl }
        mutableStateOf(initial.selected.filter { it in available })
    }
    var query by rememberSaveable { mutableStateOf("") }
    val options = remember(byGroup, query, sources) {
        val entries = if (byGroup) groups.map { it to it } else sources.map { it.bookSourceUrl to it.bookSourceName }
        entries.filter { it.second.contains(query.trim(), ignoreCase = true) }
    }
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.book_cover_scope)) },
        text = {
            val scopeListState = rememberLazyListState()
            LazyColumn(
                state = scopeListState,
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).xmVerticalScrollbar(scopeListState),
                contentPadding = PaddingValues(end = 10.dp),
            ) {
                if (groups.isNotEmpty()) item {
                    SlidingSegments(
                        labels = listOf(stringResource(R.string.book_sources_title), stringResource(R.string.book_sources_edit_group)),
                        selected = if (byGroup) 1 else 0,
                    ) {
                        if (byGroup != (it == 1)) {
                            byGroup = it == 1
                            selected = emptyList()
                            query = ""
                        }
                    }
                }
                item {
                    XmTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
                        placeholder = stringResource(R.string.book_cover_filter))
                    ScopeChoice(stringResource(R.string.book_sources_all_groups), selected.isEmpty()) { selected = emptyList() }
                }
                items(options, key = { it.first }) { (id, name) ->
                    ScopeChoice(name, id in selected) {
                        selected = if (id in selected) selected - id else selected + id
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            TextButton(onClick = { onApply(CoverScope(byGroup, selected.toSet())) }) {
                Text(stringResource(R.string.book_cover_search))
            }
        },
    )
}

@Composable
private fun ScopeChoice(label: String, checked: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .quietToggleable(value = checked, role = Role.Checkbox, onValueChange = { onClick() }),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Checkbox(checked, onCheckedChange = null)
        Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
