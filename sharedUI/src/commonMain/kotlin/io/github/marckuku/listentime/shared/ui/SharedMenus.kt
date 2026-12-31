package io.github.marckuku.listentime.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.shared.SharedIcons

private val SharedMenuShape = RoundedCornerShape(20.dp)

/**
 * Static Liquid Glass anchored popup menu (`ui.md` §6.1 & `desktop.md` §1/§4.1),
 * styled cleanly with 20dp corners, neutral surface, and crisp hairline border.
 */
@Composable
fun SharedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val container = if (isDark) Color(0xF51E222A) else Color(0xFAFFFFFF)
    val border = BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.12f) else scheme.outlineVariant.copy(alpha = 0.52f),
    )
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        modifier = modifier,
        shape = SharedMenuShape,
        containerColor = container,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = border,
        content = content,
    )
}

@Composable
fun SharedMenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    DropdownMenuItem(
        onClick = onClick,
        enabled = enabled,
        text = {
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(19.dp),
                )
            }
        },
    )
}

@Composable
fun SharedMenuChoice(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    DropdownMenuItem(
        onClick = onClick,
        text = {
            Text(
                text = text,
                color = if (selected) scheme.primary else scheme.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = if (selected || !badge.isNullOrBlank()) {
            {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!badge.isNullOrBlank()) {
                        Text(
                            text = badge,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) scheme.primary.copy(alpha = 0.14f)
                                    else scheme.surfaceContainerHigh,
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Medium,
                            color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = SharedIcons.Outlined.Check,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else null,
    )
}

/**
 * Listens for desktop secondary (right-click) pointer presses without interfering with primary clicks or drags.
 */
fun Modifier.onSecondaryClick(
    enabled: Boolean = true,
    onRightClick: (Offset) -> Unit,
): Modifier = if (!enabled) this else pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                val change = event.changes.firstOrNull()
                if (change != null && !change.isConsumed) {
                    change.consume()
                    onRightClick(change.position)
                }
            }
        }
    }
}
