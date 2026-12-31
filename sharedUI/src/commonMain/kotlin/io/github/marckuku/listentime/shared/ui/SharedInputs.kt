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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_clear
import org.jetbrains.compose.resources.stringResource

/**
 * Cross-platform parity of Android `XmTextField` (`Fields.kt` + `desktop.md` §2.4):
 * - Quiet tonal rounded shape (`MaterialTheme.shapes.large`, no outline) while empty and unfocused;
 * - Outlined with floating label once focused or non-empty;
 * - Animated scale+fade `Cancel` clear icon on single-line fields;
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
    trailingIcon: (@Composable () -> Unit)? = null,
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

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = fieldModifier,
        enabled = enabled,
        label = name?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        placeholder = example?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = trailingIcon ?: if (singleLine) {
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
        } else null,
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
                .onFocusChanged { focused = it.isFocused }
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

val SharedInlineControlHeight = 48.dp
val SharedInlineControlShape = RoundedCornerShape(16.dp)

/**
 * Single-line inline input specifically designed to sit side-by-side with [SharedInlineActionButton]:
 * both share exact height ([SharedInlineControlHeight]) and corner geometry ([SharedInlineControlShape])
 * with zero floating-label vertical offset.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedInlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    autoCorrect: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val animated = rememberPlatformAnimationsEnabled()
    var focused by remember { mutableStateOf(false) }
    val empty = value.isEmpty()

    // Visual parity with SharedXmTextField / XmTextField (desktop.md §2.4):
    // quiet borderless tonal container while empty & unfocused; crisp outline when focused, non-empty, or error.
    val borderColor = animateSharedColor(
        when {
            isError -> scheme.error
            focused -> scheme.primary
            !empty -> scheme.outline
            else -> Color.Transparent
        },
        label = "inlineFieldBorder",
    )
    val bgColor = animateSharedColor(
        if (empty && !focused && !isError) scheme.surfaceContainerHighest else Color.Transparent,
        label = "inlineFieldBg",
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        visualTransformation = visualTransformation,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(if (isError) scheme.error else scheme.primary),
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = autoCorrect,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
        modifier = modifier
            .height(SharedInlineControlHeight)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .trackSharedTextInputFocus()
            .then(
                if (onImeAction != null) {
                    Modifier.onEnterKeySubmit(enabled = enabled, onSubmit = onImeAction)
                } else {
                    Modifier
                },
            ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(SharedInlineControlShape)
                    .background(bgColor)
                    .border(if (focused || isError) 1.5.dp else 1.dp, borderColor, SharedInlineControlShape)
                    .padding(start = if (leadingIcon != null) 12.dp else 14.dp, end = 6.dp)
                    .alpha(if (enabled) 1f else 0.55f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = when {
                            isError -> scheme.error
                            focused -> scheme.primary
                            else -> scheme.onSurfaceVariant
                        },
                    )
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (empty) {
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
                    visible = !empty && enabled,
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
                        onClick = { onValueChange("") },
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
}

/**
 * Trailing action button matched pixel-for-pixel in height ([SharedInlineControlHeight]) and
 * shape ([SharedInlineControlShape]) to [SharedInlineTextField].
 */
@Composable
fun SharedInlineActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    icon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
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
            .height(SharedInlineControlHeight)
            .clip(SharedInlineControlShape)
            .background(container)
            .then(
                if (enabled) {
                    Modifier.sharedPressable(hoverShape = SharedInlineControlShape, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp),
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

/** Square icon-only action button matched to [SharedInlineControlHeight] for comment/send rows. */
@Composable
fun SharedInlineIconActionButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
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
            .size(SharedInlineControlHeight)
            .clip(SharedInlineControlShape)
            .background(container)
            .then(
                if (enabled) {
                    Modifier.sharedPressable(hoverShape = SharedInlineControlShape, onClick = onClick)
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
