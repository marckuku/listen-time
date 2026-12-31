package io.github.marckuku.listentime.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision

/** A cover or avatar over a quiet placeholder; the image fades in unless the system has animations turned off. */
@Composable
fun Cover(
    url: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    crossfade: Boolean = true,
    decodeSizePx: Int? = null,
) = CoverImage(coverUrl(url), modifier, shape, crossfade, decodeSizePx)

/** Plugins often give a picture as `//host/path`; it needs its scheme before it can be loaded. */
private fun coverUrl(url: String?): String? = when {
    url == null -> null
    url.startsWith("//") -> "https:$url"
    else -> url
}

@Composable
private fun CoverImage(
    url: String?,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    crossfade: Boolean = true,
    decodeSizePx: Int? = null,
) {
    val context = LocalContext.current
    val animated = rememberAnimationsEnabled()
    // One request per picture, not one per redraw: a player publishes its position four times a second, and a request
    // made again each time starts the fade over.
    val request = remember(context, url, animated, crossfade, decodeSizePx) {
        ImageRequest.Builder(context)
            .data(url)
            .crossfade(animated && crossfade)
            .apply {
                if (decodeSizePx != null && decodeSizePx > 0) {
                    size(decodeSizePx, decodeSizePx)
                    precision(Precision.INEXACT)
                }
            }
            .build()
    }
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        if (url != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun Avatar(url: String?, modifier: Modifier = Modifier) = Cover(url, modifier, CircleShape)