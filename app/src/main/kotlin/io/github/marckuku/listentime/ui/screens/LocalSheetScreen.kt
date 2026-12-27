@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.marckuku.listentime.ui.screens

import io.github.marckuku.listentime.ui.components.softScrollEdges
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.core.media.MusicLibrary
import io.github.marckuku.listentime.core.media.MusicPlaySource
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.ui.components.LocalDockHeight
import io.github.marckuku.listentime.ui.components.AddToSheetSheet
import io.github.marckuku.listentime.ui.components.Cover
import io.github.marckuku.listentime.ui.components.DetailHero
import io.github.marckuku.listentime.ui.components.DetailPage
import io.github.marckuku.listentime.ui.components.MediaHairlineDivider
import io.github.marckuku.listentime.ui.components.MusicCover
import io.github.marckuku.listentime.ui.components.ReorderHandle
import io.github.marckuku.listentime.ui.components.SelectionToolbar
import io.github.marckuku.listentime.ui.components.SelectionToolbarSpace
import io.github.marckuku.listentime.ui.components.SettingsPillButton
import io.github.marckuku.listentime.ui.components.SheetNameDialog
import io.github.marckuku.listentime.ui.components.SongMenuItem
import io.github.marckuku.listentime.ui.components.SongRow
import io.github.marckuku.listentime.ui.components.SongRowDividerIndent
import io.github.marckuku.listentime.ui.components.ToolbarAction
import io.github.marckuku.listentime.ui.components.TopGlassIconButton
import io.github.marckuku.listentime.ui.components.XmMenu
import io.github.marckuku.listentime.ui.components.XmMenuItem
import io.github.marckuku.listentime.ui.components.XmSwap
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.components.rememberBottomBarClearance
import io.github.marckuku.listentime.ui.components.rememberReorderState
import io.github.marckuku.listentime.ui.components.reorderItem
import io.github.marckuku.listentime.ui.components.tabular
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.launch

private enum class SheetMode { Normal, Selecting, Sorting }

private val MosaicSize = 114.dp

/**
 * 我喜欢 ([MusicLibrary.LikesId]) or one of the user's sheets: the cover mosaic, name and count, 播放全部, then the songs.
 * Tapping a song plays the sheet from it. A long press (or 选择) selects songs to add, move or remove; 排序 drags them.
 * 我喜欢 cannot be renamed or deleted.
 */
@Composable
internal fun LocalSheetScreen(
    library: MusicLibrary,
    sheetId: String,
    onBack: () -> Unit,
    onPlay: (List<MusicItem>, Int, MusicPlaySource) -> Unit,
    onPlayNext: (MusicItem) -> Unit,
    playingKey: String?,
) {
    val likes = sheetId == MusicLibrary.LikesId
    val liked by library.liked.collectAsStateWithLifecycle()
    val sheets by library.sheets.collectAsStateWithLifecycle()
    val loaded by library.loaded.collectAsStateWithLifecycle()
    val sheet = if (likes) null else sheets.firstOrNull { it.id == sheetId }
    LaunchedEffect(loaded, sheet == null) { if (!likes && loaded && sheet == null) onBack() }
    val name = if (likes) stringResource(R.string.music_favorites) else sheet?.name.orEmpty()
    val songs = if (likes) liked else sheet?.songs.orEmpty()
    val source = if (likes) MusicPlaySource.Likes else MusicPlaySource.sheet(sheetId)

    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val animated = rememberAnimationsEnabled()
    val scheme = MaterialTheme.colorScheme
    var mode by rememberSaveable { mutableStateOf(SheetMode.Normal) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var adding by remember { mutableStateOf<List<MusicItem>?>(null) }
    var moving by remember { mutableStateOf<List<MusicItem>?>(null) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val removedText = stringResource(R.string.music_sheet_removed)
    val undoText = stringResource(R.string.history_undo)
    val reorder = rememberReorderState<MusicItem>(list, { it.key }) { from, to -> library.moveSong(sheetId, from, to) }

    fun endMode() {
        mode = SheetMode.Normal
        selected = emptySet()
    }
    BackHandler(enabled = mode != SheetMode.Normal, onBack = ::endMode)
    fun remove(chosen: List<MusicItem>) {
        if (chosen.isEmpty()) return
        val before = library.songs(sheetId)
        val keys = chosen.mapTo(HashSet()) { it.key }
        val removed = before.withIndex().filter { it.value.key in keys }
        library.removeSongs(sheetId, chosen)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(removedText, undoText, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                library.addSongs(sheetId, removed.map { it.value })
                removed.indices.reversed().forEach { k -> library.moveSong(sheetId, k, removed[k].index) }
            }
        }
    }
    val chosen = songs.filter { it.key in selected }

    val title = when (mode) {
        SheetMode.Selecting -> stringResource(R.string.history_selected, selected.size)
        SheetMode.Sorting -> stringResource(R.string.plugin_sort)
        SheetMode.Normal -> name
    }
    DetailPage(
        onBack, title,
        header = { SheetHero(name, songs) },
        navigation = if (mode == SheetMode.Normal) null else ({
            TopGlassIconButton(XmIcons.Outlined.Close, stringResource(R.string.action_cancel), ::endMode)
        }),
        pinTitle = mode != SheetMode.Normal,
        actions = {
            XmSwap(mode, contentAlignment = Alignment.CenterEnd) { shown ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (shown) {
                        SheetMode.Selecting -> {
                            val all = songs.isNotEmpty() && selected.size == songs.size
                            TopGlassIconButton(
                                icon = XmIcons.Outlined.DoneAll,
                                contentDescription = stringResource(if (all) R.string.batch_clear_selection else R.string.history_select_all),
                                onClick = { selected = if (all) emptySet() else songs.mapTo(HashSet()) { it.key } },
                                tint = if (all) scheme.primary else scheme.onSurface,
                            )
                        }
                        SheetMode.Sorting -> SettingsPillButton(
                            label = stringResource(R.string.plugin_done),
                            primary = true,
                            onClick = ::endMode,
                        )
                        SheetMode.Normal -> SheetOverflow(
                            canEdit = songs.isNotEmpty(),
                            canSort = songs.size > 1,
                            own = !likes,
                            onSelect = { mode = SheetMode.Selecting },
                            onSort = { mode = SheetMode.Sorting },
                            onRename = { renaming = true },
                            onDelete = { deleting = true },
                        )
                    }
                }
            }
        },
    ) {
        val bottomClearance = if (mode == SheetMode.Selecting) rememberBottomBarClearance(SelectionToolbarSpace) else rememberBottomBarClearance()
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val rows = if (mode == SheetMode.Sorting) reorder.items(songs) else songs
            LazyColumn(
                Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize().softScrollEdges(list),
                list,
                contentPadding = PaddingValues(bottom = bottomClearance),
            ) {
                if (songs.isEmpty()) {
                    item(key = "empty") { Note(stringResource(if (likes) R.string.music_likes_empty else R.string.music_nothing)) }
                } else if (mode == SheetMode.Normal) {
                    item(key = "play_all") { PlayAllRow(songs.size) { onPlay(songs, 0, source) } }
                }
                itemsIndexed(rows, key = { _, it -> it.key }) { rowIndex, song ->
                    Column(
                        modifier = when (mode) {
                            SheetMode.Sorting -> Modifier.reorderItem(this, reorder, song, animated)
                            SheetMode.Selecting -> Modifier.semantics { this.selected = song.key in selected }
                            SheetMode.Normal -> Modifier
                        },
                    ) {
                        SongRow(
                            song,
                            playing = song.key == playingKey,
                            onPlayNext = { onPlayNext(song) },
                            onLongClick = if (mode == SheetMode.Normal) ({
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                mode = SheetMode.Selecting
                                selected = setOf(song.key)
                            }) else null,
                            extraItems = listOf(SongMenuItem(stringResource(R.string.music_queue_remove), XmIcons.Outlined.Delete) { remove(listOf(song)) }),
                            trailing = when (mode) {
                                SheetMode.Selecting -> ({ Checkbox(checked = song.key in selected, onCheckedChange = null, Modifier.padding(12.dp)) })
                                SheetMode.Sorting -> ({ ReorderHandle(reorder, song) })
                                SheetMode.Normal -> null
                            },
                        ) {
                            when (mode) {
                                SheetMode.Selecting -> selected = if (song.key in selected) selected - song.key else selected + song.key
                                SheetMode.Sorting -> Unit
                                SheetMode.Normal -> onPlay(songs, rowIndex, source)
                            }
                        }
                        if (rowIndex < rows.lastIndex) {
                            MediaHairlineDivider(startIndent = SongRowDividerIndent)
                        }
                    }
                }
            }
            SelectionToolbar(mode == SheetMode.Selecting) {
                val any = chosen.isNotEmpty()
                ToolbarAction(R.string.music_add_to_sheet, XmIcons.Outlined.PlaylistAdd, any) { adding = chosen }
                ToolbarAction(R.string.music_move_to, XmIcons.Outlined.SwapVert, any) { moving = chosen }
                ToolbarAction(R.string.music_queue_remove, XmIcons.Outlined.Delete, any) {
                    remove(chosen)
                    endMode()
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = LocalDockHeight.current))
        }
    }
    adding?.let { AddToSheetSheet(it, onDismiss = { adding = null }, from = sheetId, onDone = ::endMode) }
    moving?.let { AddToSheetSheet(it, onDismiss = { moving = null }, from = sheetId, move = true, onDone = ::endMode) }
    if (renaming && sheet != null) {
        SheetNameDialog(
            stringResource(R.string.music_sheet_rename), stringResource(R.string.bookmark_save),
            onDismiss = { renaming = false }, initial = sheet.name,
        ) {
            renaming = false
            library.renameSheet(sheetId, it)
        }
    }
    if (deleting && sheet != null) {
        XmAlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.music_sheet_delete_title, sheet.name)) },
            confirmButton = {
                TextButton(onClick = {
                    deleting = false
                    library.deleteSheets(listOf(sheetId))
                }) { Text(stringResource(R.string.downloads_delete), color = scheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun SheetOverflow(
    canEdit: Boolean,
    canSort: Boolean,
    own: Boolean,
    onSelect: () -> Unit,
    onSort: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        TopGlassIconButton(XmIcons.Outlined.MoreVert, stringResource(R.string.search_more), onClick = { open = true })
        XmMenu(open, { open = false }) {
            val count = if (own) 4 else 2
            XmMenuItem(stringResource(R.string.history_select), { open = false; onSelect() }, 0, count, icon = XmIcons.Outlined.Checklist, enabled = canEdit)
            XmMenuItem(stringResource(R.string.plugin_sort), { open = false; onSort() }, 1, count, icon = XmIcons.Outlined.Sort, enabled = canSort)
            if (own) {
                XmMenuItem(stringResource(R.string.music_sheet_rename), { open = false; onRename() }, 2, count, icon = XmIcons.Outlined.Edit)
                XmMenuItem(stringResource(R.string.music_sheet_delete), { open = false; onDelete() }, 3, count, icon = XmIcons.Outlined.Delete)
            }
        }
    }
}

/** The head as on a plugin sheet: blurred cover behind, 114dp mosaic, title, and tabular song count. */
@Composable
private fun SheetHero(name: String, songs: List<MusicItem>) {
    val shape = RoundedCornerShape(14.dp)
    DetailHero(songs.firstNotNullOfOrNull { it.artwork }) {
        Row(
            Modifier
                .widthIn(max = XmLayout.ContentWidth)
                .fillMaxWidth()
                .padding(horizontal = XmLayout.PagePadding)
                .padding(top = 4.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SheetMosaic(songs, Modifier.size(MosaicSize).xmShadow(XmShadowLevel.Hero, shape), shape)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pluralStringResource(R.plurals.music_song_count, songs.size, songs.size),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Four different song covers in a square, as QQ 音乐 shows a sheet; with fewer, the first cover or the placeholder. */
@Composable
internal fun SheetMosaic(songs: List<MusicItem>, modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.large) {
    val covers = remember(songs) { songs.mapNotNull { it.artwork }.distinct().take(4) }
    if (covers.size < 4) {
        MusicCover(covers.firstOrNull(), modifier, shape)
        return
    }
    Column(modifier.clip(shape)) {
        covers.chunked(2).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth()) {
                row.forEach { Cover(it, Modifier.weight(1f).fillMaxHeight(), RectangleShape) }
            }
        }
    }
}
