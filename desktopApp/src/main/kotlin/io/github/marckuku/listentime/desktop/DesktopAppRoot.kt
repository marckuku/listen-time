package io.github.marckuku.listentime.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowScope
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.ProvideWindowAdaptiveSpec
import io.github.marckuku.listentime.core.designsystem.XmTheme
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.desktop.native.DesktopAudioBackendKind
import io.github.marckuku.listentime.desktop.native.DesktopAudioEngine
import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.isDesktopSystemDark
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.AppLocaleOption
import io.github.marckuku.listentime.shared.ProvideSharedLocale
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.SharedNavItem
import io.github.marckuku.listentime.shared.SharedWidePlaybackDock
import io.github.marckuku.listentime.shared.SharedWorkspaceScaffold
import io.github.marckuku.listentime.shared.WideDockState
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.account_empty
import io.github.marckuku.listentime.shared.generated.resources.account_manage
import io.github.marckuku.listentime.shared.generated.resources.account_primary
import io.github.marckuku.listentime.shared.generated.resources.app_name
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_light
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_system
import io.github.marckuku.listentime.shared.generated.resources.desktop_account_managed_in_listen
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_behavior
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_minimize_tray
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_quit
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_books_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_history_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_empty_plugins_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_libmpv
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_mac_avplayer
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_status
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_unavailable
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_summary
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_settings_summary
import io.github.marckuku.listentime.shared.generated.resources.desktop_settings_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_shortcuts_summary
import io.github.marckuku.listentime.shared.generated.resources.desktop_shortcuts_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_window_close
import io.github.marckuku.listentime.shared.generated.resources.desktop_window_maximize
import io.github.marckuku.listentime.shared.generated.resources.desktop_window_minimize
import io.github.marckuku.listentime.shared.generated.resources.desktop_window_restore
import io.github.marckuku.listentime.shared.generated.resources.language_en
import io.github.marckuku.listentime.shared.generated.resources.language_system
import io.github.marckuku.listentime.shared.generated.resources.language_zh
import io.github.marckuku.listentime.shared.generated.resources.setting_language
import io.github.marckuku.listentime.shared.generated.resources.settings_appearance
import io.github.marckuku.listentime.shared.generated.resources.settings_book_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_listen_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_me_listen_signed_out
import io.github.marckuku.listentime.shared.generated.resources.settings_me_plugins_empty
import io.github.marckuku.listentime.shared.generated.resources.settings_me_plugins_summary
import io.github.marckuku.listentime.shared.generated.resources.settings_music_settings
import io.github.marckuku.listentime.shared.generated.resources.tab_book
import io.github.marckuku.listentime.shared.generated.resources.tab_discover
import io.github.marckuku.listentime.shared.generated.resources.tab_library
import io.github.marckuku.listentime.shared.generated.resources.tab_me
import io.github.marckuku.listentime.shared.generated.resources.tab_music
import org.jetbrains.compose.resources.stringResource

/** Signals composables to suspend non-essential frame requests when the window is minimized or hidden to tray (§6.3). */
val LocalDesktopRenderingPaused = staticCompositionLocalOf { false }

enum class DesktopTab {
    Discover,
    Music,
    Book,
    Library,
    Me,
}

enum class DesktopMeSection {
    Listen,
    Music,
    Book,
    Desktop,
    Appearance,
    Language,
}

@Composable
fun WindowScope.DesktopAppRoot(
    graph: AppGraph,
    audioEngine: DesktopAudioEngine,
    windowStore: DesktopWindowStore,
    snackbarHostState: SnackbarHostState,
    selectedTab: DesktopTab,
    onSelectTab: (DesktopTab) -> Unit,
    renderingPaused: Boolean,
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onRequestClose: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val localeOption by graph.localeController.option.collectAsState()
    val themeMode by windowStore.themeMode.collectAsState()
    val closeBehavior by windowStore.closeBehavior.collectAsState()
    val lyricsState by windowStore.lyrics.collectAsState()
    val audioSnapshot by audioEngine.snapshot.collectAsState()
    val accountsState by graph.accounts.state.collectAsState()
    val installedPlugins by graph.plugins.plugins.collectAsState()
    val recentHistory by graph.listens.records().collectAsState(initial = emptyList())
    val readyAccounts = (accountsState as? AccountsState.Ready)?.accounts.orEmpty()
    val primaryAccountId = readyAccounts.firstOrNull { it.primary }?.identity
    val pluginList = installedPlugins.orEmpty()

    val systemDark = remember { isDesktopSystemDark() }
    val darkTheme = when (themeMode) {
        DesktopThemeMode.System -> systemDark
        DesktopThemeMode.Light -> false
        DesktopThemeMode.Dark -> true
    }

    ProvideSharedLocale(option = localeOption) {
        CompositionLocalProvider(LocalDesktopRenderingPaused provides renderingPaused) {
            XmTheme(darkTheme = darkTheme) {
                ProvideWindowAdaptiveSpec {
                    val navItems = listOf(
                        SharedNavItem(
                            id = DesktopTab.Discover.name,
                            labelRes = Res.string.tab_discover,
                            icon = SharedIcons.Outlined.Headphones,
                            selectedIcon = SharedIcons.Filled.Headphones,
                        ),
                        SharedNavItem(
                            id = DesktopTab.Music.name,
                            labelRes = Res.string.tab_music,
                            icon = SharedIcons.Outlined.MusicNote,
                            selectedIcon = SharedIcons.Filled.MusicNote,
                        ),
                        SharedNavItem(
                            id = DesktopTab.Book.name,
                            labelRes = Res.string.tab_book,
                            icon = SharedIcons.Outlined.MenuBook,
                            selectedIcon = SharedIcons.Filled.MenuBook,
                        ),
                        SharedNavItem(
                            id = DesktopTab.Library.name,
                            labelRes = Res.string.tab_library,
                            icon = SharedIcons.Outlined.History,
                            selectedIcon = SharedIcons.Filled.History,
                        ),
                        SharedNavItem(
                            id = DesktopTab.Me.name,
                            labelRes = Res.string.tab_me,
                            icon = SharedIcons.Filled.Person,
                            selectedIcon = SharedIcons.Filled.Person,
                        ),
                    )

                    val dockState = remember(audioSnapshot) {
                        if (audioSnapshot.phase == PlaybackPhase.Idle && audioSnapshot.durationMs == 0L) {
                            null
                        } else {
                            val progress = if (audioSnapshot.durationMs > 0L) {
                                (audioSnapshot.positionMs.toFloat() / audioSnapshot.durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            WideDockState(
                                title = "",
                                subtitle = "",
                                isPlaying = audioSnapshot.phase == PlaybackPhase.Playing,
                                progress = progress,
                                positionMs = audioSnapshot.positionMs,
                                durationMs = audioSnapshot.durationMs,
                            )
                        }
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            DesktopTitleBar(
                                isMaximized = isMaximized,
                                onMinimize = onMinimize,
                                onToggleMaximize = onToggleMaximize,
                                onClose = onRequestClose,
                            )

                            SharedWorkspaceScaffold(
                                destinations = navItems,
                                selectedId = selectedTab.name,
                                onSelect = { id ->
                                    DesktopTab.entries.firstOrNull { it.name == id }?.let(onSelectTab)
                                },
                                wideDock = dockState?.let { activeDock ->
                                    {
                                        SharedWidePlaybackDock(
                                            state = activeDock,
                                            artwork = {
                                                Surface(
                                                    modifier = Modifier.size(44.dp),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                ) {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            SharedIcons.Outlined.Headphones,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                            },
                                            onOpenPlayer = {},
                                            onPrevious = onPrevious,
                                            onTogglePlay = onPlayPause,
                                            onNext = onNext,
                                            onOpenQueue = {},
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                when (selectedTab) {
                                    DesktopTab.Discover -> DesktopDiscoverPane(
                                        accountCount = readyAccounts.size,
                                        recentCount = recentHistory.size,
                                    )
                                    DesktopTab.Music -> DesktopMusicPane(
                                        pluginNames = pluginList.map { it.info.platform },
                                    )
                                    DesktopTab.Book -> DesktopBookPane()
                                    DesktopTab.Library -> DesktopLibraryPane(
                                        recentTitles = recentHistory.take(40).map { it.trackTitle to it.albumTitle },
                                    )
                                    DesktopTab.Me -> DesktopMePane(
                                        accountIds = readyAccounts.map { it.identity },
                                        primaryAccountId = primaryAccountId,
                                        pluginCount = pluginList.count { it.enabled },
                                        audioBackendKind = audioEngine.backendKind,
                                        audioBackendReady = audioEngine.isBackendReady,
                                        closeBehavior = closeBehavior,
                                        onCloseBehavior = windowStore::setCloseBehavior,
                                        lyricsVisible = lyricsState.visible,
                                        onToggleLyrics = { enabled ->
                                            windowStore.updateLyrics { it.copy(visible = enabled) }
                                        },
                                        themeMode = themeMode,
                                        onThemeMode = windowStore::setThemeMode,
                                        localeOption = localeOption,
                                        onLocaleOption = graph.localeController::select,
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

@Composable
private fun WindowScope.DesktopTitleBar(
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
) {
    val isMac = DesktopOs.current == DesktopOs.Mac
    WindowDraggableArea(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isMac) 34.dp else 40.dp)
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMac) {
                // Reserve clean space for native macOS traffic lights inside the borderless title bar.
                Spacer(Modifier.width(72.dp))
            }
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            if (!isMac) {
                WindowCaptionButton(
                    label = "—", // ui-text: data
                    contentDescription = stringResource(Res.string.desktop_window_minimize),
                    onClick = onMinimize,
                )
                WindowCaptionButton(
                    label = if (isMaximized) "❐" else "□", // ui-text: data
                    contentDescription = stringResource(
                        if (isMaximized) Res.string.desktop_window_restore else Res.string.desktop_window_maximize,
                    ),
                    onClick = onToggleMaximize,
                )
                WindowCaptionButton(
                    label = "×", // ui-text: data
                    contentDescription = stringResource(Res.string.desktop_window_close),
                    destructive = true,
                    onClick = onClose,
                )
            }
        }
    }
}

@Composable
private fun WindowCaptionButton(
    label: String,
    contentDescription: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        hovered && destructive -> MaterialTheme.colorScheme.error
        hovered -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> Color.Transparent
    }
    val fg = when {
        hovered && destructive -> MaterialTheme.colorScheme.onError
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = fg, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun DesktopDiscoverPane(accountCount: Int, recentCount: Int) {
    val spec = LocalWindowSpec.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.tab_discover),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        DesktopSplicedCard {
            Text(
                text = stringResource(Res.string.desktop_account_managed_in_listen),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.desktop_drop_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (accountCount == 0 && recentCount == 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(Res.string.desktop_empty_history_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DesktopMusicPane(pluginNames: List<String>) {
    val spec = LocalWindowSpec.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.tab_music),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (pluginNames.isEmpty()) {
            DesktopSplicedCard {
                Text(
                    text = stringResource(Res.string.desktop_empty_plugins_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(pluginNames) { pluginName ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            SharedIcons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = pluginName,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                }
            }
        }
    }
}

@Composable
private fun DesktopBookPane() {
    val spec = LocalWindowSpec.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.tab_book),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        DesktopSplicedCard {
            Text(
                text = stringResource(Res.string.desktop_empty_books_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DesktopLibraryPane(recentTitles: List<Pair<String, String>>) {
    val spec = LocalWindowSpec.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.tab_library),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        if (recentTitles.isEmpty()) {
            DesktopSplicedCard {
                Text(
                    text = stringResource(Res.string.desktop_empty_history_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(recentTitles) { (title, subtitle) ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                }
            }
        }
    }
}

@Composable
private fun DesktopMePane(
    accountIds: List<String>,
    primaryAccountId: String?,
    pluginCount: Int,
    audioBackendKind: DesktopAudioBackendKind,
    audioBackendReady: Boolean,
    closeBehavior: CloseBehavior,
    onCloseBehavior: (CloseBehavior) -> Unit,
    lyricsVisible: Boolean,
    onToggleLyrics: (Boolean) -> Unit,
    themeMode: DesktopThemeMode,
    onThemeMode: (DesktopThemeMode) -> Unit,
    localeOption: AppLocaleOption,
    onLocaleOption: (AppLocaleOption) -> Unit,
) {
    var selectedSection by remember { mutableStateOf(DesktopMeSection.Desktop) }
    val spec = LocalWindowSpec.current

    val listPane: @Composable () -> Unit = {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.tab_me),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            item {
                // Strictly no global Ximalaya account header on "Me" top; accounts live inside Listen settings only.
                MeIndexRow(
                    title = stringResource(Res.string.settings_listen_settings),
                    subtitle = primaryAccountId ?: stringResource(Res.string.settings_me_listen_signed_out),
                    selected = selectedSection == DesktopMeSection.Listen,
                    onClick = { selectedSection = DesktopMeSection.Listen },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.settings_music_settings),
                    subtitle = if (pluginCount > 0) {
                        stringResource(Res.string.settings_me_plugins_summary, pluginCount)
                    } else {
                        stringResource(Res.string.settings_me_plugins_empty)
                    },
                    selected = selectedSection == DesktopMeSection.Music,
                    onClick = { selectedSection = DesktopMeSection.Music },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.settings_book_settings),
                    subtitle = "",
                    selected = selectedSection == DesktopMeSection.Book,
                    onClick = { selectedSection = DesktopMeSection.Book },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.desktop_settings_title),
                    subtitle = stringResource(Res.string.desktop_settings_summary),
                    selected = selectedSection == DesktopMeSection.Desktop,
                    onClick = { selectedSection = DesktopMeSection.Desktop },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.settings_appearance),
                    subtitle = stringResource(
                        when (themeMode) {
                            DesktopThemeMode.System -> Res.string.appearance_theme_system
                            DesktopThemeMode.Light -> Res.string.appearance_theme_light
                            DesktopThemeMode.Dark -> Res.string.appearance_theme_dark
                        },
                    ),
                    selected = selectedSection == DesktopMeSection.Appearance,
                    onClick = { selectedSection = DesktopMeSection.Appearance },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.setting_language),
                    subtitle = stringResource(
                        when (localeOption) {
                            AppLocaleOption.System -> Res.string.language_system
                            AppLocaleOption.Chinese -> Res.string.language_zh
                            AppLocaleOption.English -> Res.string.language_en
                        },
                    ),
                    selected = selectedSection == DesktopMeSection.Language,
                    onClick = { selectedSection = DesktopMeSection.Language },
                )
            }
        }
    }

    val detailPane: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = spec.pagePadding, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (selectedSection) {
                DesktopMeSection.Listen -> {
                    Text(
                        text = stringResource(Res.string.settings_listen_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DesktopSplicedCard {
                        Text(
                            text = stringResource(Res.string.account_manage),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(6.dp))
                        if (accountIds.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.account_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            for (id in accountIds) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(text = id, style = MaterialTheme.typography.bodyMedium)
                                    if (id == primaryAccountId) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(Res.string.account_primary),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                DesktopMeSection.Music -> {
                    Text(
                        text = stringResource(Res.string.settings_music_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DesktopSplicedCard {
                        Text(
                            text = stringResource(Res.string.desktop_empty_plugins_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DesktopMeSection.Book -> {
                    Text(
                        text = stringResource(Res.string.settings_book_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DesktopSplicedCard {
                        Text(
                            text = stringResource(Res.string.desktop_empty_books_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DesktopMeSection.Desktop -> {
                    Text(
                        text = stringResource(Res.string.desktop_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DesktopSplicedCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.desktop_lyrics_title),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = stringResource(Res.string.desktop_lyrics_summary),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = lyricsVisible, onCheckedChange = onToggleLyrics)
                        }
                    }
                    DesktopSplicedCard {
                        Text(
                            text = stringResource(Res.string.desktop_close_behavior),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OptionPill(
                                label = stringResource(Res.string.desktop_close_minimize_tray),
                                selected = closeBehavior == CloseBehavior.MinimizeToTray,
                                onClick = { onCloseBehavior(CloseBehavior.MinimizeToTray) },
                            )
                            OptionPill(
                                label = stringResource(Res.string.desktop_close_quit),
                                selected = closeBehavior == CloseBehavior.QuitImmediately,
                                onClick = { onCloseBehavior(CloseBehavior.QuitImmediately) },
                            )
                        }
                    }
                    DesktopSplicedCard {
                        Text(
                            text = stringResource(Res.string.desktop_engine_status),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        val backendLabel = when {
                            !audioBackendReady -> stringResource(Res.string.desktop_engine_unavailable)
                            audioBackendKind == DesktopAudioBackendKind.MacAvPlayer ->
                                stringResource(Res.string.desktop_engine_mac_avplayer)
                            audioBackendKind == DesktopAudioBackendKind.Libmpv ->
                                stringResource(Res.string.desktop_engine_libmpv)
                            else -> stringResource(Res.string.desktop_engine_unavailable)
                        }
                        Text(
                            text = backendLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(Res.string.desktop_shortcuts_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(Res.string.desktop_shortcuts_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                DesktopMeSection.Appearance -> {
                    Text(
                        text = stringResource(Res.string.appearance_theme),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DesktopSplicedCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OptionPill(
                                label = stringResource(Res.string.appearance_theme_system),
                                selected = themeMode == DesktopThemeMode.System,
                                onClick = { onThemeMode(DesktopThemeMode.System) },
                            )
                            OptionPill(
                                label = stringResource(Res.string.appearance_theme_light),
                                selected = themeMode == DesktopThemeMode.Light,
                                onClick = { onThemeMode(DesktopThemeMode.Light) },
                            )
                            OptionPill(
                                label = stringResource(Res.string.appearance_theme_dark),
                                selected = themeMode == DesktopThemeMode.Dark,
                                onClick = { onThemeMode(DesktopThemeMode.Dark) },
                            )
                        }
                    }
                }
                DesktopMeSection.Language -> {
                    Text(
                        text = stringResource(Res.string.setting_language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    DesktopSplicedCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OptionPill(
                                label = stringResource(Res.string.language_system),
                                selected = localeOption == AppLocaleOption.System,
                                onClick = { onLocaleOption(AppLocaleOption.System) },
                            )
                            OptionPill(
                                label = stringResource(Res.string.language_zh),
                                selected = localeOption == AppLocaleOption.Chinese,
                                onClick = { onLocaleOption(AppLocaleOption.Chinese) },
                            )
                            OptionPill(
                                label = stringResource(Res.string.language_en),
                                selected = localeOption == AppLocaleOption.English,
                                onClick = { onLocaleOption(AppLocaleOption.English) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (spec.isDualPane) {
        SharedDualPaneContent(listPane = listPane, detailPane = detailPane)
    } else {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(0.45f)) { listPane() }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
            Box(Modifier.weight(0.55f)) { detailPane() }
        }
    }
}

@Composable
private fun DesktopSplicedCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun MeIndexRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        hovered -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        modifier = Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
