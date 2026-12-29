package io.github.marckuku.listentime.ui.components

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
 * One review: author with badges, date and region, emoji-aware body (collapsible when long), likes, reply link, and
 * optional preview reply. A long press copies the full original text.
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
    val isLong = remember(review.content) { review.content.codePointCount(0, review.content.length) > LongReviewCodePointLimit }
    var expanded by rememberSaveable(review.id) { mutableStateOf(false) }
    val displayedContent = remember(review.content, isLong, expanded) {
        if (isLong && !expanded) truncateCodePoints(review.content, LongReviewCodePointLimit) + "…" else review.content
    }
    Column(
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AuthorLine(
            name = review.author,
            uid = review.uid,
            avatar = review.avatarUrl,
            time = formatDate(review.createdAtMillis, locale),
            region = review.region,
            badges = review.badges,
            pinned = review.pinned,
            featured = review.highQuality,
            onOpenAuthor = onOpenAuthor,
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
        val showActionRow = review.likes != null || (showPreviewAndReplyAction && onReplies != null && (review.replyCount > 0 || review.preview != null))
        if (showActionRow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                review.likes?.let {
                    Icon(XmIcons.Outlined.ThumbUpOutlined, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(formatCount(it), style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                if (showPreviewAndReplyAction && onReplies != null && (review.replyCount > 0 || review.preview != null)) {
                    Text(
                        text = stringResource(R.string.album_review_replies, maxOf(review.replyCount, 1)),
                        style = MaterialTheme.typography.labelLarge.tabular().copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .quietClickable(role = Role.Button) { onReplies(review) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (showPreviewAndReplyAction) {
            review.preview?.let { preview ->
                PreviewReply(preview, onClick = onReplies?.let { { it(review) } })
            }
        }
    }
}

/** One reply in the replies sheet. Long press copies the text. */
@Composable
fun ReplyRow(
    reply: AlbumReply,
    onOpenAuthor: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val showMessage = rememberShowMessage()
    val copied = stringResource(R.string.album_review_copied)
    val locale = LocalConfiguration.current.locales[0]
    Column(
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
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AuthorLine(
            name = reply.author,
            uid = reply.uid,
            avatar = reply.avatarUrl,
            time = formatDate(reply.createdAtMillis, locale),
            region = reply.region,
            badges = reply.badges,
            pinned = false,
            featured = false,
            onOpenAuthor = onOpenAuthor,
        )
        if (reply.parentNickname.isNotBlank()) {
            Text(
                text = stringResource(R.string.album_review_reply_to, reply.parentNickname),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        XmlyCommentText(
            text = reply.content,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
        )
        reply.likes?.takeIf { it > 0 }?.let { likes ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(XmIcons.Outlined.ThumbUpOutlined, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatCount(likes), style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthorLine(
    name: String,
    uid: String,
    avatar: String?,
    time: String,
    region: String,
    badges: List<AlbumReviewBadge>,
    pinned: Boolean,
    featured: Boolean,
    onOpenAuthor: (String) -> Unit,
) {
    val displayName = name.ifBlank { stringResource(R.string.album_review_author_fallback) }
    val meta = listOfNotNull(time.ifBlank { null }, region.ifBlank { null }).joinToString(" · ")
    val canOpen = uid.isNotEmpty()
    val authorClickModifier = if (canOpen) {
        Modifier.quietClickable(role = Role.Button) { onOpenAuthor(uid) }
    } else {
        Modifier
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Avatar(avatar, Modifier.size(36.dp).then(authorClickModifier))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(
                modifier = authorClickModifier,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                badges.forEach { badge -> ReviewBadgeGlyph(badge) }
            }
            if (meta.isNotEmpty()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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

@Composable
private fun PreviewReply(reply: AlbumReply, onClick: (() -> Unit)?) {
    val author = reply.author.ifBlank { stringResource(R.string.album_review_author_fallback) }
    val prefix = if (reply.parentNickname.isNotBlank()) {
        "$author ${stringResource(R.string.album_review_reply_to, reply.parentNickname)}: "
    } else {
        "$author: "
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.quietClickable(role = Role.Button, onClick = onClick) else it },
    ) {
        XmlyCommentText(
            text = reply.content,
            prefix = prefix,
            prefixStyle = SpanStyle(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium,
            ),
            modifier = Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 20.sp),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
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
