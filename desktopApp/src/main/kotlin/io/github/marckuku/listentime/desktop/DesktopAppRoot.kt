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
import io.github.marckuku.listentime.core.book.model.Book
import io.github.marckuku.listentime.core.designsystem.LocalWindowSpec
import io.github.marckuku.listentime.core.designsystem.ProvideWindowAdaptiveSpec
import io.github.marckuku.listentime.core.designsystem.XmTheme
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.desktop.native.DesktopAudioBackendKind
import io.github.marckuku.listentime.desktop.native.DesktopAudioEngine
import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.isDesktopSystemDark
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.AppLocaleOption
import io.github.marckuku.listentime.shared.ProvideSharedLocale
import io.github.marckuku.listentime.shared.SharedArtworkImage
import io.github.marckuku.listentime.shared.SharedDualPaneContent
import io.github.marckuku.listentime.shared.SharedIcons
import io.github.marckuku.listentime.shared.SharedNavItem
import io.github.marckuku.listentime.shared.SharedWidePlaybackDock
import io.github.marckuku.listentime.shared.SharedWorkspaceScaffold
import io.github.marckuku.listentime.shared.backup.SharedBackupScreen
import io.github.marckuku.listentime.shared.book.SharedBookDetailScreen
import io.github.marckuku.listentime.shared.book.SharedBookNarrationCoordinator
import io.github.marckuku.listentime.shared.book.SharedBookReaderScreen
import io.github.marckuku.listentime.shared.book.SharedBookSearchScreen
import io.github.marckuku.listentime.shared.book.SharedBookSettingsPanel
import io.github.marckuku.listentime.shared.book.SharedBookShelfScreen
import io.github.marckuku.listentime.shared.book.SharedBookSourcesScreen
import io.github.marckuku.listentime.shared.downloads.SharedDownloadsScreen
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.app_name
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_dark
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_light
import io.github.marckuku.listentime.shared.generated.resources.appearance_theme_system
import io.github.marckuku.listentime.shared.generated.resources.book_settings_sources_empty
import io.github.marckuku.listentime.shared.generated.resources.book_settings_sources_hint
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_behavior
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_minimize_tray
import io.github.marckuku.listentime.shared.generated.resources.desktop_close_quit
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
import io.github.marckuku.listentime.shared.generated.resources.downloads_title
import io.github.marckuku.listentime.shared.generated.resources.language_en
import io.github.marckuku.listentime.shared.generated.resources.language_system
import io.github.marckuku.listentime.shared.generated.resources.language_zh
import io.github.marckuku.listentime.shared.generated.resources.setting_language
import io.github.marckuku.listentime.shared.generated.resources.settings_about
import io.github.marckuku.listentime.shared.generated.resources.settings_appearance
import io.github.marckuku.listentime.shared.generated.resources.settings_backup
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
import io.github.marckuku.listentime.shared.library.SharedLibraryScreen
import io.github.marckuku.listentime.shared.listen.SharedAlbumDetailScreen
import io.github.marckuku.listentime.shared.listen.SharedAnchorDetailScreen
import io.github.marckuku.listentime.shared.listen.SharedListenDiscoverScreen
import io.github.marckuku.listentime.shared.listen.SharedListenPlayerOverlay
import io.github.marckuku.listentime.shared.listen.SharedPlayerCompanionTab
import io.github.marckuku.listentime.shared.listen.SharedXimalayaAccountPanel
import io.github.marckuku.listentime.shared.music.SharedMusicDetailScreen
import io.github.marckuku.listentime.shared.music.SharedMusicDetailTarget
import io.github.marckuku.listentime.shared.music.SharedMusicDiscoverScreen
import io.github.marckuku.listentime.shared.music.SharedPluginsScreen
import io.github.marckuku.listentime.shared.playback.SharedPlaybackContent
import io.github.marckuku.listentime.shared.playback.SharedPlaybackCoordinator
import io.github.marckuku.listentime.shared.settings.SharedAboutPanel
import io.github.marckuku.listentime.shared.settings.SharedAppearancePanel
import io.github.marckuku.listentime.shared.settings.SharedThemeMode
import org.jetbrains.compose.resources.stringResource

private const val DesktopAppVersionName = "0.4.0-rc.1"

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

data class DesktopReaderSession(
    val book: Book,
    val chapterIndex: Int? = null,
)

@Composable
fun WindowScope.DesktopAppRoot(
    graph: AppGraph,
    audioEngine: DesktopAudioEngine,
    playback: SharedPlaybackCoordinator,
    bookNarration: SharedBookNarrationCoordinator,
    windowStore: DesktopWindowStore,
    snackbarHostState: SnackbarHostState,
    selectedTab: DesktopTab,
    onSelectTab: (DesktopTab) -> Unit,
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
    activeReaderSession: DesktopReaderSession?,
    onOpenReader: (Book, Int?) -> Unit,
    onCloseReader: () -> Unit,
    readerPageTurnEvent: Pair<Int, Int>?,
    onRequestImportLocalBook: () -> Unit,
    onRequestImportBookSourceFile: () -> Unit,
    onPickBackupExportPath: suspend () -> String?,
    onPickBackupImportPath: suspend () -> String?,
    onBeforeBackupRestore: suspend () -> Unit,
    onShowSnackbar: (String) -> Unit,
    searchTriggerNonce: Int,
    musicSearchTriggerNonce: Int,
    showPlayerOverlay: Boolean,
    onShowPlayerOverlay: (Boolean) -> Unit,
    renderingPaused: Boolean,
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onRequestClose: () -> Unit,
) {
    val localeOption by graph.localeController.option.collectAsState()
    val themeMode by windowStore.themeMode.collectAsState()
    val seedColorArgb by windowStore.seedColor.collectAsState()
    val oledBlack by windowStore.oledBlack.collectAsState()
    val closeBehavior by windowStore.closeBehavior.collectAsState()
    val lyricsState by windowStore.lyrics.collectAsState()
    val nowPlaying by playback.state.collectAsState()
    val accountsState by graph.accounts.state.collectAsState()
    val installedPlugins by graph.plugins.plugins.collectAsState()
    val bookSources by graph.books.sources.collectAsState()
    val likedSongs by graph.musicLibrary.liked.collectAsState()
    val downloadTasks by graph.downloads.list.collectAsState()
    val readyAccounts = (accountsState as? AccountsState.Ready)?.accounts.orEmpty()
    val primaryAccountId = readyAccounts.firstOrNull { it.primary }?.uid
    val pluginList = installedPlugins.orEmpty()
    val enabledBookSourceCount = bookSources.count { it.enabled }
    val totalBookSourceCount = bookSources.size
    val currentEpisodeId = (nowPlaying.content as? SharedPlaybackContent.Episode)?.track?.id
    val currentSong = (nowPlaying.content as? SharedPlaybackContent.Song)?.item
    val currentSongKey = currentSong?.key
    val isCurrentSongLiked = currentSong != null && likedSongs.any { it.isSame(currentSong) }
    var playerInitialTab by remember { mutableStateOf<SharedPlayerCompanionTab?>(null) }

    val systemDark = remember { isDesktopSystemDark() }
    val darkTheme = when (themeMode) {
        DesktopThemeMode.System -> systemDark
        DesktopThemeMode.Light -> false
        DesktopThemeMode.Dark -> true
    }

    ProvideSharedLocale(option = localeOption) {
        CompositionLocalProvider(LocalDesktopRenderingPaused provides renderingPaused) {
            XmTheme(
                seedColor = seedColorArgb?.let { Color(it.toInt()) },
                darkTheme = darkTheme,
                oledBlack = oledBlack,
            ) {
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

                    val dockState = remember(nowPlaying) { nowPlaying.toWideDockState() }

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
                                immersiveContent = when {
                                    activeReaderSession != null -> {
                                        {
                                            SharedBookReaderScreen(
                                                initialBook = activeReaderSession.book,
                                                initialChapterIndex = activeReaderSession.chapterIndex,
                                                graph = graph,
                                                narration = bookNarration,
                                                pageTurnEvent = readerPageTurnEvent,
                                                onExit = onCloseReader,
                                            )
                                        }
                                    }
                                    showPlayerOverlay && nowPlaying.isActive -> {
                                        {
                                            SharedListenPlayerOverlay(
                                                state = nowPlaying,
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
                                                onStartSleepMinutes = playback.sleepTimer::start,
                                                onExtendSleepFiveMin = { playback.sleepTimer.extend(5) },
                                                onSleepEpisodeEnd = playback.sleepTimer::stopAtEpisodeEnd,
                                                onCancelSleep = playback.sleepTimer::cancel,
                                                onSelectQueueIndex = playback::playQueuedIndex,
                                                onOpenAlbum = { albumId ->
                                                    onSelectTab(DesktopTab.Discover)
                                                    onPushListenRoute(DesktopListenRoute.AlbumDetail(albumId))
                                                },
                                                onOpenAccounts = {
                                                    onSelectTab(DesktopTab.Me)
                                                    onSelectMeSection(DesktopMeSection.Listen)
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
                                wideDock = dockState?.let { activeDock ->
                                    {
                                        SharedWidePlaybackDock(
                                            state = activeDock,
                                            artwork = {
                                                SharedArtworkImage(
                                                    url = nowPlaying.content?.artworkUrl,
                                                    shape = RoundedCornerShape(12.dp),
                                                    fallbackIcon = if (currentSong != null) SharedIcons.Outlined.MusicNote else SharedIcons.Outlined.Headphones,
                                                    modifier = Modifier.size(44.dp),
                                                )
                                            },
                                            onOpenPlayer = {
                                                playerInitialTab = null
                                                onShowPlayerOverlay(true)
                                            },
                                            onPrevious = playback::previous,
                                            onTogglePlay = playback::togglePlayPause,
                                            onNext = playback::next,
                                            onOpenQueue = {
                                                playerInitialTab = SharedPlayerCompanionTab.Queue
                                                onShowPlayerOverlay(true)
                                            },
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                when (selectedTab) {
                                    DesktopTab.Discover -> {
                                        when (val topRoute = listenDetailStack.lastOrNull()) {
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
                                                onPlayEpisode = { album, track, queue ->
                                                    playback.playEpisode(album, track, queue)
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

                                    DesktopTab.Music -> {
                                        when (val topMusic = musicDetailStack.lastOrNull()) {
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
                                            DesktopMusicRoute.Plugins -> SharedPluginsScreen(
                                                graph = graph,
                                                onBack = onPopMusicRoute,
                                                modifier = Modifier.padding(horizontal = LocalWindowSpec.current.pagePadding, vertical = 12.dp),
                                            )
                                        }
                                    }

                                    DesktopTab.Book -> {
                                        when (val topBook = bookDetailStack.lastOrNull()) {
                                            null -> SharedBookShelfScreen(
                                                graph = graph,
                                                onOpenReader = { book -> onOpenReader(book, null) },
                                                onOpenDetail = { book -> onPushBookRoute(DesktopBookRoute.Detail(book)) },
                                                onOpenSearch = { onPushBookRoute(DesktopBookRoute.Search) },
                                                onOpenSources = { onPushBookRoute(DesktopBookRoute.Sources) },
                                                onRequestImportLocal = onRequestImportLocalBook,
                                            )
                                            DesktopBookRoute.Sources -> SharedBookSourcesScreen(
                                                graph = graph,
                                                onBack = onPopBookRoute,
                                                onRequestImportFile = onRequestImportBookSourceFile,
                                                modifier = Modifier.padding(horizontal = LocalWindowSpec.current.pagePadding, vertical = 12.dp),
                                            )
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

                                    DesktopTab.Library -> SharedLibraryScreen(
                                        graph = graph,
                                        currentTrackId = currentEpisodeId,
                                        currentSongKey = currentSongKey,
                                        onResumeRecord = { record ->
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
                                                    playback.playEpisode(album, track, listOf(track), record.positionMs)
                                                }
                                                ContentKind.Song -> {
                                                    record.song?.let { song ->
                                                        playback.playSong(song, listOf(song), startPositionMs = record.positionMs)
                                                    }
                                                }
                                                ContentKind.Narration -> Unit
                                            }
                                        },
                                        onPlaySong = { song, queue ->
                                            playback.playSong(song, queue)
                                        },
                                        onOpenStarredSheet = { sheet ->
                                            onSelectTab(DesktopTab.Music)
                                            onPushMusicRoute(DesktopMusicRoute.Detail(SharedMusicDetailTarget.Sheet(sheet)))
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
                                    )

                                    DesktopTab.Me -> DesktopMePane(
                                        graph = graph,
                                        selectedSection = selectedMeSection,
                                        onSelectSection = onSelectMeSection,
                                        primaryAccountId = primaryAccountId,
                                        pluginCount = pluginList.count { it.enabled },
                                        enabledBookSourceCount = enabledBookSourceCount,
                                        totalBookSourceCount = totalBookSourceCount,
                                        downloadCount = downloadTasks.size,
                                        onRequestImportBookSourceFile = onRequestImportBookSourceFile,
                                        onPlayOfflineEpisode = { album, track ->
                                            playback.playEpisode(album, track, listOf(track))
                                        },
                                        onPlayOfflineSong = { song ->
                                            playback.playSong(song, listOf(song))
                                        },
                                        onPickBackupExportPath = onPickBackupExportPath,
                                        onPickBackupImportPath = onPickBackupImportPath,
                                        onBeforeBackupRestore = onBeforeBackupRestore,
                                        onShowSnackbar = onShowSnackbar,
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
                                        seedColorArgb = seedColorArgb,
                                        onSeedColor = windowStore::setSeedColor,
                                        oledBlack = oledBlack,
                                        onOledBlack = windowStore::setOledBlack,
                                        localeOption = localeOption,
                                        onLocaleOption = graph.localeController::select,
                                        onBeforeAccountMutation = playback::settleBeforeAccountMutation,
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
private fun DesktopMePane(
    graph: AppGraph,
    selectedSection: DesktopMeSection,
    onSelectSection: (DesktopMeSection) -> Unit,
    primaryAccountId: String?,
    pluginCount: Int,
    enabledBookSourceCount: Int,
    totalBookSourceCount: Int,
    downloadCount: Int,
    onRequestImportBookSourceFile: () -> Unit,
    onPlayOfflineEpisode: (Album, Track) -> Unit,
    onPlayOfflineSong: (io.github.marckuku.listentime.core.model.MusicItem) -> Unit,
    onPickBackupExportPath: suspend () -> String?,
    onPickBackupImportPath: suspend () -> String?,
    onBeforeBackupRestore: suspend () -> Unit,
    onShowSnackbar: (String) -> Unit,
    audioBackendKind: DesktopAudioBackendKind,
    audioBackendReady: Boolean,
    closeBehavior: CloseBehavior,
    onCloseBehavior: (CloseBehavior) -> Unit,
    lyricsVisible: Boolean,
    onToggleLyrics: (Boolean) -> Unit,
    themeMode: DesktopThemeMode,
    onThemeMode: (DesktopThemeMode) -> Unit,
    seedColorArgb: Long?,
    onSeedColor: (Long?) -> Unit,
    oledBlack: Boolean,
    onOledBlack: (Boolean) -> Unit,
    localeOption: AppLocaleOption,
    onLocaleOption: (AppLocaleOption) -> Unit,
    onBeforeAccountMutation: suspend (String?) -> Unit,
) {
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
                    onClick = { onSelectSection(DesktopMeSection.Listen) },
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
                    onClick = { onSelectSection(DesktopMeSection.Music) },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.settings_book_settings),
                    subtitle = if (totalBookSourceCount > 0) {
                        stringResource(Res.string.book_settings_sources_hint, enabledBookSourceCount, totalBookSourceCount)
                    } else {
                        stringResource(Res.string.book_settings_sources_empty)
                    },
                    selected = selectedSection == DesktopMeSection.Book,
                    onClick = { onSelectSection(DesktopMeSection.Book) },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.downloads_title),
                    subtitle = if (downloadCount > 0) "$downloadCount" else "",
                    selected = selectedSection == DesktopMeSection.Downloads,
                    onClick = { onSelectSection(DesktopMeSection.Downloads) },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.desktop_settings_title),
                    subtitle = stringResource(Res.string.desktop_settings_summary),
                    selected = selectedSection == DesktopMeSection.Desktop,
                    onClick = { onSelectSection(DesktopMeSection.Desktop) },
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
                    onClick = { onSelectSection(DesktopMeSection.Appearance) },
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
                    onClick = { onSelectSection(DesktopMeSection.Language) },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.settings_backup),
                    subtitle = "",
                    selected = selectedSection == DesktopMeSection.Backup,
                    onClick = { onSelectSection(DesktopMeSection.Backup) },
                )
            }
            item {
                MeIndexRow(
                    title = stringResource(Res.string.settings_about),
                    subtitle = DesktopAppVersionName,
                    selected = selectedSection == DesktopMeSection.About,
                    onClick = { onSelectSection(DesktopMeSection.About) },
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
                    SharedXimalayaAccountPanel(
                        graph = graph,
                        onBeforeAccountMutation = onBeforeAccountMutation,
                    )
                }
                DesktopMeSection.Music -> {
                    SharedPluginsScreen(graph = graph)
                }
                DesktopMeSection.Book -> {
                    SharedBookSettingsPanel(
                        graph = graph,
                        onRequestImportSourceFile = onRequestImportBookSourceFile,
                    )
                }
                DesktopMeSection.Downloads -> {
                    SharedDownloadsScreen(
                        graph = graph,
                        onPlayOfflineEpisode = onPlayOfflineEpisode,
                        onPlayOfflineSong = onPlayOfflineSong,
                    )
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
                    )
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
                DesktopMeSection.Backup -> {
                    SharedBackupScreen(
                        graph = graph,
                        appVersionName = DesktopAppVersionName,
                        onPickExportPath = onPickBackupExportPath,
                        onPickImportPath = onPickBackupImportPath,
                        onBeforeRestore = onBeforeBackupRestore,
                        onShowMessage = onShowSnackbar,
                    )
                }
                DesktopMeSection.About -> {
                    SharedAboutPanel(versionName = DesktopAppVersionName)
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
