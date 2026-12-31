package io.github.marckuku.listentime.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlinx.coroutines.launch
import kotlin.math.abs

private val CollapsedRailWidth = 74.dp
private val ExpandedRailWidth = 208.dp
private val FloatingRailShape = RoundedCornerShape(22.dp)
private val RailItemShape = RoundedCornerShape(14.dp)

private data class TabletRailItemRect(val rootTopPx: Float, val heightPx: Float)

/**
 * Tablet and large-screen floating static Liquid Glass side navigation rail.
 *
 * Geometry, grouping (primary content / history / footer Me), icon semantics, single sliding
 * Liquid Glass active thumb with fluid spring stretch, and spring expansion match `SharedNavigationRail`
 * across desktop and iPadOS. Never displays global Ximalaya account identity.
 */
@Composable
internal fun TabletNavigationRail(
    destinations: List<Destination>,
    selected: Destination,
    onSelect: (Destination) -> Unit,
    expanded: Boolean,
    canExpand: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animate = rememberAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isDark = colors.background.luminance() < 0.5f
    val isOled = colors.background == Color.Black

    val railColor = when {
        isOled -> Color(0xFF0E1014)
        isDark -> Color(0xFF161920)
        else -> Color(0xFFF3F5F8)
    }
    val borderColor = when {
        isOled -> Color.White.copy(alpha = 0.12f)
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> colors.outlineVariant.copy(alpha = 0.42f)
    }
    val topRim = if (isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.96f)
    val sectionDividerColor = colors.outlineVariant.copy(alpha = if (isDark) 0.24f else 0.36f)

    val effectiveExpanded = expanded && canExpand
    val expandFraction by animateFloatAsState(
        targetValue = if (effectiveExpanded) 1f else 0f,
        animationSpec = if (animate) motion.defaultSpatialSpec() else snap(),
        label = "tabletRailExpandFraction",
    )
    val cardWidth = CollapsedRailWidth + (ExpandedRailWidth - CollapsedRailWidth) * expandFraction
    val showExpandedLayout = expandFraction >= 0.45f
    val layoutAlpha = if (showExpandedLayout) {
        ((expandFraction - 0.45f) / 0.35f).coerceIn(0f, 1f)
    } else {
        ((0.45f - expandFraction) / 0.35f).coerceIn(0f, 1f)
    }

    val primaryItems = remember(destinations) {
        destinations.filter { it == Destination.Discover || it == Destination.Music || it == Destination.Book }
    }
    val secondaryItems = remember(destinations) {
        destinations.filter { it == Destination.Library }
    }
    val footerItems = remember(destinations) {
        destinations.filter { it == Destination.Me }
    }

    var trackRootTopPx by remember { mutableFloatStateOf(Float.NaN) }
    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    var secondaryDividerRootYPx by remember { mutableFloatStateOf(Float.NaN) }
    var footerDividerRootYPx by remember { mutableFloatStateOf(Float.NaN) }
    val itemRects = remember { mutableStateMapOf<Destination, TabletRailItemRect>() }
    LaunchedEffect(destinations) {
        val valid = destinations.toSet()
        itemRects.keys.retainAll(valid)
        if (primaryItems.isEmpty() || secondaryItems.isEmpty()) secondaryDividerRootYPx = Float.NaN
        if (footerItems.isEmpty()) footerDividerRootYPx = Float.NaN
    }

    val selectedRect = itemRects[selected]
    val targetTopPx = if (selectedRect != null && !trackRootTopPx.isNaN()) {
        val raw = selectedRect.rootTopPx - trackRootTopPx
        val maxTop = (trackHeightPx - selectedRect.heightPx).coerceAtLeast(0f)
        if (trackHeightPx > 0f) raw.coerceIn(0f, maxTop) else raw.coerceAtLeast(0f)
    } else {
        null
    }
    val targetHeightPx = selectedRect?.heightPx

    val thumbTopAnim = remember { Animatable(0f) }
    val thumbHeightAnim = remember { Animatable(0f) }
    var trackedSelection by remember { mutableStateOf<Destination?>(null) }

    LaunchedEffect(selected, targetTopPx, targetHeightPx, animate) {
        if (targetTopPx == null || targetHeightPx == null) return@LaunchedEffect
        val isFirstLayout = trackedSelection == null
        val selectionChanged = trackedSelection != null && trackedSelection != selected
        trackedSelection = selected
        when {
            isFirstLayout || !animate -> {
                thumbTopAnim.snapTo(targetTopPx)
                thumbHeightAnim.snapTo(targetHeightPx)
            }
            selectionChanged || thumbTopAnim.isRunning -> {
                launch { thumbTopAnim.animateTo(targetTopPx, motion.defaultSpatialSpec()) }
                launch { thumbHeightAnim.animateTo(targetHeightPx, motion.fastSpatialSpec()) }
            }
            else -> {
                thumbTopAnim.snapTo(targetTopPx)
                thumbHeightAnim.snapTo(targetHeightPx)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(cardWidth + 16.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)
                .xmShadow(XmShadowLevel.Subtle, FloatingRailShape, darkOverride = isDark),
            shape = FloatingRailShape,
            color = railColor,
            shadowElevation = 0.dp,
            border = BorderStroke(0.5.dp, borderColor),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        val inset = 18.dp.toPx().coerceAtMost(size.width / 4f)
                        val y = 0.75.dp.toPx()
                        drawLine(
                            color = topRim,
                            start = Offset(inset, y),
                            end = Offset(size.width - inset, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    .padding(
                        horizontal = if (showExpandedLayout) 10.dp else 7.dp,
                        vertical = 12.dp,
                    )
                    .selectableGroup(),
                horizontalAlignment = if (showExpandedLayout) Alignment.Start else Alignment.CenterHorizontally,
            ) {
                TabletRailHeader(
                    expanded = showExpandedLayout,
                    canExpand = canExpand,
                    contentAlpha = layoutAlpha,
                    isDark = isDark,
                    onToggleExpanded = onToggleExpanded,
                )

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            trackRootTopPx = coords.positionInRoot().y
                            trackHeightPx = coords.size.height.toFloat()
                        }
                        .drawBehind {
                            if (trackRootTopPx.isNaN()) return@drawBehind
                            val insetPx = (if (showExpandedLayout) 10.dp else 12.dp).toPx()
                            val strokePx = 0.5.dp.toPx()
                            if (!secondaryDividerRootYPx.isNaN()) {
                                val y = secondaryDividerRootYPx - trackRootTopPx
                                if (y in 0f..size.height) {
                                    drawLine(
                                        color = sectionDividerColor,
                                        start = Offset(insetPx, y),
                                        end = Offset(size.width - insetPx, y),
                                        strokeWidth = strokePx,
                                    )
                                }
                            }
                            if (!footerDividerRootYPx.isNaN()) {
                                val y = footerDividerRootYPx - trackRootTopPx
                                if (y in 0f..size.height) {
                                    drawLine(
                                        color = sectionDividerColor,
                                        start = Offset(insetPx, y),
                                        end = Offset(size.width - insetPx, y),
                                        strokeWidth = strokePx,
                                    )
                                }
                            }
                        },
                ) {
                    if (trackedSelection != null && thumbHeightAnim.value > 0.5f) {
                        val thumbHeightDp = with(density) { thumbHeightAnim.value.toDp() }
                        TabletRailSlidingThumb(
                            heightDp = thumbHeightDp,
                            expanded = showExpandedLayout,
                            contentAlpha = layoutAlpha,
                            isDark = isDark,
                            isOled = isOled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val speedDpPerSec = if (animate) abs(thumbTopAnim.velocity) / density.density else 0f
                                    val stretchNorm = (speedDpPerSec / (speedDpPerSec + 850f)).coerceIn(0f, 1f)
                                    translationY = thumbTopAnim.value
                                    scaleY = 1f + stretchNorm * 0.24f
                                    scaleX = 1f - stretchNorm * 0.055f
                                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                                },
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = if (showExpandedLayout) Alignment.Start else Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = if (showExpandedLayout) Alignment.Start else Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            primaryItems.forEach { destination ->
                                key(destination) {
                                    TabletRailItem(
                                        destination = destination,
                                        active = destination == selected,
                                        expanded = showExpandedLayout,
                                        contentAlpha = layoutAlpha,
                                        isDark = isDark,
                                        onPositioned = { rootTop, height ->
                                            itemRects[destination] = TabletRailItemRect(rootTop, height)
                                        },
                                        onSelect = { onSelect(destination) },
                                    )
                                }
                            }

                            if (secondaryItems.isNotEmpty()) {
                                if (primaryItems.isNotEmpty()) {
                                    Spacer(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(17.dp)
                                            .onGloballyPositioned { coords ->
                                                secondaryDividerRootYPx =
                                                    coords.positionInRoot().y + coords.size.height / 2f
                                            },
                                    )
                                }
                                secondaryItems.forEach { destination ->
                                    key(destination) {
                                        TabletRailItem(
                                            destination = destination,
                                            active = destination == selected,
                                            expanded = showExpandedLayout,
                                            contentAlpha = layoutAlpha,
                                            isDark = isDark,
                                            onPositioned = { rootTop, height ->
                                                itemRects[destination] = TabletRailItemRect(rootTop, height)
                                            },
                                            onSelect = { onSelect(destination) },
                                        )
                                    }
                                }
                            }
                        }

                        if (footerItems.isNotEmpty()) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(17.dp)
                                    .onGloballyPositioned { coords ->
                                        footerDividerRootYPx =
                                            coords.positionInRoot().y + coords.size.height / 2f
                                    },
                            )
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (showExpandedLayout) Alignment.Start else Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                footerItems.forEach { destination ->
                                    key(destination) {
                                        TabletRailItem(
                                            destination = destination,
                                            active = destination == selected,
                                            expanded = showExpandedLayout,
                                            contentAlpha = layoutAlpha,
                                            isDark = isDark,
                                            onPositioned = { rootTop, height ->
                                                itemRects[destination] = TabletRailItemRect(rootTop, height)
                                            },
                                            onSelect = { onSelect(destination) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletRailSlidingThumb(
    heightDp: androidx.compose.ui.unit.Dp,
    expanded: Boolean,
    contentAlpha: Float,
    isDark: Boolean,
    isOled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val glassFill = remember(isDark, isOled, colors.primary) {
        when {
            isOled -> Brush.verticalGradient(
                listOf(Color(0xFF212630), Color(0xFF181C24)),
            )
            isDark -> Brush.verticalGradient(
                listOf(Color(0xFF2A303C), Color(0xFF212631)),
            )
            else -> Brush.verticalGradient(
                listOf(Color.White, Color(0xFFFBFBFD)),
            )
        }
    }
    val edgeBrush = remember(isDark, colors.outlineVariant) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f)),
            )
        } else {
            Brush.verticalGradient(
                listOf(Color.White, colors.outlineVariant.copy(alpha = 0.44f)),
            )
        }
    }
    val topRim = if (isDark) Color.White.copy(alpha = 0.22f) else Color.White

    Box(
        modifier = modifier
            .height(heightDp)
            .xmShadow(XmShadowLevel.Subtle, RailItemShape, darkOverride = isDark)
            .clip(RailItemShape)
            .background(glassFill)
            .border(0.6.dp, edgeBrush, RailItemShape)
            .drawWithContent {
                drawContent()
                val inset = 12.dp.toPx().coerceAtMost(size.width / 4f)
                val y = 0.75.dp.toPx()
                drawLine(
                    color = topRim,
                    start = Offset(inset, y),
                    end = Offset(size.width - inset, y),
                    strokeWidth = 1.dp.toPx(),
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (expanded) {
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
                    .width(3.dp)
                    .height(16.dp)
                    .alpha(contentAlpha)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
        }
    }
}

@Composable
private fun TabletRailHeader(
    expanded: Boolean,
    canExpand: Boolean,
    contentAlpha: Float,
    isDark: Boolean,
    onToggleExpanded: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .padding(start = 6.dp, end = 2.dp)
                .alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            TabletRailBrandBadge(isDark = isDark)
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (canExpand) {
                TabletRailToggleButton(
                    expanded = true,
                    isDark = isDark,
                    onClick = onToggleExpanded,
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .alpha(contentAlpha),
            contentAlignment = Alignment.Center,
        ) {
            if (canExpand) {
                TabletRailToggleButton(
                    expanded = false,
                    isDark = isDark,
                    onClick = onToggleExpanded,
                )
            } else {
                TabletRailBrandBadge(isDark = isDark)
            }
        }
    }
}

@Composable
private fun TabletRailBrandBadge(isDark: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(colors.primary.copy(alpha = if (isDark) 0.18f else 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = XmIcons.BrandMark,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun TabletRailToggleButton(
    expanded: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animated = rememberAnimationsEnabled()
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animated) 0.94f else 1f,
        animationSpec = if (animated) MaterialTheme.motionScheme.fastEffectsSpec() else snap(),
        label = "tabletRailToggleScale",
    )
    val bg = animateUiColor(
        if (hovered) colors.onSurface.copy(alpha = if (isDark) 0.09f else 0.06f) else Color.Transparent,
        label = "tabletRailToggleBg",
    )
    val tint = animateUiColor(
        if (hovered) colors.onSurface else colors.onSurfaceVariant,
        label = "tabletRailToggleTint",
    )
    Box(
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (expanded) XmIcons.Outlined.LeftPanelClose else XmIcons.Outlined.LeftPanelOpen,
            contentDescription = stringResource(
                if (expanded) R.string.nav_rail_collapse else R.string.nav_rail_expand,
            ),
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun TabletRailItem(
    destination: Destination,
    active: Boolean,
    expanded: Boolean,
    contentAlpha: Float,
    isDark: Boolean,
    onPositioned: (rootTopPx: Float, heightPx: Float) -> Unit,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animated = rememberAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && animated) 0.97f else 1f,
        animationSpec = if (animated) motion.fastEffectsSpec() else snap(),
        label = "tabletRailPress",
    )
    val tint = animateUiColor(
        when {
            active -> colors.primary
            hovered -> colors.onSurface
            else -> colors.onSurfaceVariant
        },
        label = "tabletRailTint",
    )
    val hoverBg = animateUiColor(
        if (!active && hovered) colors.onSurface.copy(alpha = if (isDark) 0.07f else 0.045f) else Color.Transparent,
        label = "tabletRailHoverBg",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onPositioned(coords.positionInRoot().y, coords.size.height.toFloat())
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RailItemShape)
            .background(hoverBg)
            .pointerHoverIcon(PointerIcon.Hand)
            .hoverable(interaction),
    ) {
        if (expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .selectable(
                        selected = active,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = onSelect,
                    )
                    .padding(start = 18.dp, end = 12.dp)
                    .alpha(contentAlpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (active) destination.selectedIcon else destination.icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = tint,
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = stringResource(destination.label),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .selectable(
                        selected = active,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = onSelect,
                    )
                    .padding(vertical = 6.dp, horizontal = 3.dp)
                    .alpha(contentAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            ) {
                Icon(
                    imageVector = if (active) destination.selectedIcon else destination.icon,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = tint,
                )
                Text(
                    text = stringResource(destination.label),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = tint,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
