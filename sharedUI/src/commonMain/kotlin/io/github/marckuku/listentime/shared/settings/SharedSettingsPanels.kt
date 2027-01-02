package io.github.marckuku.listentime.shared.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.XmColors
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.about_app_name
import io.github.marckuku.listentime.shared.generated.resources.about_feedback
import io.github.marckuku.listentime.shared.generated.resources.about_notice_note
import io.github.marckuku.listentime.shared.generated.resources.about_project_page
import io.github.marckuku.listentime.shared.generated.resources.about_summary
import io.github.marckuku.listentime.shared.generated.resources.about_version
import io.github.marckuku.listentime.shared.generated.resources.about_update_available
import io.github.marckuku.listentime.shared.generated.resources.about_update_auto
import io.github.marckuku.listentime.shared.generated.resources.about_update_auto_hint
import io.github.marckuku.listentime.shared.generated.resources.about_update_check
import io.github.marckuku.listentime.shared.generated.resources.about_update_checking
import io.github.marckuku.listentime.shared.generated.resources.about_update_failed
import io.github.marckuku.listentime.shared.generated.resources.about_update_ignored
import io.github.marckuku.listentime.shared.generated.resources.about_update_latest
import io.github.marckuku.listentime.shared.generated.resources.about_update_restore
import io.github.marckuku.listentime.shared.generated.resources.settings_updates
import io.github.marckuku.listentime.shared.generated.resources.update_open_page
import io.github.marckuku.listentime.shared.generated.resources.update_download
import io.github.marckuku.listentime.shared.generated.resources.update_downloading
import io.github.marckuku.listentime.shared.generated.resources.update_failed
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_cancel
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_apply
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_blue
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_custom
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_default
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_orange
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_pine
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_pink
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_preview
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_purple
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_red
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_teal
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_yellow
import io.github.marckuku.listentime.shared.generated.resources.appearance_custom_title
import io.github.marckuku.listentime.shared.generated.resources.appearance_hex
import io.github.marckuku.listentime.shared.generated.resources.appearance_hex_error
import io.github.marckuku.listentime.shared.generated.resources.appearance_hex_hint
import io.github.marckuku.listentime.shared.generated.resources.appearance_hue
import io.github.marckuku.listentime.shared.generated.resources.appearance_oled
import io.github.marckuku.listentime.shared.generated.resources.appearance_oled_hint
import io.github.marckuku.listentime.shared.generated.resources.appearance_saturation
import io.github.marckuku.listentime.shared.generated.resources.appearance_section_accent
import io.github.marckuku.listentime.shared.generated.resources.appearance_section_mode
import io.github.marckuku.listentime.shared.generated.resources.appearance_section_text
import io.github.marckuku.listentime.shared.generated.resources.appearance_text_preview
import io.github.marckuku.listentime.shared.generated.resources.appearance_text_size
import io.github.marckuku.listentime.shared.generated.resources.appearance_text_size_hint
import io.github.marckuku.listentime.shared.generated.resources.appearance_text_size_hint_short
import io.github.marckuku.listentime.shared.generated.resources.appearance_text_size_reset
import io.github.marckuku.listentime.shared.generated.resources.appearance_text_size_value
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_light
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_system
import io.github.marckuku.listentime.shared.generated.resources.licenses_dependencies
import io.github.marckuku.listentime.shared.generated.resources.licenses_downloader
import io.github.marckuku.listentime.shared.generated.resources.licenses_legado
import io.github.marckuku.listentime.shared.generated.resources.licenses_libs_apache
import io.github.marckuku.listentime.shared.generated.resources.licenses_libs_lgpl
import io.github.marckuku.listentime.shared.generated.resources.licenses_libs_mit
import io.github.marckuku.listentime.shared.generated.resources.licenses_musicfree
import io.github.marckuku.listentime.shared.generated.resources.licenses_origin
import io.github.marckuku.listentime.shared.generated.resources.licenses_own
import io.github.marckuku.listentime.shared.generated.resources.licenses_packages_bsd3
import io.github.marckuku.listentime.shared.generated.resources.licenses_packages_mit
import io.github.marckuku.listentime.shared.generated.resources.licenses_packages_unlicense
import io.github.marckuku.listentime.shared.generated.resources.licenses_runtime
import io.github.marckuku.listentime.shared.generated.resources.licenses_xmplus
import io.github.marckuku.listentime.shared.generated.resources.settings_about
import io.github.marckuku.listentime.shared.generated.resources.settings_app
import io.github.marckuku.listentime.shared.generated.resources.settings_appearance
import io.github.marckuku.listentime.shared.generated.resources.settings_licenses
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.SharedXmTextField
import io.github.marckuku.listentime.shared.ui.animateSharedColor
import io.github.marckuku.listentime.shared.ui.rememberSharedPageSlideSpec
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedBackTransform
import io.github.marckuku.listentime.shared.ui.sharedOpenTransform
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.abs
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class SharedThemeMode { System, Light, Dark }

data class AccentPreset(
    val seedArgb: Long?,
    val previewColor: Color,
    val labelRes: StringResource,
)

/** Matches Android `ThemeColors.Presets` 1:1. */
val SharedAccentPresets: List<AccentPreset> = listOf(
    AccentPreset(null, XmColors.Brand, Res.string.appearance_color_default),
    AccentPreset(0xFF245C56, Color(0xFF245C56), Res.string.appearance_color_pine),
    AccentPreset(0xFFE57373, Color(0xFFE57373), Res.string.appearance_color_red),
    AccentPreset(0xFF006A67, Color(0xFF006A67), Res.string.appearance_color_teal),
    AccentPreset(0xFF295EA6, Color(0xFF295EA6), Res.string.appearance_color_blue),
    AccentPreset(0xFF7054A2, Color(0xFF7054A2), Res.string.appearance_color_purple),
    AccentPreset(0xFF9C4324, Color(0xFF9C4324), Res.string.appearance_color_orange),
    AccentPreset(0xFF994568, Color(0xFF994568), Res.string.appearance_color_pink),
    AccentPreset(0xFFB58900, Color(0xFFB58900), Res.string.appearance_color_yellow),
)

const val SharedMinTextScale = 0.8f
const val SharedMaxTextScale = 1.5f
private const val AccentColumns = 5

/**
 * Full Appearance settings panel matching Android `AppearanceScreen` 1:1:
 * - 3-state miniature UI comparison (System / Light / Dark) with animated focus ring
 * - Pure black OLED dark mode toggle
 * - 10-slot accent palette grid (Default + 8 presets + Custom HSV/HEX color editor)
 * - Independent app text scaling (80%–150%) with live preview dialog
 */
@Composable
fun SharedAppearancePanel(
    themeMode: SharedThemeMode,
    onThemeMode: (SharedThemeMode) -> Unit,
    seedColorArgb: Long?,
    onSeedColor: (Long?) -> Unit,
    oledBlack: Boolean,
    onOledBlack: (Boolean) -> Unit,
    textScale: Float = 1f,
    onTextScale: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    val presetMatch = remember(seedColorArgb) {
        SharedAccentPresets.firstOrNull { it.seedArgb == seedColorArgb }
    }
    val isCustomColor = seedColorArgb != null && presetMatch == null
    var showColorEditor by rememberSaveable { mutableStateOf(false) }
    var showTextSizeDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
            .padding(bottom = LocalSharedBottomInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_appearance),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        SharedSplicedSettingsGroup(label = stringResource(Res.string.appearance_section_mode)) {
            item { shape ->
                SharedThemeSampleCard(
                    shape = shape,
                    mode = themeMode,
                    onSelect = onThemeMode,
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.DarkMode,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.appearance_oled),
                    supporting = stringResource(Res.string.appearance_oled_hint),
                    checked = oledBlack,
                    onClick = { onOledBlack(!oledBlack) },
                    trailing = {
                        SharedXmSwitch(checked = oledBlack, onCheckedChange = null)
                    },
                )
            }
        }

        SharedSplicedSettingsGroup(label = stringResource(Res.string.appearance_section_accent)) {
            item { shape ->
                Surface(
                    shape = shape,
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SharedAccentGrid(
                        seedColorArgb = seedColorArgb,
                        isCustom = isCustomColor,
                        onSelectPreset = { onSeedColor(it) },
                        onOpenCustom = { showColorEditor = true },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    )
                }
            }
        }

        if (onTextScale != null) {
            SharedSplicedSettingsGroup(label = stringResource(Res.string.appearance_section_text)) {
                item { shape ->
                    val percent = (textScale * 100f).roundToInt().coerceIn(80, 150)
                    SharedSplicedSettingsRow(
                        shape = shape,
                        icon = SharedIcons.Outlined.TextFields,
                        tone = SharedSettingsTone.Amber,
                        title = stringResource(Res.string.appearance_text_size),
                        supporting = stringResource(Res.string.appearance_text_size_hint_short),
                        endValue = stringResource(Res.string.appearance_text_size_value, percent),
                        showChevron = true,
                        onClick = { showTextSizeDialog = true },
                    )
                }
            }
        }
    }

    if (showColorEditor) {
        SharedColorEditorDialog(
            initial = seedColorArgb?.let { Color(it.toInt()) } ?: XmColors.Brand,
            onApply = { color ->
                onSeedColor(color.toArgb().toLong() and 0xFFFFFFFFL)
                showColorEditor = false
            },
            onDismiss = { showColorEditor = false },
        )
    }

    if (showTextSizeDialog && onTextScale != null) {
        SharedTextSizeDialog(
            scale = textScale,
            onScale = onTextScale,
            onDismiss = { showTextSizeDialog = false },
        )
    }
}

@Composable
private fun SharedThemeSampleCard(
    shape: Shape,
    mode: SharedThemeMode,
    onSelect: (SharedThemeMode) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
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
            SharedThemeMode.entries.forEach { option ->
                val selected = option == mode
                val label = stringResource(
                    when (option) {
                        SharedThemeMode.System -> Res.string.appearance_theme_system
                        SharedThemeMode.Light -> Res.string.appearance_theme_light
                        SharedThemeMode.Dark -> Res.string.appearance_theme_dark
                    },
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .sharedQuietSelectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val ringColor = animateSharedColor(
                        if (selected) scheme.primary else scheme.primary.copy(alpha = 0f),
                        label = "sharedThemeModeRing",
                    )
                    val labelColor = animateSharedColor(
                        if (selected) scheme.primary else scheme.onSurfaceVariant,
                        label = "sharedThemeModeLabel",
                    )
                    Box(
                        modifier = Modifier
                            .border(2.5.dp, ringColor, RoundedCornerShape(14.dp))
                            .padding(3.dp)
                            .fillMaxWidth(),
                    ) {
                        SharedThemeMiniScene(option, scheme.primary, Modifier.fillMaxWidth().height(68.dp))
                    }
                    Text(
                        text = label,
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
private fun SharedThemeMiniScene(mode: SharedThemeMode, accent: Color, modifier: Modifier = Modifier) {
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
                SharedThemeMode.Light -> drawRect(lightBg)
                SharedThemeMode.Dark -> drawRect(darkBg)
                SharedThemeMode.System -> {
                    drawRect(lightBg, size = Size(w * 0.5f, h))
                    drawRect(darkBg, topLeft = Offset(w * 0.5f, 0f), size = Size(w * 0.5f, h))
                }
            }
            val cr = 5.dp.toPx()
            drawRoundRect(
                color = accent.copy(alpha = 0.88f),
                topLeft = Offset(w * 0.1f, h * 0.17f),
                size = Size(w * 0.34f, h * 0.15f),
                cornerRadius = CornerRadius(cr, cr),
            )
            drawRoundRect(
                color = if (mode == SharedThemeMode.Dark) darkCard else lightCard,
                topLeft = Offset(w * 0.1f, h * 0.41f),
                size = Size(w * 0.8f, h * 0.19f),
                cornerRadius = CornerRadius(cr, cr),
            )
            drawRoundRect(
                color = if (mode == SharedThemeMode.Dark) darkBar else lightBar,
                topLeft = Offset(w * 0.1f, h * 0.67f),
                size = Size(w * 0.56f, h * 0.15f),
                cornerRadius = CornerRadius(cr, cr),
            )
        }
    }
}

private data class AccentSwatchItem(
    val color: Color?,
    val label: String,
    val selected: Boolean,
    val picker: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
private fun SharedAccentGrid(
    seedColorArgb: Long?,
    isCustom: Boolean,
    onSelectPreset: (Long?) -> Unit,
    onOpenCustom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val customColor = seedColorArgb?.takeIf { isCustom }?.let { Color(it.toInt()) }
    val items = SharedAccentPresets.map { preset ->
        AccentSwatchItem(
            color = preset.previewColor,
            label = stringResource(preset.labelRes),
            selected = preset.seedArgb == seedColorArgb,
            onClick = { onSelectPreset(preset.seedArgb) },
        )
    } + AccentSwatchItem(
        color = customColor,
        label = stringResource(Res.string.appearance_color_custom),
        selected = isCustom,
        picker = customColor == null,
        onClick = onOpenCustom,
    )

    Column(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.chunked(AccentColumns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { swatch ->
                    SharedColorSwatch(swatch, Modifier.weight(1f))
                }
                repeat(AccentColumns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SharedColorSwatch(choice: AccentSwatchItem, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val fill = choice.color ?: scheme.surfaceContainerHighest
    Column(
        modifier = modifier
            .sharedQuietSelectable(
                selected = choice.selected,
                role = Role.RadioButton,
                onClick = choice.onClick,
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ringModifier = if (choice.selected) {
            Modifier.border(2.dp, scheme.onBackground, CircleShape).padding(3.dp)
        } else {
            Modifier.padding(3.dp)
        }
        Box(ringModifier.size(34.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(fill)
                    .semantics { contentDescription = choice.label },
                contentAlignment = Alignment.Center,
            ) {
                when {
                    choice.picker -> Icon(
                        imageVector = SharedIcons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = scheme.onSurfaceVariant,
                    )
                    choice.selected -> Icon(
                        imageVector = SharedIcons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (fill.luminance() > 0.5f) Color.Black else Color.White,
                    )
                }
            }
        }
        Text(
            text = choice.label,
            fontSize = 11.5.sp,
            fontWeight = if (choice.selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (choice.selected) scheme.onBackground else scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SharedColorEditorDialog(
    initial: Color,
    onApply: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    val start = remember(initial) { rgbToHsv(initial) }
    var hue by rememberSaveable(initial) { mutableStateOf(start[0]) }
    var saturation by rememberSaveable(initial) { mutableStateOf(start[1]) }
    var value by rememberSaveable(initial) { mutableStateOf(start[2]) }
    var hex by rememberSaveable(initial) { mutableStateOf(hexOf(hsvColor(hue, saturation, value))) }
    val draft = hsvColor(hue, saturation, value)
    val valid = HexRegex.matches(hex)

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.appearance_custom_title)) },
        text = {
            Column(
                modifier = Modifier.xmVerticalScroll(rememberScrollState(), contentEndPadding = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedSaturationValuePlane(hue, saturation, value) { s, v ->
                    saturation = s
                    value = v
                    hex = hexOf(hsvColor(hue, saturation, value))
                }
                SharedHueSlider(hue) { h ->
                    hue = h
                    hex = hexOf(hsvColor(hue, saturation, value))
                }
                SharedXmTextField(
                    value = hex,
                    onValueChange = { typed ->
                        hex = typed
                        parseHex(typed)?.let { picked ->
                            val hsv = rgbToHsv(picked)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                        }
                    },
                    label = stringResource(Res.string.appearance_hex),
                    supportingText = stringResource(
                        if (valid || hex.isEmpty()) Res.string.appearance_hex_hint else Res.string.appearance_hex_error,
                    ),
                    isError = !valid && hex.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(XmLayout.ItemGap),
                ) {
                    SharedColorPreviewSurface(XmColors.Light.background, draft, Modifier.weight(1f))
                    SharedColorPreviewSurface(XmColors.Dark.background, draft, Modifier.weight(1f))
                }
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_cancel),
                neutral = true,
                onClick = onDismiss,
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.appearance_color_apply),
                primary = true,
                enabled = valid,
                onClick = { onApply(draft) },
            )
        },
    )
}

@Composable
private fun SharedSaturationValuePlane(
    hue: Float,
    saturation: Float,
    value: Float,
    onPick: (Float, Float) -> Unit,
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val full = hsvColor(hue, 1f, 1f)
    val desc = stringResource(Res.string.appearance_saturation)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(MaterialTheme.shapes.medium)
            .onSizeChanged { boxSize = it }
            .pointerInput(hue) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pickSv(down.position, boxSize, onPick)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        pickSv(change.position, boxSize, onPick)
                        change.consume()
                    }
                }
            }
            .semantics { contentDescription = desc },
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, full)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val center = Offset(saturation * size.width, (1f - value) * size.height)
            drawCircle(Color.White, radius = 8.dp.toPx(), center = center, style = Stroke(width = 3.dp.toPx()))
            drawCircle(Color.Black, radius = 9.5.dp.toPx(), center = center, style = Stroke(width = 1.dp.toPx()))
        }
    }
}

private fun pickSv(pos: Offset, size: IntSize, onPick: (Float, Float) -> Unit) {
    if (size.width == 0 || size.height == 0) return
    onPick(
        (pos.x / size.width).coerceIn(0f, 1f),
        (1f - pos.y / size.height).coerceIn(0f, 1f),
    )
}

@Composable
private fun SharedHueSlider(hue: Float, onPick: (Float) -> Unit) {
    val rainbow = remember { Brush.horizontalGradient(List(13) { Color.hsv(it * 30f, 1f, 1f) }) }
    val desc = stringResource(Res.string.appearance_hue)
    var barWidth by remember { mutableStateOf(0) }
    val thumbColor = hsvColor(hue, 1f, 1f)

    fun emit(x: Float) {
        if (barWidth <= 0) return
        val fraction = (x / barWidth.toFloat()).coerceIn(0f, 1f)
        onPick(fraction * 360f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { barWidth = it.width }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    emit(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        emit(change.position.x)
                        change.consume()
                    }
                }
            }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trackH = 12.dp.toPx()
            val trackTop = (size.height - trackH) / 2f
            val r = trackH / 2f
            drawRoundRect(
                brush = rainbow,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(r, r),
            )
            val thumbR = 10.dp.toPx()
            val cx = ((hue / 360f).coerceIn(0f, 1f) * (size.width - thumbR * 2f)) + thumbR
            val center = Offset(cx, size.height / 2f)
            drawCircle(Color.Black.copy(alpha = 0.22f), radius = thumbR + 1.5.dp.toPx(), center = center)
            drawCircle(Color.White, radius = thumbR, center = center)
            drawCircle(thumbColor, radius = thumbR - 3.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun SharedColorPreviewSurface(background: Color, accent: Color, modifier: Modifier = Modifier) {
    val hsv = rgbToHsv(accent)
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
        modifier = modifier
            .height(52.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(background)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(MaterialTheme.shapes.small)
                .background(container)
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(Res.string.appearance_color_preview),
                style = MaterialTheme.typography.labelMedium,
                color = onContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(Res.string.appearance_color_apply),
                style = MaterialTheme.typography.labelMedium,
                color = onAccent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SharedTextSizeDialog(
    scale: Float,
    onScale: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val palette = rememberSharedSettingsPalette()
    val density = LocalDensity.current
    var draftScale by remember(scale) { mutableFloatStateOf(scale.coerceIn(SharedMinTextScale, SharedMaxTextScale)) }
    val percent = (draftScale * 100f).roundToInt().coerceIn(80, 150)
    val presets = remember { listOf(0.85f, 0.90f, 1.00f, 1.10f, 1.25f, 1.50f) }

    fun applyStepped(next: Float) {
        val stepped = ((next * 20f).roundToInt() / 20f).coerceIn(SharedMinTextScale, SharedMaxTextScale)
        draftScale = stepped
        onScale(stepped)
    }

    XmAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.appearance_text_size)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.appearance_text_size_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.softSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CompositionLocalProvider(
                        LocalDensity provides Density(density.density, fontScale = draftScale),
                    ) {
                        Text(
                            text = stringResource(Res.string.appearance_text_preview),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SharedSettingsPillButton(
                        label = "−5%", // ui-text: data
                        neutral = true,
                        enabled = draftScale > SharedMinTextScale + 0.005f,
                        onClick = { applyStepped(draftScale - 0.05f) },
                    )
                    Text(
                        text = stringResource(Res.string.appearance_text_size_value, percent),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        style = MaterialTheme.typography.headlineSmall.sharedTabular(),
                    )
                    SharedSettingsPillButton(
                        label = "+5%", // ui-text: data
                        neutral = true,
                        enabled = draftScale < SharedMaxTextScale - 0.005f,
                        onClick = { applyStepped(draftScale + 0.05f) },
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SharedThinSlider(
                        value = draftScale,
                        onValueChange = { raw ->
                            draftScale = ((raw * 20f).roundToInt() / 20f).coerceIn(SharedMinTextScale, SharedMaxTextScale)
                        },
                        onValueChangeFinished = { onScale(draftScale) },
                        valueRange = SharedMinTextScale..SharedMaxTextScale,
                        steps = 13,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("80%", "100%", "125%", "150%").forEach { tick ->
                            Text(
                                text = tick, // ui-text: data
                                style = MaterialTheme.typography.labelSmall.sharedTabular(),
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            row.forEach { preset ->
                                val selected = abs(draftScale - preset) < 0.01f
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) scheme.primaryContainer else palette.softSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .sharedQuietSelectable(
                                            selected = selected,
                                            role = Role.RadioButton,
                                            onClick = { applyStepped(preset) },
                                        ),
                                ) {
                                    Text(
                                        text = "${(preset * 100f).roundToInt()}%", // ui-text: data
                                        style = MaterialTheme.typography.labelLarge.sharedTabular(),
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.appearance_text_size_reset),
                neutral = true,
                enabled = abs(draftScale - 1f) > 0.01f,
                onClick = { applyStepped(1f) },
            )
        },
        confirmButton = {
            SharedSettingsPillButton(
                label = stringResource(Res.string.action_confirm),
                primary = true,
                onClick = {
                    if (abs(draftScale - scale) > 0.005f) onScale(draftScale)
                    onDismiss()
                },
            )
        },
    )
}

/**
 * Full About & Open-source Licenses panel matching Android `AboutScreen` + `LicensesScreen`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharedAboutPanel(
    versionName: String,
    onOpenUrl: ((String) -> Unit)? = null,
    updateState: SharedUpdateState? = null,
    onCheckUpdates: (() -> Unit)? = null,
    onDownloadUpdate: (() -> Unit)? = null,
    onSetAutoCheck: ((Boolean) -> Unit)? = null,
    onRestoreIgnoredUpdate: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()
    var showLicenses by rememberSaveable { mutableStateOf(false) }

    SharedBackHandler(enabled = showLicenses) { showLicenses = false }

    AnimatedContent(
        targetState = showLicenses,
        transitionSpec = {
            if (!animate) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else if (targetState) {
                sharedOpenTransform(1, slideSpec, motion.defaultEffectsSpec())
            } else {
                sharedBackTransform(1, slideSpec, motion.defaultEffectsSpec())
            }
        },
        modifier = modifier.fillMaxSize(),
        label = "aboutDrillIn",
    ) { inLicenses ->
        if (inLicenses) {
            SharedLicensesSubPage(onBack = { showLicenses = false })
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .xmVerticalScroll(rememberScrollState(), bottomPadding = LocalSharedBottomInset.current)
                    .padding(bottom = LocalSharedBottomInset.current),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.settings_about),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_app)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Info,
                            tone = SharedSettingsTone.Listen,
                            title = stringResource(Res.string.about_app_name),
                            supporting = stringResource(Res.string.about_version, versionName) +
                                " · " + stringResource(Res.string.about_summary),
                            supportingMaxLines = 3,
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.FileOpen,
                            tone = SharedSettingsTone.Neutral,
                            title = stringResource(Res.string.settings_licenses),
                            supporting = stringResource(Res.string.about_notice_note),
                            showChevron = true,
                            onClick = { showLicenses = true },
                        )
                    }
                    if (onOpenUrl != null) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Link,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.about_project_page),
                                showChevron = true,
                                onClick = { onOpenUrl(ProjectPageUrl) },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.ChatBubbleOutline,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.about_feedback),
                                showChevron = true,
                                onClick = { onOpenUrl(IssuesPageUrl) },
                            )
                        }
                    }
                }
                if (updateState != null && onCheckUpdates != null && onSetAutoCheck != null) {
                    SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_updates)) {
                        item { shape ->
                            val supporting = when {
                                updateState.checking -> stringResource(Res.string.about_update_checking)
                                updateState.result == SharedUpdateResult.Available && updateState.releaseVersion != null ->
                                    stringResource(Res.string.about_update_available, updateState.releaseVersion)
                                updateState.result == SharedUpdateResult.Latest -> stringResource(Res.string.about_update_latest)
                                updateState.result == SharedUpdateResult.Failed -> stringResource(Res.string.about_update_failed)
                                else -> null
                            }
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Refresh,
                                tone = SharedSettingsTone.Amber,
                                title = stringResource(Res.string.about_update_check),
                                supporting = supporting,
                                enabled = !updateState.checking,
                                onClick = onCheckUpdates,
                                trailing = if (updateState.checking) {
                                    { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                                } else null,
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Sync,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.about_update_auto),
                                supporting = stringResource(Res.string.about_update_auto_hint),
                                checked = updateState.autoCheck,
                                onClick = { onSetAutoCheck(!updateState.autoCheck) },
                                trailing = {
                                    SharedXmSwitch(checked = updateState.autoCheck, onCheckedChange = null)
                                },
                            )
                        }
                        updateState.ignored?.let { tag ->
                            item { shape ->
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    icon = SharedIcons.Outlined.Cancel,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.about_update_ignored, tag),
                                    supporting = stringResource(Res.string.about_update_restore),
                                    onClick = onRestoreIgnoredUpdate,
                                )
                            }
                        }
                        if (updateState.releaseTag != null && onDownloadUpdate != null) {
                            item { shape ->
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    icon = SharedIcons.Outlined.Download,
                                    tone = SharedSettingsTone.Listen,
                                    title = stringResource(Res.string.update_download),
                                    supporting = when {
                                        updateState.downloading && updateState.downloadProgress != null ->
                                            stringResource(Res.string.update_downloading, (updateState.downloadProgress * 100).toInt())
                                        updateState.downloading -> stringResource(Res.string.update_downloading, 0)
                                        updateState.downloadFailed -> stringResource(Res.string.update_failed)
                                        else -> updateState.assetName
                                    },
                                    enabled = !updateState.downloading,
                                    onClick = onDownloadUpdate,
                                    trailing = if (updateState.downloading) {
                                        { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                                    } else null,
                                )
                            }
                        }
                        if (updateState.result == SharedUpdateResult.Failed || updateState.releaseTag != null) {
                            item { shape ->
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    icon = SharedIcons.Outlined.Link,
                                    tone = SharedSettingsTone.Neutral,
                                    title = stringResource(Res.string.update_open_page),
                                    showChevron = true,
                                    onClick = { onOpenUrl?.invoke("https://github.com/marckuku/listen-time/releases") },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class SharedUpdateResult { Available, Latest, Failed }

data class SharedUpdateState(
    val autoCheck: Boolean,
    val ignored: String?,
    val checking: Boolean,
    val result: SharedUpdateResult?,
    val releaseTag: String?,
    val releaseVersion: String?,
    val assetUrl: String? = null,
    val assetName: String? = null,
    val downloading: Boolean = false,
    val downloadProgress: Float? = null,
    val downloadFailed: Boolean = false,
)

@Composable
private fun SharedLicensesSubPage(onBack: () -> Unit) {
    val bottomInset = LocalSharedBottomInset.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .xmVerticalScroll(rememberScrollState(), bottomPadding = bottomInset, contentEndPadding = 10.dp)
            .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SharedTopGlassIconButton(
                icon = SharedIcons.Outlined.ArrowBack,
                contentDescription = stringResource(Res.string.action_back),
                onClick = onBack,
            )
            Text(
                text = stringResource(Res.string.settings_licenses),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        SharedSplicedSettingsGroup(label = stringResource(Res.string.licenses_own)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.about_app_name),
                    supporting = "GPL-3.0", // ui-text: data
                )
            }
        }

        SharedSplicedSettingsGroup(label = stringResource(Res.string.licenses_origin)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.licenses_xmplus),
                    supporting = "GPL-3.0", // ui-text: data
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.licenses_musicfree),
                    supporting = "GPL-3.0", // ui-text: data
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.licenses_legado),
                    supporting = "GPL-3.0", // ui-text: data
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = stringResource(Res.string.licenses_downloader),
                    supporting = "GPL-3.0", // ui-text: data
                )
            }
        }

        SharedSplicedSettingsGroup(label = stringResource(Res.string.licenses_dependencies)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = "Apache-2.0", // ui-text: data
                    supporting = stringResource(Res.string.licenses_libs_apache),
                    supportingMaxLines = 4,
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = "MIT", // ui-text: data
                    supporting = stringResource(Res.string.licenses_libs_mit),
                    supportingMaxLines = 3,
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = "LGPL-2.1", // ui-text: data
                    supporting = stringResource(Res.string.licenses_libs_lgpl),
                )
            }
        }

        SharedSplicedSettingsGroup(label = stringResource(Res.string.licenses_runtime)) {
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = "MIT", // ui-text: data
                    supporting = stringResource(Res.string.licenses_packages_mit),
                    supportingMaxLines = 4,
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = "BSD-3-Clause", // ui-text: data
                    supporting = stringResource(Res.string.licenses_packages_bsd3),
                )
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    title = "Unlicense", // ui-text: data
                    supporting = stringResource(Res.string.licenses_packages_unlicense),
                )
            }
        }
    }
}

private const val ProjectPageUrl = "https://github.com/marckuku/listen-time"
private const val IssuesPageUrl = "https://github.com/marckuku/listen-time/issues"
private val HexRegex = Regex("^#?([a-fA-F0-9]{3}|[a-fA-F0-9]{6})$")

private fun hexOf(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    return "#${rgb.toString(16).uppercase().padStart(6, '0')}"
}

private fun parseHex(text: String): Color? {
    if (!HexRegex.matches(text)) return null
    val digits = text.removePrefix("#")
    val full = if (digits.length == 3) digits.map { "$it$it" }.joinToString("") else digits
    return Color(("FF$full").toLong(16).toInt())
}

private fun hsvColor(h: Float, s: Float, v: Float): Color =
    Color.hsv(h.coerceIn(0f, 359.999f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))

private fun rgbToHsv(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    return floatArrayOf(h, s, max)
}
