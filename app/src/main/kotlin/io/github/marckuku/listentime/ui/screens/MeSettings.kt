package io.github.marckuku.listentime.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.marckuku.listentime.settings.ContentPreference
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.settings.AppLanguage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.components.rememberAnimationsEnabled
import io.github.marckuku.listentime.ui.icons.XmIcons

/**
 * What 我的 holds: one group per part of the app — 听书 with its own Ximalaya account, 音乐, and 应用 for what applies to
 * both — each entry leading to the page that owns its settings. The page stays a short list of where things are.
 */
@Composable
internal fun SettingsGroups(
    @StringRes accountTitle: Int,
    accountName: String?,
    language: AppLanguage,
    preference: ContentPreference,
    onPreference: (ContentPreference) -> Unit,
    onAccounts: () -> Unit,
    onLanguage: () -> Unit,
    onDownloads: () -> Unit,
    onListen: () -> Unit,
    onMusic: () -> Unit,
    onAppearance: () -> Unit,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(XmLayout.SectionGap)) {
        SettingsGroup(R.string.settings_listen) {
            SettingsCard {
                SettingsRow(
                    stringResource(accountTitle), icon = XmIcons.Outlined.Person, supporting = accountName,
                    onClick = onAccounts,
                )
                SettingsDivider()
                SettingsRow(stringResource(R.string.settings_listen_settings), icon = XmIcons.Outlined.Headphones, onClick = onListen)
            }
        }
        SettingsGroup(R.string.settings_music) {
            SettingsCard {
                SettingsRow(stringResource(R.string.settings_music_settings), icon = XmIcons.Outlined.QueueMusic, onClick = onMusic)
            }
        }
        SettingsGroup(R.string.settings_app) {
            SettingsCard {
                SettingsRow(
                    stringResource(R.string.settings_content_preference),
                    icon = XmIcons.Outlined.Headphones, role = null,
                    trailing = { PreferenceChoice(preference, onPreference) },
                )
                SettingsDivider()
                SettingsRow(stringResource(R.string.settings_appearance), icon = XmIcons.Outlined.AutoAwesome, onClick = onAppearance)
                SettingsDivider()
                SettingsRow(
                    stringResource(R.string.setting_language), icon = XmIcons.Outlined.Language,
                    supporting = languageLabel(language), onClick = onLanguage,
                )
                SettingsDivider()
                SettingsRow(stringResource(R.string.downloads_title), icon = XmIcons.Outlined.Download, onClick = onDownloads)
                SettingsDivider()
                SettingsRow(stringResource(R.string.settings_backup), icon = XmIcons.Outlined.CloudUpload, onClick = onBackup)
                SettingsDivider()
                SettingsRow(stringResource(R.string.settings_about), icon = XmIcons.Outlined.Info, onClick = onAbout)
            }
        }
    }
}

/** The size of one of [PreferenceChoice]'s two cells, and the gap the moving thumb has to travel across. */
private val PreferenceCell = 32.dp
private val PreferenceCellGap = 2.dp

/**
 * 听书 and 音乐 as one switch: headphones and a note. The thumb slides to the kind in use, so the choice reads as a
 * position rather than as one pill turning off and another on.
 */
@Composable
private fun PreferenceChoice(preference: ContentPreference, onSelect: (ContentPreference) -> Unit) {
    val motion = MaterialTheme.motionScheme
    val interaction = remember { MutableInteractionSource() }
    val cells = ContentPreference.entries
    val travel = if (rememberAnimationsEnabled()) motion.fastSpatialSpec<Dp>() else snap()
    val x by animateDpAsState((PreferenceCell + PreferenceCellGap) * cells.indexOf(preference), travel, label = "preferenceThumb")
    Box(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .selectableGroup().padding(3.dp),
    ) {
        Box(
            Modifier.offset(x = x).shadow(1.dp, CircleShape).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface).size(PreferenceCell),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PreferenceCellGap)) {
            cells.forEach { option ->
                val selected = option == preference
                val label = stringResource(if (option == ContentPreference.Listen) R.string.tab_discover else R.string.tab_music)
                val tint by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    motion.fastEffectsSpec(), label = "preferenceIcon",
                )
                Box(
                    Modifier.selectable(
                        selected = selected, interactionSource = interaction, indication = null,
                        role = Role.RadioButton, onClick = { onSelect(option) },
                    ).size(PreferenceCell),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (option == ContentPreference.Listen) XmIcons.Outlined.Headphones else XmIcons.Filled.MusicNote,
                        contentDescription = label, tint = tint,
                    )
                }
            }
        }
    }
}

/** One titled group of cards, headed the way 我的 heads its own rows. */
@Composable
internal fun SettingsGroup(@StringRes label: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(XmLayout.ItemGap)) {
        Text(
            stringResource(label), style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = XmLayout.PagePadding),
        )
        content()
    }
}

/**
 * The body of a settings page: cards down one column, narrow enough to read and scrollable when they do not fit, so a
 * tablet does not stretch rows across the whole window.
 */
@Composable
internal fun SettingsPage(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = XmLayout.ContentWidth).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(vertical = XmLayout.ItemGap),
            verticalArrangement = Arrangement.spacedBy(XmLayout.SectionGap),
            content = content,
        )
    }
}
