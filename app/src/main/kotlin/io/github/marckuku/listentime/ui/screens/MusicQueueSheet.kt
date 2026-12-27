@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.screens

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.media.MusicPlayback
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.ui.components.AddToSheetSheet
import io.github.marckuku.listentime.ui.components.MediaHairlineDivider
import io.github.marckuku.listentime.ui.components.MusicCover
import io.github.marckuku.listentime.ui.components.SettingsPillButton
import io.github.marckuku.listentime.ui.components.XmMenu
import io.github.marckuku.listentime.ui.components.XmMenuItem
import io.github.marckuku.listentime.ui.components.XmSwap
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.quietClickable
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.components.sheetRaisedSurfaceColor
import io.github.marckuku.listentime.ui.components.tabular
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.launch

/**
 * The music queue: play mode and tabular count at the top with 回到当前 and 清空; each row shows its index or
 * equalizer, 38dp square artwork, title and artist, remove button and drag handle.
 */
@Composable
internal fun MusicQueueSheet(music: MusicPlayback, onClear: () -> Unit, onDismiss: () -> Unit) {
    val queue by music.queue.collectAsStateWithLifecycle()
    val animated = rememberAnimationsEnabled()
    val list = rememberLazyListState(
        initialFirstVisibleItemIndex = (queue.items.indexOfFirst { it.key == queue.currentKey } - 1).coerceAtLeast(0),
    )
    var confirmClear by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var order by remember { mutableStateOf<List<MusicItem>?>(null) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragFrom by remember { mutableStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }
    val items = order ?: queue.items
    val currentIndex = items.indexOfFirst { it.key == queue.currentKey }
    fun locate() {
        val index = queue.items.indexOfFirst { it.key == queue.currentKey }
        if (index < 0) return
        val target = (index - 1).coerceAtLeast(0)
        scope.launch { if (animated) list.animateScrollToItem(target) else list.scrollToItem(target) }
    }
    fun dragBy(delta: Float) {
        val key = draggedKey ?: return
        val current = order ?: return
        offset += delta
        val info = list.layoutInfo.visibleItemsInfo
        val self = info.firstOrNull { it.key == key } ?: return
        val index = current.indexOfFirst { it.key == key }
        val centre = self.offset + self.size / 2 + offset
        val target = info.firstOrNull { other ->
            other.key != key && centre.toInt() in other.offset..(other.offset + other.size) &&
                (if (offset > 0) other.index > self.index else other.index < self.index)
        } ?: return
        val to = target.index
        if (index < 0 || to !in current.indices) return
        order = current.toMutableList().apply { add(to, removeAt(index)) }
        offset -= (target.offset - self.offset)
    }
    fun dragEnd() {
        val key = draggedKey
        val final = order
        if (key != null && final != null) {
            val to = final.indexOfFirst { it.key == key }
            if (dragFrom >= 0 && to >= 0 && to != dragFrom) music.move(dragFrom, to)
        }
        draggedKey = null
        dragFrom = -1
        offset = 0f
        order = null
    }
    QueuePanel(onDismiss, list, header = {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.large)
                    .quietClickable(role = Role.Button, onClick = music::toggleMode)
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                XmSwap(queue.mode) { mode -> Icon(mode.icon, contentDescription = null, modifier = Modifier.size(20.dp)) }
                Text(
                    stringResource(queue.mode.label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pluralStringResource(R.plurals.music_song_count, queue.items.size, queue.items.size),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(onClick = ::locate, enabled = currentIndex >= 0) {
                Icon(XmIcons.Outlined.MyLocation, stringResource(R.string.player_queue_locate), modifier = Modifier.size(20.dp))
            }
            SettingsPillButton(
                label = stringResource(R.string.music_queue_clear),
                neutral = true,
                enabled = queue.items.isNotEmpty(),
                onClick = { confirmClear = true },
            )
        }
    }) {
        itemsIndexed(items, key = { _, song -> song.key }) { index, song ->
            val dragging = song.key == draggedKey
            val rowModifier = if (dragging) {
                Modifier.zIndex(1f).graphicsLayer { translationY = offset }
            } else if (animated) {
                Modifier.animateItem()
            } else {
                Modifier
            }
            QueueRow(
                number = index + 1,
                song = song,
                current = index == currentIndex,
                dragging = dragging,
                showDivider = index < items.lastIndex,
                onClick = { music.playAt(song.key) },
                onRemove = { music.remove(song.key) },
                handle = Modifier.pointerInput(song.key) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            order = queue.items
                            draggedKey = song.key
                            dragFrom = queue.items.indexOfFirst { it.key == song.key }
                            offset = 0f
                        },
                        onDragEnd = ::dragEnd,
                        onDragCancel = ::dragEnd,
                    ) { change, delta ->
                        change.consume()
                        dragBy(delta)
                    }
                },
                modifier = rowModifier,
            )
        }
    }
    if (confirmClear) XmAlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text(stringResource(R.string.music_queue_clear_title)) },
        confirmButton = {
            TextButton(onClick = { confirmClear = false; onClear() }) {
                Text(stringResource(R.string.music_queue_clear), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun QueueRow(
    number: Int,
    song: MusicItem,
    current: Boolean,
    dragging: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    handle: Modifier,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val panelSurface = sheetRaisedSurfaceColor()
    val rowBg = animateUiColor(
        if (dragging) scheme.surfaceContainerHighest else panelSurface.copy(alpha = 0f),
        "musicQueueRowBg",
    )
    val titleColor = animateUiColor(if (current) scheme.primary else scheme.onSurface, "musicQueueTitle")
    val artistColor = animateUiColor(if (current) scheme.primary else scheme.onSurfaceVariant, "musicQueueArtist")
    var menu by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            Surface(
                Modifier.fillMaxWidth(),
                color = rowBg,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .quietClickable(onClick = onClick, onLongClick = { menu = true })
                        .heightIn(min = 56.dp)
                        .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QueueNumber(number.toString(), current)
                    Spacer(Modifier.width(6.dp))
                    MusicCover(song.artwork, Modifier.size(38.dp), RoundedCornerShape(8.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            song.title,
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 19.sp),
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (song.artist.isNotBlank()) {
                            Text(
                                song.artist,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                color = artistColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .quietClickable(role = Role.Button, onClickLabel = stringResource(R.string.music_queue_remove), onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(XmIcons.Outlined.Close, stringResource(R.string.music_queue_remove), modifier = Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                    }
                    Box(handle.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(XmIcons.Outlined.DragHandle, stringResource(R.string.music_queue_reorder), modifier = Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                    }
                }
            }
            XmMenu(menu, { menu = false }) {
                XmMenuItem(
                    stringResource(R.string.music_add_to_sheet),
                    { menu = false; adding = true },
                    0,
                    1,
                    icon = XmIcons.Outlined.PlaylistAdd,
                )
            }
        }
        if (showDivider) {
            MediaHairlineDivider(startIndent = 96.dp, endIndent = 14.dp)
        }
    }
    if (adding) AddToSheetSheet(listOf(song), onDismiss = { adding = false })
}
