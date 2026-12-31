package io.github.marckuku.listentime.desktop

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.marckuku.listentime.core.data.desktopAppDirectories
import io.github.marckuku.listentime.core.data.desktopKeyValueStoreFactory
import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.DesktopSystemTts
import io.github.marckuku.listentime.desktop.native.createDesktopAudioEngine
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.app_name
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_backup_ready
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_book_ready
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_plugin_ready
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_source_ready
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_unsupported
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_idle
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_hide
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_lock
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_show
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_unlock
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_quit
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_show
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.playback.SharedPlaybackCoordinator
import java.awt.Desktop
import java.awt.Dimension
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

fun main() {
    if (DesktopOs.current == DesktopOs.Mac) {
        System.setProperty("apple.awt.application.appearance", "system")
    }

    val directories = desktopAppDirectories()
    val kvFactory = desktopKeyValueStoreFactory(directories)
    val graph = AppGraph(directories = directories, kvFactory = kvFactory)
    val windowStore = DesktopWindowStore(kvFactory.open("desktop-window"))
    val audioEngine = createDesktopAudioEngine(streamCache = graph.episodeStreamCache)
    val playback = SharedPlaybackCoordinator(graph = graph, engine = audioEngine, scope = graph.processScope)
    val systemTts = DesktopSystemTts()
    val shuttingDown = AtomicBoolean(false)

    fun performGracefulShutdown() {
        if (!shuttingDown.compareAndSet(false, true)) return
        runCatching { runBlocking { playback.shutdown() } }
        runCatching { systemTts.release() }
        runCatching { runBlocking { graph.shutdown() } }
        runCatching { audioEngine.release() }
    }

    Runtime.getRuntime().addShutdownHook(
        Thread({ performGracefulShutdown() }, "listentime-shutdown"),
    )

    application {
        val initialBounds = remember { windowStore.loadBounds() }
        val windowState = rememberWindowState(
            placement = if (initialBounds.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
            size = DpSize(initialBounds.width.dp, initialBounds.height.dp),
            position = if (initialBounds.x != null && initialBounds.y != null) {
                WindowPosition(initialBounds.x.dp, initialBounds.y.dp)
            } else {
                WindowPosition.PlatformDefault
            },
        )

        var mainWindowVisible by remember { mutableStateOf(true) }
        var mainWindowMinimized by remember { mutableStateOf(false) }
        var selectedTab by remember { mutableStateOf(DesktopTab.Discover) }
        var selectedMeSection by remember { mutableStateOf(DesktopMeSection.Desktop) }
        var listenDetailStack by remember { mutableStateOf<List<DesktopListenRoute>>(emptyList()) }
        var musicDetailStack by remember { mutableStateOf<List<DesktopMusicRoute>>(emptyList()) }
        var showPlayerOverlay by remember { mutableStateOf(false) }
        var searchTriggerNonce by remember { mutableIntStateOf(0) }
        var musicSearchTriggerNonce by remember { mutableIntStateOf(0) }
        val snackbarHostState = remember { SnackbarHostState() }
        val uiScope = rememberCoroutineScope()

        val closeBehavior by windowStore.closeBehavior.collectAsState()
        val lyricsState by windowStore.lyrics.collectAsState()
        val nowPlaying by playback.state.collectAsState()
        val localeOption by graph.localeController.option.collectAsState()

        fun saveCurrentWindowBounds() {
            val pos = windowState.position
            windowStore.saveBounds(
                SavedWindowBounds(
                    x = (pos as? WindowPosition.Absolute)?.x?.value?.toInt(),
                    y = (pos as? WindowPosition.Absolute)?.y?.value?.toInt(),
                    width = windowState.size.width.value.toInt(),
                    height = windowState.size.height.value.toInt(),
                    maximized = windowState.placement == WindowPlacement.Maximized,
                ),
            )
        }

        fun quitApplication() {
            saveCurrentWindowBounds()
            performGracefulShutdown()
            exitApplication()
        }

        val trayController = remember {
            DesktopTrayController(
                onShowWindow = {
                    mainWindowVisible = true
                    mainWindowMinimized = false
                },
                onPlayPause = playback::togglePlayPause,
                onPrevious = playback::previous,
                onNext = playback::next,
                onToggleLyrics = { windowStore.updateLyrics { it.copy(visible = !it.visible) } },
                onToggleLyricsLock = { windowStore.updateLyrics { it.copy(locked = !it.locked) } },
                onQuit = ::quitApplication,
            )
        }

        LaunchedEffect(Unit) {
            graph.startup()
            if (Desktop.isDesktopSupported()) {
                runCatching {
                    Desktop.getDesktop().setQuitHandler { _, response ->
                        saveCurrentWindowBounds()
                        performGracefulShutdown()
                        response.performQuit()
                    }
                }
            }
        }

        val trayNowPlaying = nowPlaying.content?.title?.takeIf { it.isNotBlank() }
            ?: stringResource(Res.string.desktop_tray_idle)
        val trayLabels = DesktopTrayLabels(
            appTitle = stringResource(Res.string.app_name),
            nowPlaying = trayNowPlaying,
            playPause = stringResource(if (nowPlaying.isPlaying) Res.string.action_pause else Res.string.action_play),
            previous = stringResource(Res.string.music_previous),
            next = stringResource(Res.string.music_next),
            toggleLyrics = stringResource(
                if (lyricsState.visible) Res.string.desktop_tray_lyrics_hide else Res.string.desktop_tray_lyrics_show,
            ),
            toggleLyricsLock = stringResource(
                if (lyricsState.locked) Res.string.desktop_tray_lyrics_unlock else Res.string.desktop_tray_lyrics_lock,
            ),
            showWindow = stringResource(Res.string.desktop_tray_show),
            quit = stringResource(Res.string.desktop_tray_quit),
        )

        LaunchedEffect(trayLabels, localeOption) {
            trayController.installOrUpdate(trayLabels)
        }

        DisposableEffect(Unit) {
            onDispose {
                trayController.remove()
            }
        }

        Window(
            onCloseRequest = {
                saveCurrentWindowBounds()
                if (closeBehavior == CloseBehavior.MinimizeToTray && trayController.isSupported) {
                    mainWindowVisible = false
                } else {
                    quitApplication()
                }
            },
            state = windowState,
            visible = mainWindowVisible,
            title = stringResource(Res.string.app_name),
            undecorated = DesktopOs.current != DesktopOs.Mac,
            onPreviewKeyEvent = { event ->
                val action = resolveDesktopShortcut(event, isTextInputFocused = false)
                if (action == null) {
                    false
                } else {
                    when (action) {
                        DesktopShortcutAction.TogglePlayPause -> playback.togglePlayPause()
                        DesktopShortcutAction.PreviousItem -> playback.previous()
                        DesktopShortcutAction.NextItem -> playback.next()
                        DesktopShortcutAction.SeekBackward15s -> playback.skipBackward15s()
                        DesktopShortcutAction.SeekForward15s -> playback.skipForward15s()
                        DesktopShortcutAction.VolumeUp ->
                            playback.setVolume((nowPlaying.volume + 0.05f).coerceAtMost(1f))
                        DesktopShortcutAction.VolumeDown ->
                            playback.setVolume((nowPlaying.volume - 0.05f).coerceAtLeast(0f))
                        DesktopShortcutAction.FocusSearch -> {
                            showPlayerOverlay = false
                            if (selectedTab == DesktopTab.Music) {
                                musicDetailStack = emptyList()
                                musicSearchTriggerNonce++
                            } else {
                                selectedTab = DesktopTab.Discover
                                listenDetailStack = emptyList()
                                searchTriggerNonce++
                            }
                        }
                        DesktopShortcutAction.OpenSettings -> {
                            showPlayerOverlay = false
                            selectedTab = DesktopTab.Me
                        }
                        DesktopShortcutAction.DismissOrBack -> {
                            when {
                                showPlayerOverlay -> showPlayerOverlay = false
                                selectedTab == DesktopTab.Music && musicDetailStack.isNotEmpty() ->
                                    musicDetailStack = musicDetailStack.dropLast(1)
                                listenDetailStack.isNotEmpty() -> listenDetailStack = listenDetailStack.dropLast(1)
                            }
                        }
                    }
                    true
                }
            },
        ) {
            DisposableEffect(window) {
                window.minimumSize = Dimension(SavedWindowBounds.MinWidth, SavedWindowBounds.MinHeight)
                if (DesktopOs.current == DesktopOs.Mac) {
                    window.rootPane.putClientProperty("apple.awt.fullWindowContent", true)
                    window.rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
                    window.rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
                }
                val stateListener = object : WindowAdapter() {
                    override fun windowIconified(e: WindowEvent?) {
                        mainWindowMinimized = true
                    }

                    override fun windowDeiconified(e: WindowEvent?) {
                        mainWindowMinimized = false
                    }
                }
                window.addWindowListener(stateListener)
                val dropTarget = installFileDropTarget(window) { intents ->
                    uiScope.launch {
                        val first = intents.firstOrNull() ?: return@launch
                        val message = when (first) {
                            is DroppedFileIntent.MusicPlugin -> {
                                runCatching {
                                    graph.plugins.installFiles(listOf(first.file.name to first.file.readText()))
                                }
                                getString(Res.string.desktop_drop_plugin_ready, first.file.name)
                            }
                            is DroppedFileIntent.BookSource ->
                                getString(Res.string.desktop_drop_source_ready, first.file.name)
                            is DroppedFileIntent.LocalBook ->
                                getString(Res.string.desktop_drop_book_ready, first.file.name)
                            is DroppedFileIntent.BackupArchive ->
                                getString(Res.string.desktop_drop_backup_ready, first.file.name)
                            is DroppedFileIntent.Unsupported ->
                                getString(Res.string.desktop_drop_unsupported, first.file.name)
                        }
                        snackbarHostState.showSnackbar(message)
                    }
                }
                onDispose {
                    window.removeWindowListener(stateListener)
                    dropTarget.isActive = false
                }
            }

            DesktopAppRoot(
                graph = graph,
                audioEngine = audioEngine,
                playback = playback,
                windowStore = windowStore,
                snackbarHostState = snackbarHostState,
                selectedTab = selectedTab,
                onSelectTab = { nextTab ->
                    selectedTab = nextTab
                    showPlayerOverlay = false
                },
                selectedMeSection = selectedMeSection,
                onSelectMeSection = { selectedMeSection = it },
                listenDetailStack = listenDetailStack,
                onPushListenRoute = { route -> listenDetailStack = listenDetailStack + route },
                onPopListenRoute = {
                    if (listenDetailStack.isNotEmpty()) listenDetailStack = listenDetailStack.dropLast(1)
                },
                musicDetailStack = musicDetailStack,
                onPushMusicRoute = { route -> musicDetailStack = musicDetailStack + route },
                onPopMusicRoute = {
                    if (musicDetailStack.isNotEmpty()) musicDetailStack = musicDetailStack.dropLast(1)
                },
                searchTriggerNonce = searchTriggerNonce,
                musicSearchTriggerNonce = musicSearchTriggerNonce,
                showPlayerOverlay = showPlayerOverlay,
                onShowPlayerOverlay = { showPlayerOverlay = it },
                renderingPaused = !mainWindowVisible || mainWindowMinimized,
                isMaximized = windowState.placement == WindowPlacement.Maximized,
                onMinimize = { windowState.isMinimized = true },
                onToggleMaximize = {
                    windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                        WindowPlacement.Floating
                    } else {
                        WindowPlacement.Maximized
                    }
                },
                onRequestClose = {
                    saveCurrentWindowBounds()
                    if (closeBehavior == CloseBehavior.MinimizeToTray && trayController.isSupported) {
                        mainWindowVisible = false
                    } else {
                        quitApplication()
                    }
                },
            )
        }

        DesktopLyricOverlayWindow(
            state = lyricsState,
            primaryLine = nowPlaying.activeLyricLine.ifBlank { nowPlaying.content?.title.orEmpty() },
            secondaryLine = nowPlaying.activeTranslationLine.ifBlank {
                if (nowPlaying.activeLyricLine.isNotBlank()) nowPlaying.content?.title.orEmpty()
                else nowPlaying.content?.subtitle.orEmpty()
            },
            isPlaying = nowPlaying.isPlaying,
            onPlayPause = playback::togglePlayPause,
            onPrevious = playback::previous,
            onNext = playback::next,
            onFontSizeChange = { nextSize -> windowStore.updateLyrics { it.copy(fontSizeSp = nextSize) } },
            onToggleLock = { windowStore.updateLyrics { it.copy(locked = !it.locked) } },
            onClose = { windowStore.updateLyrics { it.copy(visible = false) } },
            onPositionChanged = { x, y -> windowStore.updateLyrics { it.copy(x = x, y = y) } },
        )
    }
}
