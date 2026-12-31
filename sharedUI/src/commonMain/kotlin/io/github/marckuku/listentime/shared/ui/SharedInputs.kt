package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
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

    val fieldModifier = modifier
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
                IconButton(onClick = { onValueChange("") }) {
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

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = fieldModifier,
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
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = autoCorrect,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = rest,
            disabledContainerColor = rest,
            errorContainerColor = Color.Transparent,
            unfocusedBorderColor = if (empty) Color.Transparent else scheme.outline,
            disabledBorderColor = if (empty) Color.Transparent else scheme.onSurface.copy(alpha = 0.12f),
        ),
    )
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
 * Cross-platform parity of Android `SearchFieldRow` (`SearchScreen.kt` + `desktop.md` §2.4):
 * crisp pill-shaped neutral search bar with leading search icon, optional back button, animated `Cancel` clear icon,
 * automatic focus-tracker registration, and hardware Enter submission.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val motion = MaterialTheme.motionScheme
    val animated = rememberPlatformAnimationsEnabled()
    var focused by remember { mutableStateOf(false) }

    val borderColor = animateSharedColor(
        if (focused) scheme.primary.copy(alpha = 0.72f) else scheme.outlineVariant.copy(alpha = 0.35f),
        label = "searchBarBorder",
    )
    val bgColor = animateSharedColor(
        if (focused) palette.raisedSurface else palette.cardSurface,
        label = "searchBarBg",
    )

    Row(
        modifier = modifier
            .widthIn(max = XmLayout.ContentWidth)
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = SharedIcons.Outlined.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                )
            }
        }

        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }, onDone = { onSubmit() }),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 42.dp)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { focused = it.hasFocus }
                .trackSharedTextInputFocus()
                .onEnterKeySubmit(onSubmit = onSubmit),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .clip(CircleShape)
                        .background(bgColor)
                        .border(if (focused) 1.2.dp else 0.6.dp, borderColor, CircleShape)
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = if (focused) scheme.primary else scheme.onSurfaceVariant,
                    )

                    Box(
                        modifier = Modifier.weight(1f).padding(vertical = 9.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }

                    AnimatedVisibility(
                        visible = query.isNotEmpty(),
                        enter = if (animated) {
                            fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.65f)
                        } else {
                            fadeIn(snap())
                        },
                        exit = if (animated) {
                            fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.65f)
                        } else {
                            fadeOut(snap())
                        },
                    ) {
                        IconButton(
                            onClick = {
                                onQueryChange("")
                                onClear?.invoke()
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = SharedIcons.Outlined.Cancel,
                                contentDescription = stringResource(Res.string.action_clear),
                                modifier = Modifier.size(18.dp),
                                tint = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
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
            .height(SharedInlineControlHeight)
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
            .size(SharedInlineControlHeight)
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
