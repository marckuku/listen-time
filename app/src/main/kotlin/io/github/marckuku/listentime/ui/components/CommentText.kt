package io.github.marckuku.listentime.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import io.github.marckuku.listentime.core.protocol.XmlyCommentEmojis

private val EmojiTokenPattern = Regex("""\[([^\[\]\r\n]{1,16})]""")

/**
 * Renders Ximalaya comment/review text with inline static official `[emoji]` images.
 * Tokens not in the official map or whose image fails to load fall back cleanly to readable `[token]` text.
 */
@Composable
fun XmlyCommentText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    prefix: String? = null,
    prefixStyle: SpanStyle? = null,
) {
    val resolvedColor = if (color != Color.Unspecified) color else style.color.takeIf { it != Color.Unspecified } ?: LocalContentColor.current
    val hasBracket = '[' in text
    if (!hasBracket) {
        if (prefix.isNullOrEmpty()) {
            Text(text = text, modifier = modifier, style = style, color = resolvedColor, maxLines = maxLines, overflow = overflow)
        } else {
            val annotated = remember(prefix, prefixStyle, text) {
                buildAnnotatedString {
                    if (prefixStyle != null) withStyle(prefixStyle) { append(prefix) } else append(prefix)
                    append(text)
                }
            }
            Text(text = annotated, modifier = modifier, style = style, color = resolvedColor, maxLines = maxLines, overflow = overflow)
        }
        return
    }

    val failedKeys = remember(text) { mutableStateSetOf<String>() }
    val failedSnapshot = failedKeys.toSet()
    val parsed = remember(text, prefix, prefixStyle, failedSnapshot) {
        parseCommentText(text, prefix, prefixStyle, failedSnapshot)
    }

    if (parsed.emojis.isEmpty()) {
        Text(
            text = parsed.annotated,
            modifier = modifier,
            style = style,
            color = resolvedColor,
            maxLines = maxLines,
            overflow = overflow,
        )
        return
    }

    val baseFontSize = when {
        style.fontSize.isSpecified -> style.fontSize
        LocalTextStyle.current.fontSize.isSpecified -> LocalTextStyle.current.fontSize
        else -> 14.sp
    }
    val emojiSize = (baseFontSize.value * 1.25f).sp
    val context = LocalContext.current
    val inlineContent = remember(parsed.emojis, emojiSize, context) {
        parsed.emojis.associate { name ->
            val url = XmlyCommentEmojis.urlFor(name).orEmpty()
            name to InlineTextContent(
                placeholder = Placeholder(
                    width = emojiSize,
                    height = emojiSize,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                ),
            ) {
                val request = remember(context, url) {
                    ImageRequest.Builder(context)
                        .data(url)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    onError = { failedKeys.add(name) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    Text(
        text = parsed.annotated,
        modifier = modifier,
        style = style,
        color = resolvedColor,
        maxLines = maxLines,
        overflow = overflow,
        inlineContent = inlineContent,
    )
}

private data class ParsedCommentText(
    val annotated: AnnotatedString,
    val emojis: List<String>,
)

private fun parseCommentText(
    text: String,
    prefix: String?,
    prefixStyle: SpanStyle?,
    failedKeys: Set<String>,
): ParsedCommentText {
    val emojis = LinkedHashSet<String>()
    val annotated = buildAnnotatedString {
        if (!prefix.isNullOrEmpty()) {
            if (prefixStyle != null) withStyle(prefixStyle) { append(prefix) } else append(prefix)
        }
        var cursor = 0
        for (match in EmojiTokenPattern.findAll(text)) {
            val name = match.groupValues[1]
            if (name !in XmlyCommentEmojis.Entries || name in failedKeys) continue
            if (match.range.first > cursor) append(text.substring(cursor, match.range.first))
            emojis.add(name)
            appendInlineContent(id = name, alternateText = match.value)
            cursor = match.range.last + 1
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
    return ParsedCommentText(annotated, emojis.toList())
}
