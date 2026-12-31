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

private fun normalizeArtworkUrl(url: String?): String? = when {
    url.isNullOrBlank() -> null
    url.startsWith("//") -> "https:$url"
    else -> url
}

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
