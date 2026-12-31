package io.github.marckuku.listentime.shared.downloads

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.download.DownloadState
import io.github.marckuku.listentime.core.download.DownloadTask
import io.github.marckuku.listentime.core.download.song
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.book.BookFilterPill
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.download_error_file_missing
import io.github.marckuku.listentime.shared.generated.resources.download_error_login
import io.github.marckuku.listentime.shared.generated.resources.download_error_quota
import io.github.marckuku.listentime.shared.generated.resources.download_error_source
import io.github.marckuku.listentime.shared.generated.resources.download_error_space
import io.github.marckuku.listentime.shared.generated.resources.downloads_cancel
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_body
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_song_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_delete_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_empty_active
import io.github.marckuku.listentime.shared.generated.resources.downloads_empty_done
import io.github.marckuku.listentime.shared.generated.resources.downloads_pause
import io.github.marckuku.listentime.shared.generated.resources.downloads_pause_all
import io.github.marckuku.listentime.shared.generated.resources.downloads_paused
import io.github.marckuku.listentime.shared.generated.resources.downloads_progress_size
import io.github.marckuku.listentime.shared.generated.resources.downloads_resume
import io.github.marckuku.listentime.shared.generated.resources.downloads_resume_all
import io.github.marckuku.listentime.shared.generated.resources.downloads_retry
import io.github.marckuku.listentime.shared.generated.resources.downloads_running
import io.github.marckuku.listentime.shared.generated.resources.downloads_storage_used
import io.github.marckuku.listentime.shared.generated.resources.downloads_tab_active
import io.github.marckuku.listentime.shared.generated.resources.downloads_tab_count
import io.github.marckuku.listentime.shared.generated.resources.downloads_tab_done
import io.github.marckuku.listentime.shared.generated.resources.downloads_title
import io.github.marckuku.listentime.shared.generated.resources.downloads_waiting
import io.github.marckuku.listentime.shared.generated.resources.library_filter_all
import io.github.marckuku.listentime.shared.generated.resources.library_filter_listen
import io.github.marckuku.listentime.shared.generated.resources.library_filter_music
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class DownloadsTab { Done, Active }
private enum class DoneKindFilter { All, Episode, Song }

/**
 * Shared Downloads manager following `harness/rules/ui.md` §4.2 & §4.3:
 * - Completed & Active tabs with live counts and offline storage usage summary;
 * - Kind filter appears only when both audiobooks and music exist in Completed;
 * - Completed episodes play strictly from local files without metering Ximalaya listening time.
 */
@Composable
fun SharedDownloadsScreen(
    graph: AppGraph,
    onPlayOfflineEpisode: (Album, Track) -> Unit,
    onPlayOfflineSong: (MusicItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val tasks by graph.downloads.list.collectAsState()

    var activeTab by rememberSaveable { mutableStateOf(DownloadsTab.Done) }
    var kindFilter by rememberSaveable { mutableStateOf(DoneKindFilter.All) }
    var deleteCandidate by remember { mutableStateOf<DownloadTask?>(null) }

    val completed = remember(tasks) { tasks.filter { it.state == DownloadState.Completed } }
    val active = remember(tasks) { tasks.filter { it.state != DownloadState.Completed } }
    val totalUsedBytes = remember(completed) { completed.sumOf { it.totalBytes ?: it.bytes } }

    val hasEpisodes = remember(completed) { completed.any { it.kind == ContentKind.Episode } }
    val hasSongs = remember(completed) { completed.any { it.kind == ContentKind.Song } }
    val effectiveFilter = if (hasEpisodes && hasSongs) kindFilter else DoneKindFilter.All

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.downloads_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (totalUsedBytes > 0L) {
                    Text(
                        text = stringResource(Res.string.downloads_storage_used, formatHumanBytes(totalUsedBytes)),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (activeTab == DownloadsTab.Active && active.isNotEmpty()) {
                val anyRunning = active.any { it.state == DownloadState.Running || it.state == DownloadState.Queued }
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            if (anyRunning) {
                                graph.downloads.pauseAll()
                            } else {
                                active.forEach { task ->
                                    if (task.state == DownloadState.Paused || task.state == DownloadState.Failed) {
                                        graph.downloads.resume(task.trackId)
                                    }
                                }
                            }
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (anyRunning) Res.string.downloads_pause_all else Res.string.downloads_resume_all,
                        ),
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BookFilterPill(
                label = stringResource(
                    Res.string.downloads_tab_count,
                    stringResource(Res.string.downloads_tab_done),
                    completed.size,
                ),
                selected = activeTab == DownloadsTab.Done,
                onClick = { activeTab = DownloadsTab.Done },
            )
            BookFilterPill(
                label = stringResource(
                    Res.string.downloads_tab_count,
                    stringResource(Res.string.downloads_tab_active),
                    active.size,
                ),
                selected = activeTab == DownloadsTab.Active,
                onClick = { activeTab = DownloadsTab.Active },
            )
        }

        if (activeTab == DownloadsTab.Done && hasEpisodes && hasSongs) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BookFilterPill(
                    label = stringResource(Res.string.library_filter_all),
                    selected = effectiveFilter == DoneKindFilter.All,
                    onClick = { kindFilter = DoneKindFilter.All },
                )
                BookFilterPill(
                    label = stringResource(Res.string.library_filter_listen),
                    selected = effectiveFilter == DoneKindFilter.Episode,
                    onClick = { kindFilter = DoneKindFilter.Episode },
                )
                BookFilterPill(
                    label = stringResource(Res.string.library_filter_music),
                    selected = effectiveFilter == DoneKindFilter.Song,
                    onClick = { kindFilter = DoneKindFilter.Song },
                )
            }
        }

        if (activeTab == DownloadsTab.Done) {
            val visible = remember(completed, effectiveFilter) {
                completed.filter { task ->
                    when (effectiveFilter) {
                        DoneKindFilter.All -> true
                        DoneKindFilter.Episode -> task.kind == ContentKind.Episode
                        DoneKindFilter.Song -> task.kind == ContentKind.Song
                    }
                }
            }
            if (visible.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(Res.string.downloads_empty_done),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visible, key = { it.trackId }) { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (task.kind == ContentKind.Song) {
                                        task.song()?.let(onPlayOfflineSong)
                                    } else {
                                        val album = Album(
                                            id = task.albumId,
                                            title = task.albumTitle,
                                            artist = "",
                                            coverUrl = task.coverUrl,
                                        )
                                        val track = Track(
                                            id = task.trackId,
                                            title = task.title,
                                            artist = "",
                                            albumTitle = task.albumTitle,
                                            albumId = task.albumId,
                                            durationSeconds = task.durationSeconds,
                                            coverUrl = task.coverUrl,
                                        )
                                        onPlayOfflineEpisode(album, track)
                                    }
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SharedArtworkImage(
                                url = task.coverUrl,
                                shape = RoundedCornerShape(10.dp),
                                fallbackIcon = if (task.kind == ContentKind.Song) {
                                    SharedIcons.Outlined.MusicNote
                                } else {
                                    SharedIcons.Outlined.Headphones
                                },
                                modifier = Modifier.size(46.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sizeStr = formatHumanBytes(task.totalBytes ?: task.bytes)
                                val sub = buildString {
                                    if (task.albumTitle.isNotBlank()) append(task.albumTitle)
                                    if (sizeStr.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(sizeStr)
                                    }
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { deleteCandidate = task }) {
                                Icon(
                                    imageVector = SharedIcons.Outlined.Delete,
                                    contentDescription = stringResource(Res.string.downloads_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 58.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                        )
                    }
                }
            }
        } else {
            if (active.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(Res.string.downloads_empty_active),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(active, key = { it.trackId }) { task ->
                        val ratio = task.totalBytes?.takeIf { it > 0L }?.let { total ->
                            (task.bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        }
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SharedArtworkImage(
                                    url = task.coverUrl,
                                    shape = RoundedCornerShape(10.dp),
                                    fallbackIcon = SharedIcons.Outlined.Download,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val statusLabel = when (task.state) {
                                        DownloadState.Queued -> stringResource(Res.string.downloads_waiting)
                                        DownloadState.Running -> {
                                            val total = task.totalBytes
                                            if (total != null && total > 0L) {
                                                stringResource(
                                                    Res.string.downloads_progress_size,
                                                    formatHumanBytes(task.bytes),
                                                    formatHumanBytes(total),
                                                )
                                            } else {
                                                stringResource(Res.string.downloads_running)
                                            }
                                        }
                                        DownloadState.Paused -> stringResource(Res.string.downloads_paused)
                                        DownloadState.Failed -> downloadErrorText(task.error)
                                        DownloadState.Completed -> ""
                                    }
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (task.state == DownloadState.Failed) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                when (task.state) {
                                    DownloadState.Running, DownloadState.Queued -> {
                                        IconButton(onClick = { scope.launch { graph.downloads.pause(task.trackId) } }) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.PauseCircle,
                                                contentDescription = stringResource(Res.string.downloads_pause),
                                            )
                                        }
                                    }
                                    DownloadState.Paused -> {
                                        IconButton(onClick = { scope.launch { graph.downloads.resume(task.trackId) } }) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.PlayCircle,
                                                contentDescription = stringResource(Res.string.downloads_resume),
                                            )
                                        }
                                    }
                                    DownloadState.Failed -> {
                                        TextButton(onClick = { scope.launch { graph.downloads.resume(task.trackId) } }) {
                                            Text(stringResource(Res.string.downloads_retry))
                                        }
                                    }
                                    DownloadState.Completed -> Unit
                                }
                                IconButton(onClick = { scope.launch { graph.downloads.cancel(task.trackId) } }) {
                                    Icon(
                                        imageVector = SharedIcons.Outlined.Close,
                                        contentDescription = stringResource(Res.string.downloads_cancel),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (ratio != null && task.state == DownloadState.Running) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().padding(start = 56.dp).height(3.dp),
                                    drawStopIndicator = {},
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 56.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                        )
                    }
                }
            }
        }
    }

    deleteCandidate?.let { task ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = {
                Text(
                    if (task.kind == ContentKind.Song) {
                        stringResource(Res.string.downloads_delete_song_title, task.title)
                    } else {
                        stringResource(Res.string.downloads_delete_title)
                    },
                )
            },
            text = {
                Text(stringResource(Res.string.downloads_delete_body, formatHumanBytes(task.totalBytes ?: task.bytes)))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { graph.downloads.delete(task.trackId) }
                        deleteCandidate = null
                    },
                ) {
                    Text(
                        text = stringResource(Res.string.downloads_delete),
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
private fun downloadErrorText(code: String?): String = when (code) {
    "quota" -> stringResource(Res.string.download_error_quota)
    "login" -> stringResource(Res.string.download_error_login)
    "space" -> stringResource(Res.string.download_error_space)
    "file_missing" -> stringResource(Res.string.download_error_file_missing)
    "source" -> stringResource(Res.string.download_error_source)
    else -> code?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.downloads_retry)
}

/** Formats byte counts into compact human-readable strings (`KB`, `MB`, `GB`). */
fun formatHumanBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> "${((bytes / gb) * 10).toInt() / 10.0} GB"
        bytes >= mb -> "${((bytes / mb) * 10).toInt() / 10.0} MB"
        bytes >= kb -> "${((bytes / kb) * 10).toInt() / 10.0} KB"
        else -> "$bytes B"
    }
}
