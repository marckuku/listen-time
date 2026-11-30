package io.github.marckuku.listentime.ui.screens

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmColors
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmPreview
import io.github.marckuku.listentime.core.designsystem.XmPreviews
import io.github.marckuku.listentime.settings.AppearanceSettings
import io.github.marckuku.listentime.settings.MaxTextScale
import io.github.marckuku.listentime.settings.MinTextScale
import io.github.marckuku.listentime.settings.ThemeColors
import io.github.marckuku.listentime.settings.ThemeMode
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.components.XmTextField
import io.github.marckuku.listentime.ui.icons.XmIcons
import kotlin.math.roundToInt

/**
 * 外观: the light or dark theme, the accent, pure black surfaces, the text size and, where the system offers them, the
 * wallpaper's colors. Each choice applies as it is made, so the effect shows on this page at once.
 */
@Composable
internal fun AppearanceScreen(settings: AppearanceSettings, onBack: () -> Unit) {
    val state by settings.state.collectAsStateWithLifecycle()
    val preset = ThemeColors.Presets.firstOrNull { it.color == state.seedColor }
    val custom = state.seedColor != null && preset == null
    var editing by rememberSaveable { mutableStateOf(false) }

    BrowsePage(stringResource(R.string.settings_appearance), onBack) {
        SettingsPage {
            SettingsCard {
                SettingsRow(
                    stringResource(R.string.appearance_theme), supporting = stringResource(themeModeHint(state.themeMode)),
                    role = null, trailing = { ThemeChoice(state.themeMode, settings::setThemeMode) },
                )
            }
            // The wallpaper decides every color while it is on, so the accents below it would do nothing.
            val accentEnabled = !state.dynamicColor
            SettingsCard {
                SettingsSection(
                    title = stringResource(R.string.appearance_color),
                    supporting = if (accentEnabled) null else stringResource(R.string.appearance_color_wallpaper),
                ) {
                    AccentChoices(
                        seedColor = state.seedColor,
                        presetIndex = ThemeColors.Presets.indexOf(preset),
                        custom = custom,
                        editing = editing,
                        enabled = accentEnabled,
                        onDefault = { editing = false; settings.setSeedColor(null) },
                        onPreset = { editing = false; settings.setSeedColor(it) },
                        onCustom = { editing = true },
                    )
                }
                if (editing && accentEnabled) {
                    SettingsDivider()
                    ColorEditor(
                        initial = state.seedColor?.let { Color(it) } ?: XmColors.Brand,
                        onApply = { editing = false; settings.setSeedColor(it.toArgb().toLong() and 0xFFFFFFFFL) },
                    )
                }
            }
            SettingsCard {
                SettingsRow(
                    stringResource(R.string.appearance_oled), supporting = stringResource(R.string.appearance_oled_hint),
                    role = Role.Switch, onClick = { settings.setOledBlack(!state.oledBlack) },
                    trailing = { Switch(checked = state.oledBlack, onCheckedChange = null) },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.appearance_wallpaper), supporting = stringResource(R.string.appearance_wallpaper_hint),
                        role = Role.Switch, onClick = { settings.setDynamicColor(!state.dynamicColor) },
                        trailing = { Switch(checked = state.dynamicColor, onCheckedChange = null) },
                    )
                }
            }
            SettingsCard {
                TextSizeChoice(state.textScale, settings::setTextScale)
            }
        }
    }
}

/** A titled block inside a card, for choices that need more than one row. */
@Composable
private fun SettingsSection(title: String, supporting: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (supporting != null) {
            Text(
                supporting, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        content()
    }
}

/** What the theme choice means, and how pure black fits into it. */
private fun themeModeHint(mode: ThemeMode): Int = when (mode) {
    ThemeMode.System -> R.string.appearance_theme_system
    ThemeMode.Light -> R.string.appearance_theme_light
    ThemeMode.Dark -> R.string.appearance_theme_dark
}

/** The size of one of [ThemeChoice]'s three cells, and the gap the moving thumb has to travel across. */
private val ThemeCell = 40.dp
private val ThemeCellGap = 4.dp

/**
 * The three themes as one switch at the end of a row: auto, half circle and moon, the order and icons the system's own
 * dark theme setting uses. The thumb slides to the choice that is in use, so a change reads as movement rather than as
 * one pill turning off and another on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeChoice(mode: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val motion = MaterialTheme.motionScheme
    // No ripple: the thumb already answers the tap, and a glow inside a 40dp cell breaks the switch's shape.
    val interaction = remember { MutableInteractionSource() }
    val cells = ThemeMode.entries
    val index = cells.indexOf(mode)
    // Two pixels of travel per cell, so nothing moves once the system has animations removed.
    // Fast rather than default: the thumb crosses one cell, so a long curve would read as lag.
    val travel = if (rememberAnimationsEnabled()) motion.fastSpatialSpec<Dp>() else snap()
    val x by animateDpAsState((ThemeCell + ThemeCellGap) * index, travel, label = "themeThumb")
    Box(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .selectableGroup().padding(4.dp),
    ) {
        Box(
            Modifier.offset(x = x).shadow(1.dp, CircleShape).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface).size(ThemeCell),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(ThemeCellGap)) {
            cells.forEach { option ->
                val selected = option == mode
                val label = stringResource(themeModeHint(option))
                val tint by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    motion.fastEffectsSpec(), label = "themeIcon",
                )
                Box(
                    Modifier.selectable(
                        selected = selected, interactionSource = interaction, indication = null,
                        role = Role.RadioButton, onClick = { onSelect(option) },
                    ).size(ThemeCell),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when (option) {
                            ThemeMode.System -> XmIcons.Outlined.BrightnessAuto
                            ThemeMode.Light -> XmIcons.Outlined.LightMode
                            ThemeMode.Dark -> XmIcons.Outlined.DarkMode
                        },
                        contentDescription = label, tint = tint,
                    )
                }
            }
        }
    }
}

/** One choice in [AccentChoices]: a color, a name, and what tapping it does. */
private class AccentChoice(
    val color: Color?,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
    /** No color of its own: it opens the editor, drawn as a pencil. */
    val picker: Boolean = false,
)

/** How many accents share a row, and the space between them. */
private const val AccentColumns = 5
private val AccentRowGap = 8.dp

@Composable
private fun AccentChoices(
    seedColor: Long?,
    presetIndex: Int,
    custom: Boolean,
    editing: Boolean,
    onDefault: () -> Unit,
    onPreset: (Long) -> Unit,
    onCustom: () -> Unit,
    enabled: Boolean = true,
) {
    val customColor = seedColor?.takeIf { custom }?.let { Color(it) }
    val choices = listOf(
        AccentChoice(XmColors.Brand, stringResource(ThemeColors.Default.label), seedColor == null, onDefault),
    ) + ThemeColors.Presets.mapIndexed { index, preset ->
        AccentChoice(Color(preset.color!!), stringResource(preset.label), index == presetIndex, onClick = { onPreset(preset.color!!) })
    } + AccentChoice(
        customColor, stringResource(ThemeColors.Custom.label), (custom || editing) && enabled, onCustom,
        picker = customColor == null,
    )
    Column(
        Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(AccentRowGap),
    ) {
        // Equal cells row by row, so the grid lines up whatever the labels say; a short last row keeps its spacing.
        choices.chunked(AccentColumns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AccentRowGap)) {
                row.forEach { choice ->
                    ColorSwatch(choice, Modifier.weight(1f), enabled)
                }
                repeat(AccentColumns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One accent: a circle of its color, checked when it is the one in use, and its name under it. */
@Composable
private fun ColorSwatch(choice: AccentChoice, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    // No ripple here either: the ring and the check mark already say what was chosen.
    val interaction = remember { MutableInteractionSource() }
    val fill = choice.color ?: scheme.surfaceContainerHighest
    // A choice the app cannot use right now still shows its color, dimmed, so the page does not jump as it changes.
    val alpha = if (enabled) 1f else 0.38f
    Column(
        modifier.selectable(
            selected = choice.selected, enabled = enabled, interactionSource = interaction, indication = null,
            role = Role.RadioButton, onClick = choice.onClick,
        ).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(fill.copy(alpha = alpha))
                .then(if (choice.selected) Modifier.border(3.dp, scheme.primary, CircleShape) else Modifier)
                .semantics { contentDescription = choice.label },
            contentAlignment = Alignment.Center,
        ) {
            when {
                choice.picker -> Icon(XmIcons.Outlined.Edit, contentDescription = null, tint = scheme.onSurfaceVariant)
                choice.selected -> Icon(
                    XmIcons.Outlined.Check, contentDescription = null,
                    tint = if (fill.luminance() > 0.5f) Color.Black else Color.White,
                )
            }
        }
        Text(
            choice.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = when {
                choice.selected -> scheme.primary
                enabled -> scheme.onSurfaceVariant
                else -> scheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
        )
    }
}

/** Pick a color on a saturation-brightness plane and a hue slider, or type its value. */
@Composable
private fun ColorEditor(initial: Color, onApply: (Color) -> Unit) {
    val start = remember(initial) { androidHsv(initial) }
    var hue by rememberSaveable(initial) { mutableStateOf(start[0]) }
    var saturation by rememberSaveable(initial) { mutableStateOf(start[1]) }
    var value by rememberSaveable(initial) { mutableStateOf(start[2]) }
    var hex by rememberSaveable(initial) { mutableStateOf(hexOf(Color.hsv(hue, saturation, value))) }
    val draft = Color.hsv(hue, saturation, value)
    val valid = hexRegex.matches(hex)
    Box(Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding, vertical = 12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
            SaturationValuePlane(hue, saturation, value) { x, y ->
                saturation = x
                value = y
                hex = hexOf(Color.hsv(hue, saturation, value))
            }
            HueSlider(hue) { picked ->
                hue = picked
                hex = hexOf(Color.hsv(hue, saturation, value))
            }
            XmTextField(
                value = hex,
                onValueChange = { typed ->
                    hex = typed
                    parseHex(typed)?.let { picked ->
                        val hsv = androidHsv(picked)
                        hue = hsv[0]
                        saturation = hsv[1]
                        value = hsv[2]
                    }
                },
                label = stringResource(R.string.appearance_hex),
                supportingText = stringResource(if (valid || hex.isEmpty()) R.string.appearance_hex_hint else R.string.appearance_hex_error),
                isError = !valid && hex.isNotEmpty(),
                autoCorrect = false,
                modifier = Modifier.fillMaxWidth(),
            )
            PreviewRow(draft)
            Button(onClick = { onApply(draft) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.appearance_color_apply))
            }
        }
    }
}

/** Saturation runs left to right, brightness bottom to top; touching or dragging anywhere picks a color. */
@Composable
private fun SaturationValuePlane(hue: Float, saturation: Float, value: Float, onPick: (Float, Float) -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val full = Color.hsv(hue, 1f, 1f)
    val description = stringResource(R.string.appearance_saturation)
    Box(
        Modifier.size(160.dp).clip(MaterialTheme.shapes.medium)
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pick(down.position, size, onPick)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        pick(change.position, size, onPick)
                        change.consume()
                    }
                }
            }
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, full)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val center = Offset(saturation * this.size.width, (1f - value) * this.size.height)
            drawCircle(Color.White, radius = 8.dp.toPx(), center = center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(Color.Black, radius = 9.5.dp.toPx(), center = center, style = Stroke(width = 1.dp.toPx()))
        }
    }
}

private fun pick(position: Offset, size: IntSize, onPick: (Float, Float) -> Unit) {
    if (size.width == 0 || size.height == 0) return
    onPick(
        (position.x / size.width).coerceIn(0f, 1f),
        (1f - position.y / size.height).coerceIn(0f, 1f),
    )
}

@Composable
private fun HueSlider(hue: Float, onPick: (Float) -> Unit) {
    val rainbow = remember {
        Brush.horizontalGradient(List(13) { Color.hsv(it * 30f, 1f, 1f) })
    }
    val description = stringResource(R.string.appearance_hue)
    Box(Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(rainbow))
        Slider(
            value = hue, onValueChange = onPick, valueRange = 0f..360f,
            colors = SliderDefaults.colors(activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent),
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

/** The accent as it will appear: a chip and a button on the page's own background, light and dark. */
@Composable
private fun PreviewRow(color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
        PreviewSurface(XmColors.Light.background, color, Modifier.weight(1f))
        PreviewSurface(XmColors.Dark.background, color, Modifier.weight(1f))
    }
}

@Composable
private fun PreviewSurface(background: Color, accent: Color, modifier: Modifier = Modifier) {
    val hsv = androidHsv(accent)
    val container = if (background.luminance() > 0.5f) {
        Color.hsv(hsv[0], hsv[1] * 0.25f, 1f)
    } else {
        Color.hsv(hsv[0], hsv[1] * 0.6f, 0.25f)
    }
    val onContainer = if (background.luminance() > 0.5f) {
        Color.hsv(hsv[0], hsv[1], 0.3f)
    } else {
        Color.hsv(hsv[0], hsv[1] * 0.35f, 0.95f)
    }
    val onAccent = if (accent.luminance() > 0.5f) Color.Black else Color.White
    Row(
        modifier.height(56.dp).clip(MaterialTheme.shapes.medium).background(background).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.clip(MaterialTheme.shapes.small).background(container).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                stringResource(R.string.appearance_color_preview), style = MaterialTheme.typography.labelMedium,
                color = onContainer, maxLines = 1,
            )
        }
        Box(Modifier.clip(CircleShape).background(accent).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                stringResource(R.string.appearance_color_apply), style = MaterialTheme.typography.labelMedium,
                color = onAccent, maxLines = 1,
            )
        }
    }
}

@Composable
private fun TextSizeChoice(scale: Float, onChange: (Float) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = XmLayout.PagePadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.appearance_text_size), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.appearance_text_size_value, (scale * 100).roundToInt()),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(value = scale, onValueChange = onChange, valueRange = MinTextScale..MaxTextScale, steps = 13)
        Box(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.appearance_text_preview), style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.appearance_text_size_hint), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val hexRegex = Regex("^#?([a-fA-F0-9]{3}|[a-fA-F0-9]{6})$")

private fun hexOf(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    val value = rgb.toString(16).uppercase().padStart(6, '0')
    return "#$value"
}

private fun parseHex(text: String): Color? {
    if (!hexRegex.matches(text)) return null
    val digits = text.removePrefix("#")
    val full = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
    return Color(("FF$full").toLong(16))
}

private fun androidHsv(color: Color): FloatArray = FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }

@XmPreviews
@Composable
private fun AppearanceScreenPreview() = XmPreview {
    AppearanceScreen(AppearanceSettings(LocalContext.current), onBack = {})
}
