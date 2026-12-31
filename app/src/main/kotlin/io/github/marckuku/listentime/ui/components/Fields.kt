package io.github.marckuku.listentime.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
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
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * Standard height/density presets for [XmTextField] and [XmInlineActionButton], matching cross-platform
 * `SharedFieldSize`. Callers can choose a preset via [size] or pass a custom [containerHeight] override.
 */
enum class XmFieldSize(
    val minContainerHeight: Dp,
    val verticalPadding: Dp,
    val horizontalPadding: Dp,
    val cornerRadius: Dp,
) {
    /** Dense 42dp container for search bars, TOC drawers, and inline filter bars. */
    Compact(minContainerHeight = 42.dp, verticalPadding = 9.dp, horizontalPadding = 12.dp, cornerRadius = 12.dp),

    /** Balanced 48dp default container for forms, login rows, dialogs, and settings inputs. */
    Standard(minContainerHeight = 48.dp, verticalPadding = 12.dp, horizontalPadding = 16.dp, cornerRadius = 14.dp),

    /** Roomy 56dp classic Material 3 container when extra prominence is explicitly needed. */
    Large(minContainerHeight = 56.dp, verticalPadding = 16.dp, horizontalPadding = 16.dp, cornerRadius = 16.dp),
}

/**
 * The app's unified global text field: a rounded tonal shape with no outline while empty and at rest.
 * Once it has focus or text it becomes an outlined field, the name moving up into a gap in its top edge.
 *
 * Supports full Material 3 [leadingIcon], [prefix], [suffix], and [trailingIcon] slots, plus configurable
 * container height via [size] ([XmFieldSize.Compact] 42dp / [XmFieldSize.Standard] 48dp / [XmFieldSize.Large] 56dp)
 * or explicit [containerHeight] override.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XmTextField(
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
    size: XmFieldSize = XmFieldSize.Standard,
    containerHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val name = label ?: placeholder
    val example = placeholder.takeIf { label != null }
    val singleLine = maxLines == 1
    val empty = value.isEmpty()
    val rest = if (empty) scheme.surfaceContainerHighest else Color.Transparent

    val interactionSource = remember { MutableInteractionSource() }

    val resolvedHeight = xmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)
    val useCompactText = size == XmFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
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
    val textColor = if (!enabled) scheme.onSurface.copy(alpha = 0.38f) else scheme.onSurface
    val mergedTextStyle = baseTextStyle.merge(TextStyle(color = textColor))
    val cursorColor = if (isError) scheme.error else scheme.primary
    val fieldShape = RoundedCornerShape(size.cornerRadius)
    val labelTop = if (name != null) xmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight) else 0.dp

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

    val iconSize = if (useCompactText) 18.dp else 20.dp
    val clearButtonSize = if (useCompactText) 30.dp else 36.dp
    val clearButton: (@Composable () -> Unit)? = if (singleLine && showClearButton) {
        {
            AnimatedVisibility(
                visible = !empty && enabled,
                enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f),
                exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f),
            ) {
                val clearDesc = stringResource(R.string.action_clear)
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(clearButtonSize)
                        .clip(CircleShape)
                        .quietClickable(
                            role = Role.Button,
                            onClickLabel = clearDesc,
                        ) {
                            onValueChange("")
                            onClear?.invoke()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = XmIcons.Outlined.Cancel,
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
            val lockedHeight = labelTop + resolvedHeight
            XmSingleLineFieldLayout(
                fieldHeight = lockedHeight,
                modifier = modifier,
                field = {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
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

/**
 * State-backed overload of [XmTextField] for [TextFieldState] callers (such as search bars), preserving identical
 * Material 3 tonal/outlined styling, notched floating label, configurable height, and animated clear button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XmTextField(
    state: TextFieldState,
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
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardType: KeyboardType = KeyboardType.Text,
    autoCorrect: Boolean = true,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
    size: XmFieldSize = XmFieldSize.Standard,
    containerHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val name = label ?: placeholder
    val example = placeholder.takeIf { label != null }
    val singleLine = lineLimits == TextFieldLineLimits.SingleLine
    val empty = state.text.isEmpty()
    val rest = if (empty) scheme.surfaceContainerHighest else Color.Transparent

    val interactionSource = remember { MutableInteractionSource() }

    val resolvedHeight = xmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)
    val useCompactText = size == XmFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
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
    val textColor = if (!enabled) scheme.onSurface.copy(alpha = 0.38f) else scheme.onSurface
    val mergedTextStyle = baseTextStyle.merge(TextStyle(color = textColor))
    val cursorColor = if (isError) scheme.error else scheme.primary
    val fieldShape = RoundedCornerShape(size.cornerRadius)
    val labelTop = if (name != null) xmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight) else 0.dp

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

    val iconSize = if (useCompactText) 18.dp else 20.dp
    val clearButtonSize = if (useCompactText) 30.dp else 36.dp
    val clearButton: (@Composable () -> Unit)? = if (singleLine && showClearButton) {
        {
            AnimatedVisibility(
                visible = !empty && enabled,
                enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f),
                exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f),
            ) {
                val clearDesc = stringResource(R.string.action_clear)
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(clearButtonSize)
                        .clip(CircleShape)
                        .quietClickable(
                            role = Role.Button,
                            onClickLabel = clearDesc,
                        ) {
                            state.setTextAndPlaceCursorAtEnd("")
                            onClear?.invoke()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = XmIcons.Outlined.Cancel,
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
            val lockedHeight = labelTop + resolvedHeight
            XmSingleLineFieldLayout(
                fieldHeight = lockedHeight,
                modifier = modifier,
                field = {
                    MaterialTheme(typography = fieldTypography) {
                        BasicTextField(
                            state = state,
                            modifier = Modifier
                                .padding(top = labelTop)
                                .defaultMinSize(
                                    minWidth = OutlinedTextFieldDefaults.MinWidth,
                                    minHeight = resolvedHeight,
                                ),
                            enabled = enabled,
                            textStyle = mergedTextStyle,
                            cursorBrush = SolidColor(cursorColor),
                            lineLimits = lineLimits,
                            keyboardOptions = KeyboardOptions(
                                autoCorrectEnabled = autoCorrect,
                                keyboardType = keyboardType,
                                imeAction = imeAction,
                            ),
                            onKeyboardAction = onImeAction?.let { action -> KeyboardActionHandler { action() } },
                            interactionSource = interactionSource,
                            decorator = OutlinedTextFieldDefaults.decorator(
                                state = state,
                                enabled = enabled,
                                lineLimits = lineLimits,
                                outputTransformation = null,
                                interactionSource = interactionSource,
                                label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                                placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                                leadingIcon = leadingSlot,
                                trailingIcon = resolvedTrailing,
                                prefix = prefix,
                                suffix = suffix,
                                supportingText = null,
                                isError = isError,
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
                            ),
                        )
                    }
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
            MaterialTheme(typography = fieldTypography) {
                BasicTextField(
                    state = state,
                    modifier = modifier
                        .padding(top = labelTop)
                        .defaultMinSize(
                            minWidth = OutlinedTextFieldDefaults.MinWidth,
                            minHeight = resolvedHeight,
                        ),
                    enabled = enabled,
                    textStyle = mergedTextStyle,
                    cursorBrush = SolidColor(cursorColor),
                    lineLimits = lineLimits,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = autoCorrect,
                        keyboardType = keyboardType,
                        imeAction = imeAction,
                    ),
                    onKeyboardAction = onImeAction?.let { action -> KeyboardActionHandler { action() } },
                    interactionSource = interactionSource,
                    decorator = OutlinedTextFieldDefaults.decorator(
                        state = state,
                        enabled = enabled,
                        lineLimits = lineLimits,
                        outputTransformation = null,
                        interactionSource = interactionSource,
                        label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                        leadingIcon = leadingSlot,
                        trailingIcon = resolvedTrailing,
                        prefix = prefix,
                        suffix = suffix,
                        supportingText = supportingText?.let { { Text(it) } },
                        isError = isError,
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
                    ),
                )
            }
        }
    }
}

@Composable
private fun XmSingleLineFieldLayout(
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

/** Deterministic single-line container height for [XmTextField] for [size] or custom [containerHeight]. */
@Composable
internal fun xmTextFieldSingleLineContainerHeight(
    size: XmFieldSize = XmFieldSize.Standard,
    containerHeight: Dp? = null,
): Dp {
    val useCompactText = size == XmFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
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
 */
@Composable
internal fun xmTextFieldLabelTopOffset(
    size: XmFieldSize = XmFieldSize.Standard,
    containerHeight: Dp? = null,
): Dp {
    val useCompactText = size == XmFieldSize.Compact || (containerHeight != null && containerHeight <= 44.dp)
    val scale = if (useCompactText) 0.875f else 1f
    val lineHeight = MaterialTheme.typography.bodySmall.lineHeight
    return with(LocalDensity.current) {
        if (lineHeight.isSp) (lineHeight * scale / 2).toDp() else (8.dp * scale)
    }
}

internal val XmInlineControlHeight: Dp = XmFieldSize.Standard.minContainerHeight

/**
 * Trailing action button matched pixel-for-pixel in height, corner shape, and floating-label top offset
 * to [XmTextField] for the given [size] or custom [containerHeight].
 */
@Composable
fun XmInlineActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    alignWithLabelField: Boolean = true,
    size: XmFieldSize = XmFieldSize.Standard,
    containerHeight: Dp? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSettingsSplicedPalette()
    val shape = RoundedCornerShape(size.cornerRadius)
    val topOffset = if (alignWithLabelField) xmTextFieldLabelTopOffset(size = size, containerHeight = containerHeight) else 0.dp
    val controlHeight = xmTextFieldSingleLineContainerHeight(size = size, containerHeight = containerHeight)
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
            .height(controlHeight)
            .clip(shape)
            .background(container)
            .then(
                if (enabled) {
                    Modifier.pressable(onClick = onClick, role = Role.Button)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = if (size == XmFieldSize.Compact) 14.dp else 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}
