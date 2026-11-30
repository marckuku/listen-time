package io.github.marckuku.listentime.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.marckuku.listentime.R
import io.github.marckuku.listentime.core.designsystem.XmLayout
import io.github.marckuku.listentime.ui.components.BrowsePage
import io.github.marckuku.listentime.ui.components.SettingsCard
import io.github.marckuku.listentime.ui.components.SettingsDivider
import io.github.marckuku.listentime.ui.components.SettingsRow
import io.github.marckuku.listentime.ui.components.openUrl
import io.github.marckuku.listentime.ui.icons.XmIcons

/** Who wrote each part of this app, under which licence, and the licence text itself. */
internal enum class License(@StringRes val label: Int, val asset: String) {
    Agpl(R.string.license_agpl, "agpl-3.0-or-later"),
    Apache(R.string.license_apache, "apache-2.0"),
    Mit(R.string.license_mit, "mit"),
    Bsd3(R.string.license_bsd3, "bsd-3-clause"),
    Lgpl(R.string.license_lgpl, "lgpl-2.1"),
    Unlicense(R.string.license_unlicense, "unlicense"),
}

/**
 * 开源许可: this app and the two projects it was rewritten from, then the libraries it links and the packages the
 * plugin runtime carries. Licence texts ship with the app, so they read the same offline.
 */
@Composable
internal fun LicensesPage(onOpenText: (License) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current

    BrowsePage(stringResource(R.string.settings_licenses), onBack) {
        SettingsPage {
            SettingsGroup(R.string.licenses_own) {
                SettingsCard {
                    SettingsRow(
                        stringResource(R.string.about_app_name),
                        icon = XmIcons.Outlined.Info,
                        supporting = stringResource(License.Agpl.label),
                        onClick = { onOpenText(License.Agpl) },
                    )
                }
            }
            SettingsGroup(R.string.licenses_origin) {
                SettingsCard {
                    SettingsRow(
                        stringResource(R.string.licenses_xmplus),
                        icon = XmIcons.Outlined.Headphones,
                        supporting = stringResource(License.Agpl.label),
                        onClick = { openUrl(context, "https://github.com/teikengstudio/XMPlus") },
                    )
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.licenses_musicfree),
                        icon = XmIcons.Filled.MusicNote,
                        supporting = stringResource(License.Agpl.label),
                        onClick = { openUrl(context, "https://github.com/maotoumao/MusicFree") },
                    )
                    SettingsDivider()
                    SettingsRow(
                        stringResource(R.string.licenses_downloader),
                        icon = XmIcons.Outlined.CloudUpload,
                        supporting = stringResource(License.Agpl.label),
                        onClick = { openUrl(context, "https://github.com/sld272/Ximalaya-Downloader-Next") },
                    )
                }
            }
            SettingsGroup(R.string.licenses_dependencies) {
                SettingsCard {
                    LicenseRow(License.Apache, R.string.licenses_libs_apache, onOpenText)
                    SettingsDivider()
                    LicenseRow(License.Mit, R.string.licenses_libs_mit, onOpenText)
                    SettingsDivider()
                    LicenseRow(License.Lgpl, R.string.licenses_libs_lgpl, onOpenText)
                }
            }
            SettingsGroup(R.string.licenses_runtime) {
                SettingsCard {
                    LicenseRow(License.Mit, R.string.licenses_packages_mit, onOpenText)
                    SettingsDivider()
                    LicenseRow(License.Bsd3, R.string.licenses_packages_bsd3, onOpenText)
                    SettingsDivider()
                    LicenseRow(License.Unlicense, R.string.licenses_packages_unlicense, onOpenText)
                }
            }
        }
    }
}

/** One licence with the names it covers, which opens the text. */
@Composable
private fun LicenseRow(license: License, @StringRes libraries: Int, onOpenText: (License) -> Unit) {
    SettingsRow(
        stringResource(license.label),
        supporting = stringResource(libraries),
        onClick = { onOpenText(license) },
    )
}

/** A licence read in place: the whole text, selectable, so a copy can be kept elsewhere. */
@Composable
internal fun LicenseTextPage(license: License, onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember(license) {
        runCatching { context.assets.open("licenses/${license.asset}.txt").use { it.readBytes().decodeToString() } }
            .getOrDefault("")
    }

    BrowsePage(stringResource(license.label), onBack) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = XmLayout.ContentWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = XmLayout.PagePadding, vertical = XmLayout.SectionGap),
            ) {
                SelectionContainer {
                    Text(text, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
