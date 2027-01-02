package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.marckuku.listentime.ui.components.softScrollEdges
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.MediaHairlineDivider
import io.github.marckuku.listentime.ui.components.formatDuration
import io.github.marckuku.listentime.ui.components.quietClickable
import io.github.marckuku.listentime.ui.components.sheetRaisedSurfaceColor
import io.github.marckuku.listentime.ui.components.tabular
import io.github.marckuku.listentime.ui.icons.XmIcons
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.media.BookmarkDraft
import io.github.marckuku.listentime.core.media.BookmarkEpisode
import io.github.marckuku.listentime.core.media.BookmarkNoteLimit
import io.github.marckuku.listentime.core.media.PlaybackBookmark
import io.github.marckuku.listentime.core.media.PlaybackController
import io.github.marckuku.listentime.core.media.isBookmarkNoteValid
import io.github.marckuku.listentime.core.model.XmlyException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private sealed interface BookmarkEditor {
    val positionMs: Long

    data class Add(val draft: BookmarkDraft) : BookmarkEditor {
        override val positionMs get() = draft.positionMs
    }

    data class Edit(val bookmark: PlaybackBookmark) : BookmarkEditor {
        override val positionMs get() = bookmark.positionMs
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerBookmarksSheet(
    playback: PlaybackController,
    episode: BookmarkEpisode,
    canSeek: Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheet = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var bookmarks by remember(episode) { mutableStateOf<List<PlaybackBookmark>?>(null) }
    var loadFailed by remember(episode) { mutableStateOf(false) }
    var reload by remember(episode) { mutableIntStateOf(0) }
    var editor by remember(episode) { mutableStateOf<BookmarkEditor?>(null) }
    var deleting by remember(episode) { mutableStateOf<PlaybackBookmark?>(null) }
    var busy by remember(episode) { mutableStateOf(false) }
    var actionFailed by remember(episode) { mutableStateOf(false) }

    LaunchedEffect(episode, reload) {
        loadFailed = false
        try {
            bookmarks = playback.listBookmarks(episode)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            loadFailed = true
        }
    }

    fun change(write: suspend () -> Unit) {
        if (busy) return
        busy = true
        actionFailed = false
        scope.launch {
            try {
                write()
                editor = null
                deleting = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: XmlyException) {
                if (failure.code == "stale_bookmark") {
                    editor = null
                    deleting = null
                    reload++
                }
                actionFailed = true
            } catch (_: Exception) {
                actionFailed = true
            } finally {
                busy = false
            }
        }
    }

    FloatingSheet(
        onDismiss = onDismiss,
        sheetState = sheet,
        verticalSpacing = 12.dp,
    ) { dismiss ->
        BookmarkSheetContent(
            rows = bookmarks,
            canSeek = canSeek,
            busy = busy,
            loadFailed = loadFailed,
            actionFailed = actionFailed && editor == null && deleting == null,
            onDismiss = dismiss,
            onAdd = {
                val draft = playback.captureBookmark(episode)
                actionFailed = draft == null
                if (draft != null) editor = BookmarkEditor.Add(draft)
            },
            onRetry = { reload++ },
            onPlay = { if (playback.playBookmark(it)) dismiss() else actionFailed = true },
            onEdit = { actionFailed = false; editor = BookmarkEditor.Edit(it) },
            onDelete = { actionFailed = false; deleting = it },
        )
    }

    editor?.let { target ->
        BookmarkEditorDialog(target, busy, actionFailed, onDismiss = { editor = null; actionFailed = false }) { note ->
            change {
                val rows = bookmarks.orEmpty()
                bookmarks = when (target) {
                    is BookmarkEditor.Add -> (rows + playback.addBookmark(target.draft, note)).sortedWith(
                        compareByDescending<PlaybackBookmark> { it.createdAtMs }.thenByDescending { it.id },
                    )
                    is BookmarkEditor.Edit -> {
                        val updated = playback.editBookmark(target.bookmark, note)
                        rows.map { if (it.id == updated.id) updated else it }
                    }
                }
            }
        }
    }
    deleting?.let { bookmark ->
        fun dismiss() { if (!busy) { deleting = null; actionFailed = false } }
        XmAlertDialog(
            onDismissRequest = ::dismiss,
            title = { Text(stringResource(R.string.bookmark_delete_title)) },
            text = if (actionFailed) ({ BookmarkError() }) else null,
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    change {
                        playback.deleteBookmark(bookmark)
                        bookmarks = bookmarks.orEmpty().filterNot { it.id == bookmark.id }
                    }
                }) { Text(stringResource(R.string.bookmark_delete_action), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = ::dismiss) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun BookmarkSheetContent(
    rows: List<PlaybackBookmark>?,
    canSeek: Boolean,
    busy: Boolean,
    loadFailed: Boolean,
    actionFailed: Boolean,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onRetry: () -> Unit,
    onPlay: (PlaybackBookmark) -> Unit,
    onEdit: (PlaybackBookmark) -> Unit,
    onDelete: (PlaybackBookmark) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val listLimit = (maxHeight * 0.56f).coerceAtMost(360.dp)
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FloatingSheetHeader(title = stringResource(R.string.player_bookmarks), onDismiss = onDismiss)
            if (actionFailed) BookmarkError()
            when {
                loadFailed -> Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    BookmarkError()
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                }
                rows == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                rows.isEmpty() -> EmptyBookmarks()
                else -> Surface(shape = RoundedCornerShape(18.dp), color = sheetRaisedSurfaceColor()) {
                    val list = rememberLazyListState()
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = listLimit).softScrollEdges(list, overArtwork = true),
                        state = list,
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                            BookmarkRow(
                                row, canSeek = canSeek, busy = busy,
                                onPlay = { onPlay(row) }, onEdit = { onEdit(row) }, onDelete = { onDelete(row) },
                            )
                            if (index < rows.lastIndex) {
                                MediaHairlineDivider(startIndent = 14.dp, endIndent = 14.dp)
                            }
                        }
                    }
                }
            }
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
                enabled = canSeek && !busy && !loadFailed && rows != null,
            ) {
                Icon(XmIcons.Outlined.BookmarkAdd, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.bookmark_add), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun EmptyBookmarks() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(sheetRaisedSurfaceColor()).padding(horizontal = 16.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(XmIcons.Outlined.BookmarkBorder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.bookmark_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BookmarkRow(
    bookmark: PlaybackBookmark,
    canSeek: Boolean,
    busy: Boolean,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val time = formatDuration(bookmark.positionMs / 1_000.0)
    val playLabel = stringResource(R.string.action_play)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .quietClickable(enabled = canSeek && !busy, onClickLabel = playLabel, role = Role.Button, onClick = onPlay)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(
                time,
                Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Box(Modifier.weight(1f)) {
            if (bookmark.note.isEmpty()) {
                Text(
                    stringResource(R.string.bookmark_no_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    bookmark.note,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BookmarkOptions(busy, onEdit, onDelete)
    }
}

@Composable
private fun BookmarkOptions(busy: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    Row {
        IconButton(onClick = onEdit, enabled = !busy) {
            Icon(XmIcons.Outlined.Edit, stringResource(R.string.bookmark_edit_note), tint = tint)
        }
        IconButton(onClick = onDelete, enabled = !busy) {
            Icon(XmIcons.Outlined.Delete, stringResource(R.string.bookmark_delete_action), tint = tint)
        }
    }
}

@Composable
private fun BookmarkEditorDialog(
    target: BookmarkEditor,
    busy: Boolean,
    failed: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var note by remember(target) { mutableStateOf((target as? BookmarkEditor.Edit)?.bookmark?.note.orEmpty()) }
    val valid = remember(note) { isBookmarkNoteValid(note) }
    XmAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(stringResource(if (target is BookmarkEditor.Add) R.string.bookmark_add else R.string.bookmark_edit_note))
        },
        text = {
            Column(Modifier.xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp), verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        formatDuration(target.positionMs / 1_000.0), Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                io.github.marckuku.listentime.ui.components.XmTextField(
                    note, { note = it }, Modifier.fillMaxWidth(),
                    label = stringResource(R.string.bookmark_note),
                    enabled = !busy,
                    minLines = 2,
                    maxLines = 5,
                    isError = !valid,
                    supportingText = if (valid) null else stringResource(R.string.bookmark_note_limit, BookmarkNoteLimit),
                )
                if (failed) BookmarkError()
            }
        },
        confirmButton = { Button(enabled = !busy && valid, onClick = { onSave(note) }) { Text(stringResource(R.string.bookmark_save)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun BookmarkError(modifier: Modifier = Modifier) {
    Text(stringResource(R.string.bookmark_error), modifier, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
