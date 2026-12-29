package io.github.marckuku.listentime.ui.components

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.model.AlbumReply
import io.github.marckuku.listentime.core.model.AlbumReview
import io.github.marckuku.listentime.core.model.AlbumReviewBadge
import io.github.marckuku.listentime.core.model.AlbumReviewBadgeKind
import io.github.marckuku.listentime.core.model.AlbumScore
import io.github.marckuku.listentime.ui.icons.XmIcons
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val LongReviewCodePointLimit = 360

/** Shared preview item rendered inside the Bilibili-style rounded reply box under a comment. */
internal data class ReplyPreviewLine(
    val author: String,
    val content: String,
    val replyToTarget: String = "",
)

/** Bilibili-style inline `回复 @target：` prefix; null when replying directly to the root OP. */
@Composable
internal fun rememberInlineReplyPrefix(targetAuthor: String): AnnotatedString? {
    if (targetAuthor.isBlank()) return null
    val lead = stringResource(R.string.comment_reply_inline_lead)
    val colon = stringResource(R.string.comment_reply_inline_colon)
    val accent = MaterialTheme.colorScheme.primary
    return remember(targetAuthor, lead, colon, accent) {
        buildAnnotatedString {
            append(lead)
            withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Medium)) {
                append("@")
                append(targetAuthor)
            }
            append(colon)
        }
    }
}

/** Compact OP badge pill shown next to the root comment author inside a reply thread. */
@Composable
internal fun CommentOpBadge(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.comment_op_badge),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** Compact hot-reply pill shown on a pinned preview reply inside a reply thread. */
@Composable
internal fun CommentHotBadge(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.comment_hot_badge),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** Subtle section separator band and all-replies heading inside a Bilibili-style replies detail sheet. */
@Composable
internal fun CommentThreadDividerHeader(
    replyCount: Int?,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = XmLayout.PagePadding, end = XmLayout.PagePadding, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (replyCount != null && replyCount > 0) {
                    stringResource(R.string.comment_all_replies_count, replyCount)
                } else {
                    stringResource(R.string.comment_all_replies)
                },
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailing != null) trailing()
        }
    }
}

/**
 * Bilibili-style rounded sub-reply preview box aligned under a comment's body text.
 * Displays available preview reply lines (with inline `回复 @target：`) followed by a `共 N 条回复 >` entry.
 */
@Composable
internal fun ThreadedReplyPreviewBox(
    previews: List<ReplyPreviewLine>,
    replyCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val fallbackAuthor = stringResource(R.string.album_review_author_fallback)
    val lead = stringResource(R.string.comment_reply_inline_lead)
    val colon = stringResource(R.string.comment_reply_inline_colon)
    val effectiveCount = maxOf(replyCount, previews.size)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceContainerLow)
            .quietClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        previews.forEach { preview ->
            val author = preview.author.ifBlank { fallbackAuthor }
            val prefix = remember(author, preview.replyToTarget, lead, colon, scheme.primary, scheme.onSurfaceVariant) {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)) {
                        append(author)
                    }
                    if (preview.replyToTarget.isNotBlank()) {
                        append(" ")
                        append(lead)
                        withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Medium)) {
                            append("@")
                            append(preview.replyToTarget)
                        }
                    }
                    append(colon)
                }
            }
            XmlyCommentText(
                text = preview.content,
                prefix = prefix,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = pluralStringResource(R.plurals.comment_replies, effectiveCount, effectiveCount),
                style = MaterialTheme.typography.labelMedium.tabular().copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.Medium,
                color = scheme.primary,
            )
            Icon(
                XmIcons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = scheme.primary,
            )
        }
    }
}

/**
 * The score, the rating and recommendation counts, and the three shares as bars. Missing parts are left out. When the
 * server sends no album score, the recommendation share is the headline; with nothing at all but a review
 * count, that count stands alone.
 */
@Composable
fun ScoreSummary(score: AlbumScore, modifier: Modifier = Modifier) {
    val headline = score.albumScore?.let { String.format(Locale.ROOT, "%.1f", it) }
        ?: score.recommendationScore?.let(::percent)
    val ratios = listOf(
        score.recommended to R.string.album_ratio_recommend,
        score.neutral to R.string.album_ratio_neutral,
        score.notRecommended to R.string.album_ratio_not,
    ).filter { it.first != null }
    val summary = listOfNotNull(
        score.recommendation.ifEmpty { null },
        score.recommendedCount?.let { stringResource(R.string.album_recommend_count, it) },
    ).joinToString(" · ")
    val details = headline != null || score.ratingCount != null || summary.isNotEmpty()
    if (!details && ratios.isEmpty() && score.commentCount == null) return
    Column(
        modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
            headline?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.displaySmall.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                score.ratingCount?.let {
                    Text(
                        stringResource(R.string.album_rating_count, it),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (summary.isNotEmpty()) {
                    Text(summary, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (score.albumScore != null) score.recommendationScore?.let {
                    Text(
                        stringResource(R.string.album_recommend_score, percent(it)),
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!details) score.commentCount?.let {
                    Text(
                        stringResource(R.string.album_recommend_count, it),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        ratios.forEach { (share, label) -> share?.let { RatioBar(stringResource(label), it) } }
    }
}

@Composable
private fun RatioBar(label: String, share: Double) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
        Text(
            label, Modifier.width(88.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator({ share.toFloat() }, Modifier.weight(1f))
        Text(
            percent(share), Modifier.width(48.dp), style = MaterialTheme.typography.labelMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End,
        )
    }
}

private fun percent(share: Double): String = "${(share * 100).roundToInt()}%"

/**
 * One album review in Bilibili-inspired layout: avatar on the left, author/badges, body, quiet meta/likes row, and an
 * aligned rounded sub-reply preview box underneath. Long press copies the full original text.
 */
@Composable
fun ReviewRow(
    review: AlbumReview,
    onReplies: ((AlbumReview) -> Unit)?,
    onOpenAuthor: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    showPreviewAndReplyAction: Boolean = true,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val showMessage = rememberShowMessage()
    val copied = stringResource(R.string.album_review_copied)
    val locale = LocalConfiguration.current.locales[0]
    val isLong = remember(review.content, showPreviewAndReplyAction) {
        showPreviewAndReplyAction && review.content.codePointCount(0, review.content.length) > LongReviewCodePointLimit
    }
    var expanded by rememberSaveable(review.id) { mutableStateOf(false) }
    val displayedContent = remember(review.content, isLong, expanded) {
        if (isLong && !expanded) truncateCodePoints(review.content, LongReviewCodePointLimit) + "…" else review.content
    }
    val meta = listOfNotNull(
        formatDate(review.createdAtMillis, locale).ifBlank { null },
        review.region.ifBlank { null },
    ).joinToString(" · ")
    val canOpen = review.uid.isNotEmpty()
    val authorClick = if (canOpen) Modifier.quietClickable(role = Role.Button) { onOpenAuthor(review.uid) } else Modifier
    Row(
        modifier
            .fillMaxWidth()
            .quietClickable(
                onLongClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, review.content)))
                        showMessage(copied)
                    }
                },
                onClick = {},
            )
            .padding(horizontal = XmLayout.PagePadding, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(review.avatarUrl, Modifier.size(36.dp).then(authorClick))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReviewAuthorHeader(
                name = review.author,
                badges = review.badges,
                isOp = false,
                pinned = review.pinned,
                featured = review.highQuality,
                clickModifier = authorClick,
            )
            XmlyCommentText(
                text = displayedContent,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
            )
            if (isLong) {
                Text(
                    text = stringResource(if (expanded) R.string.album_review_collapse else R.string.album_review_expand),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .quietClickable(role = Role.Button) { expanded = !expanded }
                        .padding(vertical = 2.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                review.likes?.takeIf { it > 0 }?.let { likes ->
                    Icon(XmIcons.Outlined.ThumbUpOutlined, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(formatCount(likes), style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (showPreviewAndReplyAction && onReplies != null && (review.replyCount > 0 || review.preview != null)) {
                val previews = remember(review.preview, review.id) {
                    review.preview?.let { preview ->
                        listOf(
                            ReplyPreviewLine(
                                author = preview.author,
                                content = preview.content,
                                replyToTarget = if (preview.parentReplyId.isNotEmpty()) preview.parentNickname else "",
                            ),
                        )
                    }.orEmpty()
                }
                ThreadedReplyPreviewBox(
                    previews = previews,
                    replyCount = review.replyCount,
                    onClick = { onReplies(review) },
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/**
 * One reply inside the album review detail sheet, matching Bilibili's threaded reply layout:
 * compact 32dp avatar, author + optional "OP / 楼主" pill, inline `回复 @user：` only when replying to another reply,
 * and date/region/likes on a quiet footer row. Long press copies the text.
 */
@Composable
fun ReplyRow(
    reply: AlbumReply,
    rootUid: String = "",
    hotBadge: Boolean = false,
    onOpenAuthor: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val showMessage = rememberShowMessage()
    val copied = stringResource(R.string.album_review_copied)
    val locale = LocalConfiguration.current.locales[0]
    val meta = listOfNotNull(
        formatDate(reply.createdAtMillis, locale).ifBlank { null },
        reply.region.ifBlank { null },
    ).joinToString(" · ")
    val canOpen = reply.uid.isNotEmpty()
    val authorClick = if (canOpen) Modifier.quietClickable(role = Role.Button) { onOpenAuthor(reply.uid) } else Modifier
    val replyTarget = if (reply.parentReplyId.isNotEmpty()) reply.parentNickname else ""
    val prefix = rememberInlineReplyPrefix(replyTarget)
    Row(
        modifier
            .fillMaxWidth()
            .quietClickable(
                onLongClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, reply.content)))
                        showMessage(copied)
                    }
                },
                onClick = {},
            )
            .padding(horizontal = XmLayout.PagePadding, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Avatar(reply.avatarUrl, Modifier.size(32.dp).then(authorClick))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            ReviewAuthorHeader(
                name = reply.author,
                badges = reply.badges,
                isOp = rootUid.isNotEmpty() && reply.uid == rootUid,
                hotBadge = hotBadge,
                pinned = false,
                featured = false,
                clickModifier = authorClick,
            )
            XmlyCommentText(
                text = reply.content,
                prefix = prefix,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                reply.likes?.takeIf { it > 0 }?.let { likes ->
                    Icon(XmIcons.Outlined.ThumbUpOutlined, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(formatCount(likes), style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewAuthorHeader(
    name: String,
    badges: List<AlbumReviewBadge>,
    isOp: Boolean,
    hotBadge: Boolean = false,
    pinned: Boolean,
    featured: Boolean,
    clickModifier: Modifier,
) {
    val displayName = name.ifBlank { stringResource(R.string.album_review_author_fallback) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.weight(1f).then(clickModifier),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                displayName,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isOp) CommentOpBadge()
            if (hotBadge) CommentHotBadge()
            badges.forEach { badge -> ReviewBadgeGlyph(badge) }
        }
        if (pinned || featured) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Text(
                        stringResource(R.string.album_review_pinned),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (featured) {
                    Text(
                        stringResource(R.string.album_review_featured),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewBadgeGlyph(badge: AlbumReviewBadge) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val url = if (dark) badge.darkIconUrl ?: badge.iconUrl else badge.iconUrl
    val context = LocalContext.current
    val request = remember(context, url) {
        ImageRequest.Builder(context).data(url).crossfade(false).build()
    }
    val description = when (badge.kind) {
        AlbumReviewBadgeKind.Grade -> badge.level?.let { stringResource(R.string.album_review_badge_grade, it) }
            ?: stringResource(R.string.album_review_badge_user)
        AlbumReviewBadgeKind.Vip -> stringResource(R.string.album_review_badge_vip)
        AlbumReviewBadgeKind.Other -> stringResource(R.string.album_review_badge_user)
    }
    val badgeHeight = 15.dp
    AsyncImage(
        model = request,
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = Modifier.height(badgeHeight).width(badgeHeight * badge.aspectRatio),
    )
}

private fun truncateCodePoints(text: String, maxCodePoints: Int): String {
    if (text.length <= maxCodePoints) return text
    var index = 0
    var count = 0
    while (index < text.length && count < maxCodePoints) {
        index += Character.charCount(text.codePointAt(index))
        count++
    }
    return text.substring(0, index)
}
