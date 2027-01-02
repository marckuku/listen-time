package io.github.marckuku.listentime.shared.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.settings_action_clear_cache
import io.github.marckuku.listentime.shared.generated.resources.settings_action_done
import io.github.marckuku.listentime.shared.generated.resources.settings_cache_limit_dialog_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_cache_limit_dialog_hint_unknown
import io.github.marckuku.listentime.shared.generated.resources.settings_cache_limit_pill
import io.github.marckuku.listentime.shared.generated.resources.settings_cache_percent
import io.github.marckuku.listentime.shared.generated.resources.settings_cache_used_ratio
import org.jetbrains.compose.resources.stringResource

/** Visual tone for 36×36 rounded icon badges inside UI v4.0 M3 Expressive spliced settings rows. */
enum class SharedSettingsTone {
    Neutral,
    Listen,
    Music,
    Book,
    Amber,
    Danger,
}

data class SharedSettingsPalette(
    val isDark: Boolean,
    val cardSurface: Color,
    val softSurface: Color,
    val raisedSurface: Color,
    val dangerSoft: Color,
    val listenBg: Color,
    val listenFg: Color,
    val musicBg: Color,
    val musicFg: Color,
    val bookBg: Color,
    val bookFg: Color,
    val neutralBg: Color,
    val neutralFg: Color,
    val amberBg: Color,
    val amberFg: Color,
) {
    fun badgeBg(tone: SharedSettingsTone): Color = when (tone) {
        SharedSettingsTone.Listen -> listenBg
        SharedSettingsTone.Music -> musicBg
        SharedSettingsTone.Book -> bookBg
        SharedSettingsTone.Neutral -> neutralBg
        SharedSettingsTone.Amber -> amberBg
        SharedSettingsTone.Danger -> dangerSoft
    }

    @Composable
    fun badgeFg(tone: SharedSettingsTone): Color = when (tone) {
        SharedSettingsTone.Listen -> listenFg
        SharedSettingsTone.Music -> musicFg
        SharedSettingsTone.Book -> bookFg
        SharedSettingsTone.Neutral -> neutralFg
        SharedSettingsTone.Amber -> amberFg
        SharedSettingsTone.Danger -> MaterialTheme.colorScheme.error
    }
}

@Composable
fun rememberSharedSettingsPalette(): SharedSettingsPalette {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val isOled = isDark && scheme.background == Color.Black
    return remember(isDark, isOled) {
        if (isDark) {
            SharedSettingsPalette(
                isDark = true,
                cardSurface = if (isOled) Color(0xFF14161A) else Color(0xFF1A1C20),
                softSurface = if (isOled) Color(0xFF1E2026) else Color(0xFF24272E),
                raisedSurface = if (isOled) Color(0xFF202329) else Color(0xFF252830),
                dangerSoft = Color(0xFF3A1C1D),
                listenBg = Color(0xFF163634),
                listenFg = Color(0xFF7BE0D5),
                musicBg = Color(0xFF3A221A),
                musicFg = Color(0xFFFFA485),
                bookBg = Color(0xFF1E2642),
                bookFg = Color(0xFF9CB5FF),
                neutralBg = Color(0xFF262A32),
                neutralFg = Color(0xFFABB3BF),
                amberBg = Color(0xFF362914),
                amberFg = Color(0xFFF5C56B),
            )
        } else {
            SharedSettingsPalette(
                isDark = false,
                cardSurface = Color(0xFFF5F6F8),
                softSurface = Color(0xFFEAEDF1),
                raisedSurface = Color.White,
                dangerSoft = Color(0xFFFDEAEA),
                listenBg = Color(0xFFDFF1EE),
                listenFg = Color(0xFF006A65),
                musicBg = Color(0xFFFBE8E0),
                musicFg = Color(0xFFB84B27),
                bookBg = Color(0xFFE3EAFB),
                bookFg = Color(0xFF3952A8),
                neutralBg = Color(0xFFE9ECF0),
                neutralFg = Color(0xFF4D5562),
                amberBg = Color(0xFFF9ECD2),
                amberFg = Color(0xFF9E6200),
            )
        }
    }
}

private val SplicedOuterRadius = 18.dp
private val SplicedInnerRadius = 5.dp
private val SplicedItemGap = 2.5.dp
private val SettingsRowMinHeight = 54.dp

fun sharedSplicedItemShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) SplicedOuterRadius else SplicedInnerRadius
    val bottom = if (index == count - 1) SplicedOuterRadius else SplicedInnerRadius
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

class SharedSplicedGroupScope {
    internal val items = mutableListOf<@Composable (Shape) -> Unit>()

    fun item(content: @Composable (Shape) -> Unit) {
        items.add(content)
    }
}

/**
 * UI v4.0 M3 Expressive spliced settings group (`ui.md` §2.1 & §6.4):
 * clean neutral cards separated by crisp 2.5dp canvas gaps, 18dp outer corners and 5dp inner corners.
 */
@Composable
fun SharedSplicedSettingsGroup(
    label: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable SharedSplicedGroupScope.() -> Unit,
) {
    val scope = SharedSplicedGroupScope()
    scope.content()
    if (scope.items.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp, bottom = 7.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SplicedItemGap),
        ) {
            val total = scope.items.size
            scope.items.forEachIndexed { index, itemBlock ->
                itemBlock(sharedSplicedItemShape(index, total))
            }
        }
    }
}

@Composable
fun SharedSettingsToneBadge(
    icon: ImageVector,
    tone: SharedSettingsTone = SharedSettingsTone.Neutral,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    val bg = animateSharedColor(palette.badgeBg(tone), "sharedBadgeBg")
    val fg = animateSharedColor(palette.badgeFg(tone), "sharedBadgeFg")
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = fg,
        )
    }
}

/**
 * 36×36 circular avatar badge matching Android `SettingsAvatarBadge` (`ui.md` §6.4),
 * used for the Ximalaya account entry inside Listen settings.
 */
@Composable
fun SharedSettingsAvatarBadge(
    initial: String?,
    url: String? = null,
    fallbackIcon: ImageVector = SharedIcons.Outlined.Person,
    tone: SharedSettingsTone = SharedSettingsTone.Listen,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    val bg = animateSharedColor(palette.badgeBg(tone), "sharedAvatarBg")
    val fg = animateSharedColor(palette.badgeFg(tone), "sharedAvatarFg")
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        val glyph = initial?.trim()?.take(1)?.uppercase().orEmpty()
        if (glyph.isNotEmpty()) {
            Text(
                text = glyph,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = fg,
            )
        }
        if (!url.isNullOrBlank()) {
            SharedArtworkImage(
                url = url,
                shape = CircleShape,
                fallbackIcon = fallbackIcon,
                fallbackIconSize = 18.dp,
                decodeSizePx = 128,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/**
 * Compact 46×26 tactile M3 Expressive switch matching Android `XmSwitch` (`ui.md` §2.1 & `desktop.md` §1)
 * with zero Material ripple and spring thumb transition.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedXmSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val palette = rememberSharedSettingsPalette()
    val animate = rememberPlatformAnimationsEnabled()
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 19.dp else 14.dp,
        animationSpec = if (animate) motion.fastSpatialSpec() else snap(),
        label = "sharedXmSwitchSize",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = if (animate) motion.fastSpatialSpec() else snap(),
        label = "sharedXmSwitchOffset",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) scheme.primary else palette.softSurface,
        animationSpec = if (animate) motion.fastEffectsSpec() else snap(),
        label = "sharedXmSwitchTrack",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) scheme.onPrimary else scheme.outline,
        animationSpec = if (animate) motion.fastEffectsSpec() else snap(),
        label = "sharedXmSwitchThumb",
    )
    val borderColor = if (checked) Color.Transparent else scheme.outline
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .alpha(if (enabled) 1f else 0.48f)
            .clip(CircleShape)
            .background(trackColor)
            .then(if (checked) Modifier else Modifier.border(1.5.dp, borderColor, CircleShape))
            .then(
                if (onCheckedChange != null) {
                    Modifier.sharedQuietToggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = onCheckedChange,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
fun SharedSettingsPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    neutral: Boolean = false,
    primary: Boolean = false,
    trailingIcon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val bg: Color
    val fg: Color
    when {
        primary -> {
            bg = scheme.primary
            fg = scheme.onPrimary
        }
        danger -> {
            bg = palette.dangerSoft
            fg = scheme.error
        }
        neutral -> {
            bg = palette.softSurface
            fg = scheme.onSurface
        }
        else -> {
            bg = scheme.primaryContainer
            fg = scheme.onPrimaryContainer
        }
    }
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.48f)
            .clip(CircleShape)
            .background(bg)
            .sharedPressable(onClick = onClick, enabled = enabled, role = Role.Button)
            .heightIn(min = 32.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = fg,
            )
        }
    }
}

@Composable
fun SharedSplicedSettingsRow(
    shape: Shape,
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: SharedSettingsTone = SharedSettingsTone.Neutral,
    leading: (@Composable () -> Unit)? = null,
    statusDotColor: Color? = null,
    supporting: String? = null,
    supportingMaxLines: Int = 2,
    endValue: String? = null,
    endValueColor: Color? = null,
    showChevron: Boolean = false,
    showDropdownCaret: Boolean = false,
    enabled: Boolean = true,
    checked: Boolean? = null,
    selected: Boolean = false,
    role: Role? = if (checked != null) Role.Switch else Role.Button,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val hoverInteraction = remember { MutableInteractionSource() }
    val hovered by hoverInteraction.collectIsHoveredAsState()

    val clickModifier = when {
        onClick == null -> Modifier
        checked != null -> Modifier.sharedQuietToggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = { onClick() },
        )
        else -> Modifier.sharedQuietClickable(
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
    }

    val selectedContainerColor = scheme.primary
        .copy(alpha = if (palette.isDark) 0.16f else 0.10f)
        .compositeOver(scheme.background)
    val containerColor = animateSharedColor(
        when {
            selected -> selectedContainerColor
            hovered && onClick != null && enabled -> palette.softSurface
            else -> palette.cardSurface
        },
        label = "sharedSplicedRowBg",
    )
    val titleColor = animateSharedColor(
        if (selected) scheme.primary else scheme.onSurface,
        label = "sharedSplicedRowTitle",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.hoverable(hoverInteraction) else Modifier),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickModifier)
                .heightIn(min = SettingsRowMinHeight)
                .alpha(if (enabled) 1f else 0.48f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                leading != null -> leading()
                icon != null -> SharedSettingsToneBadge(icon = icon, tone = tone)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (statusDotColor != null) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusDotColor),
                        )
                    }
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!supporting.isNullOrBlank()) {
                    Text(
                        text = supporting,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = supportingMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                trailing != null -> trailing()
                else -> {
                    if (endValue != null || showChevron || showDropdownCaret) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (endValue != null) {
                                Text(
                                    text = endValue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = endValueColor ?: scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (showDropdownCaret) {
                                Icon(
                                    imageVector = SharedIcons.Filled.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = scheme.onSurfaceVariant,
                                )
                            } else if (showChevron) {
                                Icon(
                                    imageVector = SharedIcons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

data class SharedChoiceOption<T>(
    val value: T,
    val label: String,
    val supporting: String? = null,
    val icon: ImageVector? = null,
)

@Composable
fun SharedSettingsRadioDot(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val borderColor = animateSharedColor(if (selected) scheme.primary else scheme.outline, "sharedRadioBorder")
    val dotSize = animateSharedDp(if (selected) 9.dp else 0.dp, "sharedRadioDot")
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (dotSize > 0.5.dp) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(scheme.primary),
            )
        }
    }
}

@Composable
fun SharedSettingsChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    icon: ImageVector? = null,
    tabular: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val selectedRowBg = scheme.primaryContainer
        .copy(alpha = 0.55f)
        .compositeOver(palette.cardSurface)
    val rowBg = animateSharedColor(
        if (selected) selectedRowBg else palette.cardSurface,
        "sharedChoiceRowBg",
    )
    val iconTint = animateSharedColor(if (selected) scheme.primary else scheme.onSurfaceVariant, "sharedChoiceIcon")
    val labelColor = animateSharedColor(if (selected) scheme.primary else scheme.onSurface, "sharedChoiceLabel")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .sharedQuietSelectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = iconTint)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = if (tabular) MaterialTheme.typography.bodyMedium.sharedTabular() else MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SharedSettingsRadioDot(selected = selected)
    }
}

@Composable
fun <T> SharedSettingsChoiceDialog(
    title: String,
    options: List<SharedChoiceOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    supporting: String? = null,
    tabular: Boolean = false,
    dismissOnSelect: Boolean = true,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = null,
) {
    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!supporting.isNullOrBlank()) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                options.forEach { option ->
                    SharedSettingsChoiceRow(
                        label = option.label,
                        selected = option.value == selected,
                        supporting = option.supporting,
                        icon = option.icon,
                        tabular = tabular,
                        onClick = {
                            onSelect(option.value)
                            if (dismissOnSelect) onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}

/**
 * Reusable M3 Expressive storage card + cap selector modal matching Android `StorageUsageSplicedCard` (`ui.md` §6.4).
 * Never renders a fake 0% fill while [usedBytes] is still loading (< 0).
 */
@Composable
fun SharedStorageUsageSplicedCard(
    shape: Shape,
    title: String,
    supporting: String,
    dialogTitle: String,
    usedBytes: Long,
    limitBytes: Long,
    limits: List<Long>,
    formatSize: (Long) -> String,
    onSelectLimit: (Long) -> Unit,
    onClear: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    var open by rememberSaveable { mutableStateOf(false) }

    val knownUsage = usedBytes >= 0L
    val limitText = formatSize(limitBytes)
    val usedText = if (knownUsage) formatSize(usedBytes) else ""
    val ratio = if (knownUsage && limitBytes > 0L) (usedBytes.toFloat() / limitBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (ratio * 100f).toInt().coerceIn(0, 100)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharedQuietClickable(role = Role.Button, onClick = { open = true })
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedSettingsToneBadge(icon = SharedIcons.Outlined.Storage, tone = SharedSettingsTone.Amber)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = supporting,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SharedSettingsPillButton(
                    label = stringResource(Res.string.settings_cache_limit_pill, limitText),
                    neutral = true,
                    trailingIcon = SharedIcons.Filled.ArrowDropDown,
                    onClick = { open = true },
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (knownUsage) {
                            stringResource(Res.string.settings_cache_used_ratio, usedText, limitText)
                        } else {
                            stringResource(Res.string.settings_cache_limit_pill, limitText)
                        },
                        fontSize = 11.5.sp,
                        color = scheme.onSurfaceVariant,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                    if (knownUsage) {
                        Text(
                            text = stringResource(Res.string.settings_cache_percent, pct),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariant,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface),
                ) {
                    if (knownUsage && ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(ratio.coerceAtLeast(0.02f))
                                .clip(CircleShape)
                                .background(scheme.primary),
                        )
                    }
                }
            }
        }
    }

    if (open) {
        SharedSettingsChoiceDialog(
            title = dialogTitle,
            supporting = if (knownUsage) {
                stringResource(Res.string.settings_cache_limit_dialog_hint, usedText)
            } else {
                stringResource(Res.string.settings_cache_limit_dialog_hint_unknown)
            },
            options = limits.map { option ->
                SharedChoiceOption(value = option, label = formatSize(option))
            },
            selected = limitBytes,
            onSelect = onSelectLimit,
            onDismiss = { open = false },
            tabular = true,
            dismissOnSelect = false,
            dismissButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.settings_action_clear_cache),
                    danger = true,
                    enabled = usedBytes != 0L,
                    onClick = {
                        onClear()
                        open = false
                    },
                )
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.settings_action_done),
                    primary = true,
                    onClick = { open = false },
                )
            },
        )
    }
}

/**
 * Full-width segmented settings card matching Android `QualitySegmentedCard` (`ui.md` §6.4):
 * header row with 36×36 badge above, full-width [SharedSlidingSegments] below that wraps to 2×2
 * automatically on narrow widths or large font scales when [wrapFourToTwoByTwo] is enabled.
 */
@Composable
fun SharedSegmentedSettingsCard(
    shape: Shape,
    icon: ImageVector,
    tone: SharedSettingsTone,
    title: String,
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    wrapFourToTwoByTwo: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val fontScale = LocalDensity.current.fontScale
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = palette.cardSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedSettingsToneBadge(icon = icon, tone = tone)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!supporting.isNullOrBlank()) {
                        Text(
                            text = supporting,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = scheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp),
            ) {
                val columns = if (wrapFourToTwoByTwo && labels.size == 4 && maxWidth < (312f * fontScale).dp) 2 else labels.size
                SharedSlidingSegments(
                    labels = labels,
                    selected = selected,
                    onSelect = onSelect,
                    columns = columns,
                )
            }
        }
    }
}
