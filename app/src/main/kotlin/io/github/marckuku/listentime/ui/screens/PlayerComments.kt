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
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.InlineError
import io.github.marckuku.listentime.ui.components.ListSkeleton
import io.github.marckuku.listentime.ui.components.LoadMoreEffect
import io.github.marckuku.listentime.ui.components.MediaHairlineDivider
import io.github.marckuku.listentime.ui.components.PagingFooter
import io.github.marckuku.listentime.ui.components.XmlyCommentText
import io.github.marckuku.listentime.ui.components.formatCount
import io.github.marckuku.listentime.ui.components.formatDate
import io.github.marckuku.listentime.ui.components.pressable
import io.github.marckuku.listentime.ui.components.quietClickable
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
    private val fetchPage: suspend (page: Int) -> TrackCommentPage,
) {
    private val mutable = MutableStateFlow(CommentFeedState())
    val flow: StateFlow<CommentFeedState> = mutable.asStateFlow()
    private var job: Job? = null
    private val likesDuringLoad = HashMap<String, Boolean>()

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

    fun remove(commentId: String) {
        mutable.update { state ->
            val removed = state.items.any { it.id == commentId }
            state.copy(
                items = state.items.filterNot { it.id == commentId },
                total = if (removed) state.total?.let { (it - 1).coerceAtLeast(0) } else state.total,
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
                val added = result.items.filter { known.add(it.id) }.map { row ->
                    val pendingLike = likesDuringLoad[row.id]
                    if (pendingLike != null) row.withLike(pendingLike) else row
                }
                if (!reset && result.hasMore && added.isEmpty()) {
                    throw XmlyException("repeated_comments")
                }
                current.copy(
                    items = if (reset) added else current.items + added,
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
 * 评论 in the player: the track's comments in the server's default order, reply sheet, and a plain text composer.
 * Reading works without an account; posting, liking and deleting require a signed-in primary account.
 */
@Composable
internal fun PlayerComments(track: Track, actions: CommentActions?, modifier: Modifier = Modifier) {
    if (actions == null) return
    val showMessage = rememberShowMessage()
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    val failed = stringResource(R.string.comment_failed)
    val signIn = stringResource(R.string.comment_sign_in)
    val feed = remember(track.id, actions) {
        TrackCommentFeed(scope) { page -> actions.load(track.id, page) }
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
    LaunchedEffect(feed) { feed.ensureLoaded() }
    LaunchedEffect(actions) { ownUid = actions.uid() }
    LoadMoreEffect(
        { lazy.layoutInfo.visibleItemsInfo.lastOrNull()?.index },
        { state.items.size + 1 },
        state.page,
        state.loading,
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
            Modifier.fillMaxWidth().padding(start = PlayerPagePadding, end = PlayerPagePadding - 10.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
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
                                onReplies = if (comment.replyCount > 0) ({ activeReplyParentId = comment.id }) else null,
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
                    feed.refresh()
                    scope.launch { lazy.scrollToItem(0) }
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
            onLikeReply = { reply, onConfirmed -> toggleLike(reply, onConfirmed) },
            onRequestDeleteReply = { reply, onDeleted -> pendingDelete = DeleteTarget(reply, onDeleted) },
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
    val repliesFeed = remember(trackId, parent.id, actions) {
        TrackCommentFeed(scope) { page -> actions.loadReplies(trackId, parent.id, page) }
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
    FloatingSheet(onDismiss = onDismiss) { dismiss ->
        FloatingSheetHeader(
            title = stringResource(R.string.comment_replies_title),
            supporting = count?.let { pluralStringResource(R.plurals.comment_replies, it, it) },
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
            Modifier.fillMaxWidth().heightIn(max = 520.dp).softPanelEdges(list),
            list,
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            item(key = "root-label") {
                Text(
                    stringResource(R.string.comment_original),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = XmLayout.PagePadding, vertical = 2.dp),
                )
            }
            item(key = "root-comment") {
                Column(Modifier.fillMaxWidth()) {
                    CommentRow(
                        comment = parent,
                        own = false,
                        locale = locale,
                        onLike = onLikeParent,
                        onDelete = {},
                        onReplies = null,
                        horizontalPadding = XmLayout.PagePadding,
                    )
                    MediaHairlineDivider(startIndent = XmLayout.PagePadding)
                }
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
                    itemsIndexed(state.items, key = { _, it -> it.id }) { index, reply ->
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
                                showParentAuthor = true,
                                horizontalPadding = XmLayout.PagePadding,
                            )
                            if (index < state.items.lastIndex) {
                                MediaHairlineDivider(startIndent = XmLayout.PagePadding + 48.dp)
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
 * Avatar, author, optional reply target, emoji-aware body, then date, replies link, delete, and like on one quiet row.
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
    showParentAuthor: Boolean = false,
    horizontalPadding: androidx.compose.ui.unit.Dp = PlayerPagePadding,
) {
    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val showMessage = rememberShowMessage()
    val copied = stringResource(R.string.comment_copied)
    val displayName = comment.author.ifBlank { stringResource(R.string.album_review_author_fallback) }
    val dateText = comment.createdAtMillis?.let { formatDate(it, locale) } ?: comment.createdAtText.ifBlank { null }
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
            .padding(start = horizontalPadding, end = (horizontalPadding - 8.dp).coerceAtLeast(8.dp), top = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(comment.avatarUrl, Modifier.size(36.dp))
        Column(Modifier.weight(1f)) {
            Text(
                displayName,
                Modifier.padding(end = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showParentAuthor && comment.parentAuthor.isNotBlank()) {
                Text(
                    text = stringResource(R.string.comment_reply_to, comment.parentAuthor),
                    modifier = Modifier.padding(top = 2.dp, end = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            XmlyCommentText(
                text = comment.content,
                modifier = Modifier.padding(top = 4.dp, end = 8.dp),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 22.sp),
                color = scheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!dateText.isNullOrBlank()) {
                        Text(
                            dateText,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (onReplies != null && comment.replyCount > 0) {
                        Text(
                            text = pluralStringResource(R.plurals.comment_replies, comment.replyCount, comment.replyCount),
                            style = MaterialTheme.typography.labelMedium.tabular().copy(fontSize = 12.5.sp),
                            fontWeight = FontWeight.Medium,
                            color = scheme.primary,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(CircleShape)
                                .quietClickable(role = Role.Button, onClick = onReplies)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
                if (own) IconButton(onClick = onDelete) {
                    Icon(XmIcons.Outlined.Delete, stringResource(R.string.comment_delete), Modifier.size(SmallIcon), tint = scheme.onSurfaceVariant)
                }
                LikeButton(comment.liked, comment.likes, onLike)
            }
        }
    }
}

/** The thumb and the count side by side, in the accent colour once liked. */
@Composable
private fun LikeButton(liked: Boolean, likes: Long, onClick: () -> Unit) {
    val tint = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.heightIn(min = 48.dp).clip(CircleShape)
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
