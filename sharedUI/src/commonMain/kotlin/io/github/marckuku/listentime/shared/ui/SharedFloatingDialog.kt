package io.github.marckuku.listentime.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.WindowWidthTier
import io.github.marckuku.listentime.core.designsystem.XmModalDialog
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_close
import org.jetbrains.compose.resources.stringResource

/** True when the live window has enough horizontal breathing room for 2-column desktop modal grids. */
@Composable
fun isWideDesktopModal(): Boolean {
    val spec = LocalWindowSpec.current
    return spec.widthTier != WindowWidthTier.Compact && spec.widthDp >= 640.dp
}

/**
 * Unified desktop/tablet-native floating glass dialog shell wrapping [XmModalDialog].
 * Gives rich AI, speech, glossary, TTS, and purify workflows wide landscape proportions
 * instead of squeezing them into narrow phone-sized alert boxes.
 */
@Composable
fun SharedFloatingDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 560.dp,
    maxHeight: Dp = 620.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    verticalSpacing: Dp = 14.dp,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    XmModalDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        maxWidth = maxWidth,
        maxHeight = maxHeight,
        contentPadding = contentPadding,
        verticalSpacing = verticalSpacing,
        properties = properties,
        content = content,
    )
}

/**
 * Crisp floating modal header matching Android `FloatingSheetHeader` & desktop modal ergonomics:
 * optional back button, title with optional tabular count badge + supporting subtitle,
 * optional trailing actions, and a consistent 34dp circular dismiss button.
 */
@Composable
fun SharedDialogHeader(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    countBadge: Int? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) {
            SharedDialogCircleButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                contentColor = scheme.onSurface,
                onClick = onBack,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 25.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (countBadge != null && countBadge > 0) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.sharedTabular().copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actions != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = actions,
            )
        }
        SharedDialogCircleButton(
            icon = SharedIcons.Outlined.Close,
            contentDescription = stringResource(Res.string.action_close),
            onClick = onDismiss,
        )
    }
}

/** Zero-ripple circular icon button for floating modal headers and inline row actions. */
@Composable
fun SharedDialogCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
    containerColor: Color = rememberSharedSettingsPalette().softSurface,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .sharedPressable(
                enabled = enabled && !busy,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) contentColor else contentColor.copy(alpha = 0.36f),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/** Pinned modal footer with optional left-side secondary slot and right-aligned action buttons. */
@Composable
fun SharedDialogFooter(
    modifier: Modifier = Modifier,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leading != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = leading,
            )
        }
        Box(Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = trailing,
        )
    }
}

/** M3E circular radio indicator matching Android `SettingsRadioDot`. */
@Composable
fun SharedDialogRadioDot(selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val ringColor = animateSharedColor(if (selected) scheme.primary else scheme.outline, "dialogRadioRing")
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .border(width = 2.dp, color = ringColor, shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
            )
        }
    }
}

/** M3E rounded check indicator matching Android `VoiceCheckDot`. */
@Composable
fun SharedDialogCheckDot(selected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val borderColor = animateSharedColor(if (selected) scheme.primary else scheme.outline, "dialogCheckBorder")
    val fillColor = animateSharedColor(if (selected) scheme.primary else Color.Transparent, "dialogCheckFill")
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(fillColor)
            .border(width = 2.dp, color = borderColor, shape = RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = SharedIcons.Outlined.Check,
                contentDescription = null,
                tint = scheme.onPrimary,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

/**
 * Static Liquid Glass pill surface matching Android `frostedDock(radius)` for floating transcript status pills,
 * refined/raw view toggles, and transient notices (no real-time background blur sampling).
 */
@Composable
fun SharedFrostedPill(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val shape = RoundedCornerShape(cornerRadius)
    val bg = if (isDark) Color(0xE01F232C) else Color(0xEBFFFFFF)
    val border = BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.14f) else scheme.outlineVariant.copy(alpha = 0.45f),
    )
    val topRim = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.92f)

    Surface(
        modifier = modifier.xmShadow(XmShadowLevel.Floating, shape, darkOverride = isDark),
        shape = shape,
        color = bg,
        border = border,
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                drawContent()
                val inset = 14.dp.toPx().coerceAtMost(size.width / 4f)
                val y = 0.75.dp.toPx()
                drawLine(
                    color = topRim,
                    start = Offset(inset, y),
                    end = Offset(size.width - inset, y),
                    strokeWidth = 1.dp.toPx(),
                )
            },
        ) {
            content()
        }
    }
}
