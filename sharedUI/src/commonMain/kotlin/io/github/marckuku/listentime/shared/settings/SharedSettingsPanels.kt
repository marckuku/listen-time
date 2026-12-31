package io.github.marckuku.listentime.shared.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.core.designsystem.XmColors
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.book.BookFilterPill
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_appearance),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.appearance_section_mode),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BookFilterPill(
                        label = stringResource(Res.string.appearance_theme_system),
                        selected = themeMode == SharedThemeMode.System,
                        onClick = { onThemeMode(SharedThemeMode.System) },
                    )
                    BookFilterPill(
                        label = stringResource(Res.string.appearance_theme_light),
                        selected = themeMode == SharedThemeMode.Light,
                        onClick = { onThemeMode(SharedThemeMode.Light) },
                    )
                    BookFilterPill(
                        label = stringResource(Res.string.appearance_theme_dark),
                        selected = themeMode == SharedThemeMode.Dark,
                        onClick = { onThemeMode(SharedThemeMode.Dark) },
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.appearance_section_accent),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SharedAccentPresets.forEach { preset ->
                        val selected = preset.seedArgb == seedColorArgb
                        val label = stringResource(preset.labelRes)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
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

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.appearance_oled),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(Res.string.appearance_oled_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = oledBlack, onCheckedChange = onOledBlack)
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_about),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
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
