package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import org.jetbrains.compose.resources.stringResource

/**
 * Standard height/density presets for [SharedXmTextField], [SharedSearchFieldRow], and inline paired buttons.
 * Callers can pick a preset via [size] or pass an explicit [containerHeight] override when bespoke geometry is needed.
 */
enum class SharedFieldSize(
    val minContainerHeight: Dp,
    val verticalPadding: Dp,
    val horizontalPadding: Dp,
    val cornerRadius: Dp,
) {
    /** Dense 42dp container for search bars, narrow TOC sidebars, and inline filter toolbars. */
    Compact(minContainerHeight = 42.dp, verticalPadding = 9.dp, horizontalPadding = 12.dp, cornerRadius = 12.dp),

    /** Balanced 48dp default container for forms, login rows, dialogs, and settings inputs. */
    Standard(minContainerHeight = 48.dp, verticalPadding = 12.dp, horizontalPadding = 16.dp, cornerRadius = 14.dp),

    /** Roomy 56dp classic Material 3 container when extra prominence is explicitly desired. */
    Large(minContainerHeight = 56.dp, verticalPadding = 16.dp, horizontalPadding = 16.dp, cornerRadius = 16.dp),
}

/**
 * Unified global text field (`Fields.kt` + `desktop.md` §2.4):
 * - Quiet tonal rounded shape (no outline) while empty and unfocused;
 * - Outlined with floating label notched into the top edge once focused or non-empty;
 * - Configurable height via [size] ([SharedFieldSize.Compact] 42dp / [SharedFieldSize.Standard] 48dp /
 *   [SharedFieldSize.Large] 56dp) or explicit [containerHeight] override, scaling smoothly with system text size;
 * - Supports full Material 3 [leadingIcon], [prefix], [suffix], and [trailingIcon] slots;
 * - Animated scale+fade `Cancel` clear icon on single-line fields;
 * - Automatically registers with [LocalSharedTextInputFocusTracker] and submits cleanly on hardware Enter.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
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
    size: SharedFieldSize = SharedFieldSize.Standard,
    containerHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animated = rememberPlatformAnimationsEnabled()
    val name = label ?: placeholder
    val example = placeholder.takeIf { label != null }
    val singleLine = maxLines == 1
    val empty = value.isEmpty()
    val rest = if (empty) scheme.surfaceContainerHighest else Color.Transparent

    val interactionSource = remember { MutableInteractionSource() }

    val resolvedHeight = sharedXmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)
    val useCompactText = size == SharedFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
    val baseTypography = MaterialTheme.typography
    val fieldTypography = if (useCompactText) {
        val smallFont = if (baseTypography.bodySmall.fontSize.isSp) {
            (baseTypography.bodySmall.fontSize.value * 0.875f).sp
        } else 10.5.sp
        val smallLine = if (baseTypography.bodySmall.lineHeight.isSp) {
            (baseTypography.bodySmall.lineHeight.value * 0.875f).sp
        } else 14.sp
        baseTypography.copy(
            bodyLarge = baseTypography.bodyMedium,
            bodySmall = baseTypography.bodySmall.copy(fontSize = smallFont, lineHeight = smallLine),
        )
    } else {
        baseTypography
    }
    val baseTextStyle = fieldTypography.bodyLarge
    val textColor = when {
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        else -> scheme.onSurface
    }
    val mergedTextStyle = baseTextStyle.merge(TextStyle(color = textColor))
    val cursorColor = if (isError) scheme.error else scheme.primary
    val fieldShape = RoundedCornerShape(size.cornerRadius)
    val labelTop = if (name != null) sharedXmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight) else 0.dp

    val lineHeightDp = with(LocalDensity.current) {
        if (baseTextStyle.lineHeight.isSp) baseTextStyle.lineHeight.toDp() else 20.dp
    }
    val resolvedVerticalPadding = if (containerHeight != null) {
        ((containerHeight - lineHeightDp) / 2f).coerceIn(4.dp, 16.dp)
    } else {
        size.verticalPadding
    }
    val resolvedContentPadding = PaddingValues(
        horizontal = size.horizontalPadding,
        vertical = resolvedVerticalPadding,
    )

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

    val iconSize = if (useCompactText) 18.dp else 20.dp
    val clearButtonSize = if (useCompactText) 30.dp else 36.dp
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
                val clearDesc = stringResource(Res.string.action_clear)
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(clearButtonSize)
                        .clip(CircleShape)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .sharedQuietClickable(
                            role = Role.Button,
                            onClickLabel = clearDesc,
                        ) {
                            onValueChange("")
                            onClear?.invoke()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Cancel,
                        contentDescription = clearDesc,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(iconSize),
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

    val leadingSlot: (@Composable () -> Unit)? = leadingIcon?.let { icon ->
        {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        }
    }

    val supportingColor = when {
        isError -> scheme.error
        !enabled -> scheme.onSurface.copy(alpha = 0.38f)
        else -> scheme.onSurfaceVariant
    }

    CompositionLocalProvider(LocalTextSelectionColors provides fieldColors.textSelectionColors) {
        if (singleLine) {
            // Lock single-line height deterministically to eliminate Skiko empty-vs-non-empty 1..2dp metric jitter
            // while supporting Compact (42dp), Standard (48dp), Large (56dp), and custom containerHeight overrides.
            val lockedFieldHeight = labelTop + resolvedHeight
            SharedSingleLineFieldLayout(
                fieldHeight = lockedFieldHeight,
                modifier = modifier,
                field = {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = fieldBehaviorModifier
                            .padding(top = labelTop)
                            .defaultMinSize(
                                minWidth = OutlinedTextFieldDefaults.MinWidth,
                                minHeight = resolvedHeight,
                            ),
                        enabled = enabled,
                        textStyle = mergedTextStyle,
                        cursorBrush = SolidColor(cursorColor),
                        visualTransformation = visualTransformation,
                        keyboardOptions = KeyboardOptions(
                            autoCorrectEnabled = autoCorrect,
                            keyboardType = keyboardType,
                            imeAction = imeAction,
                        ),
                        keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
                        interactionSource = interactionSource,
                        singleLine = true,
                        minLines = 1,
                        maxLines = 1,
                        decorationBox = { innerTextField ->
                            MaterialTheme(typography = fieldTypography) {
                                OutlinedTextFieldDefaults.DecorationBox(
                                    value = value,
                                    visualTransformation = visualTransformation,
                                    innerTextField = innerTextField,
                                    placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                                    label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                                    leadingIcon = leadingSlot,
                                    trailingIcon = resolvedTrailing,
                                    prefix = prefix,
                                    suffix = suffix,
                                    supportingText = null,
                                    singleLine = true,
                                    enabled = enabled,
                                    isError = isError,
                                    interactionSource = interactionSource,
                                    colors = fieldColors,
                                    contentPadding = resolvedContentPadding,
                                    container = {
                                        OutlinedTextFieldDefaults.Container(
                                            enabled = enabled,
                                            isError = isError,
                                            interactionSource = interactionSource,
                                            colors = fieldColors,
                                            shape = fieldShape,
                                        )
                                    },
                                )
                            }
                        },
                    )
                },
                supporting = supportingText?.let { text ->
                    {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            color = supportingColor,
                            modifier = Modifier.padding(start = size.horizontalPadding, top = 4.dp, end = size.horizontalPadding),
                        )
                    }
                },
            )
        } else {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = modifier
                    .then(fieldBehaviorModifier)
                    .padding(top = labelTop)
                    .defaultMinSize(
                        minWidth = OutlinedTextFieldDefaults.MinWidth,
                        minHeight = resolvedHeight,
                    ),
                enabled = enabled,
                textStyle = mergedTextStyle,
                cursorBrush = SolidColor(cursorColor),
                visualTransformation = visualTransformation,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = autoCorrect,
                    keyboardType = keyboardType,
                    imeAction = imeAction,
                ),
                keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
                interactionSource = interactionSource,
                singleLine = false,
                minLines = minLines,
                maxLines = maxLines,
                decorationBox = { innerTextField ->
                    MaterialTheme(typography = fieldTypography) {
                        OutlinedTextFieldDefaults.DecorationBox(
                            value = value,
                            visualTransformation = visualTransformation,
                            innerTextField = innerTextField,
                            placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                            label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                            leadingIcon = leadingSlot,
                            trailingIcon = resolvedTrailing,
                            prefix = prefix,
                            suffix = suffix,
                            supportingText = supportingText?.let { { Text(it) } },
                            singleLine = false,
                            enabled = enabled,
                            isError = isError,
                            interactionSource = interactionSource,
                            colors = fieldColors,
                            contentPadding = resolvedContentPadding,
                            container = {
                                OutlinedTextFieldDefaults.Container(
                                    enabled = enabled,
                                    isError = isError,
                                    interactionSource = interactionSource,
                                    colors = fieldColors,
                                    shape = fieldShape,
                                )
                            },
                        )
                    }
                },
            )
        }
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
 * Deterministic single-line container height for [SharedXmTextField] for the chosen [size] preset or
 * explicit [containerHeight] override, scaling smoothly when system text size increases.
 */
@Composable
fun sharedXmTextFieldSingleLineContainerHeight(
    size: SharedFieldSize = SharedFieldSize.Standard,
    containerHeight: Dp? = null,
): Dp {
    val useCompactText = size == SharedFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
    val lineHeight = if (useCompactText) {
        MaterialTheme.typography.bodyMedium.lineHeight
    } else {
        MaterialTheme.typography.bodyLarge.lineHeight
    }
    val lineHeightDp = with(LocalDensity.current) {
        if (lineHeight.isSp) lineHeight.toDp() else if (useCompactText) 20.dp else 24.dp
    }
    if (containerHeight != null) {
        val minPadding = 8.dp
        return maxOf(containerHeight, lineHeightDp + minPadding)
    }
    return maxOf(size.minContainerHeight, lineHeightDp + size.verticalPadding * 2)
}

/**
 * Exact vertical top inset that Material 3 [OutlinedTextFieldDefaults.DecorationBox] reserves above its
 * rounded container for the floating label cutout (`bodySmall.lineHeight / 2`, ~`8.dp` at 1.0x font scale).
 * Use inside a `Row(verticalAlignment = Alignment.Top)` so trailing action buttons align flush with
 * [SharedXmTextField]'s top and bottom edges.
 */
@Composable
fun sharedXmTextFieldLabelTopOffset(
    size: SharedFieldSize = SharedFieldSize.Standard,
    containerHeight: Dp? = null,
): Dp {
    val useCompactText = size == SharedFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
    val scale = if (useCompactText) 0.875f else 1f
    val lineHeight = MaterialTheme.typography.bodySmall.lineHeight
    return with(LocalDensity.current) {
        if (lineHeight.isSp) (lineHeight * scale / 2).toDp() else (8.dp * scale)
    }
}

/**
 * Unified cross-platform search bar built directly on [SharedXmTextField] using [SharedFieldSize.Compact] (42dp)
 * by default so search and filter rows sit cleanly alongside top-bar controls and filter chips.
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
    size: SharedFieldSize = SharedFieldSize.Compact,
    containerHeight: Dp? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val topOffset = sharedXmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight)
    val controlHeight = sharedXmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)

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
            size = size,
            containerHeight = containerHeight,
        )

        trailing?.invoke()
    }
}

val SharedInlineControlHeight: Dp = SharedFieldSize.Standard.minContainerHeight

/**
 * Trailing action button matched pixel-for-pixel in height, corner geometry, and optional floating-label
 * top offset to [SharedXmTextField] for the given [size] or explicit [containerHeight].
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
    size: SharedFieldSize = SharedFieldSize.Standard,
    containerHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val shape = RoundedCornerShape(size.cornerRadius)
    val topOffset = if (alignWithLabelField) sharedXmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight) else 0.dp
    val controlHeight = sharedXmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)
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
            .padding(horizontal = if (size == SharedFieldSize.Compact) 14.dp else 18.dp),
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
    size: SharedFieldSize = SharedFieldSize.Standard,
    containerHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val shape = RoundedCornerShape(size.cornerRadius)
    val topOffset = if (alignWithLabelField) sharedXmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight) else 0.dp
    val controlHeight = sharedXmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)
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
            modifier = Modifier.size(if (size == SharedFieldSize.Compact) 18.dp else 20.dp),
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
