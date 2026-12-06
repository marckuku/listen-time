package io.github.marckuku.listentime.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

private const val SteadySkeletonAlpha = 0.6f

/** A softly pulsing block that stands in for content that has not arrived. */
@Composable
fun Modifier.skeleton(shape: Shape = MaterialTheme.shapes.small): Modifier {
    // With animations removed the block still stands in for content, but the pulse is not started at all: an infinite
    // transition would otherwise keep drawing every frame for nothing.
    val alpha = if (rememberAnimationsEnabled()) {
        val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = 0.4f, targetValue = 0.9f, label = "alpha",
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        )
        pulse
    } else {
        SteadySkeletonAlpha
    }
    return background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha), shape)
}