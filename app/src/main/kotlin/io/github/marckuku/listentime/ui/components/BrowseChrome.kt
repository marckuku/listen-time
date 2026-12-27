package io.github.marckuku.listentime.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow

/** Applies tabular numerals (`tnum`) so counts, ranks, durations, and scores align cleanly. */
internal fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Measured navigation and mini player height, including the remaining system inset. */
internal val LocalDockHeight = compositionLocalOf { 0.dp }

/** Space after the final item so it can scroll fully above the floating controls. */
@Composable
internal fun rememberBottomBarClearance(extra: Dp = XmLayout.SectionGap): Dp =
    extra + LocalDockHeight.current

/** Indented hairline divider aligned to list item text start instead of spanning edge-to-edge under thumbnails. */
@Composable
internal fun MediaHairlineDivider(
    startIndent: Dp = 0.dp,
    modifier: Modifier = Modifier,
    endIndent: Dp = XmLayout.PagePadding,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    )
}

/**
 * Circular static Liquid Glass action button for top bars (e.g., Search on Discover/Music), using a 48dp accessible
 * pressable target with zero Material ripple.
 */
@Composable
internal fun TopGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val palette = rememberSettingsSplicedPalette()
    val scheme = MaterialTheme.colorScheme
    val animatedTint = animateUiColor(tint, "topGlassTint")
    val isOled = palette.isDark && scheme.background == Color.Black
    val glassBrush = if (palette.isDark) {
        val base = if (isOled) Color(0xFF1A1D24) else Color(0xFF232730)
        Brush.verticalGradient(listOf(base.copy(alpha = 0.92f), base.copy(alpha = 0.78f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF6F7F9).copy(alpha = 0.84f)))
    }
    val edgeBrush = if (palette.isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.45f)))
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .pressable(onClick = onClick, role = Role.Button, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = palette.isDark)
                .clip(CircleShape)
                .background(glassBrush)
                .border(0.6.dp, edgeBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(19.dp),
                tint = animatedTint,
            )
        }
    }
}

/**
 * Grouped static Liquid Glass pill for top bars that hold 2–3 secondary actions (e.g. Bookshelf & Subscriptions),
 * matching [TopGlassIconButton]'s material without scattering separate circular bubbles across the header.
 */
@Composable
internal fun TopGlassActionCapsule(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = rememberSettingsSplicedPalette()
    val scheme = MaterialTheme.colorScheme
    val isOled = palette.isDark && scheme.background == Color.Black
    val glassBrush = if (palette.isDark) {
        val base = if (isOled) Color(0xFF1A1D24) else Color(0xFF232730)
        Brush.verticalGradient(listOf(base.copy(alpha = 0.92f), base.copy(alpha = 0.78f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF6F7F9).copy(alpha = 0.84f)))
    }
    val edgeBrush = if (palette.isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.45f)))
    }
    Box(
        modifier = modifier.heightIn(min = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = palette.isDark)
                .clip(CircleShape)
                .background(glassBrush)
                .border(0.6.dp, edgeBrush, CircleShape)
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            content = content,
        )
    }
}

@Composable
internal fun TopGlassCapsuleAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val animatedTint = animateUiColor(tint, "topGlassCapsuleTint")
    Box(
        modifier = modifier
            .size(width = 36.dp, height = 34.dp)
            .pressable(onClick = onClick, role = Role.Button, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(19.dp),
            tint = animatedTint,
        )
    }
}

/**
 * Lightweight borderless pill chip used across browse filters, sub-tabs, sorts, and sheets, with no ripple and
 * neutral rest surface.
 */
@Composable
internal fun BrowsePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Tab,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    trailingIconModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
) {
    val palette = rememberSettingsSplicedPalette()
    val scheme = MaterialTheme.colorScheme
    val bg = animateUiColor(if (selected) scheme.primaryContainer else palette.cardSurface, "pillBg")
    val fg = animateUiColor(if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant, "pillFg")
    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(bg)
            .quietClickable(role = role, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = fg,
            )
        }
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = trailingIconModifier.size(18.dp),
                tint = fg,
            )
        }
    }
}
