package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmShadowLevel
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmShadow
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import kotlin.math.abs
import kotlin.math.roundToInt

/** Applies tabular numerals (`tnum`) so ranks, counts, durations, speeds, and percentages align cleanly. */
fun TextStyle.sharedTabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Text-aligned hairline divider used in media lists (`ui.md` §2.1). */
@Composable
fun SharedMediaHairlineDivider(
    startIndent: Dp = 0.dp,
    modifier: Modifier = Modifier,
    endIndent: Dp = 0.dp,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    )
}

/**
 * Top-level mode heading switcher matching Android `ModeSwitch` (`ui.md` §4.1–4.2):
 * borderless headings where the active mode is bold onSurface and inactive modes sit quiet, zero Material ripple.
 */
@Composable
fun <T> SharedModeSwitch(
    items: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val active = item == selected
            val color = animateSharedColor(
                if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                label = "sharedModeColor",
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .sharedQuietSelectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(item) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(item),
                    color = color,
                    style = textStyle,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val TabStripHeight = 40.dp
private val TabStripSpacing = 20.dp
private val TabIndicatorWidth = 20.dp
private val TabIndicatorHeight = 2.5.dp

/** Left-aligned UI v4.0 tab strip with smooth pill indicator and zero ripple (matches Android `ScrollingDetailTabs`). */
@Composable
fun SharedScrollingTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 0.dp),
    showDivider: Boolean = true,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selected, labels.size) {
        if (selected in labels.indices) listState.animateScrollToItem(selected)
    }
    Column(modifier.fillMaxWidth()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(TabStripHeight),
            state = listState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(TabStripSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(labels, key = { index, label -> "$index:$label" }) { index, label ->
                val active = index == selected
                val scheme = MaterialTheme.colorScheme
                val color = animateSharedColor(if (active) scheme.primary else scheme.onSurfaceVariant, "sharedTabColor")
                val indicatorWidth = animateSharedDp(if (active) TabIndicatorWidth else 0.dp, "sharedTabIndicator")
                val indicatorColor = animateSharedColor(
                    if (active) scheme.primary else scheme.primary.copy(alpha = 0f),
                    "sharedTabIndicatorColor",
                )
                Column(
                    modifier = Modifier
                        .height(TabStripHeight)
                        .sharedQuietSelectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = label,
                        color = color,
                        style = MaterialTheme.typography.titleSmall.sharedTabular().copy(fontSize = 14.5.sp),
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .width(indicatorWidth)
                            .height(TabIndicatorHeight)
                            .clip(CircleShape)
                            .background(indicatorColor),
                    )
                }
            }
        }
        if (showDivider) {
            SharedMediaHairlineDivider()
        }
    }
}

/**
 * Equal-width sliding segmented control with raised spring-animated thumb (matches Android `SlidingSegments`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedSlidingSegments(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = labels.size.coerceAtLeast(1),
) {
    if (labels.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val rows = labels.chunked(columns)
    val shape = if (rows.size == 1) CircleShape else RoundedCornerShape(18.dp)
    val thumbShape = if (rows.size == 1) CircleShape else RoundedCornerShape(14.dp)
    val height = with(LocalDensity.current) {
        maxOf(38.dp, MaterialTheme.typography.labelLarge.lineHeight.toDp() + 12.dp)
    }
    val spec = if (rememberPlatformAnimationsEnabled()) {
        MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    } else {
        snap()
    }
    val safeSelected = selected.coerceIn(0, labels.lastIndex)
    val x = animateFloatAsState((safeSelected % columns).toFloat(), spec, label = "sharedSegX")
    val y = animateFloatAsState((safeSelected / columns).toFloat(), spec, label = "sharedSegY")

    Surface(modifier.fillMaxWidth(), shape = shape, color = palette.softSurface) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(4.dp)) {
            val width = maxWidth / columns
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset((width.toPx() * x.value).roundToInt(), (height.toPx() * y.value).roundToInt())
                    }
                    .width(width)
                    .height(height),
                color = palette.raisedSurface,
                shape = thumbShape,
                border = BorderStroke(0.5.dp, scheme.outlineVariant.copy(alpha = 0.42f)),
            ) {}
            Column(Modifier.fillMaxWidth().selectableGroup()) {
                rows.forEachIndexed { r, options ->
                    Row(Modifier.fillMaxWidth()) {
                        options.forEachIndexed { c, label ->
                            val index = r * columns + c
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(height)
                                    .sharedQuietSelectable(
                                        selected = index == safeSelected,
                                        role = Role.RadioButton,
                                        onClick = { onSelect(index) },
                                    )
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val fraction = (1f - abs(x.value - c) - abs(y.value - r)).coerceIn(0f, 1f)
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (index == safeSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = lerp(scheme.onSurfaceVariant, scheme.onSurface, fraction),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Circular static Liquid Glass icon button for top bars (matches Android `TopGlassIconButton`).
 */
@Composable
fun SharedTopGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
) {
    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val animatedTint = animateSharedColor(tint, "sharedTopGlassTint")
    val isOled = palette.isDark && scheme.background == Color.Black
    val glassBrush = if (palette.isDark) {
        val base = if (isOled) Color(0xFF1A1D24) else Color(0xFF232730)
        Brush.verticalGradient(listOf(base.copy(alpha = 0.92f), base.copy(alpha = 0.78f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF6F7F9).copy(alpha = 0.84f)))
    }
    val edgeBrush = if (active) {
        Brush.verticalGradient(listOf(scheme.primary.copy(alpha = 0.55f), scheme.primary.copy(alpha = 0.25f)))
    } else if (palette.isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.45f)))
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .sharedPressable(onClick = onClick, role = Role.Button, onClickLabel = contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = palette.isDark)
                .clip(CircleShape)
                .background(glassBrush)
                .border(0.6.dp, edgeBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(19.dp),
                tint = animatedTint,
            )
        }
    }
}

/**
 * Grouped static Liquid Glass capsule for top bars holding 2–3 secondary actions (matches Android `TopGlassActionCapsule`).
 */
@Composable
fun SharedTopGlassActionCapsule(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val isOled = palette.isDark && scheme.background == Color.Black
    val glassBrush = if (palette.isDark) {
        val base = if (isOled) Color(0xFF1A1D24) else Color(0xFF232730)
        Brush.verticalGradient(listOf(base.copy(alpha = 0.92f), base.copy(alpha = 0.78f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF6F7F9).copy(alpha = 0.84f)))
    }
    val edgeBrush = if (palette.isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.45f)))
    }
    Box(
        modifier = modifier.heightIn(min = 44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = palette.isDark)
                .clip(CircleShape)
                .background(glassBrush)
                .border(0.6.dp, edgeBrush, CircleShape)
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            content = content,
        )
    }
}

@Composable
fun SharedTopGlassCapsuleAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val animatedTint = animateSharedColor(tint, "sharedCapsuleActionTint")
    Box(
        modifier = Modifier
            .size(34.dp)
            .sharedPressable(onClick = onClick, role = Role.Button, onClickLabel = contentDescription, hoverShape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(19.dp),
            tint = animatedTint,
        )
    }
}

/** Static Liquid Glass pill selector (used for music source switcher & player quality pill). */
@Composable
fun SharedGlassPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxWidth: Dp = 148.dp,
    trailingIcon: ImageVector? = SharedIcons.Filled.ArrowDropDown,
) {
    val palette = rememberSharedSettingsPalette()
    val scheme = MaterialTheme.colorScheme
    val isOled = palette.isDark && scheme.background == Color.Black
    val glassBrush = if (palette.isDark) {
        val base = if (isOled) Color(0xFF1A1D24) else Color(0xFF232730)
        Brush.verticalGradient(listOf(base.copy(alpha = 0.92f), base.copy(alpha = 0.78f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF6F7F9).copy(alpha = 0.84f)))
    }
    val edgeBrush = if (palette.isDark) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)))
    } else {
        Brush.verticalGradient(listOf(Color.White, scheme.outlineVariant.copy(alpha = 0.45f)))
    }
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .alpha(if (enabled) 1f else 0.72f)
            .sharedPressable(onClick = onClick, enabled = enabled, role = Role.Button),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .height(36.dp)
                .xmShadow(XmShadowLevel.Subtle, CircleShape, darkOverride = palette.isDark)
                .clip(CircleShape)
                .background(glassBrush)
                .border(0.6.dp, edgeBrush, CircleShape)
                .padding(start = 12.dp, end = if (trailingIcon != null) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Calm, restrained filter chip matching Android `BrowsePillChip` (`ui.md` §2.1):
 * neutral soft container at rest, light primary-tinted container + primary text when selected (never heavy solid green fill).
 */
@Composable
fun SharedBrowseChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Tab,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val selectedBg = scheme.primary
        .copy(alpha = if (palette.isDark) 0.22f else 0.12f)
        .compositeOver(scheme.background)
    val bg = animateSharedColor(
        if (selected) selectedBg else palette.softSurface,
        label = "sharedChipBg",
    )
    val fg = animateSharedColor(
        if (selected) scheme.primary else scheme.onSurfaceVariant,
        label = "sharedChipFg",
    )
    val border = animateSharedColor(
        if (selected) scheme.primary.copy(alpha = 0.35f) else scheme.primary.copy(alpha = 0f),
        label = "sharedChipBorder",
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(0.75.dp, border, CircleShape)
            .sharedQuietSelectable(selected = selected, role = role, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Blurred cover atmosphere backdrop matching Android `DetailArtworkBackdrop` (`ui.md` §2.2 & §2.3):
 * decodes artwork at a lightweight 128px downsampled size before blurring and fading seamlessly into the
 * page surface, drastically reducing GPU texture/shader cost across Desktop, Android, and iOS.
 * Restricted exclusively to detail headers and fullscreen players.
 */
@Composable
fun SharedDetailArtworkBackdrop(
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    fadeStartEdge: Boolean = false,
) {
    val surface = MaterialTheme.colorScheme.background
    Box(modifier.clipToBounds()) {
        if (!artworkUrl.isNullOrBlank()) {
            SharedArtworkImage(
                url = artworkUrl,
                shape = RectangleShape,
                decodeSizePx = 128,
                crossfade = false,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 4.dp)
                    .blur(24.dp),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to surface.copy(alpha = 0.62f),
                            0.52f to surface.copy(alpha = 0.86f),
                            0.92f to surface,
                            1f to surface,
                        ),
                    ),
            )
            if (fadeStartEdge) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to surface,
                                0.08f to surface.copy(alpha = 0.45f),
                                0.22f to surface.copy(alpha = 0f),
                            ),
                        ),
                )
            }
        }
    }
}
