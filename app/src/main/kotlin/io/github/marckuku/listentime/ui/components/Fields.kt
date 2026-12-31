package io.github.marckuku.listentime.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * The app's unified global text field: a rounded tonal shape with no outline while empty and at rest.
 * Once it has focus or text it becomes an outlined field, the name moving up into a gap in its top edge.
 *
 * Supports full Material 3 [leadingIcon], [prefix], [suffix], and [trailingIcon] slots.
 * A field given only a [placeholder] uses it as that name; given both, the [placeholder] is the example shown under
 * the [label]. A one-line field without its own [trailingIcon] gets a clear button once there is text (or alongside
 * [trailingIcon] when [showClearButton] is explicitly true).
 */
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
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val name = label ?: placeholder
    val example = placeholder.takeIf { label != null }
    val singleLine = maxLines == 1
    val empty = value.isEmpty()
    // Empty and at rest it is a quiet tonal shape; once the name sits in the outline the fill clears, so the gap behind
    // the name stays clean.
    val rest = if (empty) scheme.surfaceContainerHighest else Color.Transparent

    val clearButton: (@Composable () -> Unit)? = if (singleLine && showClearButton) {
        {
            AnimatedVisibility(
                visible = !empty && enabled,
                enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f),
                exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f),
            ) {
                IconButton(
                    onClick = {
                        onValueChange("")
                        onClear?.invoke()
                    },
                ) {
                    Icon(XmIcons.Outlined.Cancel, stringResource(R.string.action_clear))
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
        val labelTop = if (name != null) xmTextFieldLabelTopOffset() else 0.dp
        val lockedHeight = labelTop + xmTextFieldSingleLineContainerHeight()
        val supportingColor = when {
            isError -> scheme.error
            !enabled -> scheme.onSurface.copy(alpha = 0.38f)
            else -> scheme.onSurfaceVariant
        }
        XmSingleLineFieldLayout(
            fieldHeight = lockedHeight,
            modifier = modifier,
            field = {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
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
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = autoCorrect, keyboardType = keyboardType, imeAction = imeAction),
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
            modifier = modifier,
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
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = autoCorrect, keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
            colors = fieldColors,
        )
    }
}

/**
 * State-backed overload of [XmTextField] for [TextFieldState] callers (such as search bars), preserving identical
 * Material 3 tonal/outlined styling, notched floating label, and animated clear button.
 */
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
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val name = label ?: placeholder
    val example = placeholder.takeIf { label != null }
    val singleLine = lineLimits == TextFieldLineLimits.SingleLine
    val empty = state.text.isEmpty()
    val rest = if (empty) scheme.surfaceContainerHighest else Color.Transparent

    val clearButton: (@Composable () -> Unit)? = if (singleLine && showClearButton) {
        {
            AnimatedVisibility(
                visible = !empty && enabled,
                enter = fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f),
                exit = fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f),
            ) {
                IconButton(
                    onClick = {
                        state.setTextAndPlaceCursorAtEnd("")
                        onClear?.invoke()
                    },
                ) {
                    Icon(XmIcons.Outlined.Cancel, stringResource(R.string.action_clear))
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
        val labelTop = if (name != null) xmTextFieldLabelTopOffset() else 0.dp
        val lockedHeight = labelTop + xmTextFieldSingleLineContainerHeight()
        val supportingColor = when {
            isError -> scheme.error
            !enabled -> scheme.onSurface.copy(alpha = 0.38f)
            else -> scheme.onSurfaceVariant
        }
        XmSingleLineFieldLayout(
            fieldHeight = lockedHeight,
            modifier = modifier,
            field = {
                OutlinedTextField(
                    state = state,
                    enabled = enabled,
                    label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                    placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
                    leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
                    prefix = prefix,
                    suffix = suffix,
                    trailingIcon = resolvedTrailing,
                    supportingText = null,
                    isError = isError,
                    lineLimits = lineLimits,
                    shape = MaterialTheme.shapes.large,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = autoCorrect,
                        keyboardType = keyboardType,
                        imeAction = imeAction,
                    ),
                    onKeyboardAction = onImeAction?.let { action -> KeyboardActionHandler { action() } },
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
            state = state,
            modifier = modifier,
            enabled = enabled,
            label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
            prefix = prefix,
            suffix = suffix,
            trailingIcon = resolvedTrailing,
            supportingText = supportingText?.let { { Text(it) } },
            isError = isError,
            lineLimits = lineLimits,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = autoCorrect,
                keyboardType = keyboardType,
                imeAction = imeAction,
            ),
            onKeyboardAction = onImeAction?.let { action -> KeyboardActionHandler { action() } },
            colors = fieldColors,
        )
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

/** Deterministic single-line container height for [XmTextField] (`56.dp` at 1.0x, scaling with font scale). */
@Composable
internal fun xmTextFieldSingleLineContainerHeight(): Dp {
    val lineHeight = MaterialTheme.typography.bodyLarge.lineHeight
    val lineHeightDp = with(LocalDensity.current) {
        if (lineHeight.isSp) lineHeight.toDp() else 24.dp
    }
    return maxOf(OutlinedTextFieldDefaults.MinHeight, lineHeightDp + 32.dp)
}

/**
 * Exact vertical top inset that Material 3 [OutlinedTextField] reserves above its rounded container
 * for the floating label cutout (`bodySmall.lineHeight / 2`, ~`8.dp` at 1.0x font scale).
 */
@Composable
internal fun xmTextFieldLabelTopOffset(): Dp {
    val lineHeight = MaterialTheme.typography.bodySmall.lineHeight
    return with(LocalDensity.current) {
        if (lineHeight.isSp) (lineHeight / 2).toDp() else 8.dp
    }
}

internal val XmInlineControlHeight: Dp = OutlinedTextFieldDefaults.MinHeight

/**
 * Trailing action button matched pixel-for-pixel in height ([OutlinedTextFieldDefaults.MinHeight], `56.dp`),
 * corner shape (`MaterialTheme.shapes.large`), and floating-label top offset to [XmTextField].
 */
@Composable
fun XmInlineActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    alignWithLabelField: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSettingsSplicedPalette()
    val shape = MaterialTheme.shapes.large
    val topOffset = if (alignWithLabelField) xmTextFieldLabelTopOffset() else 0.dp
    val controlHeight = xmTextFieldSingleLineContainerHeight()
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
            .padding(horizontal = 18.dp),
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
