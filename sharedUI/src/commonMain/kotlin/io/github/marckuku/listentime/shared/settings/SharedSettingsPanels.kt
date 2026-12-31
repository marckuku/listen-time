package io.github.marckuku.listentime.shared.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmColors
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.about_app_name
import io.github.marckuku.listentime.shared.generated.resources.about_notice_note
import io.github.marckuku.listentime.shared.generated.resources.about_summary
import io.github.marckuku.listentime.shared.generated.resources.about_version
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_blue
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_default
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_orange
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_pine
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_pink
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_purple
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_red
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_teal
import io.github.marckuku.listentime.shared.generated.resources.appearance_color_yellow
import io.github.marckuku.listentime.shared.generated.resources.appearance_oled
import io.github.marckuku.listentime.shared.generated.resources.appearance_oled_hint
import io.github.marckuku.listentime.shared.generated.resources.appearance_section_accent
import io.github.marckuku.listentime.shared.generated.resources.appearance_section_mode
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_light
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_system
import io.github.marckuku.listentime.shared.generated.resources.settings_about
import io.github.marckuku.listentime.shared.generated.resources.settings_appearance
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class SharedThemeMode { System, Light, Dark }

data class AccentPreset(
    val seedArgb: Long?,
    val previewColor: Color,
    val labelRes: StringResource,
)

val SharedAccentPresets: List<AccentPreset> = listOf(
    AccentPreset(null, XmColors.Brand, Res.string.appearance_color_default),
    AccentPreset(0xFF2E6B4E, Color(0xFF2E6B4E), Res.string.appearance_color_pine),
    AccentPreset(0xFFC83E3B, Color(0xFFC83E3B), Res.string.appearance_color_red),
    AccentPreset(0xFF0E7C86, Color(0xFF0E7C86), Res.string.appearance_color_teal),
    AccentPreset(0xFF2B6CB0, Color(0xFF2B6CB0), Res.string.appearance_color_blue),
    AccentPreset(0xFF6B46C1, Color(0xFF6B46C1), Res.string.appearance_color_purple),
    AccentPreset(0xFFD96B27, Color(0xFFD96B27), Res.string.appearance_color_orange),
    AccentPreset(0xFFC23B75, Color(0xFFC23B75), Res.string.appearance_color_pink),
    AccentPreset(0xFFC4921A, Color(0xFFC4921A), Res.string.appearance_color_yellow),
)

/**
 * Shared Appearance settings panel (`harness/rules/ui.md` §6.4):
 * - Theme mode (System / Light / Dark), Pure black OLED toggle, and 9 accent swatches;
 * - Keeps light canvases strictly neutral white and dark canvases neutral charcoal/pure black.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedAppearancePanel(
    themeMode: SharedThemeMode,
    onThemeMode: (SharedThemeMode) -> Unit,
    seedColorArgb: Long?,
    onSeedColor: (Long?) -> Unit,
    oledBlack: Boolean,
    onOledBlack: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_appearance),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        SharedSplicedSettingsGroup(label = stringResource(Res.string.appearance_section_mode)) {
            item { shape ->
                Surface(
                    shape = shape,
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(Modifier.padding(14.dp)) {
                        SharedSlidingSegments(
                            labels = listOf(
                                stringResource(Res.string.appearance_theme_system),
                                stringResource(Res.string.appearance_theme_light),
                                stringResource(Res.string.appearance_theme_dark),
                            ),
                            selected = when (themeMode) {
                                SharedThemeMode.System -> 0
                                SharedThemeMode.Light -> 1
                                SharedThemeMode.Dark -> 2
                            },
                            onSelect = { idx ->
                                onThemeMode(
                                    when (idx) {
                                        0 -> SharedThemeMode.System
                                        1 -> SharedThemeMode.Light
                                        else -> SharedThemeMode.Dark
                                    },
                                )
                            },
                        )
                    }
                }
            }
            item { shape ->
                SharedSplicedSettingsRow(
                    shape = shape,
                    icon = SharedIcons.Outlined.Palette,
                    tone = SharedSettingsTone.Neutral,
                    title = stringResource(Res.string.appearance_oled),
                    supporting = stringResource(Res.string.appearance_oled_hint),
                    checked = oledBlack,
                    onClick = { onOledBlack(!oledBlack) },
                    trailing = {
                        SharedXmSwitch(checked = oledBlack, onCheckedChange = onOledBlack)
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
                    FlowRow(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SharedAccentPresets.forEach { preset ->
                            val selected = preset.seedArgb == seedColorArgb
                            val label = stringResource(preset.labelRes)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.raisedSurface,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 0.75.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier.sharedPressable(
                                    hoverShape = RoundedCornerShape(14.dp),
                                    onClick = { onSeedColor(preset.seedArgb) },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(preset.previewColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = SharedIcons.Outlined.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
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

/** Shared About panel displaying version and NOTICE open-source attribution notice. */
@Composable
fun SharedAboutPanel(
    versionName: String,
    modifier: Modifier = Modifier,
) {
    val palette = rememberSharedSettingsPalette()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_about),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = SharedIcons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.about_app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = stringResource(Res.string.about_version, versionName),
                    style = MaterialTheme.typography.bodyMedium.sharedTabular(),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(Res.string.about_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.about_notice_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
