package io.github.marckuku.listentime.ui.screens

import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmColors
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.XmPreview
import io.github.marckuku.listentime.core.designsystem.XmPreviews
import io.github.marckuku.listentime.settings.AppearanceSettings
import io.github.marckuku.listentime.settings.ThemeColors
import io.github.marckuku.listentime.settings.ThemeMode
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.FloatingSheet
import io.github.marckuku.listentime.ui.components.FloatingSheetHeader
import io.github.marckuku.listentime.ui.components.SettingsTone
import io.github.marckuku.listentime.ui.components.SplicedSettingsGroup
import io.github.marckuku.listentime.ui.components.SplicedSettingsRow
import io.github.marckuku.listentime.ui.components.XmSwitch
import io.github.marckuku.listentime.ui.components.XmTextField
import io.github.marckuku.listentime.ui.components.animateUiColor
import io.github.marckuku.listentime.ui.components.quietSelectable
import io.github.marckuku.listentime.ui.components.rememberSettingsSplicedPalette
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * 外观与主题: 3-state miniature UI comparison, OLED black dark surfaces, 10-swatch palette + custom color editor,
 * wallpaper colors when supported, and independent app font scaling.
 */
@Composable
internal fun AppearanceScreen(settings: AppearanceSettings, onBack: () -> Unit) {
    val state by settings.state.collectAsStateWithLifecycle()
    val preset = ThemeColors.Presets.firstOrNull { it.color == state.seedColor }
    val custom = state.seedColor != null && preset == null
    var editing by rememberSaveable { mutableStateOf(false) }
    var sizing by rememberSaveable { mutableStateOf(false) }
    val palette = rememberSettingsSplicedPalette()

    if (editing && !state.dynamicColor) {
        ColorEditorSheet(
            initial = state.seedColor?.let { Color(it) } ?: XmColors.Brand,
            onApply = { settings.setSeedColor(it.toArgb().toLong() and 0xFFFFFFFFL) },
            onDismiss = { editing = false },
        )
    }
    BrowsePage(stringResource(R.string.settings_appearance), onBack) {
        SettingsPage {
            SplicedSettingsGroup(R.string.appearance_section_mode) {
                item { shape ->
                    ThemeSampleCard(
                        shape = shape,
                        mode = state.themeMode,
                        onSelect = settings::setThemeMode,
                    )
                }
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.appearance_oled),
                        icon = XmIcons.Outlined.DarkMode,
                        tone = SettingsTone.Neutral,
                        supporting = stringResource(R.string.appearance_oled_hint),
                        checked = state.oledBlack,
                        onClick = { settings.setOledBlack(!state.oledBlack) },
                        trailing = { XmSwitch(checked = state.oledBlack, onCheckedChange = null) },
                    )
                }
            }

            // The wallpaper decides every color while it is on, so the manual palette below reads as dimmed.
            val accentEnabled = !state.dynamicColor
            SplicedSettingsGroup(R.string.appearance_section_accent) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item { shape ->
                        SplicedSettingsRow(
                            shape = shape,
                            title = stringResource(R.string.appearance_wallpaper),
                            icon = XmIcons.Outlined.AutoAwesome,
                            tone = SettingsTone.Listen,
                            supporting = stringResource(R.string.appearance_wallpaper_hint),
                            checked = state.dynamicColor,
                            onClick = { settings.setDynamicColor(!state.dynamicColor) },
                            trailing = { XmSwitch(checked = state.dynamicColor, onCheckedChange = null) },
                        )
                    }
                }
                item { shape ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = shape,
                        color = palette.cardSurface,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (!accentEnabled) {
                                Text(
                                    text = stringResource(R.string.appearance_color_wallpaper),
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AccentChoices(
                                seedColor = state.seedColor,
                                presetIndex = ThemeColors.Presets.indexOf(preset),
                                custom = custom,
                                enabled = accentEnabled,
                                onDefault = { editing = false; settings.setSeedColor(null) },
                                onPreset = { editing = false; settings.setSeedColor(it) },
                                onCustom = { editing = true },
                            )
                        }
                    }
                }
            }

            SplicedSettingsGroup(R.string.appearance_section_text) {
                item { shape ->
                    SplicedSettingsRow(
                        shape = shape,
                        title = stringResource(R.string.appearance_text_size),
                        icon = XmIcons.Outlined.TextFields,
                        tone = SettingsTone.Amber,
                        supporting = stringResource(R.string.appearance_text_size_hint_short),
                        endValue = stringResource(R.string.appearance_text_size_value, textSizePercent(state.textScale)),
                        showChevron = true,
                        onClick = { sizing = true },
                    )
                }
            }

            if (sizing) {
                AppearanceTextSizeSheet(
                    scale = state.textScale,
                    onScale = settings::setTextScale,
                    onDismiss = { sizing = false },
                )
            }
        }
    }
}

/** Three miniature UI previews comparing System, Light, and Dark on a single row. */
@Composable
private fun ThemeSampleCard(
    shape: Shape,
    mode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSettingsSplicedPalette()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = palette.cardSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemeMode.entries.forEach { option ->
                val selected = option == mode
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .quietSelectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val ringColor = animateUiColor(if (selected) scheme.primary else scheme.primary.copy(alpha = 0f), "themeModeRing")
                    val labelColor = animateUiColor(if (selected) scheme.primary else scheme.onSurfaceVariant, "themeModeLabel")
                    val outerRing = Modifier
                        .border(2.5.dp, ringColor, RoundedCornerShape(14.dp))
                        .padding(3.dp)
                    Box(modifier = outerRing.fillMaxWidth()) {
                        ThemeMiniScene(option, scheme.primary, Modifier.fillMaxWidth().height(68.dp))
                    }
                    Text(
                        text = stringResource(themeModeHint(option)),
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeMiniScene(mode: ThemeMode, accent: Color, modifier: Modifier = Modifier) {
    val lightBg = Color(0xFFF3F6F5)
    val darkBg = Color(0xFF14191D)
    val lightCard = Color.White
    val darkCard = Color(0xFF232C32)
    val lightBar = Color(0xFFE6EDED)
    val darkBar = Color(0xFF1E262B)
    val sceneShape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .clip(sceneShape)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), sceneShape),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (mode) {
                ThemeMode.Light -> drawRect(lightBg)
                ThemeMode.Dark -> drawRect(darkBg)
                ThemeMode.System -> {
                    drawRect(lightBg, size = androidx.compose.ui.geometry.Size(w * 0.5f, h))
                    drawRect(darkBg, topLeft = Offset(w * 0.5f, 0f), size = androidx.compose.ui.geometry.Size(w * 0.5f, h))
                }
            }
            val cr = 5.dp.toPx()
            drawRoundRect(
                color = accent.copy(alpha = 0.88f),
                topLeft = Offset(w * 0.1f, h * 0.17f),
                size = androidx.compose.ui.geometry.Size(w * 0.34f, h * 0.15f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cr, cr),
            )
            val cardColor = if (mode == ThemeMode.Dark) darkCard else lightCard
            drawRoundRect(
                color = cardColor,
                topLeft = Offset(w * 0.1f, h * 0.41f),
                size = androidx.compose.ui.geometry.Size(w * 0.8f, h * 0.19f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cr, cr),
            )
            val barColor = if (mode == ThemeMode.Dark) darkBar else lightBar
            drawRoundRect(
                color = barColor,
                topLeft = Offset(w * 0.1f, h * 0.67f),
                size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.15f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cr, cr),
            )
        }
    }
}

/** What the theme choice means, and how pure black fits into it. */
private fun themeModeHint(mode: ThemeMode): Int = when (mode) {
    ThemeMode.System -> R.string.appearance_theme_system
    ThemeMode.Light -> R.string.appearance_theme_light
    ThemeMode.Dark -> R.string.appearance_theme_dark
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
        customColor, stringResource(ThemeColors.Custom.label), custom && enabled, onCustom,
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
    val fill = choice.color ?: scheme.surfaceContainerHighest
    // A choice the app cannot use right now still shows its color, dimmed, so the page does not jump as it changes.
    val alpha = if (enabled) 1f else 0.38f
    Column(
        modifier
            .quietSelectable(
                selected = choice.selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = choice.onClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ringModifier = if (choice.selected) {
            Modifier
                .border(2.dp, scheme.onBackground, CircleShape)
                .padding(3.dp)
        } else {
            Modifier.padding(3.dp)
        }
        Box(ringModifier.size(34.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(fill.copy(alpha = alpha))
                    .semantics { contentDescription = choice.label },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    choice.picker -> Icon(
                        XmIcons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = scheme.onSurfaceVariant,
                    )
                    choice.selected -> Icon(
                        XmIcons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (fill.luminance() > 0.5f) Color.Black else Color.White,
                    )
                }
            }
        }
        Text(
            choice.label,
            fontSize = 11.5.sp,
            fontWeight = if (choice.selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = when {
                choice.selected -> scheme.onBackground
                enabled -> scheme.onSurfaceVariant
                else -> scheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
        )
    }
}

/** Pick a color on a saturation-brightness plane and a hue slider, or type its value. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorEditorSheet(initial: Color, onApply: (Color) -> Unit, onDismiss: () -> Unit) {
    val start = remember(initial) { androidHsv(initial) }
    var hue by rememberSaveable(initial) { mutableStateOf(start[0]) }
    var saturation by rememberSaveable(initial) { mutableStateOf(start[1]) }
    var value by rememberSaveable(initial) { mutableStateOf(start[2]) }
    var hex by rememberSaveable(initial) { mutableStateOf(hexOf(hsvColor(hue, saturation, value))) }
    val draft = hsvColor(hue, saturation, value)
    val valid = hexRegex.matches(hex)
    FloatingSheet(onDismiss = onDismiss, scrollable = true) { dismiss ->
        FloatingSheetHeader(title = stringResource(R.string.appearance_custom_title))
        SaturationValuePlane(hue, saturation, value) { x, y ->
            saturation = x
            value = y
            hex = hexOf(hsvColor(hue, saturation, value))
        }
        HueSlider(hue) { picked ->
            hue = picked
            hex = hexOf(hsvColor(hue, saturation, value))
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
        Button(onClick = { onApply(draft); dismiss() }, enabled = valid, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(R.string.appearance_color_apply))
        }
    }
}

/** Saturation runs left to right, brightness bottom to top; touching or dragging anywhere picks a color. */
@Composable
private fun SaturationValuePlane(hue: Float, saturation: Float, value: Float, onPick: (Float, Float) -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val full = hsvColor(hue, 1f, 1f)
    val description = stringResource(R.string.appearance_saturation)
    Box(
        Modifier.fillMaxWidth().height(172.dp).clip(MaterialTheme.shapes.medium)
            .onSizeChanged { size = it }
            .pointerInput(hue) {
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
    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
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
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PreviewSurface(XmColors.Light.background, color, Modifier.fillMaxWidth())
            PreviewSurface(XmColors.Dark.background, color, Modifier.fillMaxWidth())
        }
        return
    }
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
        modifier.height(56.dp).clip(MaterialTheme.shapes.medium).background(background).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f, fill = false).clip(MaterialTheme.shapes.small).background(container).padding(horizontal = 6.dp, vertical = 6.dp)) {
            Text(
                stringResource(R.string.appearance_color_preview), style = MaterialTheme.typography.labelMedium,
                color = onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis,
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

private fun hsvColor(hue: Float, saturation: Float, value: Float): Color =
    Color.hsv(hue.coerceIn(0f, 359.999f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))

private fun androidHsv(color: Color): FloatArray = FloatArray(3).also { AndroidColor.colorToHSV(color.toArgb(), it) }

@XmPreviews
@Composable
private fun AppearanceScreenPreview() = XmPreview {
    AppearanceScreen(AppearanceSettings(LocalContext.current), onBack = {})
}
