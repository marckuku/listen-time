package io.github.marckuku.listentime.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Semantic elevation tiers shared across all floating chrome, hero artwork, and modal windows.
 *
 * Uses Compose's light-source-independent [Modifier.dropShadow] so shadows render symmetrically across
 * phones, tablets, and split-screen windows without Android RenderNode point-light skew or harsh dark halos.
 */
enum class XmShadowLevel {
    /** Compact floating controls & avatars (top glass buttons, pills, avatars, small covers). */
    Subtle,

    /** Floating navigation, mini player, player tool dock, reader glass chrome, anchored menus. */
    Floating,

    /** Standalone showcase artwork (fullscreen player cover, detail hero covers). */
    Hero,

    /** Modal sheets, side sheets, dialogs, and tablet drawers sitting above a dim scrim. */
    Modal,
}

object XmShadowTokens {
    /** Guaranteed transparent breathing gutter around wide modal surfaces so shadows fade out cleanly. */
    val ModalGutter: Dp = 20.dp

    /** Transparent breathing gutter around anchored popup menus. */
    val MenuGutter: Dp = 14.dp
}

/**
 * Applies a consistent, symmetrical, static soft shadow for [level] and [shape].
 *
 * Call this *before* [Modifier.clip] or on the outer [androidx.compose.material3.Surface] modifier (with
 * `shadowElevation = 0.dp` on the `Surface`) so the shadow renders cleanly outside the surface without clipping.
 *
 * @param darkOverride Optional override for surfaces whose own theme differs from the app's [MaterialTheme]
 *   (e.g., the book reader using a dark paper theme while the app theme is light).
 * @param tint Shadow base hue; defaults to [Color.Black].
 */
@Composable
fun Modifier.xmShadow(
    level: XmShadowLevel,
    shape: Shape,
    darkOverride: Boolean? = null,
    tint: Color = Color.Black,
): Modifier {
    val isDark = darkOverride ?: (MaterialTheme.colorScheme.background.luminance() < 0.5f)
    val tinted = tint != Color.Black
    return when (level) {
        XmShadowLevel.Subtle -> dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = if (isDark) 7.dp else 6.dp,
                color = tint,
                spread = (-1).dp,
                offset = DpOffset(0.dp, 2.dp),
                alpha = if (isDark) 0.30f else if (tinted) 0.18f else 0.09f,
            ),
        )

        XmShadowLevel.Floating -> dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 12.dp,
                color = tint,
                spread = (-2).dp,
                offset = DpOffset(0.dp, 4.dp),
                alpha = if (isDark) 0.34f else if (tinted) 0.24f else 0.10f,
            ),
        ).dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 3.dp,
                color = tint,
                spread = (-1).dp,
                offset = DpOffset(0.dp, 1.dp),
                alpha = if (isDark) 0.20f else if (tinted) 0.14f else 0.06f,
            ),
        )

        XmShadowLevel.Hero -> dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 16.dp,
                color = tint,
                spread = (-3).dp,
                offset = DpOffset(0.dp, 7.dp),
                alpha = if (isDark) 0.42f else if (tinted) 0.26f else 0.14f,
            ),
        ).dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 4.dp,
                color = tint,
                spread = (-1).dp,
                offset = DpOffset(0.dp, 2.dp),
                alpha = if (isDark) 0.22f else if (tinted) 0.15f else 0.07f,
            ),
        )

        XmShadowLevel.Modal -> dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 16.dp,
                color = tint,
                spread = (-2).dp,
                offset = DpOffset(0.dp, 6.dp),
                alpha = if (isDark) 0.38f else if (tinted) 0.24f else 0.13f,
            ),
        ).dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = 4.dp,
                color = tint,
                spread = (-1).dp,
                offset = DpOffset(0.dp, 1.dp),
                alpha = if (isDark) 0.22f else if (tinted) 0.14f else 0.06f,
            ),
        )
    }
}
