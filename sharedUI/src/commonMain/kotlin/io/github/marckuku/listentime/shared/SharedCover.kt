package io.github.marckuku.listentime.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled

fun normalizeSharedMediaImageUri(url: String?): String? {
    val trimmed = url?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return when {
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.startsWith("http://") ||
            trimmed.startsWith("https://") ||
            trimmed.startsWith("file://") ||
            trimmed.startsWith("content://") -> trimmed
        trimmed.startsWith("/") -> "file://$trimmed"
        trimmed.length >= 3 && trimmed[0].isLetter() && trimmed[1] == ':' && (trimmed[2] == '\\' || trimmed[2] == '/') ->
            "file:///${trimmed.replace('\\', '/')}"
        else -> null
    }
}

private fun normalizeArtworkUrl(url: String?): String? = normalizeSharedMediaImageUri(url) ?: url?.takeIf { it.isNotBlank() }

/**
 * Shared cross-platform artwork thumbnail/cover backed by Coil 3 with a quiet neutral fallback
 * matching `harness/rules/ui.md` §2.1. Supports optional [decodeSizePx] downsampling (used by
 * blurred backdrops and compact thumbnails to minimize RAM and GPU texture cost across all platforms).
 */
@Composable
fun SharedArtworkImage(
    url: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    fallbackIcon: ImageVector = SharedIcons.Outlined.Headphones,
    fallbackIconSize: Dp = 22.dp,
    decodeSizePx: Int? = null,
    crossfade: Boolean = true,
) {
    val resolvedUrl = normalizeArtworkUrl(url)
    val context = LocalPlatformContext.current
    val animated = rememberPlatformAnimationsEnabled()
    val request = remember(context, resolvedUrl, decodeSizePx, animated, crossfade) {
        resolvedUrl?.let { target ->
            ImageRequest.Builder(context)
                .data(target)
                .crossfade(animated && crossfade)
                .apply {
                    if (decodeSizePx != null && decodeSizePx > 0) {
                        size(decodeSizePx, decodeSizePx)
                        precision(Precision.INEXACT)
                    }
                }
                .build()
        }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(fallbackIconSize),
        )
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun normalizeLocalFileUri(path: String?): String? {
    val trimmed = path?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    if (trimmed.startsWith("file://") || trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        return trimmed
    }
    val unix = trimmed.replace('\\', '/')
    return if (unix.startsWith("/")) "file://$unix" else "file:///$unix"
}

/**
 * Renders the book reader paper background (solid color + optional local texture/image + readability scrim)
 * matching Android `ReaderPageBackground`, usable across full-screen reader, swatches, and settings previews.
 */
@Composable
fun SharedReaderPaperBackground(
    bgColor: Color,
    bgImagePath: String?,
    bgDimAlpha: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    decodeSizePx: Int? = null,
) {
    val uri = remember(bgImagePath) { normalizeLocalFileUri(bgImagePath) }
    val context = LocalPlatformContext.current
    val request = remember(context, uri, decodeSizePx) {
        uri?.let { target ->
            ImageRequest.Builder(context)
                .data(target)
                .crossfade(false)
                .apply {
                    if (decodeSizePx != null && decodeSizePx > 0) {
                        size(decodeSizePx, decodeSizePx)
                        precision(Precision.INEXACT)
                    }
                }
                .build()
        }
    }
    Box(modifier = modifier.background(bgColor)) {
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (bgDimAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            (if (isDark) Color.Black else bgColor)
                                .copy(alpha = bgDimAlpha.coerceIn(0f, 0.85f)),
                        ),
                )
            }
        }
    }
}
