package io.github.marckuku.listentime.ui.screens

import io.github.marckuku.listentime.ui.components.softScrollEdges
import androidx.annotation.StringRes
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.marckuku.listentime.library.ListSection
import io.github.marckuku.listentime.ui.components.BatchButton
import io.github.marckuku.listentime.ui.components.BatchConfirmation
import io.github.marckuku.listentime.ui.components.SelectionToolbar
import io.github.marckuku.listentime.ui.components.SelectionToolbarSpace
import io.github.marckuku.listentime.ui.components.ToolbarAction
import io.github.marckuku.listentime.ui.components.batchNames
import io.github.marckuku.listentime.ui.components.rememberBatchSelection
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.ui.components.MediaHairlineDivider
import io.github.marckuku.listentime.ui.components.quietClickable
import io.github.marckuku.listentime.ui.components.tabular
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.media.BookmarkEntry
import io.github.marckuku.listentime.core.media.ListenRecord
import io.github.marckuku.listentime.core.media.SongResume
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.library.LibraryViewModel
import io.github.marckuku.listentime.library.ListState
import io.github.marckuku.listentime.ui.components.LocalDockHeight
import io.github.marckuku.listentime.ui.components.rememberBottomBarClearance
import io.github.marckuku.listentime.ui.components.Avatar
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.Cover
import io.github.marckuku.listentime.ui.components.ErrorState
import io.github.marckuku.listentime.ui.components.ListSkeleton
import io.github.marckuku.listentime.ui.components.LoadMoreEffect
import io.github.marckuku.listentime.ui.components.MusicCover
import io.github.marckuku.listentime.ui.components.PagingFooter
import io.github.marckuku.listentime.ui.components.formatCount
import io.github.marckuku.listentime.ui.components.formatDate
import io.github.marckuku.listentime.ui.components.formatDuration
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** An episode counts as finished when it is within this many milliseconds of its end. */
private const val FinishedToleranceMs = 1_000L

/** The 听书 collections, each a page of its own opened from 听过. All but 书签 belong to the signed-in account. */
enum class LibrarySection(@StringRes val label: Int) {
    Cloud(R.string.listen_tab_cloud),
    Updates(R.string.listen_tab_updates),
    Subscriptions(R.string.listen_tab_subscriptions),
    Favorites(R.string.library_favorites),
    Bookmarks(R.string.listen_tab_bookmarks),
    Anchors(R.string.listen_tab_anchors),
}

/**
 * One 听书 collection. Account lists are read the first time the page is shown; 书签 are this device's. Tapping a cloud
 * history row or a bookmark plays it from its saved position; other rows open their album or anchor page.
 * Unsubscribing and unfavouriting happen in place.
 */
@Composable
fun LibrarySectionScreen(
    viewModel: LibraryViewModel,
    section: LibrarySection,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenAnchor: (String) -> Unit,
    onPlay: (String, String, Long) -> Unit,
) {
    val openAlbum: (String) -> Unit = { albumId -> if (albumId.isNotEmpty()) onOpenAlbum(albumId) }
    LaunchedEffect(section) {
        when (section) {
            LibrarySection.Cloud -> viewModel.cloudHistory.ensureLoaded()
            LibrarySection.Updates -> viewModel.updates.ensureLoaded()
            LibrarySection.Subscriptions -> viewModel.subscriptions.ensureLoaded()
            LibrarySection.Favorites -> viewModel.favorites.ensureLoaded()
            LibrarySection.Bookmarks -> viewModel.loadBookmarks()
            LibrarySection.Anchors -> viewModel.followings.ensureLoaded()
        }
    }
    if (section == LibrarySection.Subscriptions) {
        AccountCollection(
            section, viewModel.subscriptions, viewModel::activeIdentity, onBack, openAlbum,
            R.string.listen_empty_subscriptions, R.string.listen_unsubscribe, XmIcons.Filled.CollectionsBookmark,
            id = { it.album.id }, title = { it.album.title }, album = { it.album.id },
            cover = { it.album.coverUrl }, subtitle = { it.latestTitle }, unread = { it.unreadCount.toInt() },
            remove = viewModel::unsubscribe,
        )
        return
    }
    if (section == LibrarySection.Favorites) {
        AccountCollection(
            section, viewModel.favorites, viewModel::activeIdentity, onBack, openAlbum,
            R.string.listen_empty_favorites, R.string.listen_unfavorite, XmIcons.Filled.Favorite,
            id = { it.id }, title = { it.title }, album = { it.albumId },
            cover = { it.coverUrl }, subtitle = { it.albumTitle }, unread = { 0 },
            remove = viewModel::unfavorite,
        )
        return
    }
    BrowsePage(stringResource(section.label), onBack) {
        when (section) {
            LibrarySection.Cloud -> {
                val cloud by viewModel.cloudHistory.flow.collectAsStateWithLifecycle()
                ListingPage(
                    state = cloud,
                    signedOutText = R.string.listen_signed_out,
                    emptyText = R.string.listen_empty_cloud,
                    onRefresh = { viewModel.cloudHistory.refresh() },
                    onLoadMore = { viewModel.cloudHistory.loadMore() },
                    key = { "${it.albumId}/${it.trackId}" },
                ) { record ->
                    val locale = LocalConfiguration.current.locales[0]
                    ListingRow(
                        cover = record.coverUrl,
                        title = record.trackTitle.ifEmpty { record.albumTitle },
                        subtitle = record.albumTitle,
                        meta = joinMeta(
                            progressText(record.progress.positionMs, record.durationSeconds * 1_000L),
                            formatDate(record.progress.observedAtMs, locale),
                        ),
                        onOpen = { onPlay(record.albumId, record.trackId, resumeAt(record.progress.positionMs, record.durationSeconds * 1_000L)) },
                        roomy = true,
                    )
                }
            }
            LibrarySection.Updates -> {
                val updates by viewModel.updates.flow.collectAsStateWithLifecycle()
                ListingPage(
                    state = updates,
                    signedOutText = R.string.listen_signed_out,
                    emptyText = R.string.listen_empty_updates,
                    onRefresh = { viewModel.updates.refresh() },
                    onLoadMore = { viewModel.updates.loadMore() },
                    key = { "${it.track.id}/${it.publishedAtMillis}" },
                ) { update ->
                    val locale = LocalConfiguration.current.locales[0]
                    ListingRow(
                        cover = update.track.coverUrl,
                        title = update.track.title,
                        subtitle = update.track.albumTitle,
                        meta = formatDate(update.publishedAtMillis, locale),
                        onOpen = { openAlbum(update.track.albumId) },
                        roomy = true,
                    )
                }
            }
            LibrarySection.Subscriptions, LibrarySection.Favorites -> Unit
            LibrarySection.Bookmarks -> {
                val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
                BookmarkPage(bookmarks, onPlay = { entry -> onPlay(entry.albumId, entry.trackId, entry.positionMs) })
            }
            LibrarySection.Anchors -> {
                val anchors by viewModel.followings.flow.collectAsStateWithLifecycle()
                ListingPage(
                    state = anchors,
                    signedOutText = R.string.listen_signed_out,
                    emptyText = R.string.listen_empty_anchors,
                    onRefresh = { viewModel.followings.refresh() },
                    onLoadMore = { viewModel.followings.loadMore() },
                    key = { it.uid },
                ) { anchor ->
                    val fans = anchor.fans
                    ListingRow(
                        cover = anchor.avatarUrl,
                        title = anchor.nickname,
                        subtitle = "",
                        meta = if (fans != null) pluralStringResource(R.plurals.anchor_follower_count, fans, formatCount(fans.toLong())) else "",
                        onOpen = { onOpenAnchor(anchor.uid) },
                        circle = true,
                        roomy = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> AccountCollection(
    section: LibrarySection,
    listing: ListSection<T>,
    identity: () -> String?,
    onBack: () -> Unit,
    openAlbum: (String) -> Unit,
    @StringRes emptyText: Int,
    @StringRes action: Int,
    icon: ImageVector,
    id: (T) -> String,
    title: (T) -> String,
    album: (T) -> String,
    cover: (T) -> String?,
    subtitle: (T) -> String,
    unread: (T) -> Int,
    remove: suspend (T) -> Unit,
) {
    val state by listing.flow.collectAsStateWithLifecycle()
    val account = identity()
    val ids = state.items.mapTo(linkedSetOf(), id)
    val batch = rememberBatchSelection(ids, account)
    val chosen = state.items.filter { id(it) in batch.keys }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val failed = stringResource(R.string.library_action_failed)
    var pending by remember(account) { mutableStateOf<List<T>?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun applyChanges(targets: List<T>) {
        if (busy || account == null) return
        busy = true
        scope.launch {
            try {
                for (target in targets) {
                    if (identity() != account) return@launch
                    remove(target)
                }
                batch.close()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Stop at the first refusal. Only confirmed removals have left the list.
                scope.launch { snackbar.showSnackbar(failed) }
            } finally {
                busy = false
            }
        }
    }
    BrowsePage(
        title = if (batch.active) stringResource(R.string.history_selected, chosen.size) else stringResource(section.label),
        onBack = { if (batch.active) batch.close() else onBack() },
        selecting = batch.active,
        actions = { if (!busy) BatchButton(batch, ids) },
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = LocalDockHeight.current)) },
    ) {
        Box(Modifier.fillMaxSize()) {
            ListingPage(
                state, R.string.listen_signed_out, emptyText,
                onRefresh = { if (!busy) listing.refresh() },
                onLoadMore = { if (!busy) listing.loadMore() },
                key = id, selecting = batch.active,
            ) { item ->
                val count = unread(item)
                val toggle = { if (!busy) batch.toggle(id(item)) }
                ListingRow(
                    cover = cover(item), title = title(item), subtitle = subtitle(item),
                    meta = if (count > 0) pluralStringResource(R.plurals.listen_unplayed, count, count) else "",
                    onOpen = { if (batch.active) toggle() else openAlbum(album(item)) },
                    onLongClick = toggle, large = true, roomy = true,
                    trailing = {
                        if (batch.active) Checkbox(id(item) in batch.keys, onCheckedChange = null)
                        else IconButton(onClick = { applyChanges(listOf(item)) }, enabled = !busy && !state.loading) {
                            Icon(icon, stringResource(action), tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                )
            }
            SelectionToolbar(batch.active) {
                ToolbarAction(action, icon, !busy && !state.loading && chosen.isNotEmpty(), inlineLabel = true) { pending = chosen }
            }
        }
    }
    pending?.let { targets ->
        BatchConfirmation(
            stringResource(R.string.batch_account_action, stringResource(action), targets.size),
            stringResource(R.string.batch_account_body, batchNames(targets.map(title))),
            stringResource(action), onDismiss = { pending = null },
        ) {
            pending = null
            applyChanges(targets)
        }
    }
}

@Composable
private fun BookmarkPage(bookmarks: List<BookmarkEntry>?, onPlay: (BookmarkEntry) -> Unit) {
    val list = rememberLazyListState()
    val locale = LocalConfiguration.current.locales[0]
    when {
        bookmarks == null -> ListSkeleton(Modifier.fillMaxSize())
        bookmarks.isEmpty() -> Note(stringResource(R.string.listen_empty_bookmarks))
        else -> LazyColumn(Modifier.fillMaxSize().softScrollEdges(list), state = list, contentPadding = PaddingValues(bottom = rememberBottomBarClearance())) {
            items(bookmarks, key = { "${it.trackId}/${it.createdAtMs}" }) { entry ->
                ListingRow(
                    cover = entry.source.coverUrl,
                    title = entry.source.trackTitle.ifEmpty { stringResource(R.string.listen_untitled) },
                    subtitle = entry.source.albumTitle,
                    meta = joinMeta(
                        stringResource(R.string.listen_bookmark_at, formatDuration(entry.positionMs / 1_000.0)),
                        entry.note.ifEmpty { stringResource(R.string.bookmark_no_note) },
                        formatDate(entry.createdAtMs, locale),
                    ),
                    onOpen = { onPlay(entry) },
                    roomy = true,
                )
            }
        }
    }
}

/**
 * One list read page by page: the account's sign-in prompt, a spinner, a failure with a retry, an empty note, or the rows
 * with a footer that loads the next page as the end comes into view. Pulling the rows down reads the first page again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ListingPage(
    state: ListState<T>,
    @StringRes signedOutText: Int,
    @StringRes emptyText: Int,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    key: (T) -> Any,
    selecting: Boolean = false,
    row: @Composable (T) -> Unit,
) {
    val lazy = rememberLazyListState()
    LoadMoreEffect(
        { lazy.layoutInfo.visibleItemsInfo.lastOrNull()?.index },
        { state.items.size + 1 },
        state.next,
        state.items.size,
        onLoadMore = onLoadMore,
    )
    val failure = state.failure
    // A pull reads the first page again; the rows already shown stay under it until the new page arrives.
    PullToRefreshBox(if (state.loaded) state.loading else false, onRefresh, Modifier.fillMaxSize()) {
        when {
            !state.signedIn -> Note(stringResource(signedOutText))
            !state.loaded && failure == null -> ListSkeleton()
            state.items.isEmpty() && failure != null -> ErrorState(failure, onRefresh)
            state.items.isEmpty() -> Note(stringResource(emptyText))
            else -> LazyColumn(Modifier.fillMaxSize().softScrollEdges(lazy), state = lazy, contentPadding = PaddingValues(bottom = if (selecting) LocalDockHeight.current + SelectionToolbarSpace else rememberBottomBarClearance())) {
                items(state.items, key = key) { row(it) }
                item(key = "footer") { PagingFooter(state.loading, failure != null, state.next != null, onLoadMore) }
            }
        }
    }
}

/**
 * One row of a 听过 list: the cover, a title on one line, the quiet lines of [subtitle] and [meta], an optional trailing
 * action, and a tap that opens it. Episodes and songs have a 48dp cover; [large] gives albums and sheets 56dp.
 * [roomy] gives a 听书 row more air: a 56dp cover and [subtitle] and [meta] on lines of their own.
 * [music] gives the cover the music placeholder; [onLongClick] starts selection where a list has it.
 */
@Composable
internal fun ListingRow(
    cover: String?,
    title: String,
    subtitle: String,
    meta: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    circle: Boolean = false,
    music: Boolean = false,
    large: Boolean = false,
    roomy: Boolean = false,
    highlighted: Boolean = false,
    novel: Boolean = false,
    kind: ContentKind? = null,
    onLongClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val size = when {
        roomy -> 56.dp
        large -> 50.dp
        else -> 46.dp
    }
    val shape = RoundedCornerShape(10.dp)
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().quietClickable(onClick = onOpen, onLongClick = onLongClick)
                .heightIn(min = 62.dp).padding(horizontal = XmLayout.PagePadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
        ) {
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                when {
                    novel -> BookCover(title, cover, Modifier.size(size * .75f, size), cornerRadius = 5.dp, elevation = 0.dp)
                    circle -> Avatar(cover, Modifier.matchParentSize())
                    music -> MusicCover(cover, Modifier.matchParentSize(), shape)
                    else -> Cover(cover, Modifier.matchParentSize(), shape)
                }
                if (kind != null) KindBadge(kind, Modifier.align(Alignment.BottomStart).padding(3.dp), size = 16.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp),
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                if (roomy) {
                    if (subtitle.isNotEmpty()) QuietLine(subtitle)
                    if (meta.isNotEmpty()) QuietLine(meta)
                } else {
                    val line = joinMeta(subtitle, meta)
                    if (line.isNotEmpty()) QuietLine(line)
                }
            }
            trailing()
        }
        MediaHairlineDivider(startIndent = XmLayout.PagePadding + size + XmLayout.ItemGap)
    }
}

@Composable
private fun QuietLine(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp).tabular(),
        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) {
    // Inside a scrolling list the height is open, so the note takes only the room it needs.
    Box(modifier.fillMaxSize().padding(XmLayout.PagePadding), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Plays a local history row from where it stopped: an episode from its saved position, and a song with the recent
 * music records directly as its playback queue. A finished item starts over.
 */
internal fun LibraryViewModel.resume(
    record: ListenRecord,
    onPlay: (String, String, Long) -> Unit,
    onPlaySong: (SongResume) -> Unit,
    recentSongsOrder: List<io.github.marckuku.listentime.core.model.MusicItem>? = null,
) {
    if (record.kind == ContentKind.Narration) {
        resumeNarration(record)
    } else if (record.kind == ContentKind.Song) {
        resumeSong(record, recentSongsOrder) { onPlaySong(it.copy(positionMs = resumeAt(it.positionMs, record.durationMs))) }
    } else {
        onPlay(record.albumId, record.trackId, resumeAt(record.positionMs, record.durationMs))
    }
}

/** Where playback starts from a saved position: a finished episode starts over. */
internal fun resumeAt(positionMs: Long, durationMs: Long): Long {
    val finished = durationMs > 0 && positionMs >= durationMs - FinishedToleranceMs
    return if (finished) 0L else positionMs
}

@Composable
internal fun progressText(positionMs: Long, durationMs: Long): String {
    val finished = durationMs > 0 && positionMs >= durationMs - FinishedToleranceMs
    return when {
        finished -> stringResource(R.string.history_finished)
        durationMs > 0 -> stringResource(
            R.string.history_progress,
            formatDuration(positionMs / 1_000.0),
            formatDuration(durationMs / 1_000.0),
        )
        else -> formatDuration(positionMs / 1_000.0)
    }
}

internal fun joinMeta(vararg parts: String): String = parts.filter { it.isNotEmpty() }.joinToString(" · ")
