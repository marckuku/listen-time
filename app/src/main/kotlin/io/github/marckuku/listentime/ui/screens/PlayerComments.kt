@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.marckuku.listentime.ui.screens

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.protocol.TrackComment
import io.github.marckuku.listentime.core.protocol.TrackCommentPage
import io.github.marckuku.listentime.library.CommentActions
import io.github.marckuku.listentime.ui.components.Avatar
import io.github.marckuku.listentime.ui.components.BrowsePillChip
import io.github.marckuku.listentime.ui.components.CommentHotBadge
import io.github.marckuku.listentime.ui.components.CommentOpBadge
import io.github.marckuku.listentime.ui.components.CommentThreadDividerHeader
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.InlineError
import io.github.marckuku.listentime.ui.components.ListSkeleton
import io.github.marckuku.listentime.ui.components.LoadMoreEffect
import io.github.marckuku.listentime.ui.components.MediaHairlineDivider
import io.github.marckuku.listentime.ui.components.PagingFooter
import io.github.marckuku.listentime.ui.components.ReplyPreviewLine
import io.github.marckuku.listentime.ui.components.ThreadedReplyPreviewBox
import io.github.marckuku.listentime.ui.components.XmlyCommentText
import io.github.marckuku.listentime.ui.components.formatCount
import io.github.marckuku.listentime.ui.components.formatDate
import io.github.marckuku.listentime.ui.components.pressable
import io.github.marckuku.listentime.ui.components.quietClickable
import io.github.marckuku.listentime.ui.components.rememberInlineReplyPrefix
import io.github.marckuku.listentime.ui.components.rememberShowMessage
import io.github.marckuku.listentime.ui.components.softPanelEdges
import io.github.marckuku.listentime.ui.components.softScrollEdges
import io.github.marckuku.listentime.ui.components.tabular
import io.github.marckuku.listentime.ui.icons.XmIcons
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class CommentFeedState(
    val items: List<TrackComment> = emptyList(),
    val page: Int = 0,
    val total: Int? = null,
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val hasMore: Boolean = false,
    val failure: String? = null,
)

private class TrackCommentFeed(
    private val scope: CoroutineScope,
    private val pinnedItems: () -> List<TrackComment> = { emptyList() },
    private val fetchPage: suspend (page: Int) -> TrackCommentPage,
) {
    private val mutable = MutableStateFlow(CommentFeedState())
    val flow: StateFlow<CommentFeedState> = mutable.asStateFlow()
    private var job: Job? = null
    private val likesDuringLoad = HashMap<String, Boolean>()
    private val removedIds = HashSet<String>()

    fun ensureLoaded() {
        if (!mutable.value.loaded && job?.isActive != true) refresh()
    }

    fun refresh() {
        job?.cancel()
        job = scope.launch { load(nextPage = 1, reset = true) }
    }

    fun loadMore() {
        val current = mutable.value
        if (!current.hasMore || current.loading || job?.isActive == true) return
        job = scope.launch { load(nextPage = current.page + 1, reset = false) }
    }

    fun retry() {
        val current = mutable.value
        if (current.loading) return
        if (!current.loaded || current.items.isEmpty()) refresh() else loadMore()
    }

    fun setLiked(commentId: String, liked: Boolean) {
        if (mutable.value.loading) likesDuringLoad[commentId] = liked
        mutable.update { state ->
            state.copy(items = state.items.map { item -> if (item.id == commentId) item.withLike(liked) else item })
        }
    }

    fun setPreviewLiked(parentId: String, replyId: String, liked: Boolean) {
        mutable.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id != parentId) item
                    else item.copy(previewReplies = item.previewReplies.map { r -> if (r.id == replyId) r.withLike(liked) else r })
                },
            )
        }
    }

    fun remove(commentId: String) {
        removedIds.add(commentId)
        mutable.update { state ->
            val removed = state.items.any { it.id == commentId }
            state.copy(
                items = state.items.filterNot { it.id == commentId },
                total = if (removed) state.total?.let { (it - 1).coerceAtLeast(0) } else state.total,
            )
        }
    }

    fun removePreview(parentId: String, replyId: String) {
        mutable.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id != parentId) item
                    else item.copy(
                        replyCount = (item.replyCount - 1).coerceAtLeast(0),
                        previewReplies = item.previewReplies.filterNot { it.id == replyId },
                    )
                },
            )
        }
    }

    fun updateReplyCount(commentId: String, replyCount: Int) {
        mutable.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.id == commentId) item.copy(replyCount = replyCount.coerceAtLeast(0)) else item
                },
            )
        }
    }

    private suspend fun load(nextPage: Int, reset: Boolean) {
        likesDuringLoad.clear()
        mutable.update { it.copy(loading = true, failure = null) }
        try {
            val result = fetchPage(nextPage)
            mutable.update { current ->
                val known = if (reset) HashSet() else current.items.mapTo(HashSet()) { it.id }
                val pinned = if (reset) {
                    pinnedItems()
                        .filterNot { it.id in removedIds }
                        .filter { known.add(it.id) }
                        .map { row -> likesDuringLoad[row.id]?.let(row::withLike) ?: row }
                } else {
                    emptyList()
                }
                val pinnedIds = pinnedItems().mapTo(HashSet()) { it.id }
                val added = result.items
                    .filterNot { it.id in removedIds }
                    .filter { known.add(it.id) }
                    .map { row -> likesDuringLoad[row.id]?.let(row::withLike) ?: row }
                if (!reset && result.hasMore && added.isEmpty() && result.items.none { it.id in pinnedIds }) {
                    throw XmlyException("repeated_comments")
                }
                current.copy(
                    items = if (reset) pinned + added else current.items + added,
                    page = nextPage,
                    total = result.total,
                    loaded = true,
                    loading = false,
                    hasMore = result.hasMore,
                    failure = null,
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: XmlyException) {
            mutable.update { it.copy(loading = false, failure = failure.code) }
        } catch (_: Exception) {
            mutable.update { it.copy(loading = false, failure = "unknown") }
        } finally {
            likesDuringLoad.clear()
        }
    }
}

private fun TrackComment.withLike(value: Boolean): TrackComment {
    val delta = when {
        value == liked -> 0L
        value -> 1L
        else -> -1L
    }
    return copy(liked = value, likes = (likes + delta).coerceAtLeast(0L))
}

private data class DeleteTarget(
    val comment: TrackComment,
    val onDeleted: () -> Unit,
)

/**
 * 评论 in the player: Hot (default) / Newest sort, Bilibili-style threaded sub-reply preview box & detail sheet,
 * and a plain-text composer. Reading works without an account; writes require a signed-in primary account.
 */
@Composable
internal fun PlayerComments(track: Track, actions: CommentActions?, modifier: Modifier = Modifier) {
    if (actions == null) return
    val showMessage = rememberShowMessage()
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.comment_failed)
    val signIn = stringResource(R.string.comment_sign_in)
    var hotOrder by rememberSaveable(track.id) { mutableStateOf(true) }
    val feed = remember(track.id, actions, hotOrder) {
        TrackCommentFeed(scope) { page -> actions.load(track.id, page, hot = hotOrder) }
    }
    val state by feed.flow.collectAsStateWithLifecycle()
    val lazy = rememberLazyListState()
    var ownUid by remember(actions) { mutableStateOf<String?>(null) }
    var draft by rememberSaveable(track.id) { mutableStateOf("") }
    var busy by remember(track.id) { mutableStateOf(false) }
    var posting by remember(track.id) { mutableStateOf(false) }
    var pendingDelete by remember(track.id) { mutableStateOf<DeleteTarget?>(null) }
    var activeReplyParentId by remember(track.id) { mutableStateOf<String?>(null) }
    val activeReplyParent = remember(activeReplyParentId, state.items) {
        activeReplyParentId?.let { id -> state.items.firstOrNull { it.id == id } }
    }
    LaunchedEffect(feed) {
        feed.ensureLoaded()
        if (lazy.firstVisibleItemIndex > 0) lazy.scrollToItem(0)
    }
    LaunchedEffect(actions) { ownUid = actions.uid() }
    LoadMoreEffect(
        { lazy.layoutInfo.visibleItemsInfo.lastOrNull()?.index },
        { state.items.size + 1 },
        state.page,
        state.loading,
        hotOrder,
        onLoadMore = { feed.loadMore() },
    )

    // Writes run one at a time. Lists update only after the server confirms the write.
    fun perform(action: suspend () -> Unit, post: Boolean = false, onDone: () -> Unit = {}) {
        if (busy) return
        busy = true
        posting = post
        scope.launch {
            try {
                if (!actions.signedIn()) {
                    showMessage(signIn)
                } else {
                    action()
                    onDone()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showMessage(failed)
            } finally {
                busy = false
                posting = false
            }
        }
    }

    fun toggleLike(comment: TrackComment, onConfirmed: (Boolean) -> Unit) {
        val liked = !comment.liked
        perform({ actions.setLiked(track.id, comment, liked) }) { onConfirmed(liked) }
    }

    Column(modifier.imePadding()) {
        val count = state.total ?: track.commentCount ?: 0
        Row(
            Modifier.fillMaxWidth().padding(start = PlayerPagePadding, end = PlayerPagePadding - 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (count > 0) {
                Text(
                    pluralStringResource(R.plurals.comment_count, count, count),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            BrowsePillChip(
                label = stringResource(R.string.comment_sort_hot),
                selected = hotOrder,
                onClick = { if (!hotOrder) hotOrder = true },
                role = Role.RadioButton,
            )
            BrowsePillChip(
                label = stringResource(R.string.comment_sort_newest),
                selected = !hotOrder,
                onClick = { if (hotOrder) hotOrder = false },
                role = Role.RadioButton,
            )
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .quietClickable(enabled = !state.loading, role = Role.Button) { feed.refresh() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    XmIcons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.comment_refresh),
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (state.loading) 0.45f else 1f),
                )
            }
        }
        val failure = state.failure
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !state.loaded && failure == null -> ListSkeleton()
                state.items.isEmpty() && failure != null -> InlineError(failure, onRetry = { feed.refresh() }, modifier = Modifier.fillMaxSize())
                state.items.isEmpty() -> Column(
                    Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(XmIcons.Outlined.ChatBubbleOutline, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.size(12.dp))
                    Text(stringResource(R.string.comment_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyColumn(Modifier.fillMaxSize().softScrollEdges(lazy, overArtwork = true), state = lazy) {
                    itemsIndexed(state.items, key = { _, it -> it.id }) { index, comment ->
                        Column(Modifier.fillMaxWidth()) {
                            CommentRow(
                                comment = comment,
                                own = comment.uid.isNotEmpty() && comment.uid == ownUid,
                                locale = locale,
                                onLike = { toggleLike(comment) { liked -> feed.setLiked(comment.id, liked) } },
                                onDelete = {
                                    pendingDelete = DeleteTarget(comment) {
                                        if (activeReplyParentId == comment.id) activeReplyParentId = null
                                        feed.remove(comment.id)
                                    }
                                },
                                onReplies = if (comment.replyCount > 0 || comment.previewReplies.isNotEmpty()) {
                                    { activeReplyParentId = comment.id }
                                } else null,
                            )
                            if (index < state.items.lastIndex) {
                                MediaHairlineDivider(startIndent = CommentDividerIndent, endIndent = PlayerPagePadding)
                            }
                        }
                    }
                    item(key = "footer") {
                        PagingFooter(
                            loading = state.loading,
                            failed = failure != null,
                            hasMore = state.hasMore,
                            onRetry = {
                                if (failure == "repeated_comments") feed.refresh() else feed.retry()
                            },
                        )
                    }
                }
            }
        }
        CommentComposer(
            draft = draft,
            busy = busy,
            posting = posting,
            onDraft = { draft = it },
            onSend = {
                val content = draft
                perform({ actions.post(track.id, content) }, post = true) {
                    draft = ""
                    if (hotOrder) {
                        hotOrder = false
                    } else {
                        feed.refresh()
                        scope.launch { lazy.scrollToItem(0) }
                    }
                }
            },
        )
    }

    if (activeReplyParent != null) {
        TrackCommentRepliesSheet(
            trackId = track.id,
            parent = activeReplyParent,
            ownUid = ownUid,
            actions = actions,
            locale = locale,
            onDismiss = { activeReplyParentId = null },
            onLikeParent = { toggleLike(activeReplyParent) { liked -> feed.setLiked(activeReplyParent.id, liked) } },
            onLikeReply = { reply, onConfirmed ->
                toggleLike(reply) { liked ->
                    onConfirmed(liked)
                    feed.setPreviewLiked(activeReplyParent.id, reply.id, liked)
                }
            },
            onRequestDeleteReply = { reply, onDeleted ->
                pendingDelete = DeleteTarget(reply) {
                    onDeleted()
                    feed.removePreview(activeReplyParent.id, reply.id)
                }
            },
            onReplyTotalChanged = { total -> feed.updateReplyCount(activeReplyParent.id, total) },
        )
    }

    pendingDelete?.let { target ->
        XmAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.comment_delete_title)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    perform({ actions.delete(track.id, target.comment) }) { target.onDeleted() }
                }) { Text(stringResource(R.string.comment_delete_confirm)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun TrackCommentRepliesSheet(
    trackId: String,
    parent: TrackComment,
    ownUid: String?,
    actions: CommentActions,
    locale: Locale,
    onDismiss: () -> Unit,
    onLikeParent: () -> Unit,
    onLikeReply: (TrackComment, (Boolean) -> Unit) -> Unit,
    onRequestDeleteReply: (TrackComment, () -> Unit) -> Unit,
    onReplyTotalChanged: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val latestParent by rememberUpdatedState(parent)
    val repliesFeed = remember(trackId, parent.id, actions) {
        TrackCommentFeed(
            scope = scope,
            pinnedItems = { latestParent.previewReplies },
        ) { page -> actions.loadReplies(trackId, parent.id, page) }
    }
    val state by repliesFeed.flow.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    LaunchedEffect(repliesFeed) { repliesFeed.ensureLoaded() }
    LaunchedEffect(state.total) {
        state.total?.let(onReplyTotalChanged)
    }
    LoadMoreEffect(
        { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index },
        { list.layoutInfo.totalItemsCount },
        state.page,
        state.loading,
        onLoadMore = { repliesFeed.loadMore() },
    )
    val count = state.total ?: parent.replyCount.takeIf { it > 0 }
    FloatingSheet(
        onDismiss = onDismiss,
        contentPadding = PaddingValues(top = 16.dp, bottom = 18.dp),
        verticalSpacing = 8.dp,
    ) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.comment_detail_title),
            modifier = Modifier.padding(horizontal = 18.dp),
            action = {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .quietClickable(enabled = !state.loading, role = Role.Button) { repliesFeed.refresh() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        XmIcons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.comment_refresh),
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (state.loading) 0.45f else 1f),
                    )
                }
            },
            onDismiss = dismiss,
        )
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 560.dp).softPanelEdges(list),
            list,
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            item(key = "root-comment") {
                CommentRow(
                    comment = parent,
                    own = false,
                    locale = locale,
                    onLike = onLikeParent,
                    onDelete = {},
                    onReplies = null,
                    horizontalPadding = XmLayout.PagePadding,
                )
            }
            item(key = "replies-header") {
                CommentThreadDividerHeader(count)
            }
            when {
                !state.loaded && state.failure == null -> item(key = "replies-loading") {
                    Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    }
                }
                state.items.isEmpty() && state.failure != null -> item(key = "replies-error") {
                    InlineError(state.failure.orEmpty(), onRetry = { repliesFeed.refresh() })
                }
                state.items.isEmpty() -> item(key = "replies-empty") {
                    Text(
                        stringResource(R.string.comment_replies_empty),
                        Modifier.fillMaxWidth().padding(XmLayout.FormPadding),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                else -> {
                    val pinnedIds = parent.previewReplies.mapTo(HashSet()) { it.id }
                    itemsIndexed(state.items, key = { _, it -> it.id }) { index, reply ->
                        // Bilibili style: only show inline `回复 @user：` when replying to another reply, not directly to OP.
                        val replyTarget = if (reply.parentId.isNotEmpty() && reply.parentId != parent.id) {
                            reply.parentAuthor
                        } else {
                            ""
                        }
                        Column(Modifier.fillMaxWidth()) {
                            CommentRow(
                                comment = reply,
                                own = reply.uid.isNotEmpty() && reply.uid == ownUid,
                                locale = locale,
                                onLike = { onLikeReply(reply) { liked -> repliesFeed.setLiked(reply.id, liked) } },
                                onDelete = {
                                    onRequestDeleteReply(reply) {
                                        repliesFeed.remove(reply.id)
                                    }
                                },
                                onReplies = null,
                                inlineReplyTarget = replyTarget,
                                isOp = parent.uid.isNotEmpty() && reply.uid == parent.uid,
                                hotBadge = reply.id in pinnedIds && state.items.size > 1 && reply.likes > 0,
                                compact = true,
                                horizontalPadding = XmLayout.PagePadding,
                            )
                            if (index < state.items.lastIndex) {
                                MediaHairlineDivider(startIndent = XmLayout.PagePadding + 42.dp)
                            }
                        }
                    }
                    item(key = "replies-footer") {
                        PagingFooter(
                            loading = state.loading,
                            failed = state.failure != null,
                            hasMore = state.hasMore,
                            onRetry = {
                                if (state.failure == "repeated_comments") repliesFeed.refresh() else repliesFeed.retry()
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Avatar, author (+ optional OP/pinned tag), emoji-aware body (with optional Bilibili inline `回复 @user：`),
 * quiet date/region/actions row, and an aligned rounded sub-reply preview box when replies exist.
 * Long press copies the raw comment text.
 */
@Composable
private fun CommentRow(
    comment: TrackComment,
    own: Boolean,
    locale: Locale,
    onLike: () -> Unit,
    onDelete: () -> Unit,
    onReplies: (() -> Unit)?,
    inlineReplyTarget: String = "",
    isOp: Boolean = false,
    hotBadge: Boolean = false,
    compact: Boolean = false,
    horizontalPadding: Dp = PlayerPagePadding,
) {
    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val showMessage = rememberShowMessage()
    val copied = stringResource(R.string.comment_copied)
    val displayName = comment.author.ifBlank { stringResource(R.string.album_review_author_fallback) }
    val dateText = comment.createdAtMillis?.let { formatDate(it, locale) } ?: comment.createdAtText.ifBlank { null }
    val meta = listOfNotNull(dateText?.ifBlank { null }, comment.region.ifBlank { null }).joinToString(" · ")
    val inlinePrefix = rememberInlineReplyPrefix(inlineReplyTarget)
    val avatarSize = if (compact) 32.dp else 36.dp
    val avatarGap = if (compact) 10.dp else 12.dp
    Row(
        Modifier
            .fillMaxWidth()
            .quietClickable(
                onLongClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, comment.content)))
                        showMessage(copied)
                    }
                },
                onClick = {},
            )
            .padding(
                start = horizontalPadding,
                end = (horizontalPadding - 8.dp).coerceAtLeast(8.dp),
                top = if (compact) 10.dp else 12.dp,
                bottom = if (onReplies != null) 10.dp else 4.dp,
            ),
        horizontalArrangement = Arrangement.spacedBy(avatarGap),
    ) {
        Avatar(comment.avatarUrl, Modifier.size(avatarSize))
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    displayName,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isOp) CommentOpBadge()
                if (hotBadge) CommentHotBadge()
                if (!compact && comment.pinned) {
                    Text(
                        stringResource(R.string.album_review_pinned),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = scheme.primary,
                    )
                }
            }
            XmlyCommentText(
                text = comment.content,
                prefix = inlinePrefix,
                modifier = Modifier.padding(top = 5.dp, end = 8.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 22.sp),
                color = scheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (own) IconButton(onClick = onDelete) {
                    Icon(XmIcons.Outlined.Delete, stringResource(R.string.comment_delete), Modifier.size(SmallIcon), tint = scheme.onSurfaceVariant)
                }
                LikeButton(comment.liked, comment.likes, onLike)
            }
            if (onReplies != null && (comment.replyCount > 0 || comment.previewReplies.isNotEmpty())) {
                val previews = remember(comment.previewReplies, comment.id) {
                    comment.previewReplies.take(2).map { reply ->
                        ReplyPreviewLine(
                            author = reply.author,
                            content = reply.content,
                            replyToTarget = if (reply.parentId.isNotEmpty() && reply.parentId != comment.id) reply.parentAuthor else "",
                        )
                    }
                }
                ThreadedReplyPreviewBox(
                    previews = previews,
                    replyCount = comment.replyCount,
                    onClick = onReplies,
                    modifier = Modifier.padding(top = 2.dp, end = 8.dp),
                )
            }
        }
    }
}

/** The thumb and the count side by side, in the accent colour once liked. */
@Composable
private fun LikeButton(liked: Boolean, likes: Long, onClick: () -> Unit) {
    val tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.heightIn(min = 44.dp).clip(CircleShape)
            .pressable(role = Role.Button, onClickLabel = stringResource(R.string.comment_like), onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            if (liked) XmIcons.Filled.ThumbUp else XmIcons.Outlined.ThumbUpOutlined, stringResource(R.string.comment_like),
            Modifier.size(SmallIcon), tint = tint,
        )
        if (likes > 0) Text(formatCount(likes), style = MaterialTheme.typography.labelMedium.tabular(), color = tint)
    }
}

/** A filled pill with no outline, like the album search field, and the send button in the accent colour. */
@Composable
private fun CommentComposer(draft: String, busy: Boolean, posting: Boolean, onDraft: (String) -> Unit, onSend: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = PlayerPagePadding, end = PlayerPagePadding - 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BasicTextField(
            value = draft,
            onValueChange = onDraft,
            modifier = Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
                .background(scheme.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 11.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            maxLines = 4,
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) {
                        Text(stringResource(R.string.comment_hint), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                    }
                    inner()
                }
            },
        )
        if (posting) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        } else {
            IconButton(
                onClick = onSend, enabled = !busy && draft.isNotBlank(),
                colors = IconButtonDefaults.iconButtonColors(contentColor = scheme.primary),
            ) {
                Icon(XmIcons.Filled.Send, contentDescription = stringResource(R.string.action_send))
            }
        }
    }
}

/** The like and delete glyphs, smaller than a toolbar icon so the line stays quiet. */
private val SmallIcon = 18.dp
private val CommentDividerIndent = PlayerPagePadding + 48.dp
