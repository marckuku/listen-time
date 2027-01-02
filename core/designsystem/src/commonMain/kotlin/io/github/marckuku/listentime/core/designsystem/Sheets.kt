package io.github.marckuku.listentime.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch

private val FloatingSheetMaxWidth = 480.dp
private val FloatingSheetShape = RoundedCornerShape(28.dp)

@Composable
@ExperimentalMaterial3Api
fun XmSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    sheetGesturesEnabled: Boolean = true,
    shape: Shape = BottomSheetDefaults.ExpandedShape,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = 0.dp,
    scrimColor: Color = BottomSheetDefaults.ScrimColor,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    floating: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val windowSpec = LocalWindowSpec.current
    val isCompact = windowSpec.widthTier == WindowWidthTier.Compact
    val resolvedMaxWidth = if (floating && sheetMaxWidth == BottomSheetDefaults.SheetMaxWidth) {
        FloatingSheetMaxWidth
    } else {
        sheetMaxWidth
    }
    val horizontalGutter = if (isCompact) 8.dp else XmShadowTokens.ModalGutter
    val modalSheetMaxWidth = if (floating && !isCompact && resolvedMaxWidth != Dp.Unspecified) {
        resolvedMaxWidth + horizontalGutter * 2
    } else {
        resolvedMaxWidth
    }
    XmSheetWindow {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            sheetMaxWidth = modalSheetMaxWidth,
            sheetGesturesEnabled = sheetGesturesEnabled,
            shape = if (floating) RectangleShape else shape,
            containerColor = if (floating) Color.Transparent else containerColor,
            contentColor = contentColor,
            tonalElevation = if (floating) 0.dp else tonalElevation,
            scrimColor = scrimColor,
            dragHandle = if (floating) null else dragHandle,
            contentWindowInsets = if (floating) ({ WindowInsets(0, 0, 0, 0) }) else contentWindowInsets,
            properties = properties,
        ) {
            XmSheetTextScale {
                if (floating) {
                    val scheme = MaterialTheme.colorScheme
                    val isDark = scheme.surface.luminance() < 0.5f
                    val topRim = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.94f)
                    val borderStroke = BorderStroke(
                        0.5.dp,
                        if (isDark) Color.White.copy(alpha = 0.10f) else scheme.outlineVariant.copy(alpha = 0.45f),
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(
                                contentWindowInsets().only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical),
                            )
                            .padding(horizontal = horizontalGutter)
                            .padding(top = 16.dp, bottom = if (isCompact) 12.dp else 16.dp)
                            .xmShadow(XmShadowLevel.Modal, FloatingSheetShape, darkOverride = isDark),
                        shape = FloatingSheetShape,
                        color = containerColor,
                        contentColor = contentColor,
                        tonalElevation = tonalElevation,
                        shadowElevation = 0.dp,
                        border = borderStroke,
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .drawWithContent {
                                    drawContent()
                                    val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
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
                } else {
                    content()
                }
            }
        }
    }
}

/**
 * Right-anchored floating glass side sheet for large-screen list/queue panels (`400dp` wide, 28dp rounded corners,
 * specular top rim, scrim dismissal, and full text-scale alignment).
 */
@Composable
fun XmSideSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 400.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(containerColor),
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val topRim = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.94f)
    val borderStroke = BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.10f) else scheme.outlineVariant.copy(alpha = 0.45f),
    )
    val animated = rememberPlatformAnimationsEnabled()
    val slideOffsetPx = with(LocalDensity.current) { 56.dp.toPx() }
    val progress = remember { Animatable(if (animated) 0f else 1f) }
    val scope = rememberCoroutineScope()
    val latestDismiss by rememberUpdatedState(onDismissRequest)
    var dismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (animated) {
            progress.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    val dismissWithAnimation: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            if (animated) {
                scope.launch {
                    try {
                        progress.animateTo(0f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
                    } finally {
                        latestDismiss()
                    }
                }
            } else {
                latestDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = dismissWithAnimation,
        properties = platformFullBleedDialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        XmSheetTextScale {
            val p = progress.value.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismissWithAnimation,
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Surface(
                    modifier = modifier
                        .width(width)
                        .fillMaxHeight()
                        .graphicsLayer {
                            alpha = p
                            translationX = (1f - p) * slideOffsetPx
                        }
                        .xmShadow(XmShadowLevel.Modal, FloatingSheetShape, darkOverride = isDark)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = FloatingSheetShape,
                    color = containerColor,
                    contentColor = contentColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = borderStroke,
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawContent()
                                val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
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
        }
    }
}

/**
 * Unified v4.0 floating glass dialog card (`28.dp` rounded neutral surface, hairline border, specular top rim,
 * crisp typography) whose text follows the size picked in 设置.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XmAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
    maxWidth: Dp = 380.dp,
) {
    val windowSpec = LocalWindowSpec.current
    val resolvedMaxWidth = (windowSpec.widthDp - 48.dp).coerceIn(280.dp, maxWidth)
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val defaultShape = AlertDialogDefaults.shape
    val defaultContainer = AlertDialogDefaults.containerColor
    val resolvedShape = if (shape == defaultShape) FloatingSheetShape else shape
    val resolvedContainer = if (containerColor == defaultContainer) {
        if (isDark) Color(0xFF1C1F26) else Color.White
    } else {
        containerColor
    }
    val topRim = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.94f)
    val borderStroke = BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.10f) else scheme.outlineVariant.copy(alpha = 0.45f),
    )

    val animated = rememberPlatformAnimationsEnabled()
    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animated) {
            progress.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = platformAlertDialogProperties(properties),
    ) {
        XmSheetTextScale {
            val p = progress.value.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .then(
                        if (properties.dismissOnClickOutside) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismissRequest,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = modifier
                        .widthIn(min = 280.dp, max = resolvedMaxWidth)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val s = 0.96f + 0.04f * p
                            scaleX = s
                            scaleY = s
                            alpha = p
                        }
                        .xmShadow(XmShadowLevel.Modal, resolvedShape, darkOverride = isDark)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = resolvedShape,
                    color = resolvedContainer,
                    contentColor = contentColorFor(resolvedContainer),
                    tonalElevation = if (containerColor == defaultContainer) 0.dp else tonalElevation,
                    shadowElevation = 0.dp,
                    border = borderStroke,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                drawContent()
                                val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
                                val y = 0.75.dp.toPx()
                                drawLine(
                                    color = topRim,
                                    start = Offset(inset, y),
                                    end = Offset(size.width - inset, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                contentAlignment = Alignment.Center,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides iconContentColor) {
                                    icon()
                                }
                            }
                        }
                        if (title != null) {
                            CompositionLocalProvider(LocalContentColor provides titleContentColor) {
                                ProvideTextStyle(
                                    MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        lineHeight = 23.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(if (icon != null) Alignment.CenterHorizontally else Alignment.Start),
                                    ) {
                                        title()
                                    }
                                }
                            }
                        }
                        if (text != null) {
                            CompositionLocalProvider(LocalContentColor provides textContentColor) {
                                ProvideTextStyle(
                                    MaterialTheme.typography.bodyMedium.copy(
                                        lineHeight = 20.sp,
                                    ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f, fill = false),
                                    ) {
                                        text()
                                    }
                                }
                            }
                        }
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            dismissButton?.invoke()
                            confirmButton()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Landscape-native floating glass modal for rich multi-section desktop / tablet workflows
 * (AI model picker, thinking config, transcript settings & glossary, TTS & cast managers, smart purify).
 * Adapts smoothly to [LocalWindowSpec] so wide desktop windows use comfortable horizontal proportions
 * without cramming content into a narrow phone-width alert box.
 */
@Composable
fun XmModalDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 560.dp,
    maxHeight: Dp = 640.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    verticalSpacing: Dp = 12.dp,
    containerColor: Color = Color.Unspecified,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val windowSpec = LocalWindowSpec.current
    val resolvedMaxWidth = (windowSpec.widthDp - 48.dp).coerceIn(300.dp, maxWidth)
    val resolvedMaxHeight = ((windowSpec.heightDp - 56.dp) * 0.94f).coerceIn(280.dp, maxHeight)
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val resolvedContainer = if (containerColor == Color.Unspecified) {
        if (isDark) Color(0xFF1C1F26) else Color.White
    } else {
        containerColor
    }
    val topRim = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.94f)
    val borderStroke = BorderStroke(
        0.5.dp,
        if (isDark) Color.White.copy(alpha = 0.10f) else scheme.outlineVariant.copy(alpha = 0.45f),
    )

    val animated = rememberPlatformAnimationsEnabled()
    val progress = remember { Animatable(if (animated) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animated) {
            progress.animateTo(1f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = platformAlertDialogProperties(properties),
    ) {
        XmSheetTextScale {
            val p = progress.value.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (properties.dismissOnClickOutside) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onDismissRequest,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = modifier
                        .widthIn(min = 300.dp, max = resolvedMaxWidth)
                        .heightIn(max = resolvedMaxHeight)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val s = 0.97f + 0.03f * p
                            scaleX = s
                            scaleY = s
                            alpha = p
                        }
                        .xmShadow(XmShadowLevel.Modal, FloatingSheetShape, darkOverride = isDark)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = FloatingSheetShape,
                    color = resolvedContainer,
                    contentColor = contentColorFor(resolvedContainer),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = borderStroke,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithContent {
                                drawContent()
                                val inset = 24.dp.toPx().coerceAtMost(size.width / 4f)
                                val y = 0.75.dp.toPx()
                                drawLine(
                                    color = topRim,
                                    start = Offset(inset, y),
                                    end = Offset(size.width - inset, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                            .padding(contentPadding),
                        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                        content = content,
                    )
                }
            }
        }
    }
}
