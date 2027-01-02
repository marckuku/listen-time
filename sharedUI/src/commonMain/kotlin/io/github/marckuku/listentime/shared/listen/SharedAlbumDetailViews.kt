package io.github.marckuku.listentime.shared.listen

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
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
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmSheet
import io.github.marckuku.listentime.core.designsystem.XmSideSheet
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.model.AlbumReply
import io.github.marckuku.listentime.core.model.AlbumReview
import io.github.marckuku.listentime.core.model.AlbumReviewBadge
import io.github.marckuku.listentime.core.model.AlbumReviewBadgeKind
import io.github.marckuku.listentime.core.model.AlbumScore
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_close
import io.github.marckuku.listentime.shared.generated.resources.album_rating_count
import io.github.marckuku.listentime.shared.generated.resources.album_ratio_neutral
import io.github.marckuku.listentime.shared.generated.resources.album_ratio_not
import io.github.marckuku.listentime.shared.generated.resources.album_ratio_recommend
import io.github.marckuku.listentime.shared.generated.resources.album_recommend_count
import io.github.marckuku.listentime.shared.generated.resources.album_recommend_score
import io.github.marckuku.listentime.shared.generated.resources.album_replies_empty
import io.github.marckuku.listentime.shared.generated.resources.album_replies_title
import io.github.marckuku.listentime.shared.generated.resources.album_review_all_count
import io.github.marckuku.listentime.shared.generated.resources.album_review_author_fallback
import io.github.marckuku.listentime.shared.generated.resources.album_review_badge_grade
import io.github.marckuku.listentime.shared.generated.resources.album_review_badge_user
import io.github.marckuku.listentime.shared.generated.resources.album_review_badge_vip
import io.github.marckuku.listentime.shared.generated.resources.album_review_collapse
import io.github.marckuku.listentime.shared.generated.resources.album_review_expand
import io.github.marckuku.listentime.shared.generated.resources.album_review_featured
import io.github.marckuku.listentime.shared.generated.resources.album_review_newest
import io.github.marckuku.listentime.shared.generated.resources.album_review_pinned
import io.github.marckuku.listentime.shared.generated.resources.album_review_top
import io.github.marckuku.listentime.shared.generated.resources.comment_all_replies
import io.github.marckuku.listentime.shared.generated.resources.comment_all_replies_count
import io.github.marckuku.listentime.shared.generated.resources.comment_hot_badge
import io.github.marckuku.listentime.shared.generated.resources.comment_op_badge
import io.github.marckuku.listentime.shared.generated.resources.comment_refresh
import io.github.marckuku.listentime.shared.generated.resources.comment_replies
import io.github.marckuku.listentime.shared.generated.resources.comment_reply_inline_colon
import io.github.marckuku.listentime.shared.generated.resources.comment_reply_inline_lead
import io.github.marckuku.listentime.shared.generated.resources.search_more
import io.github.marckuku.listentime.shared.ui.SharedBrowseChip
import io.github.marckuku.listentime.shared.ui.SharedMediaHairlineDivider
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedQuietClickable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Cross-platform Album Detail building blocks matching Android `AlbumHeader.kt`, `IntroHtml.kt`, and `ReviewViews.kt` 1:1.
 */
internal sealed interface SharedIntroBlock {
    data class Text(val text: String) : SharedIntroBlock
    data class Image(val url: String, val ratio: Float) : SharedIntroBlock
}

private val IntroImageTag = Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE)
private val HtmlAttribute = Regex("([a-zA-Z-]+)\\s*=\\s*[\"']([^\"']*)[\"']")
private val HtmlNumericEntity = Regex("&#(x?[0-9a-fA-F]+);")
private val HtmlBreakTag = Regex("(?i)<br\\s*/?>")
private val HtmlBlockEndTag = Regex("(?i)</(p|div|li|h[1-6]|blockquote|tr)>")
private val HtmlBlockStartTag = Regex("(?i)<(p|div|li|h[1-6]|blockquote)(\\s[^>]*)?>")
private val HtmlAnyTag = Regex("<[^>]+>")
private val ExcessBlankLines = Regex("\n{3,}")
private const val DefaultIntroImageRatio = 4f / 3f
private const val MaxIntroImageUrlLength = 2048
private const val LongReviewCharLimit = 360
private const val MaxAlbumTags = 6

/** Pure Kotlin cross-platform HTML-to-blocks parser preserving text paragraphs and inline images in source order. */
internal fun parseSharedIntroBlocks(html: String): List<SharedIntroBlock> {
    if (html.isBlank()) return emptyList()
    val blocks = mutableListOf<SharedIntroBlock>()
    var last = 0
    for (match in IntroImageTag.findAll(html)) {
        val textChunk = htmlToPlainText(html.substring(last, match.range.first))
        if (textChunk.isNotEmpty()) blocks += SharedIntroBlock.Text(textChunk)
        val attrs = HtmlAttribute.findAll(match.value).associate {
            it.groupValues[1].lowercase() to decodeHtmlEntities(it.groupValues[2])
        }
        secureIntroImageUrl(attrs["src"])?.let { url ->
            blocks += SharedIntroBlock.Image(url, introImageRatio(attrs))
        }
        last = match.range.last + 1
    }
    val tail = htmlToPlainText(html.substring(last))
    if (tail.isNotEmpty()) blocks += SharedIntroBlock.Text(tail)
    return blocks
}

private fun decodeHtmlEntities(input: String): String {
    if ('&' !in input) return input
    val named = input
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&mdash;", "—")
        .replace("&ndash;", "–")
        .replace("&hellip;", "…")
    return HtmlNumericEntity.replace(named) { m ->
        val raw = m.groupValues[1]
        val code = if (raw.startsWith("x", ignoreCase = true)) {
            raw.drop(1).toIntOrNull(16)
        } else {
            raw.toIntOrNull(10)
        }
        if (code != null && code in 1..0xFFFF) code.toChar().toString() else m.value
    }
}

private fun htmlToPlainText(raw: String): String {
    if (raw.isBlank()) return ""
    val normalized = raw
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace(HtmlBreakTag, "\n")
        .replace(HtmlBlockEndTag, "\n\n")
        .replace(HtmlBlockStartTag, "")
        .replace(HtmlAnyTag, "")
    val decoded = decodeHtmlEntities(normalized)
    val cleanedLines = decoded.lines().map { it.trimEnd() }.joinToString("\n")
    return ExcessBlankLines.replace(cleanedLines, "\n\n").trim()
}

private fun secureIntroImageUrl(raw: String?): String? {
    val value = decodeHtmlEntities(raw.orEmpty()).trim()
    val url = when {
        value.startsWith("//") -> "https:$value"
        value.startsWith("http://") -> "https://" + value.removePrefix("http://")
        else -> value
    }
    return url.takeIf { it.startsWith("https://") && it.length <= MaxIntroImageUrlLength && it.none { c -> c <= ' ' } }
}

private fun introImageRatio(attrs: Map<String, String>): Float {
    val width = (attrs["data-large-width"] ?: attrs["width"])?.toFloatOrNull() ?: return 0f
    val height = (attrs["data-large-height"] ?: attrs["height"])?.toFloatOrNull() ?: return 0f
    return if (width > 0f && height > 0f) width / height else 0f
}

/** Album tags on a single horizontal strip, placed at the top of the Introduction tab (matches Android `AlbumTagsRow`). */
@Composable
internal fun SharedAlbumTagsRow(
    tags: List<String>,
    modifier: Modifier = Modifier,
) {
    if (tags.isEmpty()) return
    val palette = rememberSharedSettingsPalette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tags.take(MaxAlbumTags).forEach { tag ->
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.cardSurface)
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Rich introduction rendering text blocks and embedded pictures in source order (matches Android `RichIntroduction`). */
@Composable
internal fun SharedRichIntroduction(
    blocks: List<SharedIntroBlock>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is SharedIntroBlock.Text -> Text(
                    text = block.text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                is SharedIntroBlock.Image -> SharedIntroImage(block.url, block.ratio)
            }
        }
    }
}

@Composable
private fun SharedIntroImage(url: String, ratio: Float) {
    val context = LocalPlatformContext.current
    val animated = rememberPlatformAnimationsEnabled()
    var aspect by remember(url) { mutableFloatStateOf(if (ratio > 0f) ratio else DefaultIntroImageRatio) }
    val request = remember(context, url, animated) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(animated)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.FillWidth,
        onSuccess = { success ->
            val size = success.painter.intrinsicSize
            if (size.width > 0f && size.height > 0f) aspect = size.width / size.height
        },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect.coerceIn(0.25f, 4f))
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}

private fun formatPercent(share: Double): String = "${(share * 100.0).roundToInt()}%"

/** Album score summary above reviews: big score, rating/review counts, and 3 recommendation ratio bars. */
@Composable
internal fun SharedScoreSummary(
    score: AlbumScore,
    modifier: Modifier = Modifier,
) {
    val headline = score.albumScore?.let(::formatOneDecimal)
        ?: score.recommendationScore?.let(::formatPercent)
    val ratios = listOf(
        score.recommended to Res.string.album_ratio_recommend,
        score.neutral to Res.string.album_ratio_neutral,
        score.notRecommended to Res.string.album_ratio_not,
    ).filter { it.first != null }
    val summary = listOfNotNull(
        score.recommendation.ifEmpty { null },
        score.recommendedCount?.let { stringResource(Res.string.album_recommend_count, it) },
    ).joinToString(" · ")
    val hasDetails = headline != null || score.ratingCount != null || summary.isNotEmpty()
    if (!hasDetails && ratios.isEmpty() && score.commentCount == null) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
        ) {
            headline?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.displaySmall.sharedTabular(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                score.ratingCount?.let {
                    Text(
                        text = stringResource(Res.string.album_rating_count, it),
                        style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelLarge.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (score.albumScore != null) {
                    score.recommendationScore?.let {
                        Text(
                            text = stringResource(Res.string.album_recommend_score, formatPercent(it)),
                            style = MaterialTheme.typography.labelLarge.sharedTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!hasDetails) {
                    score.commentCount?.let {
                        Text(
                            text = stringResource(Res.string.album_recommend_count, it),
                            style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        ratios.forEach { (share, labelRes) ->
            share?.let { value ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
                ) {
                    Text(
                        text = stringResource(labelRes),
                        modifier = Modifier.width(88.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LinearProgressIndicator(
                        progress = { value.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = formatPercent(value),
                        modifier = Modifier.width(48.dp),
                        style = MaterialTheme.typography.labelMedium.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

/** Review sort & count header matching Android `ReviewSort`: `全部 N` + `综合`/`最新` chips + refresh button. */
@Composable
internal fun SharedReviewSortBar(
    total: Int?,
    newest: Boolean,
    loading: Boolean,
    onSelect: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (total != null && total > 0) {
            Text(
                text = stringResource(Res.string.album_review_all_count, total),
                style = MaterialTheme.typography.titleSmall.sharedTabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        SharedBrowseChip(
            label = stringResource(Res.string.album_review_top),
            selected = !newest,
            onClick = { onSelect(false) },
        )
        SharedBrowseChip(
            label = stringResource(Res.string.album_review_newest),
            selected = newest,
            onClick = { onSelect(true) },
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .sharedQuietClickable(enabled = !loading, role = Role.Button, onClick = onRefresh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = SharedIcons.Outlined.Refresh,
                contentDescription = stringResource(Res.string.comment_refresh),
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (loading) 0.45f else 1f),
            )
        }
    }
}

/** Album review row aligned 1:1 with Android `ReviewRow` (avatar, badges, pinned/featured, meta/likes, threaded preview). */
@Composable
internal fun SharedReviewRow(
    review: AlbumReview,
    onReplies: ((AlbumReview) -> Unit)?,
    onOpenAuthor: (String) -> Unit,
    modifier: Modifier = Modifier,
    showPreviewAndReplyAction: Boolean = true,
) {
    val isLong = remember(review.content, showPreviewAndReplyAction) {
        showPreviewAndReplyAction && review.content.length > LongReviewCharLimit
    }
    var expanded by rememberSaveable(review.id) { mutableStateOf(false) }
    val displayedContent = remember(review.content, isLong, expanded) {
        if (isLong && !expanded) review.content.take(LongReviewCharLimit) + "…" else review.content
    }
    val meta = listOfNotNull(
        formatSharedDate(review.createdAtMillis).ifBlank { null },
        review.region.ifBlank { null },
    ).joinToString(" · ")
    val canOpen = review.uid.isNotEmpty()
    val authorClick = if (canOpen) {
        Modifier.sharedQuietClickable(role = Role.Button) { onOpenAuthor(review.uid) }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SharedAvatar(
            url = review.avatarUrl,
            fallbackIconSize = 18.dp,
            modifier = Modifier.size(36.dp).then(authorClick),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SharedReviewAuthorHeader(
                name = review.author,
                badges = review.badges,
                isOp = false,
                hotBadge = false,
                pinned = review.pinned,
                featured = review.highQuality,
                clickModifier = authorClick,
            )
            Text(
                text = displayedContent,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isLong) {
                Text(
                    text = stringResource(if (expanded) Res.string.album_review_collapse else Res.string.album_review_expand),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .sharedQuietClickable(role = Role.Button) { expanded = !expanded }
                        .padding(vertical = 2.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                review.likes?.takeIf { it > 0L }?.let { likes ->
                    Icon(
                        imageVector = SharedIcons.Outlined.ThumbUpOutlined,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatSharedCount(likes),
                        style = MaterialTheme.typography.labelMedium.sharedTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (showPreviewAndReplyAction && onReplies != null && (review.replyCount > 0 || review.preview != null)) {
                SharedThreadedReplyPreviewBox(
                    preview = review.preview,
                    replyCount = review.replyCount,
                    onClick = { onReplies(review) },
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun SharedThreadedReplyPreviewBox(
    preview: AlbumReply?,
    replyCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val fallbackAuthor = stringResource(Res.string.album_review_author_fallback)
    val lead = stringResource(Res.string.comment_reply_inline_lead)
    val colon = stringResource(Res.string.comment_reply_inline_colon)
    val effectiveCount = maxOf(replyCount, if (preview != null) 1 else 0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceContainerLow)
            .sharedQuietClickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (preview != null) {
            val author = preview.author.ifBlank { fallbackAuthor }
            val replyTarget = if (preview.parentReplyId.isNotEmpty()) preview.parentNickname else ""
            val annotated = remember(author, replyTarget, preview.content, lead, colon, scheme.primary, scheme.onSurfaceVariant) {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = scheme.onSurfaceVariant, fontWeight = FontWeight.Medium)) {
                        append(author)
                    }
                    if (replyTarget.isNotBlank()) {
                        append(" ")
                        append(lead)
                        withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Medium)) {
                            append("@")
                            append(replyTarget)
                        }
                    }
                    append(colon)
                    append(preview.content)
                }
            }
            Text(
                text = annotated,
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
                text = pluralStringResource(Res.plurals.comment_replies, effectiveCount, effectiveCount),
                style = MaterialTheme.typography.labelMedium.sharedTabular().copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.Medium,
                color = scheme.primary,
            )
            Icon(
                imageVector = SharedIcons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = scheme.primary,
            )
        }
    }
}

/** One reply inside the threaded replies panel (matches Android `ReplyRow`). */
@Composable
internal fun SharedReplyRow(
    reply: AlbumReply,
    rootUid: String,
    hotBadge: Boolean,
    onOpenAuthor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val lead = stringResource(Res.string.comment_reply_inline_lead)
    val colon = stringResource(Res.string.comment_reply_inline_colon)
    val meta = listOfNotNull(
        formatSharedDate(reply.createdAtMillis).ifBlank { null },
        reply.region.ifBlank { null },
    ).joinToString(" · ")
    val canOpen = reply.uid.isNotEmpty()
    val authorClick = if (canOpen) {
        Modifier.sharedQuietClickable(role = Role.Button) { onOpenAuthor(reply.uid) }
    } else {
        Modifier
    }
    val replyTarget = if (reply.parentReplyId.isNotEmpty()) reply.parentNickname else ""
    val bodyText: AnnotatedString = remember(replyTarget, reply.content, lead, colon, scheme.primary) {
        buildAnnotatedString {
            if (replyTarget.isNotBlank()) {
                append(lead)
                withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Medium)) {
                    append("@")
                    append(replyTarget)
                }
                append(colon)
            }
            append(reply.content)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SharedAvatar(
            url = reply.avatarUrl,
            fallbackIconSize = 15.dp,
            modifier = Modifier.size(32.dp).then(authorClick),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            SharedReviewAuthorHeader(
                name = reply.author,
                badges = reply.badges,
                isOp = rootUid.isNotEmpty() && reply.uid == rootUid,
                hotBadge = hotBadge,
                pinned = false,
                featured = false,
                clickModifier = authorClick,
            )
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
                color = scheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                reply.likes?.takeIf { it > 0L }?.let { likes ->
                    Icon(
                        imageVector = SharedIcons.Outlined.ThumbUpOutlined,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatSharedCount(likes),
                        style = MaterialTheme.typography.labelSmall.sharedTabular(),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedReviewAuthorHeader(
    name: String,
    badges: List<AlbumReviewBadge>,
    isOp: Boolean,
    hotBadge: Boolean,
    pinned: Boolean,
    featured: Boolean,
    clickModifier: Modifier,
) {
    val displayName = name.ifBlank { stringResource(Res.string.album_review_author_fallback) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowRow(
            modifier = Modifier.weight(1f).then(clickModifier),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isOp) {
                Text(
                    text = stringResource(Res.string.comment_op_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            if (hotBadge) {
                Text(
                    text = stringResource(Res.string.comment_hot_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            badges.forEach { badge -> SharedReviewBadgeGlyph(badge) }
        }
        if (pinned || featured) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pinned) {
                    Text(
                        text = stringResource(Res.string.album_review_pinned),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (featured) {
                    Text(
                        text = stringResource(Res.string.album_review_featured),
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
private fun SharedReviewBadgeGlyph(badge: AlbumReviewBadge) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val rawUrl = if (dark) badge.darkIconUrl ?: badge.iconUrl else badge.iconUrl
    val url = if (rawUrl.startsWith("//")) "https:$rawUrl" else rawUrl
    val context = LocalPlatformContext.current
    val request = remember(context, url) {
        ImageRequest.Builder(context).data(url).crossfade(false).build()
    }
    val description = when (badge.kind) {
        AlbumReviewBadgeKind.Grade -> badge.level?.let { stringResource(Res.string.album_review_badge_grade, it) }
            ?: stringResource(Res.string.album_review_badge_user)
        AlbumReviewBadgeKind.Vip -> stringResource(Res.string.album_review_badge_vip)
        AlbumReviewBadgeKind.Other -> stringResource(Res.string.album_review_badge_user)
    }
    val badgeHeight = 15.dp
    AsyncImage(
        model = request,
        contentDescription = description,
        contentScale = ContentScale.Fit,
        modifier = Modifier.height(badgeHeight).width(badgeHeight * badge.aspectRatio.coerceIn(0.5f, 4f)),
    )
}

/**
 * Threaded review replies sheet: opens as a right-anchored floating glass [XmSideSheet] on wide windows
 * and as a bottom [XmSheet] on compact screens, matching Android `RepliesSheet`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedRepliesSheet(
    root: AlbumReview,
    replies: List<AlbumReply>,
    total: Int?,
    loading: Boolean,
    hasMore: Boolean,
    errorCode: String?,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onOpenAuthor: (String) -> Unit,
) {
    val spec = LocalWindowSpec.current
    val effectiveCount = total ?: root.replyCount.takeIf { it > 0 }
    val body: @Composable () -> Unit = {
        val listState = rememberLazyListState()
        val shouldLoadMore by remember(hasMore, loading) {
            derivedStateOf {
                if (!hasMore || loading) return@derivedStateOf false
                val totalItems = listState.layoutInfo.totalItemsCount
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                totalItems > 0 && lastVisible >= totalItems - 3
            }
        }
        LaunchedEffect(shouldLoadMore) {
            if (shouldLoadMore) onLoadMore()
        }

        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.album_replies_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .sharedQuietClickable(enabled = !loading, role = Role.Button, onClick = onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Refresh,
                        contentDescription = stringResource(Res.string.comment_refresh),
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (loading) 0.45f else 1f),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .sharedQuietClickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Close,
                        contentDescription = stringResource(Res.string.action_close),
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SharedMediaHairlineDivider()

            val openAndClose: (String) -> Unit = { uid ->
                onDismiss()
                onOpenAuthor(uid)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (spec.isDualPane) Modifier.weight(1f) else Modifier.heightIn(max = 560.dp))
                    .xmVerticalScrollbar(listState, bottomPadding = 18.dp),
                contentPadding = PaddingValues(bottom = 18.dp),
            ) {
                item(key = "root-review") {
                    SharedReviewRow(
                        review = root,
                        onReplies = null,
                        onOpenAuthor = openAndClose,
                        showPreviewAndReplyAction = false,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
                item(key = "replies-band") {
                    Column(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)),
                        )
                        Text(
                            text = if (effectiveCount != null && effectiveCount > 0) {
                                stringResource(Res.string.comment_all_replies_count, effectiveCount)
                            } else {
                                stringResource(Res.string.comment_all_replies)
                            },
                            style = MaterialTheme.typography.titleSmall.sharedTabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }
                when {
                    replies.isEmpty() && loading -> item(key = "replies-loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    }
                    replies.isEmpty() && errorCode != null -> item(key = "replies-error") {
                        Box(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                            SharedRetryCard(
                                message = stringResource(listenErrorRes(errorCode)),
                                onRetry = onRetry,
                            )
                        }
                    }
                    replies.isEmpty() -> item(key = "replies-empty") {
                        Text(
                            text = stringResource(Res.string.album_replies_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                        )
                    }
                    else -> {
                        itemsIndexed(replies, key = { _, it -> it.id }) { index, reply ->
                            Column(Modifier.fillMaxWidth()) {
                                SharedReplyRow(
                                    reply = reply,
                                    rootUid = root.uid,
                                    hotBadge = reply.id == root.preview?.id && replies.size > 1,
                                    onOpenAuthor = openAndClose,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                if (index < replies.lastIndex) {
                                    SharedMediaHairlineDivider(startIndent = 60.dp)
                                }
                            }
                        }
                        if (hasMore || loading) {
                            item(key = "replies-footer") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (loading) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        TextButton(onClick = onLoadMore) {
                                            Text(stringResource(Res.string.search_more))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (spec.isDualPane) {
        XmSideSheet(
            onDismissRequest = onDismiss,
            width = 440.dp,
        ) {
            body()
        }
    } else {
        XmSheet(
            onDismissRequest = onDismiss,
            floating = true,
            dragHandle = null,
        ) {
            body()
        }
    }
}
