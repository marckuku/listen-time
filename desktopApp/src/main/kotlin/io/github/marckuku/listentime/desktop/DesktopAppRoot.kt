package io.github.marckuku.listentime.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import io.github.marckuku.listentime.shared.ui.SharedThinSlider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import java.awt.Rectangle
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.ProvideWindowAdaptiveSpec
import io.github.marckuku.listentime.core.designsystem.XmAlertDialog
import io.github.marckuku.listentime.core.designsystem.XmTheme
import io.github.marckuku.listentime.core.designsystem.rememberPlatformAnimationsEnabled
import io.github.marckuku.listentime.core.designsystem.xmVerticalScroll
import io.github.marckuku.listentime.core.designsystem.xmVerticalScrollbar
import io.github.marckuku.listentime.core.media.MusicPlayMode
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.MusicArtist
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.plugin.splitArtists
import io.github.marckuku.listentime.desktop.native.DesktopAudioBackendKind
import io.github.marckuku.listentime.desktop.native.DesktopAudioEngine
import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.isDesktopSystemDark
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.AppLocaleOption
import io.github.marckuku.listentime.shared.LocalSharedBackDispatcher
import io.github.marckuku.listentime.shared.LocalSharedBottomInset
import io.github.marckuku.listentime.shared.LocalSharedDetailPaneLayout
import io.github.marckuku.listentime.shared.LocalSharedTopChromeInsets
import io.github.marckuku.listentime.shared.ProvideSharedLocale
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedBackDispatcher
import io.github.marckuku.listentime.shared.SharedBackHandler
import io.github.marckuku.listentime.shared.SharedDetailPaneLayout
import io.github.marckuku.listentime.shared.SharedDetailScrollColumn
import io.github.marckuku.listentime.shared.SharedTopChromeInsets
import io.github.marckuku.listentime.shared.SharedCompactMiniPlayer
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.SharedImmersiveKind
import io.github.marckuku.listentime.shared.SharedNavItem
import io.github.marckuku.listentime.shared.SharedNavSection
import io.github.marckuku.listentime.shared.SharedWidePlaybackDock
import io.github.marckuku.listentime.shared.SharedWorkspaceScaffold
import io.github.marckuku.listentime.shared.WideDockState
import io.github.marckuku.listentime.shared.formatDockTime
import io.github.marckuku.listentime.shared.backup.SharedBackupDraft
import io.github.marckuku.listentime.shared.backup.SharedBackupScreen
import io.github.marckuku.listentime.shared.book.SharedBookDetailScreen
import io.github.marckuku.listentime.shared.book.SharedBookNarrationCoordinator
import io.github.marckuku.listentime.shared.book.SharedBookReaderScreen
import io.github.marckuku.listentime.shared.book.SharedNarrationPlayerOverlay
import io.github.marckuku.listentime.shared.book.SharedReaderCommand
import io.github.marckuku.listentime.shared.book.SharedBookSearchScreen
import io.github.marckuku.listentime.shared.book.SharedBookShelfScreen
import io.github.marckuku.listentime.shared.book.SharedBookSourcesScreen
import io.github.marckuku.listentime.shared.book.SharedRssWebRequest
import io.github.marckuku.listentime.shared.downloads.SharedDownloadsScreen
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_back
import io.github.marckuku.listentime.shared.generated.resources.action_confirm
import io.github.marckuku.listentime.shared.generated.resources.app_name
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_light
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_system
import io.github.marckuku.listentime.shared.generated.resources.book_reader_next_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_reader_prev_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_settings_sources_empty
import io.github.marckuku.listentime.shared.generated.resources.book_settings_sources_hint
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_chapter
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_minutes
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_off
import io.github.marckuku.listentime.shared.generated.resources.book_tts_sleep_timer
import io.github.marckuku.listentime.shared.generated.resources.book_tts_stop
import io.github.marckuku.listentime.shared.generated.resources.player_sleep_add_five
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_behavior
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_minimize_tray
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_quit
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_libmpv
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_mac_avplayer
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_status
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_unavailable
import io.github.marckuku.listentime.shared.generated.resources.desktop_engine_win_native
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_larger
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_size_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_font_smaller
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_locked_summary
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_locked_title
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_reset_position
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_reset_position_done
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_show_translation
import io.github.marckuku.listentime.shared.generated.resources.desktop_lyrics_show_translation_summary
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
import io.github.marckuku.listentime.shared.generated.resources.downloads_title
import io.github.marckuku.listentime.shared.generated.resources.language_en
import io.github.marckuku.listentime.shared.generated.resources.language_system
import io.github.marckuku.listentime.shared.generated.resources.language_zh
import io.github.marckuku.listentime.shared.generated.resources.music_like
import io.github.marckuku.listentime.shared.generated.resources.music_mode_queue
import io.github.marckuku.listentime.shared.generated.resources.music_mode_shuffle
import io.github.marckuku.listentime.shared.generated.resources.music_mode_single
import io.github.marckuku.listentime.shared.generated.resources.music_quality_switch_failed
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_cross
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_cross_named
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_generic
import io.github.marckuku.listentime.shared.generated.resources.music_resolving_source
import io.github.marckuku.listentime.shared.generated.resources.player_bookmarks
import io.github.marckuku.listentime.shared.generated.resources.player_music_mute
import io.github.marckuku.listentime.shared.generated.resources.player_sleep
import io.github.marckuku.listentime.shared.generated.resources.player_speed_value
import io.github.marckuku.listentime.shared.generated.resources.player_volume
import io.github.marckuku.listentime.shared.generated.resources.player_volume_mute
import io.github.marckuku.listentime.shared.generated.resources.player_volume_value
import io.github.marckuku.listentime.shared.generated.resources.setting_language
import io.github.marckuku.listentime.shared.generated.resources.settings_about
import io.github.marckuku.listentime.shared.generated.resources.settings_ai_service
import io.github.marckuku.listentime.shared.generated.resources.settings_appearance
import io.github.marckuku.listentime.shared.generated.resources.settings_backup
import io.github.marckuku.listentime.shared.generated.resources.settings_book_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_content_modules
import io.github.marckuku.listentime.shared.generated.resources.settings_content_modules_hint
import io.github.marckuku.listentime.shared.generated.resources.settings_content_preference
import io.github.marckuku.listentime.shared.generated.resources.settings_content_section
import io.github.marckuku.listentime.shared.generated.resources.settings_data_other_section
import io.github.marckuku.listentime.shared.generated.resources.settings_general_section
import io.github.marckuku.listentime.shared.generated.resources.settings_listen_settings
import io.github.marckuku.listentime.shared.generated.resources.settings_me_listen_error
import io.github.marckuku.listentime.shared.generated.resources.settings_me_listen_loading
import io.github.marckuku.listentime.shared.generated.resources.settings_me_listen_signed_out
import io.github.marckuku.listentime.shared.generated.resources.settings_me_plugins_empty
import io.github.marckuku.listentime.shared.generated.resources.settings_me_plugins_summary
import io.github.marckuku.listentime.shared.generated.resources.settings_music_settings
import io.github.marckuku.listentime.shared.generated.resources.tab_book
import io.github.marckuku.listentime.shared.generated.resources.tab_discover
import io.github.marckuku.listentime.shared.generated.resources.tab_library
import io.github.marckuku.listentime.shared.generated.resources.tab_me
import io.github.marckuku.listentime.shared.generated.resources.tab_music
import io.github.marckuku.listentime.shared.library.SharedLibraryScreen
import io.github.marckuku.listentime.shared.listen.SharedAlbumDetailScreen
import io.github.marckuku.listentime.shared.listen.SharedAnchorDetailScreen
import io.github.marckuku.listentime.shared.listen.SharedListenDiscoverScreen
import io.github.marckuku.listentime.shared.listen.SharedListenPlayerOverlay
import io.github.marckuku.listentime.shared.listen.SharedPlayerCompanionTab
import io.github.marckuku.listentime.shared.listen.SharedSleepDialog
import io.github.marckuku.listentime.shared.listen.SharedSpeedDialog
import io.github.marckuku.listentime.shared.listen.formatSpeedTag
import io.github.marckuku.listentime.shared.listen.sharedMusicQualityLabel
import io.github.marckuku.listentime.shared.music.SharedMusicDetailScreen
import io.github.marckuku.listentime.shared.music.SharedMusicDetailTarget
import io.github.marckuku.listentime.shared.music.SharedMusicDiscoverScreen
import io.github.marckuku.listentime.shared.music.SharedPluginsScreen
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.playback.SharedPlaybackCoordinator
import io.github.marckuku.listentime.shared.settings.SharedAboutPanel
import io.github.marckuku.listentime.shared.settings.SharedAiSettingsPanel
import io.github.marckuku.listentime.shared.settings.SharedAppearancePanel
import io.github.marckuku.listentime.shared.settings.SharedBookSettingsPanel
import io.github.marckuku.listentime.shared.settings.SharedContentModule
import io.github.marckuku.listentime.shared.settings.SharedContentModules
import io.github.marckuku.listentime.shared.settings.SharedListenSettingsPanel
import io.github.marckuku.listentime.shared.settings.SharedMusicSettingsPanel
import io.github.marckuku.listentime.shared.settings.SharedThemeMode
import io.github.marckuku.listentime.shared.settings.SharedUpdateState
import io.github.marckuku.listentime.shared.settings.sharedAiSummaryText
import io.github.marckuku.listentime.shared.ui.LocalSharedOpenAiSettings
import io.github.marckuku.listentime.shared.ui.LocalSharedPlaybackRunning
import io.github.marckuku.listentime.shared.ui.LocalSharedRenderingPaused
import io.github.marckuku.listentime.shared.ui.LocalSharedTextInputFocusTracker
import io.github.marckuku.listentime.shared.ui.SharedChoiceOption
import io.github.marckuku.listentime.shared.ui.SharedKeepAliveTabHost
import io.github.marckuku.listentime.shared.ui.SharedMenu
import io.github.marckuku.listentime.shared.ui.SharedMenuItem
import io.github.marckuku.listentime.shared.ui.SharedSegmentedSettingsCard
import io.github.marckuku.listentime.shared.ui.SharedSettingsChoiceDialog
import io.github.marckuku.listentime.shared.ui.SharedSettingsPillButton
import io.github.marckuku.listentime.shared.ui.SharedSettingsTone
import io.github.marckuku.listentime.shared.ui.SharedSlidingSegments
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsGroup
import io.github.marckuku.listentime.shared.ui.SharedSplicedSettingsRow
import io.github.marckuku.listentime.shared.ui.SharedStackAnimatedContent
import io.github.marckuku.listentime.shared.ui.SharedTextInputFocusTracker
import io.github.marckuku.listentime.shared.ui.SharedTopGlassIconButton
import io.github.marckuku.listentime.shared.ui.SharedXmSwitch
import io.github.marckuku.listentime.shared.ui.rememberSharedPageSlideSpec
import io.github.marckuku.listentime.shared.ui.rememberSharedSettingsPalette
import io.github.marckuku.listentime.shared.ui.sharedBackTransform
import io.github.marckuku.listentime.shared.ui.sharedOpenTransform
import io.github.marckuku.listentime.shared.ui.sharedPressable
import io.github.marckuku.listentime.shared.ui.sharedQuietSelectable
import io.github.marckuku.listentime.shared.ui.sharedTabular
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

internal const val DesktopAppVersionName = "0.4.0-rc.2"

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
    Downloads,
    Ai,
    Desktop,
    Appearance,
    Language,
    Backup,
    About,
}

sealed interface DesktopListenRoute {
    data class AlbumDetail(val albumId: String) : DesktopListenRoute
    data class AnchorDetail(val uid: String) : DesktopListenRoute
}

sealed interface DesktopMusicRoute {
    data class Detail(val target: SharedMusicDetailTarget) : DesktopMusicRoute
    data object Plugins : DesktopMusicRoute
}

sealed interface DesktopBookRoute {
    data object Sources : DesktopBookRoute
    data object Search : DesktopBookRoute
    data class Detail(val book: Book) : DesktopBookRoute
}

sealed interface DesktopLibraryRoute {
    data class AlbumDetail(val albumId: String) : DesktopLibraryRoute
    data class AnchorDetail(val uid: String) : DesktopLibraryRoute
    data class MusicDetail(val target: SharedMusicDetailTarget) : DesktopLibraryRoute
}

data class DesktopReaderSession(
    val book: Book,
    val chapterIndex: Int? = null,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WindowScope.DesktopAppRoot(
    graph: AppGraph,
    audioEngine: DesktopAudioEngine,
    playback: SharedPlaybackCoordinator,
    bookNarration: SharedBookNarrationCoordinator,
    windowStore: DesktopWindowStore,
    windowState: WindowState,
    snackbarHostState: SnackbarHostState,
    selectedTab: DesktopTab,
    onSelectTab: (DesktopTab) -> Unit,
    onReselectTab: (DesktopTab) -> Unit,
    selectedMeSection: DesktopMeSection,
    onSelectMeSection: (DesktopMeSection) -> Unit,
    listenDetailStack: List<DesktopListenRoute>,
    onPushListenRoute: (DesktopListenRoute) -> Unit,
    onPopListenRoute: () -> Unit,
    musicDetailStack: List<DesktopMusicRoute>,
    onPushMusicRoute: (DesktopMusicRoute) -> Unit,
    onPopMusicRoute: () -> Unit,
    bookDetailStack: List<DesktopBookRoute>,
    onPushBookRoute: (DesktopBookRoute) -> Unit,
    onPopBookRoute: () -> Unit,
    libraryDetailStack: List<DesktopLibraryRoute>,
    onPushLibraryRoute: (DesktopLibraryRoute) -> Unit,
    onPopLibraryRoute: () -> Unit,
    activeReaderSession: DesktopReaderSession?,
    onOpenReader: (Book, Int?) -> Unit,
    onCloseReader: () -> Unit,
    readerCommandEvent: Pair<Int, SharedReaderCommand>?,
    onRequestImportLocalBook: () -> Unit,
    onRequestImportBookSourceFile: () -> Unit,
    onRequestImportPluginFile: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onOpenRssWeb: ((SharedRssWebRequest) -> Unit)? = null,
    onRevealPath: (String) -> Unit = {},
    onPickBackupExportPath: suspend () -> String?,
    onPickBackupImportPath: suspend () -> String?,
    onBeforeBackupRestore: suspend () -> Unit,
    onAfterBackupRestore: () -> Unit = {},
    onShowSnackbar: (String) -> Unit,
    searchTriggerNonce: Int,
    musicSearchTriggerNonce: Int,
    librarySearchTriggerNonce: Int = 0,
    focusTracker: SharedTextInputFocusTracker,
    backDispatcher: SharedBackDispatcher,
    clearFocusNonce: Int,
    showPlayerOverlay: Boolean,
    onShowPlayerOverlay: (Boolean) -> Unit,
    renderingPaused: Boolean,
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onRequestClose: () -> Unit,
    updateState: SharedUpdateState? = null,
    onCheckUpdates: (() -> Unit)? = null,
    onSetAutoCheck: ((Boolean) -> Unit)? = null,
    onRestoreIgnoredUpdate: (() -> Unit)? = null,
    onDownloadUpdate: (() -> Unit)? = null,
) {
    val localeOption by graph.localeController.option.collectAsState()
    val appScope = rememberCoroutineScope()
    val themeMode by windowStore.themeMode.collectAsState()
    val seedColorArgb by windowStore.seedColor.collectAsState()
    val oledBlack by windowStore.oledBlack.collectAsState()
    val textScale by windowStore.textScale.collectAsState()
    val contentModules by graph.contentModules.state.collectAsState()
    val aiConfig by graph.aiSettings.config.collectAsState()
    val closeBehavior by windowStore.closeBehavior.collectAsState()
    val lyricsState by windowStore.lyrics.collectAsState()
    val nowPlaying by playback.state.collectAsState()
    val narrationState by bookNarration.state.collectAsState()
    val bookShelf by graph.books.shelf.collectAsState()
    val accountsState by graph.accounts.state.collectAsState()
    val installedPlugins by graph.plugins.plugins.collectAsState()
    val bookSources by graph.books.sources.collectAsState()
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val downloadTasks by graph.downloads.list.collectAsState()
    val readyAccounts = (accountsState as? AccountsState.Ready)?.accounts.orEmpty()
    val primaryAccountId = readyAccounts.firstOrNull { it.primary }?.uid
    val pluginList = installedPlugins.orEmpty()
    val enabledBookSourceCount = bookSources.count { it.enabled && it.isTextSource() }
    val totalBookSourceCount = bookSources.size
    val currentEpisodeId = (nowPlaying.content as? SharedPlaybackContent.Episode)?.track?.id
    val currentSong = (nowPlaying.content as? SharedPlaybackContent.Song)?.item
    val currentSongKey = currentSong?.key
    val isCurrentSongLiked = currentSong != null && likedSongs.any { it.isSame(currentSong) }
    var playerInitialTab by remember { mutableStateOf<SharedPlayerCompanionTab?>(null) }
    var showNarrationOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(narrationState.active) {
        if (!narrationState.active) showNarrationOverlay = false
    }
    LaunchedEffect(activeReaderSession, showPlayerOverlay) {
        if (activeReaderSession != null || showPlayerOverlay) showNarrationOverlay = false
    }

    val systemDark = remember { isDesktopSystemDark() }
    val darkTheme = when (themeMode) {
        DesktopThemeMode.System -> systemDark
        DesktopThemeMode.Light -> false
        DesktopThemeMode.Dark -> true
    }

    ProvideSharedLocale(option = localeOption) {
        val baseDensity = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(baseDensity.density, fontScale = baseDensity.fontScale * textScale),
            LocalDesktopRenderingPaused provides renderingPaused,
            LocalSharedRenderingPaused provides renderingPaused,
            LocalSharedTextInputFocusTracker provides focusTracker,
            LocalSharedBackDispatcher provides backDispatcher,
            LocalSharedPlaybackRunning provides (nowPlaying.isPlaying || (narrationState.active && narrationState.speaking && !narrationState.paused)),
            LocalSharedOpenAiSettings provides {
                onCloseReader()
                showNarrationOverlay = false
                onShowPlayerOverlay(false)
                onSelectTab(DesktopTab.Me)
                onSelectMeSection(DesktopMeSection.Ai)
            },
        ) {
            val focusManager = LocalFocusManager.current
            LaunchedEffect(clearFocusNonce) {
                if (clearFocusNonce > 0) focusManager.clearFocus()
            }

            // If user hides the currently viewed content module, move cleanly to the preferred active module.
            LaunchedEffect(contentModules, selectedTab) {
                val tabDisabled = when (selectedTab) {
                    DesktopTab.Discover -> SharedContentModule.Listen !in contentModules.enabled
                    DesktopTab.Music -> SharedContentModule.Music !in contentModules.enabled
                    DesktopTab.Book -> SharedContentModule.Book !in contentModules.enabled
                    else -> false
                }
                if (tabDisabled) {
                    onSelectTab(
                        when (contentModules.first) {
                            SharedContentModule.Listen -> DesktopTab.Discover
                            SharedContentModule.Music -> DesktopTab.Music
                            SharedContentModule.Book -> DesktopTab.Book
                        },
                    )
                }
            }

            // If user disables the content module currently open in Me settings, redirect to an active section.
            LaunchedEffect(contentModules, selectedMeSection) {
                val sectionDisabled = when (selectedMeSection) {
                    DesktopMeSection.Listen -> SharedContentModule.Listen !in contentModules.enabled
                    DesktopMeSection.Music -> SharedContentModule.Music !in contentModules.enabled
                    DesktopMeSection.Book -> SharedContentModule.Book !in contentModules.enabled
                    DesktopMeSection.Language -> true
                    else -> false
                }
                if (sectionDisabled) {
                    val fallback = when (contentModules.first) {
                        SharedContentModule.Listen -> DesktopMeSection.Listen
                        SharedContentModule.Music -> DesktopMeSection.Music
                        SharedContentModule.Book -> DesktopMeSection.Book
                    }
                    onSelectMeSection(fallback)
                }
            }

            XmTheme(
                seedColor = seedColorArgb?.let { Color(it.toInt()) },
                darkTheme = darkTheme,
                oledBlack = oledBlack,
            ) {
                ProvideWindowAdaptiveSpec {
                    val windowSpec = LocalWindowSpec.current
                    val isMac = DesktopOs.current == DesktopOs.Mac
                    val isImmersive = activeReaderSession != null ||
                        (showNarrationOverlay && narrationState.active) ||
                        (showPlayerOverlay && nowPlaying.isActive)
                    val orderedModules = buildList {
                        if (contentModules.first in contentModules.enabled) add(contentModules.first)
                        SharedContentModule.entries
                            .filter { it in contentModules.enabled && it != contentModules.first }
                            .forEach { add(it) }
                    }
                    val navItems = buildList {
                        orderedModules.forEach { module ->
                            when (module) {
                                SharedContentModule.Listen -> add(
                                    SharedNavItem(
                                        id = DesktopTab.Discover.name,
                                        labelRes = Res.string.tab_discover,
                                        icon = SharedIcons.Outlined.Headphones,
                                        selectedIcon = SharedIcons.Filled.Headphones,
                                        section = SharedNavSection.Primary,
                                    ),
                                )
                                SharedContentModule.Music -> add(
                                    SharedNavItem(
                                        id = DesktopTab.Music.name,
                                        labelRes = Res.string.tab_music,
                                        icon = SharedIcons.Outlined.MusicNote,
                                        selectedIcon = SharedIcons.Filled.MusicNote,
                                        section = SharedNavSection.Primary,
                                    ),
                                )
                                SharedContentModule.Book -> add(
                                    SharedNavItem(
                                        id = DesktopTab.Book.name,
                                        labelRes = Res.string.tab_book,
                                        icon = SharedIcons.Outlined.MenuBook,
                                        selectedIcon = SharedIcons.Filled.MenuBook,
                                        section = SharedNavSection.Primary,
                                    ),
                                )
                            }
                        }
                        add(
                            SharedNavItem(
                                id = DesktopTab.Library.name,
                                labelRes = Res.string.tab_library,
                                icon = SharedIcons.Outlined.History,
                                selectedIcon = SharedIcons.Filled.History,
                                section = SharedNavSection.Secondary,
                            ),
                        )
                        add(
                            SharedNavItem(
                                id = DesktopTab.Me.name,
                                labelRes = Res.string.tab_me,
                                icon = SharedIcons.Outlined.Person,
                                selectedIcon = SharedIcons.Filled.Person,
                                section = SharedNavSection.Footer,
                            ),
                        )
                    }

                    val narrationDockActive = narrationState.active
                    val songResolvingText = if (
                        nowPlaying.content is SharedPlaybackContent.Song &&
                        (nowPlaying.phase == PlaybackPhase.Preparing || nowPlaying.resolveProgress != null)
                    ) {
                        val rp = nowPlaying.resolveProgress
                        when {
                            rp == null -> stringResource(Res.string.music_resolving_generic)
                            rp.isCrossSource && rp.sourceName.isNotBlank() ->
                                stringResource(Res.string.music_resolving_cross_named, rp.sourceName)
                            rp.isCrossSource -> stringResource(Res.string.music_resolving_cross)
                            rp.sourceName.isNotBlank() ->
                                stringResource(Res.string.music_resolving_source, rp.sourceName)
                            else -> stringResource(Res.string.music_resolving_generic)
                        }
                    } else null
                    val dockState = remember(nowPlaying, songResolvingText) {
                        nowPlaying.toWideDockState()?.copy(statusOverride = songResolvingText)
                    }
                    val narrationDockState = remember(narrationState) {
                        if (!narrationState.active) {
                            null
                        } else {
                            val totalParas = narrationState.totalParagraphs.coerceAtLeast(1)
                            val fallbackRatio = ((narrationState.paragraphIndex + 1).toFloat() / totalParas.toFloat()).coerceIn(0f, 1f)
                            val ratio = if (narrationState.durationMs > 0L) narrationState.progress else fallbackRatio
                            val sub = buildString {
                                if (!narrationState.currentSpeaker.isNullOrBlank()) {
                                    append(narrationState.currentSpeaker)
                                    append(" · ") // ui-text: data
                                }
                                if (narrationState.chapterTitle.isNotBlank()) {
                                    append(narrationState.chapterTitle)
                                }
                                if (narrationState.currentText.isNotBlank()) {
                                    if (isNotEmpty()) append(" · ") // ui-text: data
                                    append(narrationState.currentText)
                                }
                            }
                            WideDockState(
                                trackId = "narration:${narrationState.bookUrl}:${narrationState.chapterIndex}",
                                title = narrationState.bookName,
                                subtitle = sub,
                                isPlaying = narrationState.speaking && !narrationState.paused,
                                isBusy = narrationState.loading,
                                progress = ratio,
                                positionMs = narrationState.positionMs,
                                durationMs = narrationState.durationMs,
                                leadingProgressText = if (narrationState.durationMs > 0L) {
                                    formatDockTime(narrationState.positionMs)
                                } else {
                                    "${(narrationState.paragraphIndex + 1).coerceAtMost(totalParas)}/$totalParas" // ui-text: data
                                },
                                trailingProgressText = if (narrationState.durationMs > 0L) {
                                    formatDockTime(narrationState.durationMs)
                                } else if (narrationState.totalChapters > 0) {
                                    "${narrationState.chapterIndex + 1}/${narrationState.totalChapters}" // ui-text: data
                                } else {
                                    null
                                },
                                canPrevious = true,
                                canNext = true,
                            )
                        }
                    }
                    fun openNarrationPlayer() {
                        if (!narrationState.active) return
                        onShowPlayerOverlay(false)
                        showNarrationOverlay = true
                    }
                    LaunchedEffect(narrationState.active) {
                        if (!narrationState.active && showNarrationOverlay) showNarrationOverlay = false
                    }
                    LaunchedEffect(nowPlaying.isActive) {
                        if (!nowPlaying.isActive && showPlayerOverlay) onShowPlayerOverlay(false)
                    }
                    val animate = rememberPlatformAnimationsEnabled()
                    val motion = MaterialTheme.motionScheme
                    val readerSettings by graph.books.readerSettings.collectAsState()
                    val hasDetailBackdrop = !isImmersive && (
                        (selectedTab == DesktopTab.Discover && listenDetailStack.lastOrNull() is DesktopListenRoute.AlbumDetail) ||
                            (selectedTab == DesktopTab.Discover && listenDetailStack.lastOrNull() is DesktopListenRoute.AnchorDetail) ||
                            (selectedTab == DesktopTab.Book && bookDetailStack.lastOrNull() is DesktopBookRoute.Detail) ||
                            (selectedTab == DesktopTab.Music && musicDetailStack.lastOrNull() is DesktopMusicRoute.Detail)
                        )
                    val seamlessOverlayTitleBar = isImmersive || hasDetailBackdrop
                    val readerDarkOverride = if (activeReaderSession != null) {
                        readerSettings.activePreset()?.isDark ?: darkTheme
                    } else {
                        null
                    }
                    val controlsLayout = remember {
                        if (DesktopOs.current == DesktopOs.Linux) linuxDesktopControlsLayout else DesktopControlsLayout()
                    }
                    val hasLeadingControls = !isMac && controlsLayout.leading.isNotEmpty()
                    val hasTrailingControls = !isMac && controlsLayout.trailing.isNotEmpty()
                    val leadingClusterInset = if (hasLeadingControls) (controlsLayout.leading.size * 38 + 16).dp else 0.dp
                    val trailingClusterInset = if (hasTrailingControls) {
                        if (DesktopOs.current == DesktopOs.Windows) {
                            (controlsLayout.trailing.size * 46 + 8).dp
                        } else {
                            (controlsLayout.trailing.size * 38 + 16).dp
                        }
                    } else {
                        0.dp
                    }
                    val topChromeInsets = when {
                        isMac && isImmersive -> SharedTopChromeInsets(leadingInset = 78.dp)
                        !isMac && isImmersive -> SharedTopChromeInsets(
                            leadingInset = leadingClusterInset,
                            trailingInset = trailingClusterInset,
                        )
                        !isMac && hasDetailBackdrop -> SharedTopChromeInsets(topInset = 34.dp)
                        else -> SharedTopChromeInsets()
                    }
                    val workspaceTopOffset = when {
                        isMac && !isImmersive && !windowSpec.useSideNav -> 30.dp
                        !isMac && !seamlessOverlayTitleBar -> 36.dp
                        else -> 0.dp
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .background(MaterialTheme.colorScheme.background),
                        ) {
                            CompositionLocalProvider(LocalSharedTopChromeInsets provides topChromeInsets) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = workspaceTopOffset),
                            ) {
                            SharedWorkspaceScaffold(
                                destinations = navItems,
                                selectedId = selectedTab.name,
                                onSelect = { id ->
                                    val target = DesktopTab.entries.firstOrNull { it.name == id } ?: return@SharedWorkspaceScaffold
                                    if (target == selectedTab) {
                                        onReselectTab(target)
                                    } else {
                                        onSelectTab(target)
                                    }
                                },
                                railTopContent = if (isMac && windowSpec.useSideNav) {
                                    {
                                        WindowDraggableArea(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(36.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                immersiveKind = if (activeReaderSession != null) {
                                    SharedImmersiveKind.Book
                                } else {
                                    SharedImmersiveKind.Player
                                },
                                immersiveContent = when {
                                    activeReaderSession != null -> {
                                        {
                                            SharedBookReaderScreen(
                                                initialBook = activeReaderSession.book,
                                                initialChapterIndex = activeReaderSession.chapterIndex,
                                                graph = graph,
                                                narration = bookNarration,
                                                readerCommandEvent = readerCommandEvent,
                                                topLeadingInset = if (isMac) 78.dp else 0.dp,
                                                topSafeInset = if (!isMac) 36.dp else 0.dp,
                                                onOpenNarrationPlayer = {
                                                    onCloseReader()
                                                    showNarrationOverlay = true
                                                },
                                                onOpenAiSettings = {
                                                    onCloseReader()
                                                    onSelectTab(DesktopTab.Me)
                                                    onSelectMeSection(DesktopMeSection.Ai)
                                                },
                                                onExit = onCloseReader,
                                            )
                                        }
                                    }
                                    showNarrationOverlay && narrationState.active -> {
                                        {
                                            SharedNarrationPlayerOverlay(
                                                graph = graph,
                                                narration = bookNarration,
                                                onDismiss = { showNarrationOverlay = false },
                                                onOpenReader = { book, chapterIdx ->
                                                    showNarrationOverlay = false
                                                    onOpenReader(book, chapterIdx)
                                                },
                                                onOpenAiSettings = {
                                                    showNarrationOverlay = false
                                                    onSelectTab(DesktopTab.Me)
                                                    onSelectMeSection(DesktopMeSection.Ai)
                                                },
                                            )
                                        }
                                    }
                                    showPlayerOverlay && nowPlaying.isActive -> {
                                        {
                                            SharedListenPlayerOverlay(
                                                state = nowPlaying,
                                                progressFlow = playback.progress,
                                                graph = graph,
                                                initialTab = playerInitialTab,
                                                onDismiss = { onShowPlayerOverlay(false) },
                                                onTogglePlay = playback::togglePlayPause,
                                                onRetry = playback::retryCurrent,
                                                onPrevious = playback::previous,
                                                onNext = playback::next,
                                                onSeekBack15s = playback::skipBackward15s,
                                                onSeekForward15s = playback::skipForward15s,
                                                onSeekTo = playback::seekTo,
                                                onSetSpeed = playback::setSpeed,
                                                onSetVolume = playback::setVolume,
                                                onSetMuted = playback::setMuted,
                                                onSetAlbumSkip = playback::setAlbumSkip,
                                                onStartSleepMinutes = playback.sleepTimer::start,
                                                onExtendSleepFiveMin = { playback.sleepTimer.extend(5) },
                                                onSleepEpisodeEnd = playback.sleepTimer::stopAtEpisodeEnd,
                                                onCancelSleep = playback.sleepTimer::cancel,
                                                onSelectQueueIndex = playback::playQueuedIndex,
                                                onRemoveQueueIndex = playback::removeFromQueue,
                                                onMoveQueueItem = playback::moveQueueItem,
                                                onClearQueue = playback::clearQueue,
                                                onLoadMoreEpisodeQueue = playback::loadMoreEpisodeQueue,
                                                onJumpToEpisodePage = playback::jumpToEpisodePage,
                                                onLocateCurrentEpisode = playback::locateCurrentEpisode,
                                                onCheckNewEpisodes = playback::checkNewEpisodes,
                                                onSwitchSongQuality = { quality ->
                                                    playback.switchSongQuality(quality) { ok ->
                                                        if (!ok) {
                                                            appScope.launch {
                                                                onShowSnackbar(getString(Res.string.music_quality_switch_failed))
                                                            }
                                                        }
                                                    }
                                                },
                                                onSwitchSongResolver = { chosen, onResult ->
                                                    playback.switchSongResolver(chosen, onResult)
                                                },
                                                onReloadLyrics = playback::reloadLyrics,
                                                onRequestTranscribe = { reset ->
                                                    playback.transcribeCurrentEpisode(manual = true, resetExisting = reset)
                                                },
                                                onOpenAlbum = { albumId ->
                                                    onSelectTab(DesktopTab.Discover)
                                                    onPushListenRoute(DesktopListenRoute.AlbumDetail(albumId))
                                                },
                                                onOpenAnchor = { uid ->
                                                    onSelectTab(DesktopTab.Discover)
                                                    onPushListenRoute(DesktopListenRoute.AnchorDetail(uid))
                                                },
                                                onShowMessage = onShowSnackbar,
                                                onOpenAccounts = {
                                                    onSelectTab(DesktopTab.Me)
                                                    onSelectMeSection(DesktopMeSection.Listen)
                                                },
                                                onOpenMusicArtist = { artist ->
                                                    onSelectTab(DesktopTab.Music)
                                                    onPushMusicRoute(DesktopMusicRoute.Detail(SharedMusicDetailTarget.Artist(artist)))
                                                },
                                                onOpenMusicAlbum = { album ->
                                                    onSelectTab(DesktopTab.Music)
                                                    onPushMusicRoute(DesktopMusicRoute.Detail(SharedMusicDetailTarget.Album(album)))
                                                },
                                                isCurrentSongLiked = isCurrentSongLiked,
                                                onToggleSongLike = {
                                                    currentSong?.let { graph.musicLibrary.toggleLike(it) }
                                                },
                                                onCyclePlayMode = playback::cyclePlayMode,
                                            )
                                        }
                                    }
                                    else -> null
                                },
                                wideDock = when {
                                    narrationDockActive && narrationDockState != null -> {
                                        {
                                            var showNarrationSpeedMenu by remember { mutableStateOf(false) }
                                            var showNarrationSleepMenu by remember { mutableStateOf(false) }
                                            val hasSleep = narrationState.sleepTimer.active || narrationState.stopAfterChapter
                                            SharedWidePlaybackDock(
                                                state = narrationDockState,
                                                artwork = {
                                                    SharedArtworkImage(
                                                        url = narrationState.bookCoverUrl,
                                                        shape = RoundedCornerShape(13.dp),
                                                        fallbackIcon = SharedIcons.Outlined.MenuBook,
                                                        modifier = Modifier.size(46.dp),
                                                    )
                                                },
                                                onOpenPlayer = ::openNarrationPlayer,
                                                onOpenSubtitle = ::openNarrationPlayer,
                                                onPrevious = bookNarration::previousParagraph,
                                                onTogglePlay = bookNarration::togglePlayPause,
                                                onNext = bookNarration::nextParagraph,
                                                onOpenQueue = ::openNarrationPlayer,
                                                onSeekTo = if (narrationState.canSeek && narrationState.durationMs > 0L) {
                                                    bookNarration::seekTo
                                                } else null,
                                                showQueueButton = false,
                                                centerLeftAction = {
                                                    DesktopDockTextAction(
                                                        label = stringResource(Res.string.book_reader_prev_chapter),
                                                        onClick = bookNarration::previousChapter,
                                                    )
                                                },
                                                centerRightAction = {
                                                    DesktopDockTextAction(
                                                        label = stringResource(Res.string.book_reader_next_chapter),
                                                        onClick = bookNarration::nextChapter,
                                                    )
                                                },
                                                trailingExtra = {
                                                    SharedSettingsPillButton(
                                                        label = stringResource(
                                                            Res.string.player_speed_value,
                                                            formatSpeedTag(narrationState.speechRate),
                                                        ),
                                                        onClick = { showNarrationSpeedMenu = true },
                                                    )
                                                    DesktopDockIconAction(
                                                        icon = if (hasSleep) SharedIcons.Filled.Timer else SharedIcons.Outlined.Timer,
                                                        contentDescription = stringResource(Res.string.book_tts_sleep_timer),
                                                        tint = if (hasSleep) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        onClick = { showNarrationSleepMenu = true },
                                                    )
                                                    DesktopDockIconAction(
                                                        icon = SharedIcons.Outlined.Lyrics,
                                                        contentDescription = stringResource(Res.string.desktop_lyrics_title),
                                                        tint = if (lyricsState.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        onClick = { windowStore.updateLyrics { it.copy(visible = !it.visible) } },
                                                    )
                                                    DesktopDockIconAction(
                                                        icon = SharedIcons.Outlined.Close,
                                                        contentDescription = stringResource(Res.string.book_tts_stop),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        onClick = bookNarration::stop,
                                                    )
                                                },
                                            )
                                            if (showNarrationSpeedMenu) {
                                                SharedSpeedDialog(
                                                    speed = narrationState.speechRate,
                                                    isAlbumScoped = false,
                                                    narration = true,
                                                    onSetSpeed = bookNarration::setSpeechRate,
                                                    onDismiss = { showNarrationSpeedMenu = false },
                                                )
                                            }
                                            if (showNarrationSleepMenu) {
                                                SharedSleepDialog(
                                                    sleepTimer = narrationState.sleepTimer,
                                                    isSong = false,
                                                    isNarration = true,
                                                    initialCustomMinutes = remember { bookNarration.lastSleepMinutes() },
                                                    onStartMinutes = bookNarration::startSleepMinutes,
                                                    onExtendFiveMin = { bookNarration.extendSleepMinutes(5) },
                                                    onStopAtItemEnd = bookNarration::stopAfterCurrentChapter,
                                                    onCancel = bookNarration::cancelSleepTimer,
                                                    onDismiss = { showNarrationSleepMenu = false },
                                                )
                                            }
                                        }
                                    }
                                    dockState != null -> {
                                        {
                                            val activeDock = dockState
                                            var showDockVolumeMenu by remember { mutableStateOf(false) }
                                            var showDockQualityMenu by remember { mutableStateOf(false) }
                                            var showDockSpeedDialog by remember { mutableStateOf(false) }
                                            var showDockSleepDialog by remember { mutableStateOf(false) }
                                            val activeSongContent = nowPlaying.content as? SharedPlaybackContent.Song
                                            val activeEpisodeContent = nowPlaying.content as? SharedPlaybackContent.Episode
                                            val isPlayingSong = activeSongContent != null
                                            SharedBackHandler(enabled = showDockSpeedDialog) { showDockSpeedDialog = false }
                                            SharedBackHandler(enabled = showDockSleepDialog) { showDockSleepDialog = false }
                                            val subtitleJump: (() -> Unit)? = when {
                                                activeEpisodeContent != null && activeEpisodeContent.album.id.isNotBlank() -> {
                                                    {
                                                        onSelectTab(DesktopTab.Discover)
                                                        onPushListenRoute(DesktopListenRoute.AlbumDetail(activeEpisodeContent.album.id))
                                                    }
                                                }
                                                activeSongContent != null &&
                                                    activeSongContent.item.artist.isNotBlank() &&
                                                    graph.musicCatalog.canFindArtist(activeSongContent.item.platform) -> {
                                                    {
                                                        val song = activeSongContent.item
                                                        val firstArtist = splitArtists(song.artist).firstOrNull() ?: song.artist
                                                        appScope.launch {
                                                            val resolved = runCatching {
                                                                graph.musicCatalog.findArtist(song, firstArtist)
                                                            }.getOrNull() ?: MusicArtist(
                                                                platform = song.platform,
                                                                id = firstArtist,
                                                                name = firstArtist,
                                                                avatar = song.artwork,
                                                                fans = null,
                                                                description = "",
                                                                worksNum = null,
                                                                raw = song.raw,
                                                            )
                                                            onSelectTab(DesktopTab.Music)
                                                            onPushMusicRoute(
                                                                DesktopMusicRoute.Detail(SharedMusicDetailTarget.Artist(resolved)),
                                                            )
                                                        }
                                                    }
                                                }
                                                else -> null
                                            }
                                        SharedWidePlaybackDock(
                                            state = activeDock,
                                            progressFlow = playback.progress,
                                            artwork = {
                                                SharedArtworkImage(
                                                    url = nowPlaying.content?.artworkUrl,
                                                    shape = RoundedCornerShape(13.dp),
                                                    fallbackIcon = if (isPlayingSong) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                                                    modifier = Modifier.size(46.dp),
                                                )
                                            },
                                            onOpenPlayer = {
                                                playerInitialTab = null
                                                onShowPlayerOverlay(true)
                                            },
                                            onOpenSubtitle = subtitleJump,
                                            onPrevious = playback::previous,
                                            onTogglePlay = playback::togglePlayPause,
                                            onNext = playback::next,
                                            onSeekTo = playback::seekTo,
                                            onOpenQueue = {
                                                playerInitialTab = SharedPlayerCompanionTab.Queue
                                                onShowPlayerOverlay(true)
                                            },
                                            leadingExtra = {
                                                if (isPlayingSong) {
                                                    DesktopDockIconAction(
                                                        icon = if (isCurrentSongLiked) SharedIcons.Filled.Favorite else SharedIcons.Outlined.FavoriteBorder,
                                                        contentDescription = stringResource(Res.string.music_like),
                                                        tint = if (isCurrentSongLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        onClick = { currentSong?.let { graph.musicLibrary.toggleLike(it) } },
                                                    )
                                                } else {
                                                    DesktopDockIconAction(
                                                        icon = SharedIcons.Outlined.BookmarkAdd,
                                                        contentDescription = stringResource(Res.string.player_bookmarks),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        onClick = {
                                                            playerInitialTab = SharedPlayerCompanionTab.Bookmarks
                                                            onShowPlayerOverlay(true)
                                                        },
                                                    )
                                                }
                                            },
                                            centerLeftAction = {
                                                if (isPlayingSong) {
                                                    val modeIcon = when (nowPlaying.playMode) {
                                                        MusicPlayMode.Queue -> SharedIcons.Outlined.Repeat
                                                        MusicPlayMode.Shuffle -> SharedIcons.Outlined.Shuffle
                                                        MusicPlayMode.Single -> SharedIcons.Outlined.RepeatOne
                                                    }
                                                    val modeDesc = stringResource(
                                                        when (nowPlaying.playMode) {
                                                            MusicPlayMode.Queue -> Res.string.music_mode_queue
                                                            MusicPlayMode.Shuffle -> Res.string.music_mode_shuffle
                                                            MusicPlayMode.Single -> Res.string.music_mode_single
                                                        },
                                                    )
                                                    DesktopDockIconAction(
                                                        icon = modeIcon,
                                                        contentDescription = modeDesc,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        size = 32.dp,
                                                        iconSize = 18.dp,
                                                        onClick = playback::cyclePlayMode,
                                                    )
                                                } else {
                                                    DesktopDockTextAction(
                                                        label = "-${PlaybackSkipSeconds}s", // ui-text: data
                                                        tabular = true,
                                                        onClick = playback::skipBackward15s,
                                                    )
                                                }
                                            },
                                            centerRightAction = if (!isPlayingSong) {
                                                {
                                                    DesktopDockTextAction(
                                                        label = "+${PlaybackSkipSeconds}s", // ui-text: data
                                                        tabular = true,
                                                        onClick = playback::skipForward15s,
                                                    )
                                                }
                                            } else null,
                                            trailingExtra = {
                                                if (isPlayingSong) {
                                                    val q = MusicQuality.fromKey(activeSongContent.qualityKey) ?: graph.musicQuality.play.value
                                                    Box {
                                                        SharedSettingsPillButton(
                                                            label = sharedMusicQualityLabel(q),
                                                            onClick = { showDockQualityMenu = true },
                                                        )
                                                        SharedMenu(
                                                            expanded = showDockQualityMenu,
                                                            onDismissRequest = { showDockQualityMenu = false },
                                                        ) {
                                                            MusicQuality.entries.forEach { quality ->
                                                                val isCurrent = quality == q
                                                                SharedMenuItem(
                                                                    text = sharedMusicQualityLabel(quality),
                                                                    icon = if (isCurrent) SharedIcons.Outlined.Check else null,
                                                                    onClick = {
                                                                        showDockQualityMenu = false
                                                                        if (!isCurrent) {
                                                                            playback.switchSongQuality(quality) { ok ->
                                                                                if (!ok) {
                                                                                    appScope.launch {
                                                                                        onShowSnackbar(getString(Res.string.music_quality_switch_failed))
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    },
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    SharedSettingsPillButton(
                                                        label = stringResource(Res.string.player_speed_value, formatSpeedTag(nowPlaying.speed)),
                                                        onClick = { showDockSpeedDialog = true },
                                                    )
                                                }

                                                DesktopDockIconAction(
                                                    icon = SharedIcons.Outlined.Lyrics,
                                                    contentDescription = stringResource(Res.string.desktop_lyrics_title),
                                                    tint = if (lyricsState.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    onClick = { windowStore.updateLyrics { it.copy(visible = !it.visible) } },
                                                )

                                                DesktopDockIconAction(
                                                    icon = if (nowPlaying.sleepTimer.active) SharedIcons.Filled.Timer else SharedIcons.Outlined.Timer,
                                                    contentDescription = stringResource(Res.string.player_sleep),
                                                    tint = if (nowPlaying.sleepTimer.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    onClick = { showDockSleepDialog = true },
                                                )

                                                Box {
                                                    val isSilent = nowPlaying.muted || nowPlaying.volume <= 0.001f
                                                    DesktopDockIconAction(
                                                        icon = if (isSilent) SharedIcons.Outlined.VolumeOff else SharedIcons.Outlined.VolumeUp,
                                                        contentDescription = stringResource(Res.string.player_volume),
                                                        tint = if (nowPlaying.muted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        onClick = { showDockVolumeMenu = true },
                                                    )
                                                    SharedMenu(
                                                        expanded = showDockVolumeMenu,
                                                        onDismissRequest = { showDockVolumeMenu = false },
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.width(220.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                            ) {
                                                                Text(
                                                                    text = stringResource(Res.string.player_volume),
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Medium,
                                                                )
                                                                Text(
                                                                    text = stringResource(
                                                                        Res.string.player_volume_value,
                                                                        (nowPlaying.volume * 100f).roundToInt().coerceIn(0, 100),
                                                                    ),
                                                                    style = MaterialTheme.typography.labelMedium.sharedTabular(),
                                                                    color = MaterialTheme.colorScheme.primary,
                                                                )
                                                            }
                                                            SharedThinSlider(
                                                                value = nowPlaying.volume,
                                                                valueRange = 0f..1f,
                                                                onValueChange = { playback.setVolume(it) },
                                                            )
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                            ) {
                                                                Text(
                                                                    text = stringResource(
                                                                        if (isPlayingSong) Res.string.player_music_mute else Res.string.player_volume_mute,
                                                                    ),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                )
                                                                SharedXmSwitch(
                                                                    checked = nowPlaying.muted,
                                                                    onCheckedChange = { playback.setMuted(it) },
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                        )
                                        if (showDockSpeedDialog) {
                                            SharedSpeedDialog(
                                                speed = nowPlaying.speed,
                                                isAlbumScoped = !isPlayingSong,
                                                onSetSpeed = playback::setSpeed,
                                                onDismiss = { showDockSpeedDialog = false },
                                            )
                                        }
                                        if (showDockSleepDialog) {
                                            SharedSleepDialog(
                                                sleepTimer = nowPlaying.sleepTimer,
                                                isSong = isPlayingSong,
                                                initialCustomMinutes = remember { graph.sleepTimerStore.minutes() },
                                                onStartMinutes = { mins ->
                                                    graph.sleepTimerStore.setMinutes(mins)
                                                    playback.sleepTimer.start(mins)
                                                },
                                                onExtendFiveMin = { playback.sleepTimer.extend(5) },
                                                onStopAtItemEnd = playback.sleepTimer::stopAtEpisodeEnd,
                                                onCancel = playback.sleepTimer::cancel,
                                                onDismiss = { showDockSleepDialog = false },
                                            )
                                        }
                                        }
                                    }
                                    else -> null
                                },
                                compactMiniPlayer = when {
                                    narrationDockActive && narrationDockState != null -> {
                                        {
                                            SharedCompactMiniPlayer(
                                                state = narrationDockState,
                                                artwork = {
                                                    SharedArtworkImage(
                                                        url = narrationState.bookCoverUrl,
                                                        shape = RoundedCornerShape(13.dp),
                                                        fallbackIcon = SharedIcons.Outlined.MenuBook,
                                                        modifier = Modifier.size(42.dp),
                                                    )
                                                },
                                                onOpenPlayer = ::openNarrationPlayer,
                                                onTogglePlay = bookNarration::togglePlayPause,
                                                onPrevious = bookNarration::previousParagraph,
                                                onNext = bookNarration::nextParagraph,
                                                onOpenQueue = bookNarration::stop,
                                                trailingIcon = SharedIcons.Outlined.Close,
                                                trailingContentDescription = stringResource(Res.string.book_tts_stop),
                                            )
                                        }
                                    }
                                    dockState != null -> {
                                        {
                                            val activeDock = dockState
                                            SharedCompactMiniPlayer(
                                                state = activeDock,
                                                progressFlow = playback.progress,
                                                artwork = {
                                                    SharedArtworkImage(
                                                        url = nowPlaying.content?.artworkUrl,
                                                        shape = RoundedCornerShape(13.dp),
                                                        fallbackIcon = if (currentSong != null) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                                                        modifier = Modifier.size(42.dp),
                                                    )
                                                },
                                                onOpenPlayer = {
                                                    playerInitialTab = null
                                                    onShowPlayerOverlay(true)
                                                },
                                                onTogglePlay = playback::togglePlayPause,
                                                onPrevious = playback::previous,
                                                onNext = playback::next,
                                                onOpenQueue = {
                                                    playerInitialTab = SharedPlayerCompanionTab.Queue
                                                    onShowPlayerOverlay(true)
                                                },
                                            )
                                        }
                                    }
                                    else -> null
                                },
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                val allowedTabs = remember(navItems) {
                                    navItems.mapNotNull { item -> DesktopTab.entries.firstOrNull { it.name == item.id } }.toSet()
                                }
                                SharedKeepAliveTabHost(
                                    selectedTab = selectedTab,
                                    allowedTabs = allowedTabs,
                                ) { activeTab ->
                                    when (activeTab) {
                                    DesktopTab.Discover -> {
                                        SharedStackAnimatedContent(stack = listenDetailStack) { topRoute ->
                                            when (topRoute) {
                                                null -> SharedListenDiscoverScreen(
                                                    graph = graph,
                                                    searchTriggerNonce = searchTriggerNonce,
                                                    currentTrackId = currentEpisodeId,
                                                    onOpenAlbum = { id ->
                                                        onPushListenRoute(DesktopListenRoute.AlbumDetail(id))
                                                    },
                                                    onOpenAnchor = { uid ->
                                                        onPushListenRoute(DesktopListenRoute.AnchorDetail(uid))
                                                    },
                                                    onPlayTrack = { track ->
                                                        val album = Album(
                                                            id = track.albumId.ifBlank { track.id },
                                                            title = track.albumTitle.ifBlank { track.title },
                                                            artist = track.artist,
                                                            coverUrl = track.coverUrl,
                                                        )
                                                        playback.playEpisode(album, track, listOf(track))
                                                    },
                                                )
                                                is DesktopListenRoute.AlbumDetail -> SharedAlbumDetailScreen(
                                                    albumId = topRoute.albumId,
                                                    graph = graph,
                                                    currentTrackId = currentEpisodeId,
                                                    onBack = onPopListenRoute,
                                                    onOpenAnchor = { uid ->
                                                        onPushListenRoute(DesktopListenRoute.AnchorDetail(uid))
                                                    },
                                                    onOpenAlbum = { id ->
                                                        onPushListenRoute(DesktopListenRoute.AlbumDetail(id))
                                                    },
                                                    onPlayEpisode = { album, track, queue ->
                                                        playback.playEpisode(album, track, queue)
                                                    },
                                                    onResumeEpisode = { album, track, queue, posMs ->
                                                        playback.playEpisode(album, track, queue, posMs)
                                                    },
                                                )
                                                is DesktopListenRoute.AnchorDetail -> SharedAnchorDetailScreen(
                                                    uid = topRoute.uid,
                                                    graph = graph,
                                                    currentTrackId = currentEpisodeId,
                                                    onBack = onPopListenRoute,
                                                    onOpenAlbum = { id ->
                                                        onPushListenRoute(DesktopListenRoute.AlbumDetail(id))
                                                    },
                                                    onPlayTrack = { track ->
                                                        val album = Album(
                                                            id = track.albumId.ifBlank { track.id },
                                                            title = track.albumTitle.ifBlank { track.title },
                                                            artist = track.artist,
                                                            coverUrl = track.coverUrl,
                                                        )
                                                        playback.playEpisode(album, track, listOf(track))
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    DesktopTab.Music -> {
                                        SharedStackAnimatedContent(stack = musicDetailStack) { topMusic ->
                                            when (topMusic) {
                                                null -> SharedMusicDiscoverScreen(
                                                    graph = graph,
                                                    searchTriggerNonce = musicSearchTriggerNonce,
                                                    currentSongKey = currentSongKey,
                                                    onOpenDetail = { target ->
                                                        onPushMusicRoute(DesktopMusicRoute.Detail(target))
                                                    },
                                                    onOpenPlugins = {
                                                        onPushMusicRoute(DesktopMusicRoute.Plugins)
                                                    },
                                                    onPlaySong = { song, queue ->
                                                        playback.playSong(song, queue)
                                                    },
                                                )
                                                is DesktopMusicRoute.Detail -> SharedMusicDetailScreen(
                                                    target = topMusic.target,
                                                    graph = graph,
                                                    currentSongKey = currentSongKey,
                                                    onBack = onPopMusicRoute,
                                                    onOpenAlbum = { album ->
                                                        onPushMusicRoute(DesktopMusicRoute.Detail(SharedMusicDetailTarget.Album(album)))
                                                    },
                                                    onPlaySong = { song, queue ->
                                                        playback.playSong(song, queue)
                                                    },
                                                )
                                                DesktopMusicRoute.Plugins -> {
                                                    val pagePad = LocalWindowSpec.current.pagePadding
                                                    CompositionLocalProvider(
                                                        LocalSharedDetailPaneLayout provides SharedDetailPaneLayout(
                                                            startPadding = pagePad,
                                                            endPadding = pagePad,
                                                            topPadding = 12.dp,
                                                        ),
                                                    ) {
                                                        SharedPluginsScreen(
                                                            graph = graph,
                                                            onBack = onPopMusicRoute,
                                                            onRequestImportFile = onRequestImportPluginFile,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    DesktopTab.Book -> {
                                        SharedStackAnimatedContent(stack = bookDetailStack) { topBook ->
                                            when (topBook) {
                                                null -> SharedBookShelfScreen(
                                                    graph = graph,
                                                    onOpenReader = { book -> onOpenReader(book, null) },
                                                    onOpenDetail = { book -> onPushBookRoute(DesktopBookRoute.Detail(book)) },
                                                    onOpenSearch = { onPushBookRoute(DesktopBookRoute.Search) },
                                                    onOpenSources = { onPushBookRoute(DesktopBookRoute.Sources) },
                                                    onRequestImportLocal = onRequestImportLocalBook,
                                                    onOpenExternalUrl = onOpenExternalUrl,
                                                    onOpenRssWeb = onOpenRssWeb,
                                                )
                                                DesktopBookRoute.Sources -> {
                                                    val pagePad = LocalWindowSpec.current.pagePadding
                                                    CompositionLocalProvider(
                                                        LocalSharedDetailPaneLayout provides SharedDetailPaneLayout(
                                                            startPadding = pagePad,
                                                            endPadding = pagePad,
                                                            topPadding = 12.dp,
                                                        ),
                                                    ) {
                                                        SharedBookSourcesScreen(
                                                            graph = graph,
                                                            onBack = onPopBookRoute,
                                                            onRequestImportFile = onRequestImportBookSourceFile,
                                                        )
                                                    }
                                                }
                                                DesktopBookRoute.Search -> SharedBookSearchScreen(
                                                    graph = graph,
                                                    onBack = onPopBookRoute,
                                                    onOpenBook = { book -> onPushBookRoute(DesktopBookRoute.Detail(book)) },
                                                )
                                                is DesktopBookRoute.Detail -> SharedBookDetailScreen(
                                                    initialBook = topBook.book,
                                                    graph = graph,
                                                    onBack = onPopBookRoute,
                                                    onStartReading = { book, chapterIndex -> onOpenReader(book, chapterIndex) },
                                                )
                                            }
                                        }
                                    }

                                    DesktopTab.Library -> {
                                        SharedStackAnimatedContent(stack = libraryDetailStack) { topLib ->
                                            when (topLib) {
                                                null -> SharedLibraryScreen(
                                                    graph = graph,
                                                    currentTrackId = currentEpisodeId,
                                                    currentSongKey = currentSongKey,
                                                    currentNarrationBookKey = narrationState.bookKey.takeIf { narrationState.active },
                                                    searchTriggerNonce = librarySearchTriggerNonce,
                                                    onShowSnackbar = onShowSnackbar,
                                                    onResumeRecord = { record ->
                                                        val resumePos = if (
                                                            record.durationMs > 0L &&
                                                            record.positionMs >= (record.durationMs - 1_000L).coerceAtLeast(0L)
                                                        ) 0L else record.positionMs
                                                        when (record.kind) {
                                                            ContentKind.Episode -> {
                                                                val album = Album(
                                                                    id = record.albumId,
                                                                    title = record.albumTitle,
                                                                    artist = record.anchor,
                                                                    coverUrl = record.coverUrl,
                                                                )
                                                                val track = Track(
                                                                    id = record.trackId,
                                                                    title = record.trackTitle,
                                                                    artist = record.anchor,
                                                                    albumTitle = record.albumTitle,
                                                                    albumId = record.albumId,
                                                                    durationSeconds = record.durationMs / 1000.0,
                                                                    coverUrl = record.coverUrl,
                                                                )
                                                                playback.playEpisode(album, track, listOf(track), resumePos, resumeIfLoaded = true)
                                                            }
                                                            ContentKind.Song -> {
                                                                appScope.launch {
                                                                    val resumed = graph.listens.resume(record)
                                                                    if (resumed != null && resumed.songs.isNotEmpty()) {
                                                                        val target = resumed.songs.getOrElse(resumed.index) { resumed.songs.first() }
                                                                        playback.playSong(target, resumed.songs, startPositionMs = resumePos)
                                                                    } else {
                                                                        record.song?.let { song ->
                                                                            playback.playSong(song, listOf(song), startPositionMs = resumePos)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            ContentKind.Narration -> {
                                                                if (!record.item.isNullOrBlank()) {
                                                                    bookNarration.resumeHistory(record)
                                                                } else {
                                                                    val book = bookShelf.firstOrNull { it.bookUrl == record.albumId }
                                                                    if (book != null) {
                                                                        onOpenReader(book, record.trackId.toIntOrNull())
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onResumeSong = { song, queue, posMs ->
                                                        playback.playSong(song, queue, startPositionMs = posMs)
                                                    },
                                                    onPlaySong = { song, queue ->
                                                        playback.playSong(song, queue)
                                                    },
                                                    onOpenStarredSheet = { sheet ->
                                                        onPushLibraryRoute(
                                                            DesktopLibraryRoute.MusicDetail(SharedMusicDetailTarget.Sheet(sheet)),
                                                        )
                                                    },
                                                    onOpenBookmark = { bm ->
                                                        val album = Album(
                                                            id = bm.albumId,
                                                            title = bm.source.albumTitle.ifBlank { bm.albumId },
                                                            artist = bm.source.anchor,
                                                            coverUrl = bm.source.coverUrl,
                                                        )
                                                        val track = Track(
                                                            id = bm.trackId,
                                                            title = bm.source.trackTitle.ifBlank { bm.trackId },
                                                            artist = bm.source.anchor,
                                                            albumTitle = bm.source.albumTitle,
                                                            albumId = bm.albumId,
                                                            coverUrl = bm.source.coverUrl,
                                                        )
                                                        playback.playEpisode(album, track, listOf(track), startPositionMs = bm.positionMs)
                                                    },
                                                    onOpenAlbum = { album ->
                                                        onPushLibraryRoute(DesktopLibraryRoute.AlbumDetail(album.id))
                                                    },
                                                    onOpenAnchor = { uid ->
                                                        onPushLibraryRoute(DesktopLibraryRoute.AnchorDetail(uid))
                                                    },
                                                    onPlayTrack = { track, positionMs ->
                                                        val album = Album(
                                                            id = track.albumId.ifBlank { track.id },
                                                            title = track.albumTitle.ifBlank { track.title },
                                                            artist = track.artist,
                                                            coverUrl = track.coverUrl,
                                                        )
                                                        playback.playEpisode(album, track, listOf(track), startPositionMs = positionMs)
                                                    },
                                                    onOpenAccounts = {
                                                        onSelectTab(DesktopTab.Me)
                                                        onSelectMeSection(DesktopMeSection.Listen)
                                                    },
                                                )
                                                is DesktopLibraryRoute.AlbumDetail -> SharedAlbumDetailScreen(
                                                    albumId = topLib.albumId,
                                                    graph = graph,
                                                    currentTrackId = currentEpisodeId,
                                                    onBack = onPopLibraryRoute,
                                                    onOpenAnchor = { uid ->
                                                        onPushLibraryRoute(DesktopLibraryRoute.AnchorDetail(uid))
                                                    },
                                                    onOpenAlbum = { id ->
                                                        onPushLibraryRoute(DesktopLibraryRoute.AlbumDetail(id))
                                                    },
                                                    onPlayEpisode = { album, track, queue ->
                                                        playback.playEpisode(album, track, queue)
                                                    },
                                                    onResumeEpisode = { album, track, queue, posMs ->
                                                        playback.playEpisode(album, track, queue, posMs)
                                                    },
                                                )
                                                is DesktopLibraryRoute.AnchorDetail -> SharedAnchorDetailScreen(
                                                    uid = topLib.uid,
                                                    graph = graph,
                                                    currentTrackId = currentEpisodeId,
                                                    onBack = onPopLibraryRoute,
                                                    onOpenAlbum = { id ->
                                                        onPushLibraryRoute(DesktopLibraryRoute.AlbumDetail(id))
                                                    },
                                                    onPlayTrack = { track ->
                                                        val album = Album(
                                                            id = track.albumId.ifBlank { track.id },
                                                            title = track.albumTitle.ifBlank { track.title },
                                                            artist = track.artist,
                                                            coverUrl = track.coverUrl,
                                                        )
                                                        playback.playEpisode(album, track, listOf(track))
                                                    },
                                                )
                                                is DesktopLibraryRoute.MusicDetail -> SharedMusicDetailScreen(
                                                    target = topLib.target,
                                                    graph = graph,
                                                    currentSongKey = currentSongKey,
                                                    onBack = onPopLibraryRoute,
                                                    onOpenAlbum = { album ->
                                                        onPushLibraryRoute(
                                                            DesktopLibraryRoute.MusicDetail(SharedMusicDetailTarget.Album(album)),
                                                        )
                                                    },
                                                    onPlaySong = { song, queue ->
                                                        playback.playSong(song, queue)
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    DesktopTab.Me -> DesktopMePane(
                                        graph = graph,
                                        bookNarration = bookNarration,
                                        selectedSection = selectedMeSection,
                                        onSelectSection = onSelectMeSection,
                                        contentModules = contentModules,
                                        onToggleModule = graph.contentModules::toggle,
                                        onSetFirstModule = graph.contentModules::setFirst,
                                        aiSummary = sharedAiSummaryText(aiConfig),
                                        accountsState = accountsState,
                                        pluginCount = pluginList.count { it.enabled },
                                        enabledBookSourceCount = enabledBookSourceCount,
                                        totalBookSourceCount = totalBookSourceCount,
                                        downloadCount = downloadTasks.size,
                                        onRequestImportBookSourceFile = onRequestImportBookSourceFile,
                                        onRequestImportPluginFile = onRequestImportPluginFile,
                                        onOpenExternalUrl = onOpenExternalUrl,
                                        onRevealPath = onRevealPath,
                                        onOpenAlbumFromDownloads = { albumId ->
                                            onSelectTab(DesktopTab.Discover)
                                            onPushListenRoute(DesktopListenRoute.AlbumDetail(albumId))
                                        },
                                        onPlayOfflineEpisode = { album, track, queue ->
                                            playback.playEpisode(album, track, queue)
                                        },
                                        onPlayOfflineSongs = { songs, startIndex ->
                                            val first = songs.getOrNull(startIndex) ?: return@DesktopMePane
                                            playback.playSong(first, songs)
                                        },
                                        playingTrackId = currentEpisodeId,
                                        playingSongKey = currentSongKey,
                                        onPickBackupExportPath = onPickBackupExportPath,
                                        onPickBackupImportPath = onPickBackupImportPath,
                                        onBeforeBackupRestore = onBeforeBackupRestore,
                                        onAfterBackupRestore = onAfterBackupRestore,
                                        onShowSnackbar = onShowSnackbar,
                                        audioBackendKind = audioEngine.backendKind,
                                        audioBackendReady = audioEngine.isBackendReady,
                                        closeBehavior = closeBehavior,
                                        onCloseBehavior = windowStore::setCloseBehavior,
                                        lyricsState = lyricsState,
                                        onUpdateLyrics = windowStore::updateLyrics,
                                        themeMode = themeMode,
                                        onThemeMode = windowStore::setThemeMode,
                                        seedColorArgb = seedColorArgb,
                                        onSeedColor = windowStore::setSeedColor,
                                        oledBlack = oledBlack,
                                        onOledBlack = windowStore::setOledBlack,
                                        textScale = textScale,
                                        onTextScale = windowStore::setTextScale,
                                        localeOption = localeOption,
                                        onLocaleOption = graph.localeController::select,
                                        onBeforeAccountMutation = playback::settleBeforeAccountMutation,
                                        updateState = updateState,
                                        onCheckUpdates = onCheckUpdates,
                                        onSetAutoCheck = onSetAutoCheck,
                                        onRestoreIgnoredUpdate = onRestoreIgnoredUpdate,
                                        onDownloadUpdate = onDownloadUpdate,
                                    )
                                }
                                }
                            }
                            }
                            }

                            // Immersive & integrated window chrome:
                            // - macOS: native traffic lights + transparent center drag strip on immersive / compact views;
                            // - Windows / Linux: native-ergonomics drag (4px threshold + Aero Snap / _NET_WM_MOVERESIZE),
                            //   double-click-on-release maximize, Win11 HTMAXBUTTON Snap Layouts, and non-blocking
                            //   floating controls over artwork/paper on immersive & detail screens.
                            if (!isMac) {
                                if (isImmersive) {
                                    DesktopImmersiveChromeOverlay(
                                        windowState = windowState,
                                        isMaximized = isMaximized,
                                        isReader = activeReaderSession != null,
                                        controlsLayout = controlsLayout,
                                        onDarkOverride = readerDarkOverride,
                                        onMinimize = onMinimize,
                                        onToggleMaximize = onToggleMaximize,
                                        onClose = onRequestClose,
                                        modifier = Modifier.align(Alignment.TopCenter),
                                    )
                                } else {
                                    DesktopTitleBar(
                                        windowState = windowState,
                                        isMaximized = isMaximized,
                                        transparent = hasDetailBackdrop,
                                        controlsLayout = controlsLayout,
                                        onDarkOverride = null,
                                        onMinimize = onMinimize,
                                        onToggleMaximize = onToggleMaximize,
                                        onClose = onRequestClose,
                                        modifier = Modifier.align(Alignment.TopCenter),
                                    )
                                }
                            } else if (isImmersive) {
                                WindowDraggableArea(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 148.dp)
                                        .height(34.dp),
                                )
                            } else if (!windowSpec.useSideNav) {
                                WindowDraggableArea(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(30.dp),
                                )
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
    windowState: WindowState,
    isMaximized: Boolean,
    transparent: Boolean,
    controlsLayout: DesktopControlsLayout,
    onDarkOverride: Boolean?,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barHeight = if (transparent) 34.dp else 36.dp
    val isWindows = DesktopOs.current == DesktopOs.Windows
    val controlsOnStart = controlsLayout.leading.isNotEmpty() && controlsLayout.trailing.isEmpty()

    DesktopTitleBarDragArea(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(if (transparent) Color.Transparent else MaterialTheme.colorScheme.background)
            .doubleClickToToggleMaximized(windowState, onToggleMaximize),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (controlsLayout.leading.isNotEmpty()) 6.dp else 12.dp,
                    end = if (isWindows && controlsLayout.trailing.isNotEmpty()) 0.dp else 6.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (controlsLayout.leading.isNotEmpty()) {
                DesktopWindowControlCluster(
                    controls = controlsLayout.leading,
                    isMaximized = isMaximized,
                    immersive = transparent,
                    onDarkOverride = onDarkOverride,
                    onMinimize = onMinimize,
                    onToggleMaximize = onToggleMaximize,
                    onClose = onClose,
                )
            }
            if (!transparent && !controlsOnStart) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = if (controlsLayout.leading.isNotEmpty()) 8.dp else 2.dp),
                ) {
                    Image(
                        painter = DesktopAppIcon.composePainter,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (!transparent && controlsOnStart) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Image(
                        painter = DesktopAppIcon.composePainter,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (controlsLayout.trailing.isNotEmpty()) {
                DesktopWindowControlCluster(
                    controls = controlsLayout.trailing,
                    isMaximized = isMaximized,
                    immersive = transparent,
                    onDarkOverride = onDarkOverride,
                    onMinimize = onMinimize,
                    onToggleMaximize = onToggleMaximize,
                    onClose = onClose,
                )
            }
        }
    }
}

/**
 * Non-blocking immersive window chrome overlay for Fullscreen Player, Narration Player, and Book Reader:
 * - Never draws an opaque bar across artwork or reading paper.
 * - Places the drag/double-click strip ONLY in unobstructed top space so left Collapse/Back and right
 *   companion/tool buttons always receive clicks directly.
 * - Floats only the compact window control cluster at the OS corner with adaptive contrast.
 */
@Composable
private fun WindowScope.DesktopImmersiveChromeOverlay(
    windowState: WindowState,
    isMaximized: Boolean,
    isReader: Boolean,
    controlsLayout: DesktopControlsLayout,
    onDarkOverride: Boolean?,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isWindows = DesktopOs.current == DesktopOs.Windows
    val leadingWidth = if (controlsLayout.leading.isNotEmpty()) (controlsLayout.leading.size * 38 + 12).dp else 0.dp
    val trailingWidth = if (controlsLayout.trailing.isNotEmpty()) {
        if (isWindows) (controlsLayout.trailing.size * 46).dp else (controlsLayout.trailing.size * 38 + 12).dp
    } else {
        0.dp
    }
    val dragStartPad = if (isReader) {
        leadingWidth.coerceAtLeast(16.dp)
    } else {
        (leadingWidth + 68.dp).coerceAtLeast(72.dp)
    }
    val dragEndPad = if (isReader) {
        trailingWidth.coerceAtLeast(16.dp)
    } else {
        (trailingWidth + 68.dp).coerceAtLeast(72.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        DesktopTitleBarDragArea(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = dragStartPad, end = dragEndPad)
                .height(34.dp)
                .doubleClickToToggleMaximized(windowState, onToggleMaximize),
        ) {}

        if (controlsLayout.leading.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 2.dp),
            ) {
                DesktopWindowControlCluster(
                    controls = controlsLayout.leading,
                    isMaximized = isMaximized,
                    immersive = true,
                    onDarkOverride = onDarkOverride,
                    onMinimize = onMinimize,
                    onToggleMaximize = onToggleMaximize,
                    onClose = onClose,
                )
            }
        }

        if (controlsLayout.trailing.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = if (isWindows) 0.dp else 6.dp, top = if (isWindows) 0.dp else 2.dp),
            ) {
                DesktopWindowControlCluster(
                    controls = controlsLayout.trailing,
                    isMaximized = isMaximized,
                    immersive = true,
                    onDarkOverride = onDarkOverride,
                    onMinimize = onMinimize,
                    onToggleMaximize = onToggleMaximize,
                    onClose = onClose,
                )
            }
        }
    }
}

@Composable
private fun DesktopWindowControlCluster(
    controls: List<DesktopWindowControl>,
    isMaximized: Boolean,
    immersive: Boolean,
    onDarkOverride: Boolean?,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
) {
    val isWindows = DesktopOs.current == DesktopOs.Windows
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isWindows) 0.dp else 4.dp),
    ) {
        controls.forEach { control ->
            WindowCaptionButton(
                control = control,
                isMaximized = isMaximized,
                immersive = immersive,
                onDarkOverride = onDarkOverride,
                onClick = when (control) {
                    DesktopWindowControl.Minimize -> onMinimize
                    DesktopWindowControl.Maximize -> onToggleMaximize
                    DesktopWindowControl.Close -> onClose
                },
            )
        }
    }
}

@Composable
private fun WindowCaptionButton(
    control: DesktopWindowControl,
    isMaximized: Boolean,
    immersive: Boolean,
    onDarkOverride: Boolean?,
    onClick: () -> Unit,
) {
    val isWindows = DesktopOs.current == DesktopOs.Windows
    val destructive = control == DesktopWindowControl.Close
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val scheme = MaterialTheme.colorScheme
    val systemFrame = LocalDesktopSystemFrame.current.takeIf { control == DesktopWindowControl.Maximize }
    DisposableEffect(systemFrame) {
        onDispose { systemFrame?.maximizeButton = null }
    }

    val contentDescription = when (control) {
        DesktopWindowControl.Minimize -> stringResource(Res.string.desktop_window_minimize)
        DesktopWindowControl.Maximize -> stringResource(
            if (isMaximized) Res.string.desktop_window_restore else Res.string.desktop_window_maximize,
        )
        DesktopWindowControl.Close -> stringResource(Res.string.desktop_window_close)
    }

    val fgBase = when (onDarkOverride) {
        true -> Color(0xFFEAECEF)
        false -> Color(0xFF1F2329)
        null -> scheme.onSurface
    }
    val hoverBg = when {
        destructive -> Color(0xFFC42B1C)
        onDarkOverride == true -> Color.White.copy(alpha = 0.14f)
        onDarkOverride == false -> Color.Black.copy(alpha = 0.08f)
        immersive -> scheme.onSurface.copy(alpha = 0.12f)
        else -> scheme.onSurface.copy(alpha = 0.08f)
    }
    val bg = if (hovered) hoverBg else Color.Transparent
    val fg = if (hovered && destructive) Color.White else fgBase

    val buttonWidth = if (isWindows) 46.dp else 32.dp
    val buttonHeight = if (isWindows) 32.dp else 28.dp
    val buttonShape = if (isWindows) RoundedCornerShape(0.dp) else RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .size(width = buttonWidth, height = buttonHeight)
            .clip(buttonShape)
            .background(bg)
            .onGloballyPositioned { coords ->
                if (systemFrame != null) {
                    val r = coords.boundsInWindow().roundToIntRect()
                    systemFrame.maximizeButton = Rectangle(r.left, r.top, r.width, r.height)
                }
            }
            .hoverable(interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        DesktopWindowControlGlyph(
            control = control,
            isMaximized = isMaximized,
            color = fg,
            modifier = Modifier.size(10.dp),
        )
    }
}

@Composable
private fun DesktopWindowControlGlyph(
    control: DesktopWindowControl,
    isMaximized: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.15.dp.toPx()
        val w = size.width
        val h = size.height
        val half = strokeWidth / 2f
        when (control) {
            DesktopWindowControl.Minimize -> {
                val y = h / 2f
                drawLine(
                    color = color,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
            DesktopWindowControl.Maximize -> {
                if (isMaximized) {
                    // Authentic Windows 11 overlapping restore double-square
                    val offset = w * 0.22f
                    val boxSize = w - offset
                    // Front square
                    drawRect(
                        color = color,
                        topLeft = Offset(half, offset + half),
                        size = Size(boxSize - strokeWidth, boxSize - strokeWidth),
                        style = Stroke(width = strokeWidth, join = StrokeJoin.Miter),
                    )
                    // Back square top & right arms
                    drawLine(
                        color = color,
                        start = Offset(offset + half, half),
                        end = Offset(w - half, half),
                        strokeWidth = strokeWidth,
                    )
                    drawLine(
                        color = color,
                        start = Offset(w - half, half),
                        end = Offset(w - half, h - offset - half),
                        strokeWidth = strokeWidth,
                    )
                    drawLine(
                        color = color,
                        start = Offset(offset + half, half),
                        end = Offset(offset + half, offset + half),
                        strokeWidth = strokeWidth,
                    )
                    drawLine(
                        color = color,
                        start = Offset(w - offset - half, h - offset - half),
                        end = Offset(w - half, h - offset - half),
                        strokeWidth = strokeWidth,
                    )
                } else {
                    drawRect(
                        color = color,
                        topLeft = Offset(half, half),
                        size = Size(w - strokeWidth, h - strokeWidth),
                        style = Stroke(width = strokeWidth, join = StrokeJoin.Miter),
                    )
                }
            }
            DesktopWindowControl.Close -> {
                drawLine(
                    color = color,
                    start = Offset(half, half),
                    end = Offset(w - half, h - half),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w - half, half),
                    end = Offset(half, h - half),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DesktopMePane(
    graph: AppGraph,
    bookNarration: SharedBookNarrationCoordinator,
    selectedSection: DesktopMeSection,
    onSelectSection: (DesktopMeSection) -> Unit,
    contentModules: SharedContentModules,
    onToggleModule: (SharedContentModule) -> Unit,
    onSetFirstModule: (SharedContentModule) -> Unit,
    aiSummary: String,
    accountsState: AccountsState,
    pluginCount: Int,
    enabledBookSourceCount: Int,
    totalBookSourceCount: Int,
    downloadCount: Int,
    onRequestImportBookSourceFile: () -> Unit,
    onRequestImportPluginFile: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onRevealPath: (String) -> Unit,
    onOpenAlbumFromDownloads: (String) -> Unit,
    onPlayOfflineEpisode: (Album, Track, List<Track>) -> Unit,
    onPlayOfflineSongs: (List<io.github.marckuku.listentime.core.model.MusicItem>, Int) -> Unit,
    playingTrackId: String?,
    playingSongKey: String?,
    onPickBackupExportPath: suspend () -> String?,
    onPickBackupImportPath: suspend () -> String?,
    onBeforeBackupRestore: suspend () -> Unit,
    onAfterBackupRestore: () -> Unit = {},
    onShowSnackbar: (String) -> Unit,
    audioBackendKind: DesktopAudioBackendKind,
    audioBackendReady: Boolean,
    closeBehavior: CloseBehavior,
    onCloseBehavior: (CloseBehavior) -> Unit,
    lyricsState: DesktopLyricsState,
    onUpdateLyrics: ((DesktopLyricsState) -> DesktopLyricsState) -> Unit,
    themeMode: DesktopThemeMode,
    onThemeMode: (DesktopThemeMode) -> Unit,
    seedColorArgb: Long?,
    onSeedColor: (Long?) -> Unit,
    oledBlack: Boolean,
    onOledBlack: (Boolean) -> Unit,
    textScale: Float,
    onTextScale: (Float) -> Unit,
    localeOption: AppLocaleOption,
    onLocaleOption: (AppLocaleOption) -> Unit,
    onBeforeAccountMutation: suspend (String?) -> Unit,
    updateState: SharedUpdateState? = null,
    onCheckUpdates: (() -> Unit)? = null,
    onSetAutoCheck: ((Boolean) -> Unit)? = null,
    onRestoreIgnoredUpdate: (() -> Unit)? = null,
    onDownloadUpdate: (() -> Unit)? = null,
) {
    val spec = LocalWindowSpec.current
    var compactShowingDetail by remember { mutableStateOf(false) }
    var showModulesDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var openBookTtsRequestId by remember { mutableStateOf(0) }

    SharedBackHandler(enabled = !spec.isDualPane && compactShowingDetail) {
        compactShowingDetail = false
    }

    fun openSection(section: DesktopMeSection) {
        onSelectSection(section)
        if (!spec.isDualPane) compactShowingDetail = true
    }

    val listenAccountSummary = when (accountsState) {
        AccountsState.Loading -> stringResource(Res.string.settings_me_listen_loading)
        AccountsState.Unavailable -> stringResource(Res.string.settings_me_listen_error)
        is AccountsState.Ready -> {
            val primary = accountsState.accounts.firstOrNull { it.primary }
            primary?.uid ?: stringResource(Res.string.settings_me_listen_signed_out)
        }
    }

    val listPane: @Composable () -> Unit = {
        val bottomInset = LocalSharedBottomInset.current
        val meListState = rememberLazyListState()
        LazyColumn(
            state = meListState,
            modifier = Modifier.fillMaxSize().xmVerticalScrollbar(meListState, bottomPadding = bottomInset),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.tab_me),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            item {
                // Strictly no global Ximalaya account header on "Me" top; accounts live inside Listen settings only.
                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_content_section)) {
                    if (SharedContentModule.Listen in contentModules.enabled) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Headphones,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.settings_listen_settings),
                                supporting = listenAccountSummary,
                                selected = spec.isDualPane && selectedSection == DesktopMeSection.Listen,
                                showChevron = !spec.isDualPane,
                                onClick = { openSection(DesktopMeSection.Listen) },
                            )
                        }
                    }
                    if (SharedContentModule.Music in contentModules.enabled) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.MusicNote,
                                tone = SharedSettingsTone.Music,
                                title = stringResource(Res.string.settings_music_settings),
                                supporting = if (pluginCount > 0) {
                                    stringResource(Res.string.settings_me_plugins_summary, pluginCount)
                                } else {
                                    stringResource(Res.string.settings_me_plugins_empty)
                                },
                                selected = spec.isDualPane && selectedSection == DesktopMeSection.Music,
                                showChevron = !spec.isDualPane,
                                onClick = { openSection(DesktopMeSection.Music) },
                            )
                        }
                    }
                    if (SharedContentModule.Book in contentModules.enabled) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.MenuBook,
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.settings_book_settings),
                                supporting = if (totalBookSourceCount > 0) {
                                    stringResource(Res.string.book_settings_sources_hint, enabledBookSourceCount, totalBookSourceCount)
                                } else {
                                    stringResource(Res.string.book_settings_sources_empty)
                                },
                                selected = spec.isDualPane && selectedSection == DesktopMeSection.Book,
                                showChevron = !spec.isDualPane,
                                onClick = { openSection(DesktopMeSection.Book) },
                            )
                        }
                    }
                }
            }
            item {
                val enabledLabels = SharedContentModule.entries
                    .filter { it in contentModules.enabled }
                    .map {
                        stringResource(
                            when (it) {
                                SharedContentModule.Listen -> Res.string.tab_discover
                                SharedContentModule.Music -> Res.string.tab_music
                                SharedContentModule.Book -> Res.string.tab_book
                            },
                        )
                    }
                    .joinToString(" · ")
                val themeLabel = stringResource(
                    when (themeMode) {
                        DesktopThemeMode.System -> Res.string.appearance_theme_system
                        DesktopThemeMode.Light -> Res.string.appearance_theme_light
                        DesktopThemeMode.Dark -> Res.string.appearance_theme_dark
                    },
                )
                val scalePercent = (textScale * 100f).roundToInt().coerceIn(80, 150)
                val appearanceEnd = if (scalePercent != 100) "$themeLabel · $scalePercent%" else themeLabel

                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_general_section)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.GridView,
                            tone = SharedSettingsTone.Neutral,
                            title = stringResource(Res.string.settings_content_modules),
                            supporting = enabledLabels,
                            showChevron = true,
                            onClick = { showModulesDialog = true },
                        )
                    }
                    if (contentModules.enabled.size > 1) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Home,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.settings_content_preference),
                                trailing = {
                                    DesktopStartupModuleSwitch(
                                        modules = contentModules,
                                        onSelect = onSetFirstModule,
                                    )
                                },
                            )
                        }
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Palette,
                            tone = SharedSettingsTone.Amber,
                            title = stringResource(Res.string.settings_appearance),
                            endValue = appearanceEnd,
                            selected = spec.isDualPane && selectedSection == DesktopMeSection.Appearance,
                            showChevron = !spec.isDualPane,
                            onClick = { openSection(DesktopMeSection.Appearance) },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Language,
                            tone = SharedSettingsTone.Neutral,
                            title = stringResource(Res.string.setting_language),
                            endValue = stringResource(
                                when (localeOption) {
                                    AppLocaleOption.System -> Res.string.language_system
                                    AppLocaleOption.Chinese -> Res.string.language_zh
                                    AppLocaleOption.English -> Res.string.language_en
                                },
                            ),
                            showDropdownCaret = true,
                            onClick = { showLanguageDialog = true },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Download,
                            tone = SharedSettingsTone.Listen,
                            title = stringResource(Res.string.downloads_title),
                            endValue = if (downloadCount > 0) "$downloadCount" else null,
                            selected = spec.isDualPane && selectedSection == DesktopMeSection.Downloads,
                            showChevron = !spec.isDualPane,
                            onClick = { openSection(DesktopMeSection.Downloads) },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.AutoAwesome,
                            tone = SharedSettingsTone.Book,
                            title = stringResource(Res.string.settings_ai_service),
                            supporting = aiSummary,
                            selected = spec.isDualPane && selectedSection == DesktopMeSection.Ai,
                            showChevron = !spec.isDualPane,
                            onClick = { openSection(DesktopMeSection.Ai) },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Tune,
                            tone = SharedSettingsTone.Neutral,
                            title = stringResource(Res.string.desktop_settings_title),
                            supporting = stringResource(Res.string.desktop_settings_summary),
                            selected = spec.isDualPane && selectedSection == DesktopMeSection.Desktop,
                            showChevron = !spec.isDualPane,
                            onClick = { openSection(DesktopMeSection.Desktop) },
                        )
                    }
                }
            }
            item {
                SharedSplicedSettingsGroup(label = stringResource(Res.string.settings_data_other_section)) {
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Backup,
                            tone = SharedSettingsTone.Neutral,
                            title = stringResource(Res.string.settings_backup),
                            selected = spec.isDualPane && selectedSection == DesktopMeSection.Backup,
                            showChevron = !spec.isDualPane,
                            onClick = { openSection(DesktopMeSection.Backup) },
                        )
                    }
                    item { shape ->
                        SharedSplicedSettingsRow(
                            shape = shape,
                            icon = SharedIcons.Outlined.Info,
                            tone = SharedSettingsTone.Neutral,
                            title = stringResource(Res.string.settings_about),
                            endValue = DesktopAppVersionName,
                            selected = spec.isDualPane && selectedSection == DesktopMeSection.About,
                            showChevron = !spec.isDualPane,
                            onClick = { openSection(DesktopMeSection.About) },
                        )
                    }
                }
            }
        }
    }

    val animate = rememberPlatformAnimationsEnabled()
    val motion = MaterialTheme.motionScheme
    val slideSpec = rememberSharedPageSlideSpec()
    val detailPane: @Composable () -> Unit = {
        val maxDetailWidth = if (selectedSection == DesktopMeSection.Downloads) 780.dp else 660.dp
        val detailLayout = SharedDetailPaneLayout(
            maxWidth = maxDetailWidth,
            startPadding = spec.pagePadding,
            endPadding = spec.pagePadding,
            topPadding = if (spec.isDualPane) 18.dp else 4.dp,
        )
        CompositionLocalProvider(LocalSharedDetailPaneLayout provides detailLayout) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (spec.isDualPane) 0.dp else 8.dp),
        ) {
            if (!spec.isDualPane) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = spec.pagePadding, end = spec.pagePadding, top = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SharedTopGlassIconButton(
                        icon = SharedIcons.Outlined.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                        onClick = { compactShowingDetail = false },
                    )
                    Text(
                        text = stringResource(
                            when (selectedSection) {
                                DesktopMeSection.Listen -> Res.string.settings_listen_settings
                                DesktopMeSection.Music -> Res.string.settings_music_settings
                                DesktopMeSection.Book -> Res.string.settings_book_settings
                                DesktopMeSection.Downloads -> Res.string.downloads_title
                                DesktopMeSection.Ai -> Res.string.settings_ai_service
                                DesktopMeSection.Desktop -> Res.string.desktop_settings_title
                                DesktopMeSection.Appearance -> Res.string.settings_appearance
                                DesktopMeSection.Language -> Res.string.setting_language
                                DesktopMeSection.Backup -> Res.string.settings_backup
                                DesktopMeSection.About -> Res.string.settings_about
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            AnimatedContent(
                targetState = selectedSection,
                transitionSpec = {
                    if (animate) {
                        (fadeIn(motion.fastEffectsSpec()) + scaleIn(motion.fastEffectsSpec(), initialScale = 0.985f)) togetherWith
                            fadeOut(motion.fastEffectsSpec())
                    } else {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "meSectionDetail",
            ) { activeSection ->
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            when (activeSection) {
                DesktopMeSection.Listen -> {
                    SharedListenSettingsPanel(
                        graph = graph,
                        onBeforeAccountMutation = onBeforeAccountMutation,
                    )
                }
                DesktopMeSection.Music -> {
                    SharedMusicSettingsPanel(
                        graph = graph,
                        onRequestImportPluginFile = onRequestImportPluginFile,
                    )
                }
                DesktopMeSection.Book -> {
                    SharedBookSettingsPanel(
                        graph = graph,
                        narration = bookNarration,
                        onRequestImportSourceFile = onRequestImportBookSourceFile,
                        onShowMessage = onShowSnackbar,
                        openTtsRequestId = openBookTtsRequestId,
                    )
                }
                DesktopMeSection.Downloads -> {
                    SharedDownloadsScreen(
                        graph = graph,
                        onPlayOfflineEpisode = onPlayOfflineEpisode,
                        onPlayOfflineSongs = onPlayOfflineSongs,
                        onOpenAlbum = onOpenAlbumFromDownloads,
                        onRevealPath = onRevealPath,
                        onShowSnackbar = onShowSnackbar,
                        playingTrackId = playingTrackId,
                        playingSongKey = playingSongKey,
                    )
                }
                DesktopMeSection.Ai -> {
                    SharedAiSettingsPanel(
                        graph = graph,
                        onOpenVoicePool = if (SharedContentModule.Book in contentModules.enabled) ({
                            openBookTtsRequestId++
                            openSection(DesktopMeSection.Book)
                        }) else null,
                        onEnabledChanged = { bookNarration.refreshMultiRoleBindings(requeue = true) },
                    )
                }
                DesktopMeSection.Desktop -> {
                    SharedDetailScrollColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                    Text(
                        text = stringResource(Res.string.desktop_settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    val resetPositionDone = stringResource(Res.string.desktop_lyrics_reset_position_done)
                    SharedSplicedSettingsGroup(label = stringResource(Res.string.desktop_lyrics_title)) {
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Lyrics,
                                tone = SharedSettingsTone.Music,
                                title = stringResource(Res.string.desktop_lyrics_title),
                                supporting = stringResource(Res.string.desktop_lyrics_summary),
                                checked = lyricsState.visible,
                                onClick = { onUpdateLyrics { it.copy(visible = !it.visible) } },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = lyricsState.visible,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = if (lyricsState.locked) SharedIcons.Outlined.Lock else SharedIcons.Outlined.LockOpen,
                                tone = SharedSettingsTone.Amber,
                                title = stringResource(Res.string.desktop_lyrics_locked_title),
                                supporting = stringResource(Res.string.desktop_lyrics_locked_summary),
                                checked = lyricsState.locked,
                                onClick = { onUpdateLyrics { it.copy(locked = !it.locked) } },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = lyricsState.locked,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Translate,
                                tone = SharedSettingsTone.Book,
                                title = stringResource(Res.string.desktop_lyrics_show_translation),
                                supporting = stringResource(Res.string.desktop_lyrics_show_translation_summary),
                                checked = lyricsState.showTranslation,
                                onClick = { onUpdateLyrics { it.copy(showTranslation = !it.showTranslation) } },
                                trailing = {
                                    SharedXmSwitch(
                                        checked = lyricsState.showTranslation,
                                        onCheckedChange = null,
                                    )
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.TextFields,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.desktop_lyrics_font_size_title),
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        DesktopDockIconAction(
                                            icon = SharedIcons.Filled.Remove,
                                            contentDescription = stringResource(Res.string.desktop_lyrics_font_smaller),
                                            tint = if (lyricsState.fontSizeSp > 14) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                            },
                                            enabled = lyricsState.fontSizeSp > 14,
                                            size = 30.dp,
                                            iconSize = 18.dp,
                                            onClick = { onUpdateLyrics { it.copy(fontSizeSp = it.fontSizeSp - 2) } },
                                        )
                                        Text(
                                            text = "${lyricsState.fontSizeSp}sp", // ui-text: data
                                            style = MaterialTheme.typography.labelLarge.sharedTabular(),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        DesktopDockIconAction(
                                            icon = SharedIcons.Outlined.Add,
                                            contentDescription = stringResource(Res.string.desktop_lyrics_font_larger),
                                            tint = if (lyricsState.fontSizeSp < 34) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                            },
                                            enabled = lyricsState.fontSizeSp < 34,
                                            size = 30.dp,
                                            iconSize = 18.dp,
                                            onClick = { onUpdateLyrics { it.copy(fontSizeSp = it.fontSizeSp + 2) } },
                                        )
                                    }
                                },
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.RestartAlt,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.desktop_lyrics_reset_position),
                                onClick = {
                                    onUpdateLyrics { it.copy(x = null, y = null) }
                                    onShowSnackbar(resetPositionDone)
                                },
                            )
                        }
                    }
                    SharedSplicedSettingsGroup {
                        item { shape ->
                            SharedSegmentedSettingsCard(
                                shape = shape,
                                icon = SharedIcons.Outlined.Tune,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.desktop_close_behavior),
                                labels = listOf(
                                    stringResource(Res.string.desktop_close_minimize_tray),
                                    stringResource(Res.string.desktop_close_quit),
                                ),
                                selected = if (closeBehavior == CloseBehavior.MinimizeToTray) 0 else 1,
                                onSelect = { idx ->
                                    onCloseBehavior(
                                        if (idx == 0) CloseBehavior.MinimizeToTray else CloseBehavior.QuitImmediately,
                                    )
                                },
                            )
                        }
                    }
                    SharedSplicedSettingsGroup {
                        item { shape ->
                            val backendLabel = when {
                                !audioBackendReady -> stringResource(Res.string.desktop_engine_unavailable)
                                audioBackendKind == DesktopAudioBackendKind.MacAvPlayer ->
                                    stringResource(Res.string.desktop_engine_mac_avplayer)
                                audioBackendKind == DesktopAudioBackendKind.WinNative ->
                                    stringResource(Res.string.desktop_engine_win_native)
                                audioBackendKind == DesktopAudioBackendKind.Libmpv ->
                                    stringResource(Res.string.desktop_engine_libmpv)
                                else -> stringResource(Res.string.desktop_engine_unavailable)
                            }
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.GraphicEq,
                                tone = SharedSettingsTone.Listen,
                                title = stringResource(Res.string.desktop_engine_status),
                                supporting = backendLabel,
                            )
                        }
                        item { shape ->
                            SharedSplicedSettingsRow(
                                shape = shape,
                                icon = SharedIcons.Outlined.Tune,
                                tone = SharedSettingsTone.Neutral,
                                title = stringResource(Res.string.desktop_shortcuts_title),
                                supporting = stringResource(Res.string.desktop_shortcuts_summary),
                                supportingMaxLines = 4,
                            )
                        }
                    }
                    }
                }
                DesktopMeSection.Appearance, DesktopMeSection.Language -> {
                    SharedAppearancePanel(
                        themeMode = when (themeMode) {
                            DesktopThemeMode.System -> SharedThemeMode.System
                            DesktopThemeMode.Light -> SharedThemeMode.Light
                            DesktopThemeMode.Dark -> SharedThemeMode.Dark
                        },
                        onThemeMode = { next ->
                            onThemeMode(
                                when (next) {
                                    SharedThemeMode.System -> DesktopThemeMode.System
                                    SharedThemeMode.Light -> DesktopThemeMode.Light
                                    SharedThemeMode.Dark -> DesktopThemeMode.Dark
                                },
                            )
                        },
                        seedColorArgb = seedColorArgb,
                        onSeedColor = onSeedColor,
                        oledBlack = oledBlack,
                        onOledBlack = onOledBlack,
                        textScale = textScale,
                        onTextScale = onTextScale,
                    )
                }
                DesktopMeSection.Backup -> {
                    SharedBackupScreen(
                        graph = graph,
                        appVersionName = DesktopAppVersionName,
                        onPickExportPath = onPickBackupExportPath,
                        onPickImportPath = onPickBackupImportPath,
                        onBeforeRestore = onBeforeBackupRestore,
                        onAfterRestore = onAfterBackupRestore,
                        onShowMessage = onShowSnackbar,
                    )
                }
                DesktopMeSection.About -> {
                    SharedAboutPanel(
                        versionName = DesktopAppVersionName,
                        onOpenUrl = onOpenExternalUrl,
                        updateState = updateState,
                        onCheckUpdates = onCheckUpdates,
                        onSetAutoCheck = onSetAutoCheck,
                        onRestoreIgnoredUpdate = onRestoreIgnoredUpdate,
                        onDownloadUpdate = onDownloadUpdate,
                    )
                }
            }
            }
            }
        }
        }
    }

    if (showLanguageDialog) {
        SharedSettingsChoiceDialog(
            title = stringResource(Res.string.setting_language),
            options = listOf(
                SharedChoiceOption(AppLocaleOption.System, stringResource(Res.string.language_system)),
                SharedChoiceOption(AppLocaleOption.Chinese, stringResource(Res.string.language_zh)),
                SharedChoiceOption(AppLocaleOption.English, stringResource(Res.string.language_en)),
            ),
            selected = localeOption,
            onSelect = onLocaleOption,
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showModulesDialog) {
        XmAlertDialog(
            onDismissRequest = { showModulesDialog = false },
            title = { Text(stringResource(Res.string.settings_content_modules)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(Res.string.settings_content_modules_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SharedSplicedSettingsGroup {
                        SharedContentModule.entries.forEach { module ->
                            val checked = module in contentModules.enabled
                            val canChange = !checked || contentModules.enabled.size > 1
                            item { shape ->
                                SharedSplicedSettingsRow(
                                    shape = shape,
                                    icon = when (module) {
                                        SharedContentModule.Listen -> SharedIcons.Outlined.Headphones
                                        SharedContentModule.Music -> SharedIcons.Outlined.MusicNote
                                        SharedContentModule.Book -> SharedIcons.Outlined.MenuBook
                                    },
                                    tone = when (module) {
                                        SharedContentModule.Listen -> SharedSettingsTone.Listen
                                        SharedContentModule.Music -> SharedSettingsTone.Music
                                        SharedContentModule.Book -> SharedSettingsTone.Book
                                    },
                                    title = stringResource(
                                        when (module) {
                                            SharedContentModule.Listen -> Res.string.tab_discover
                                            SharedContentModule.Music -> Res.string.tab_music
                                            SharedContentModule.Book -> Res.string.tab_book
                                        },
                                    ),
                                    enabled = canChange,
                                    checked = checked,
                                    onClick = { onToggleModule(module) },
                                    trailing = {
                                        SharedXmSwitch(
                                            checked = checked,
                                            enabled = canChange,
                                            onCheckedChange = null,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SharedSettingsPillButton(
                    label = stringResource(Res.string.action_confirm),
                    primary = true,
                    onClick = { showModulesDialog = false },
                )
            },
        )
    }

    if (spec.isDualPane) {
        SharedDualPaneContent(listPane = listPane, detailPane = detailPane)
    } else {
        AnimatedContent(
            targetState = compactShowingDetail,
            transitionSpec = {
                if (!animate) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else if (targetState) {
                    sharedOpenTransform(1, slideSpec, motion.defaultEffectsSpec())
                } else {
                    sharedBackTransform(1, slideSpec, motion.defaultEffectsSpec())
                }
            },
            modifier = Modifier.fillMaxSize(),
            label = "meCompactDetail",
        ) { showing ->
            if (showing) {
                Box(Modifier.fillMaxSize()) { detailPane() }
            } else {
                Box(Modifier.fillMaxSize()) { listPane() }
            }
        }
    }
}

private val StartupCellSize = 32.dp
private val StartupCellGap = 2.dp

/** Sliding icon capsule matching Android `MeSettings.kt`'s `PreferenceChoice` 1:1. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DesktopStartupModuleSwitch(
    modules: SharedContentModules,
    onSelect: (SharedContentModule) -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val palette = rememberSharedSettingsPalette()
    val cells = SharedContentModule.entries.filter { it in modules.enabled }
    val selectedIndex = cells.indexOf(modules.first).coerceAtLeast(0)
    val animate = rememberPlatformAnimationsEnabled()
    val x by animateDpAsState(
        targetValue = (StartupCellSize + StartupCellGap) * selectedIndex,
        animationSpec = if (animate) motion.fastSpatialSpec<Dp>() else snap(),
        label = "startupModuleThumb",
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.softSurface)
            .selectableGroup()
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = x)
                .clip(CircleShape)
                .background(palette.raisedSurface)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), CircleShape)
                .size(StartupCellSize),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(StartupCellGap)) {
            cells.forEach { option ->
                val selected = option == modules.first
                val tint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (animate) motion.fastEffectsSpec() else snap(),
                    label = "startupModuleIcon",
                )
                Box(
                    modifier = Modifier
                        .sharedQuietSelectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        )
                        .size(StartupCellSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (option) {
                            SharedContentModule.Listen -> SharedIcons.Outlined.Headphones
                            SharedContentModule.Music -> SharedIcons.Outlined.MusicNote
                            SharedContentModule.Book -> SharedIcons.Outlined.MenuBook
                        },
                        contentDescription = stringResource(
                            when (option) {
                                SharedContentModule.Listen -> Res.string.tab_discover
                                SharedContentModule.Music -> Res.string.tab_music
                                SharedContentModule.Book -> Res.string.tab_book
                            },
                        ),
                        modifier = Modifier.size(18.dp),
                        tint = tint,
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopDockTextAction(
    label: String,
    onClick: () -> Unit,
    tabular: Boolean = false,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .sharedPressable(
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = if (tabular) MaterialTheme.typography.labelSmall.sharedTabular() else MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun DesktopDockIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 34.dp,
    iconSize: Dp = 19.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .sharedPressable(
                enabled = enabled,
                hoverShape = CircleShape,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
