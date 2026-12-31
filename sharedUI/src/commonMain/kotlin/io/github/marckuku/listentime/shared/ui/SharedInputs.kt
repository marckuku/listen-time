package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import org.jetbrains.compose.resources.stringResource

/**
 * Unified global text field (`Fields.kt` + `desktop.md` §2.4):
 * - Quiet tonal rounded shape (`MaterialTheme.shapes.large`, no outline) while empty and unfocused;
 * - Outlined with floating label notched into the top edge once focused or non-empty;
 * - Supports full Material 3 [leadingIcon], [prefix], [suffix], and [trailingIcon] slots;
 * - Animated scale+fade `Cancel` clear icon on single-line fields (enabled by default when [trailingIcon] is null,
 *   or alongside [trailingIcon] when [showClearButton] is explicitly true);
 * - Automatically registers with [LocalSharedTextInputFocusTracker] and submits cleanly on hardware Enter.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedXmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    showClearButton: Boolean = trailingIcon == null,
    onClear: (() -> Unit)? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    autoCorrect: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animated = rememberPlatformAnimationsEnabled()
    val name = label ?: placeholder
    val example = placeholder.takeIf { label != null }
    val singleLine = maxLines == 1
    val empty = value.isEmpty()
    val rest = if (empty) scheme.surfaceContainerHighest else Color.Transparent

    val fieldBehaviorModifier = Modifier
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .trackSharedTextInputFocus()
        .then(
            if (singleLine && onImeAction != null) {
                Modifier.onEnterKeySubmit(enabled = enabled, onSubmit = onImeAction)
            } else {
                Modifier
            },
        )

    val clearButton: (@Composable () -> Unit)? = if (singleLine && showClearButton) {
        {
            AnimatedVisibility(
                visible = !empty && enabled,
                enter = if (animated) {
                    fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f)
                } else {
                    fadeIn(snap())
                },
                exit = if (animated) {
                    fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f)
                } else {
                    fadeOut(snap())
                },
            ) {
                IconButton(
                    onClick = {
                        onValueChange("")
                        onClear?.invoke()
                    },
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Cancel,
                        contentDescription = stringResource(Res.string.action_clear),
                    )
                }
            }
        }
    } else null

    val resolvedTrailing: (@Composable () -> Unit)? = when {
        trailingIcon != null && clearButton != null -> {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    clearButton()
                    trailingIcon()
                }
            }
        }
        trailingIcon != null -> trailingIcon
        else -> clearButton
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = rest,
        disabledContainerColor = rest,
        errorContainerColor = Color.Transparent,
        unfocusedBorderColor = if (empty) Color.Transparent else scheme.outline,
        disabledBorderColor = if (empty) Color.Transparent else scheme.onSurface.copy(alpha = 0.12f),
    )

    if (singleLine) {
        // Compose Foundation 1.13's single-line height provider reads SkikoParagraph.getLineBottom(0), which
        // reports +1..2dp taller metrics for an empty string than for non-empty text. Lock the single-line
        // box to the deterministic Material 3 height while preserving incoming width constraints and
        // supporting text layout underneath.
        val labelTop = if (name != null) sharedXmTextFieldLabelTopOffset() else 0.dp
        val lockedFieldHeight = labelTop + sharedXmTextFieldSingleLineContainerHeight()
        val supportingColor = when {
            isError -> scheme.error
            !enabled -> scheme.onSurface.copy(alpha = 0.38f)
            else -> scheme.onSurfaceVariant
        }
        SharedSingleLineFieldLayout(
            fieldHeight = lockedFieldHeight,
            modifier = modifier,
            field = {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = fieldBehaviorModifier,
                    enabled = enabled,
                    label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                    placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                    leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
                    prefix = prefix,
                    suffix = suffix,
                    trailingIcon = resolvedTrailing,
                    supportingText = null,
                    isError = isError,
                    visualTransformation = visualTransformation,
                    singleLine = true,
                    minLines = 1,
                    maxLines = 1,
                    shape = MaterialTheme.shapes.large,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = autoCorrect,
                        keyboardType = keyboardType,
                        imeAction = imeAction,
                    ),
                    keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
                    colors = fieldColors,
                )
            },
            supporting = supportingText?.let { text ->
                {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = supportingColor,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp),
                    )
                }
            },
        )
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.then(fieldBehaviorModifier),
            enabled = enabled,
            label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
            prefix = prefix,
            suffix = suffix,
            trailingIcon = resolvedTrailing,
            supportingText = supportingText?.let { { Text(it) } },
            isError = isError,
            visualTransformation = visualTransformation,
            singleLine = false,
            minLines = minLines,
            maxLines = maxLines,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = autoCorrect,
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
            colors = fieldColors,
        )
    }
}

@Composable
private fun SharedSingleLineFieldLayout(
    fieldHeight: Dp,
    modifier: Modifier = Modifier,
    field: @Composable () -> Unit,
    supporting: (@Composable () -> Unit)? = null,
) {
    Layout(
        content = {
            field()
            supporting?.invoke()
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val lockedPx = fieldHeight.roundToPx().coerceIn(constraints.minHeight, constraints.maxHeight)
        val fieldPlaceable = measurables[0].measure(
            constraints.copy(minHeight = lockedPx, maxHeight = lockedPx),
        )
        val supportingPlaceable = measurables.getOrNull(1)?.measure(
            Constraints(
                minWidth = 0,
                maxWidth = fieldPlaceable.width,
                minHeight = 0,
                maxHeight = if (constraints.hasBoundedHeight) {
                    (constraints.maxHeight - fieldPlaceable.height).coerceAtLeast(0)
                } else {
                    Constraints.Infinity
                },
            ),
        )
        val totalHeight = (fieldPlaceable.height + (supportingPlaceable?.height ?: 0))
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(fieldPlaceable.width, totalHeight) {
            fieldPlaceable.placeRelative(0, 0)
            supportingPlaceable?.placeRelative(0, fieldPlaceable.height)
        }
    }
}

/**
 * Deterministic single-line container height for [SharedXmTextField] (`56.dp` at 1.0x font scale, scaling
 * smoothly with `bodyLarge.lineHeight + 32.dp` vertical padding at larger text scales).
 */
@Composable
fun sharedXmTextFieldSingleLineContainerHeight(): Dp {
    val lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
    val lineHeightDp = with(LocalDensity.current) {
        if (lineHeight.isSp) lineHeight.toDp() else 24.dp
    }
    return maxOf(OutlinedTextFieldDefaults.MinHeight, lineHeightDp + 32.dp)
}

/**
 * Exact vertical top inset that Material 3 [OutlinedTextField] reserves above its rounded container
 * for the floating label cutout (`bodySmall.lineHeight / 2`, ~`8.dp` at 1.0x font scale).
 * Use inside a `Row(verticalAlignment = Alignment.Top)` so trailing action buttons align flush with
 * [SharedXmTextField]'s top and bottom edges.
 */
@Composable
fun sharedXmTextFieldLabelTopOffset(): Dp {
    val lineHeight = MaterialTheme.typography.bodySmall.lineHeight
    return with(LocalDensity.current) {
        if (lineHeight.isSp) (lineHeight / 2).toDp() else 8.dp
    }
}

/**
 * Unified cross-platform search bar built directly on [SharedXmTextField] so search and filter inputs share the exact
 * global Material 3 tonal/outlined field style (notched floating label, `16.dp` corners, animated clear icon,
 * automatic focus-tracker registration, and hardware Enter submission).
 */
@Composable
fun SharedSearchFieldRow(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val topOffset = sharedXmTextFieldLabelTopOffset()
    val controlHeight = sharedXmTextFieldSingleLineContainerHeight()

    Row(
        modifier = modifier
            .widthIn(max = XmLayout.ContentWidth)
            .fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .padding(top = topOffset)
                    .height(controlHeight),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = SharedIcons.Outlined.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                    )
                }
            }
        }

        SharedXmTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            label = placeholder,
            leadingIcon = SharedIcons.Outlined.Search,
            showClearButton = true,
            onClear = onClear,
            imeAction = ImeAction.Search,
            onImeAction = onSubmit,
            focusRequester = focusRequester,
        )

        trailing?.invoke()
    }
}

val SharedInlineControlHeight: Dp = OutlinedTextFieldDefaults.MinHeight

/**
 * Trailing action button matched pixel-for-pixel in height ([OutlinedTextFieldDefaults.MinHeight], `56.dp`),
 * corner geometry (`MaterialTheme.shapes.large`), and optional floating-label top offset to [SharedXmTextField].
 */
@Composable
fun SharedInlineActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    icon: ImageVector? = null,
    alignWithLabelField: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val shape = MaterialTheme.shapes.large
    val topOffset = if (alignWithLabelField) sharedXmTextFieldLabelTopOffset() else 0.dp
    val controlHeight = sharedXmTextFieldSingleLineContainerHeight()
    val container = when {
        !enabled -> scheme.surfaceContainerHighest
        primary -> scheme.primary
        else -> palette.softSurface
    }
    val contentColor = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
        primary -> scheme.onPrimary
        else -> scheme.onSurface
    }
    Row(
        modifier = modifier
            .padding(top = topOffset)
            .height(controlHeight)
            .clip(shape)
            .background(container)
            .then(
                if (enabled) {
                    Modifier.sharedPressable(hoverShape = shape, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}

/** Square icon-only action button matched to [SharedXmTextField] height and corner geometry. */
@Composable
fun SharedInlineIconActionButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    alignWithLabelField: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val shape = MaterialTheme.shapes.large
    val topOffset = if (alignWithLabelField) sharedXmTextFieldLabelTopOffset() else 0.dp
    val controlHeight = sharedXmTextFieldSingleLineContainerHeight()
    val container = when {
        !enabled -> scheme.surfaceContainerHighest
        primary -> scheme.primary
        else -> palette.softSurface
    }
    val contentColor = when {
        !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
        primary -> scheme.onPrimary
        else -> scheme.onSurface
    }
    Box(
        modifier = modifier
            .padding(top = topOffset)
            .size(controlHeight)
            .clip(shape)
            .background(container)
            .then(
                if (enabled) {
                    Modifier.sharedPressable(hoverShape = shape, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * Compact section heading used above search history / hot-word chips so headers with and without a
 * trailing action keep identical vertical rhythm (`28.dp` min height instead of `48.dp` `TextButton` bloat).
 */
@Composable
fun SharedSearchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            val actionShape = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .clip(actionShape)
                    .sharedPressable(hoverShape = actionShape, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
    }
}
