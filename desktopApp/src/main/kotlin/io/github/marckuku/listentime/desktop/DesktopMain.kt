package io.github.marckuku.listentime.desktop

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.marckuku.listentime.core.data.desktopAppDirectories
import io.github.marckuku.listentime.core.data.desktopKeyValueStoreFactory
import io.github.marckuku.listentime.core.designsystem.XmTheme
import io.github.marckuku.listentime.core.plugin.InstallFailure
import io.github.marckuku.listentime.core.plugin.InstallResult
import io.github.marckuku.listentime.desktop.native.DesktopAudioClipPlayer
import io.github.marckuku.listentime.desktop.native.DesktopOs
import io.github.marckuku.listentime.desktop.native.DesktopProtocolRegistrar
import io.github.marckuku.listentime.desktop.native.DesktopRssWebBridge
import io.github.marckuku.listentime.desktop.native.DesktopSystemTts
import io.github.marckuku.listentime.desktop.native.DesktopMediaControlCallbacks
import io.github.marckuku.listentime.desktop.native.WinMediaNativeKit
import io.github.marckuku.listentime.desktop.native.createDesktopSystemMediaBridge
import io.github.marckuku.listentime.desktop.native.createDesktopAudioEngine
import io.github.marckuku.listentime.desktop.native.isDesktopSystemDark
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.LocalSharedImageFilePicker
import io.github.marckuku.listentime.shared.LocalSharedMultiImageFilePicker
import io.github.marckuku.listentime.shared.installSharedImageLoader
import io.github.marckuku.listentime.shared.backup.SharedBackupDraft
import io.github.marckuku.listentime.shared.backup.SharedBackupRestorePreviewDialog
import io.github.marckuku.listentime.shared.backup.resolveBackupErrorMessage
import io.github.marckuku.listentime.shared.book.SharedBookNarrationCoordinator
import io.github.marckuku.listentime.shared.book.SharedReaderCommand
import io.github.marckuku.listentime.shared.generated.resources.Res
import io.github.marckuku.listentime.shared.generated.resources.action_pause
import io.github.marckuku.listentime.shared.generated.resources.action_play
import io.github.marckuku.listentime.shared.generated.resources.app_name
import io.github.marckuku.listentime.shared.generated.resources.backup_open_dialog_title
import io.github.marckuku.listentime.shared.generated.resources.backup_restore_done
import io.github.marckuku.listentime.shared.generated.resources.backup_save_dialog_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_already_exists
import io.github.marckuku.listentime.shared.generated.resources.book_local_import_failed
import io.github.marckuku.listentime.shared.generated.resources.book_local_imported_single
import io.github.marckuku.listentime.shared.generated.resources.book_local_part_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_pick_title
import io.github.marckuku.listentime.shared.generated.resources.book_local_preface
import io.github.marckuku.listentime.shared.generated.resources.book_cover_add
import io.github.marckuku.listentime.shared.generated.resources.book_preset_pick_image
import io.github.marckuku.listentime.shared.generated.resources.book_source_pick_title
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_done
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_failed
import io.github.marckuku.listentime.shared.generated.resources.book_sources_import_none
import io.github.marckuku.listentime.shared.generated.resources.desktop_drop_unsupported
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_idle
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_hide
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_lock
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_show
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_lyrics_unlock
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_quit
import io.github.marckuku.listentime.shared.generated.resources.desktop_tray_show
import io.github.marckuku.listentime.shared.generated.resources.plugin_already
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_desktop_only
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_link
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_lower
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_network
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_parse
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_protocol_disabled
import io.github.marckuku.listentime.shared.generated.resources.plugin_fail_unknown
import io.github.marckuku.listentime.shared.generated.resources.plugin_from_file
import io.github.marckuku.listentime.shared.generated.resources.plugin_install_summary
import io.github.marckuku.listentime.shared.generated.resources.plugin_installed
import io.github.marckuku.listentime.shared.generated.resources.music_next
import io.github.marckuku.listentime.shared.generated.resources.music_previous
import io.github.marckuku.listentime.shared.generated.resources.rss_import_link_done
import io.github.marckuku.listentime.shared.generated.resources.rss_webview_import_failed
import io.github.marckuku.listentime.shared.ProvideSharedLocale
import io.github.marckuku.listentime.shared.SharedBackDispatcher
import io.github.marckuku.listentime.shared.playback.SharedPlaybackCoordinator
import io.github.marckuku.listentime.shared.settings.SharedContentModule
import io.github.marckuku.listentime.shared.settings.SharedUpdateResult
import io.github.marckuku.listentime.shared.settings.SharedUpdateState
import io.github.marckuku.listentime.shared.ui.SharedTextInputFocusTracker
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.Frame
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.event.WindowStateListener
import java.io.File
import java.io.FilenameFilter
import java.net.URI
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.swing.SwingUtilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

fun main(args: Array<String>) {
    if (DesktopOs.current == DesktopOs.Mac) {
        System.setProperty("apple.awt.application.appearance", "system")
    }

    val directories = desktopAppDirectories()
    val forwardableArgs = args.map { it.trim() }.filter { raw ->
        raw.isNotEmpty() && (DesktopRssWebBridge.isSupportedImportScheme(raw) || isForwardableLocalFilePath(raw))
    }

    val incomingSourceUris = MutableSharedFlow<String>(replay = 4, extraBufferCapacity = 16)
    val incomingLocalFiles = MutableSharedFlow<File>(replay = 4, extraBufferCapacity = 16)
    val activationRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val mainAwtWindowRef = AtomicReference<Frame?>(null)

    fun handleIncomingArgs(rawArgs: List<String>) {
        var any = false
        for (raw in rawArgs) {
            val trimmed = raw.trim()
            when {
                DesktopRssWebBridge.isSupportedImportScheme(trimmed) -> {
                    incomingSourceUris.tryEmit(trimmed)
                    any = true
                }
                isForwardableLocalFilePath(trimmed) -> {
                    incomingLocalFiles.tryEmit(File(trimmed))
                    any = true
                }
            }
        }
        if (any || rawArgs.isEmpty()) {
            activationRequests.tryEmit(Unit)
            SwingUtilities.invokeLater {
                mainAwtWindowRef.get()?.let { frame ->
                    frame.extendedState = frame.extendedState and Frame.ICONIFIED.inv()
                    frame.toFront()
                    frame.requestFocus()
                }
            }
        }
    }

    val singleInstance = DesktopSingleInstance.tryAcquireOrForward(
        noBackupDir = directories.noBackupDir,
        args = forwardableArgs,
        onActivate = ::handleIncomingArgs,
    ) ?: return

    handleIncomingArgs(forwardableArgs)
    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.APP_OPEN_URI)) {
        runCatching {
            Desktop.getDesktop().setOpenURIHandler { event ->
                val raw = event.uri?.toString()?.trim().orEmpty()
                if (DesktopRssWebBridge.isSupportedImportScheme(raw)) {
                    handleIncomingArgs(listOf(raw))
                }
            }
        }
    }

    installSharedImageLoader(directories.cacheDir)
    WinMediaNativeKit.init(directories.cacheDir)
    val kvFactory = desktopKeyValueStoreFactory(directories)
    val windowPrefs = kvFactory.open("desktop-window")
    val graph = AppGraph(directories = directories, kvFactory = kvFactory)
    val windowStore = DesktopWindowStore(windowPrefs)
    val updateService = DesktopUpdateService(
        store = kvFactory.open("updates"),
        scope = graph.processScope,
        versionName = DesktopAppVersionName,
        cacheDir = directories.cacheDir,
    )
    val mediaBridge = createDesktopSystemMediaBridge(directories.cacheDir)
    val audioEngine = createDesktopAudioEngine(
        episodeCache = graph.episodeStreamCache,
        musicCache = graph.musicStreamCache,
        mediaBridge = mediaBridge,
        cacheDir = directories.cacheDir,
    )
    val playback = SharedPlaybackCoordinator(graph = graph, engine = audioEngine, scope = graph.processScope)
    val systemTts = DesktopSystemTts(directories.cacheDir)
    val audioClipPlayer = DesktopAudioClipPlayer(directories.cacheDir)
    val bookNarration = SharedBookNarrationCoordinator(
        books = graph.books,
        systemTts = systemTts,
        scope = graph.processScope,
        audioClipPlayer = audioClipPlayer,
        aiSettings = graph.aiSettings,
        listens = graph.listens,
        sessionStore = kvFactory.open("narration"),
        timerStore = kvFactory.open("narration-timer"),
        onPauseExternalAudio = {
            playback.stopForNarration()
        },
    )
    // Single-owner 3-way arbitration (1:1 with Android PlaybackArbiter):
    // starting Listen or Music stops active narration and takes exclusive player ownership.
    playback.onBeforeClaimPlayback = {
        if (bookNarration.state.value.active) {
            bookNarration.stop()
        }
    }
    mediaBridge.bindControls(
        DesktopMediaControlCallbacks(
            onPlay = {
                if (bookNarration.state.value.active) {
                    if (bookNarration.state.value.paused) bookNarration.togglePlayPause()
                } else if (!playback.state.value.isPlaying) {
                    playback.togglePlayPause()
                }
            },
            onPause = {
                if (bookNarration.state.value.active) {
                    if (!bookNarration.state.value.paused) bookNarration.togglePlayPause()
                } else {
                    playback.pause()
                }
            },
            onPlayPause = {
                if (bookNarration.state.value.active) {
                    bookNarration.togglePlayPause()
                } else {
                    playback.togglePlayPause()
                }
            },
            onPrevious = {
                if (bookNarration.state.value.active) {
                    bookNarration.previousParagraph()
                } else {
                    playback.previous()
                }
            },
            onNext = {
                if (bookNarration.state.value.active) {
                    bookNarration.nextParagraph()
                } else {
                    playback.next()
                }
            },
            onSeekToMs = { posMs ->
                if (!bookNarration.state.value.active) {
                    playback.seekTo(posMs)
                }
            },
            onSeekByMs = { deltaMs ->
                if (!bookNarration.state.value.active) {
                    playback.seekTo(playback.progress.value.positionMs + deltaMs)
                }
            },
            onRaise = {
                handleIncomingArgs(emptyList())
            },
        ),
    )
    val shuttingDown = AtomicBoolean(false)
    val rssWebBridgeRef = AtomicReference<DesktopRssWebBridge?>(null)

    fun performGracefulShutdown() {
        if (!shuttingDown.compareAndSet(false, true)) return
        runCatching { singleInstance.close() }
        runCatching { rssWebBridgeRef.getAndSet(null)?.shutdown() }
        runCatching { bookNarration.stop() }
        runCatching { mediaBridge.release() }
        runCatching { runBlocking { playback.shutdown() } }
        runCatching { systemTts.release() }
        runCatching { audioClipPlayer.release() }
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
        var selectedTab by remember {
            val initial = when (graph.contentModules.state.value.first) {
                SharedContentModule.Listen -> DesktopTab.Discover
                SharedContentModule.Music -> DesktopTab.Music
                SharedContentModule.Book -> DesktopTab.Book
            }
            mutableStateOf(initial)
        }
        var selectedMeSection by remember { mutableStateOf(DesktopMeSection.Listen) }
        var listenDetailStack by remember { mutableStateOf<List<DesktopListenRoute>>(emptyList()) }
        var musicDetailStack by remember { mutableStateOf<List<DesktopMusicRoute>>(emptyList()) }
        var bookDetailStack by remember { mutableStateOf<List<DesktopBookRoute>>(emptyList()) }
        var libraryDetailStack by remember { mutableStateOf<List<DesktopLibraryRoute>>(emptyList()) }
        var activeReaderSession by remember { mutableStateOf<DesktopReaderSession?>(null) }
        var readerCommandEvent by remember { mutableStateOf<Pair<Int, SharedReaderCommand>?>(null) }
        var readerCommandNonce by remember { mutableIntStateOf(0) }
        var showPlayerOverlay by remember { mutableStateOf(false) }
        var droppedBackupDraft by remember { mutableStateOf<SharedBackupDraft?>(null) }
        var restoringDroppedBackup by remember { mutableStateOf(false) }
        var searchTriggerNonce by remember { mutableIntStateOf(0) }
        var musicSearchTriggerNonce by remember { mutableIntStateOf(0) }
        var librarySearchTriggerNonce by remember { mutableIntStateOf(0) }
        val focusTracker = remember { SharedTextInputFocusTracker() }
        val backDispatcher = remember { SharedBackDispatcher() }
        var clearFocusNonce by remember { mutableIntStateOf(0) }
        val snackbarHostState = remember { SnackbarHostState() }
        val uiScope = rememberCoroutineScope()
        val rssWebBridge = remember(graph) {
            DesktopRssWebBridge(
                graph = graph,
                cacheDir = directories.cacheDir,
                scope = graph.processScope,
                onShowSnackbar = { msg ->
                    uiScope.launch { snackbarHostState.showSnackbar(msg) }
                },
            ).also { rssWebBridgeRef.set(it) }
        }
        DisposableEffect(rssWebBridge) {
            onDispose { rssWebBridge.shutdown() }
        }
        LaunchedEffect(Unit) {
            activationRequests.collect {
                mainWindowVisible = true
                mainWindowMinimized = false
            }
        }
        LaunchedEffect(Unit) {
            incomingSourceUris.collect { rawUri ->
                mainWindowVisible = true
                mainWindowMinimized = false
                val msg = graph.books.importSourceLink(rawUri).fold(
                    onSuccess = { count -> getString(Res.string.rss_import_link_done, count) },
                    onFailure = { getString(Res.string.rss_webview_import_failed) },
                )
                snackbarHostState.showSnackbar(msg)
            }
        }

        val closeBehavior by windowStore.closeBehavior.collectAsState()
        val themeMode by windowStore.themeMode.collectAsState()
        val seedColorArgb by windowStore.seedColor.collectAsState()
        val oledBlack by windowStore.oledBlack.collectAsState()
        val lyricsState by windowStore.lyrics.collectAsState()
        val nowPlaying by playback.state.collectAsState()
        val narrationState by bookNarration.state.collectAsState()
        val localeOption by graph.localeController.option.collectAsState()
        val updateState by updateService.state.collectAsState()

        suspend fun importLocalBookFile(file: File): String {
            val preface = getString(Res.string.book_local_preface)
            val partTemplate = getString(Res.string.book_local_part_title, 1)
            val partPrefix = partTemplate.substringBefore("1").ifBlank { "Part " }
            val bytes = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() }
                ?: return getString(Res.string.book_local_import_failed)
            val result = graph.books.importLocalBook(
                bytes = bytes,
                displayName = file.name,
                prefaceTitle = preface,
                partTitle = { idx -> "$partPrefix$idx" },
            )
            return result.fold(
                onSuccess = { imported ->
                    if (imported.alreadyOnShelf) {
                        getString(Res.string.book_local_already_exists, imported.book.name)
                    } else {
                        getString(Res.string.book_local_imported_single, imported.book.name)
                    }
                },
                onFailure = { getString(Res.string.book_local_import_failed) },
            )
        }

        suspend fun importBookSourceFile(file: File): String {
            val raw = withContext(Dispatchers.IO) { runCatching { file.readText() }.getOrNull() }
                ?: return getString(Res.string.book_sources_import_failed)
            val outcome = runCatching { graph.books.importSourcesFromText(raw) }.getOrNull()
                ?: return getString(Res.string.book_sources_import_failed)
            return if (outcome.totalImported > 0) {
                getString(Res.string.book_sources_import_done, outcome.totalImported, outcome.added, outcome.updated)
            } else {
                getString(Res.string.book_sources_import_none)
            }
        }

        fun pickLocalBookFile(owner: Frame) {
            uiScope.launch {
                val dialogTitle = getString(Res.string.book_local_pick_title)
                val chosen = withContext(Dispatchers.IO) {
                    pickFileWithNativeDialog(owner, dialogTitle, setOf("txt", "epub"))
                } ?: return@launch
                val msg = importLocalBookFile(chosen)
                snackbarHostState.showSnackbar(msg)
            }
        }

        fun pickBookSourceFile(owner: Frame) {
            uiScope.launch {
                val dialogTitle = getString(Res.string.book_source_pick_title)
                val chosen = withContext(Dispatchers.IO) {
                    pickFileWithNativeDialog(owner, dialogTitle, setOf("json"))
                } ?: return@launch
                val msg = importBookSourceFile(chosen)
                snackbarHostState.showSnackbar(msg)
            }
        }

        suspend fun formatPluginInstallResults(results: List<InstallResult>): String {
            if (results.isEmpty()) return getString(Res.string.plugin_fail_unknown)
            if (results.size == 1) {
                return when (val r = results.first()) {
                    is InstallResult.Installed -> getString(Res.string.plugin_installed, r.displayName)
                    is InstallResult.AlreadyInstalled -> getString(Res.string.plugin_already, r.displayName)
                    is InstallResult.Failed -> getString(
                        when (r.reason) {
                            InstallFailure.CannotParse -> Res.string.plugin_fail_parse
                            InstallFailure.LowerVersion -> Res.string.plugin_fail_lower
                            InstallFailure.BadLink -> Res.string.plugin_fail_link
                            InstallFailure.Network -> Res.string.plugin_fail_network
                            InstallFailure.UnsupportedDesktop -> Res.string.plugin_fail_desktop_only
                            InstallFailure.ProtocolDisabled -> Res.string.plugin_fail_protocol_disabled
                            InstallFailure.Unknown -> Res.string.plugin_fail_unknown
                        },
                    )
                }
            }
            val ok = results.count { it !is InstallResult.Failed }
            return getString(Res.string.plugin_install_summary, ok, results.size - ok)
        }

        suspend fun installPluginFiles(files: List<File>): String {
            val loaded = withContext(Dispatchers.IO) {
                files.map { file ->
                    file.name to runCatching { file.readText() }.getOrNull()
                }
            }
            val unreadable = loaded.filter { it.second == null }
                .map { InstallResult.Failed(InstallFailure.CannotParse, it.first) }
            val readable = loaded.mapNotNull { (name, text) -> text?.let { name to it } }
            val results = mutableListOf<InstallResult>()
            val jsFiles = mutableListOf<Pair<String, String>>()
            for ((name, text) in readable) {
                if (name.lowercase().endsWith(".json")) {
                    val links = extractPluginUrlsFromManifest(text)
                    if (links.isEmpty()) {
                        results += InstallResult.Failed(InstallFailure.CannotParse, name)
                    } else {
                        for (link in links) {
                            results += runCatching { graph.plugins.installLink(link) }
                                .getOrDefault(listOf(InstallResult.Failed(InstallFailure.Unknown, link)))
                        }
                    }
                } else {
                    jsFiles += name to text
                }
            }
            if (jsFiles.isNotEmpty()) {
                results += runCatching { graph.plugins.installFiles(jsFiles) }
                    .getOrDefault(jsFiles.map { InstallResult.Failed(InstallFailure.Unknown, it.first) })
            }
            results += unreadable
            return formatPluginInstallResults(results)
        }

        fun pickPluginFile(owner: Frame) {
            uiScope.launch {
                val dialogTitle = getString(Res.string.plugin_from_file)
                val chosen = withContext(Dispatchers.IO) {
                    pickFilesWithNativeDialog(owner, dialogTitle, setOf("js", "json"))
                }
                if (chosen.isEmpty()) return@launch
                val msg = installPluginFiles(chosen)
                snackbarHostState.showSnackbar(msg)
            }
        }

        fun openExternalUrl(url: String) {
            runCatching {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(URI(url))
                }
            }
        }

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
                onPlayPause = {
                    if (bookNarration.state.value.active) {
                        bookNarration.togglePlayPause()
                    } else {
                        playback.togglePlayPause()
                    }
                },
                onPrevious = {
                    if (bookNarration.state.value.active) {
                        bookNarration.previousParagraph()
                    } else {
                        playback.previous()
                    }
                },
                onNext = {
                    if (bookNarration.state.value.active) {
                        bookNarration.nextParagraph()
                    } else {
                        playback.next()
                    }
                },
                onToggleLyrics = { windowStore.updateLyrics { it.copy(visible = !it.visible) } },
                onToggleLyricsLock = { windowStore.updateLyrics { it.copy(locked = !it.locked) } },
                onQuit = ::quitApplication,
            )
        }

        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                DesktopProtocolRegistrar.ensureRegistered(windowPrefs)
                graph.startup()
            }
            updateService.checkIfDue()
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

        val systemDark = remember { isDesktopSystemDark() }
        val resolvedDarkTheme = when (themeMode) {
            DesktopThemeMode.System -> systemDark
            DesktopThemeMode.Light -> false
            DesktopThemeMode.Dark -> true
        }
        val narrationTakingDock = narrationState.active
        val trayNowPlaying = if (narrationTakingDock) {
            narrationState.bookName.takeIf { it.isNotBlank() }
        } else {
            nowPlaying.content?.title?.takeIf { it.isNotBlank() }
        } ?: stringResource(Res.string.desktop_tray_idle)
        val trayPlaying = nowPlaying.isPlaying || (narrationState.active && narrationState.speaking && !narrationState.paused)
        val trayLabels = DesktopTrayLabels(
            appTitle = stringResource(Res.string.app_name),
            nowPlaying = trayNowPlaying,
            playPause = stringResource(if (trayPlaying) Res.string.action_pause else Res.string.action_play),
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
            darkTheme = resolvedDarkTheme,
        )

        LaunchedEffect(trayLabels, localeOption) {
            trayController.installOrUpdate(trayLabels)
        }

        DisposableEffect(Unit) {
            onDispose {
                trayController.remove()
            }
        }

        LaunchedEffect(Unit) {
            incomingLocalFiles.collect { file ->
                mainWindowVisible = true
                mainWindowMinimized = false
                val ext = file.extension.lowercase()
                val msg = when (ext) {
                    "js" -> installPluginFiles(listOf(file))
                    "json" -> importBookSourceFile(file)
                    "txt", "epub" -> {
                        val res = importLocalBookFile(file)
                        selectedTab = DesktopTab.Book
                        bookDetailStack = emptyList()
                        res
                    }
                    "zip" -> {
                        val inspected = runCatching { graph.backup.inspectFile(file.absolutePath) }
                        inspected.fold(
                            onSuccess = { draft ->
                                droppedBackupDraft?.cleanup()
                                droppedBackupDraft = draft
                                null
                            },
                            onFailure = { err -> resolveBackupErrorMessage(err) },
                        )
                    }
                    else -> null
                }
                if (msg != null) {
                    snackbarHostState.showSnackbar(msg)
                }
            }
        }

        val appTitle = stringResource(Res.string.app_name)
        val windowResizeBorder = 6.dp
        @OptIn(ExperimentalComposeUiApi::class)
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
            title = appTitle,
            icon = DesktopAppIcon.composePainter,
            decoration = if (DesktopOs.current == DesktopOs.Mac) {
                WindowDecoration.SystemDefault
            } else {
                WindowDecoration.Undecorated(resizerThickness = windowResizeBorder)
            },
            onPreviewKeyEvent = { event ->
                val textFocused = focusTracker.isTextInputFocused
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape && textFocused) {
                    clearFocusNonce++
                    return@Window true
                }
                if (activeReaderSession != null) {
                    val readerCmd = resolveReaderShortcutCommand(event, isTextInputFocused = textFocused)
                    if (readerCmd != null) {
                        readerCommandNonce++
                        readerCommandEvent = readerCommandNonce to readerCmd
                        return@Window true
                    }
                }
                val action = resolveDesktopShortcut(event, isTextInputFocused = textFocused)
                if (action == null) {
                    false
                } else {
                    when (action) {
                        DesktopShortcutAction.TogglePlayPause -> {
                            if (narrationState.active) {
                                bookNarration.togglePlayPause()
                            } else {
                                playback.togglePlayPause()
                            }
                        }
                        DesktopShortcutAction.PreviousItem -> {
                            if (narrationState.active) {
                                bookNarration.previousParagraph()
                            } else {
                                playback.previous()
                            }
                        }
                        DesktopShortcutAction.MediaPreviousItem -> playback.previous()
                        DesktopShortcutAction.MediaNextItem -> playback.next()
                        DesktopShortcutAction.NextItem -> {
                            if (narrationState.active) {
                                bookNarration.nextParagraph()
                            } else {
                                playback.next()
                            }
                        }
                        DesktopShortcutAction.SeekBackward15s -> playback.skipBackward15s()
                        DesktopShortcutAction.SeekForward15s -> playback.skipForward15s()
                        DesktopShortcutAction.VolumeUp ->
                            playback.setVolume((nowPlaying.volume + 0.05f).coerceAtMost(1f))
                        DesktopShortcutAction.VolumeDown ->
                            playback.setVolume((nowPlaying.volume - 0.05f).coerceAtLeast(0f))
                        DesktopShortcutAction.FocusSearch -> {
                            showPlayerOverlay = false
                            activeReaderSession = null
                            when (selectedTab) {
                                DesktopTab.Music -> {
                                    musicDetailStack = emptyList()
                                    musicSearchTriggerNonce++
                                }
                                DesktopTab.Book -> {
                                    if (graph.books.enabledTextSourcesCount() > 0) {
                                        bookDetailStack = listOf(DesktopBookRoute.Search)
                                    }
                                }
                                DesktopTab.Library -> {
                                    libraryDetailStack = emptyList()
                                    librarySearchTriggerNonce++
                                }
                                else -> {
                                    selectedTab = DesktopTab.Discover
                                    listenDetailStack = emptyList()
                                    searchTriggerNonce++
                                }
                            }
                        }
                        DesktopShortcutAction.OpenSettings -> {
                            showPlayerOverlay = false
                            activeReaderSession = null
                            selectedTab = DesktopTab.Me
                        }
                        DesktopShortcutAction.ToggleDesktopLyrics -> {
                            windowStore.updateLyrics { it.copy(visible = !it.visible) }
                        }
                        DesktopShortcutAction.ToggleDesktopLyricsLock -> {
                            windowStore.updateLyrics { it.copy(locked = !it.locked) }
                        }
                        DesktopShortcutAction.DismissOrBack -> {
                            when {
                                backDispatcher.dispatch() -> Unit
                                activeReaderSession != null -> activeReaderSession = null
                                showPlayerOverlay -> showPlayerOverlay = false
                                selectedTab == DesktopTab.Book && bookDetailStack.isNotEmpty() ->
                                    bookDetailStack = bookDetailStack.dropLast(1)
                                selectedTab == DesktopTab.Music && musicDetailStack.isNotEmpty() ->
                                    musicDetailStack = musicDetailStack.dropLast(1)
                                selectedTab == DesktopTab.Library && libraryDetailStack.isNotEmpty() ->
                                    libraryDetailStack = libraryDetailStack.dropLast(1)
                                selectedTab == DesktopTab.Discover && listenDetailStack.isNotEmpty() ->
                                    listenDetailStack = listenDetailStack.dropLast(1)
                            }
                        }
                    }
                    true
                }
            },
        ) {
            val systemFrame = remember(window) { DesktopWindowSystemFrame.of(window) }
            val resizeStripPx = with(LocalDensity.current) {
                if (windowState.placement == WindowPlacement.Floating) windowResizeBorder.roundToPx() else 0
            }
            SideEffect {
                systemFrame?.resizeStrip = resizeStripPx
            }
            LaunchedEffect(systemFrame, resolvedDarkTheme) {
                systemFrame?.updateDarkTheme(resolvedDarkTheme)
            }
            DisposableEffect(systemFrame) {
                onDispose { systemFrame?.uninstall() }
            }

            DisposableEffect(window) {
                mainAwtWindowRef.set(window)
                window.minimumSize = Dimension(SavedWindowBounds.MinWidth, SavedWindowBounds.MinHeight)
                runCatching { window.iconImages = DesktopAppIcon.awtWindowIcons }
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
                val placementSyncListener = WindowStateListener { e ->
                    val nowMaximized = (e.newState and Frame.MAXIMIZED_BOTH) == Frame.MAXIMIZED_BOTH
                    val target = if (nowMaximized) WindowPlacement.Maximized else WindowPlacement.Floating
                    if (windowState.placement != target && windowState.placement != WindowPlacement.Fullscreen) {
                        windowState.placement = target
                    }
                }
                window.addWindowStateListener(placementSyncListener)
                val disposeFocusGuardian = installDesktopFocusGuardian(window)
                val releaseWorkAreaBounds = window.keepMaximizedBoundsOnWorkArea()
                val dropTarget = installFileDropTarget(window) { intents ->
                    uiScope.launch {
                        val first = intents.firstOrNull() ?: return@launch
                        val message = when (first) {
                            is DroppedFileIntent.MusicPlugin -> {
                                val pluginFiles = intents.filterIsInstance<DroppedFileIntent.MusicPlugin>().map { it.file }
                                installPluginFiles(pluginFiles)
                            }
                            is DroppedFileIntent.BookSource -> importBookSourceFile(first.file)
                            is DroppedFileIntent.LocalBook -> {
                                val res = importLocalBookFile(first.file)
                                selectedTab = DesktopTab.Book
                                bookDetailStack = emptyList()
                                res
                            }
                            is DroppedFileIntent.BackupArchive -> {
                                val inspected = runCatching { graph.backup.inspectFile(first.file.absolutePath) }
                                inspected.fold(
                                    onSuccess = { draft ->
                                        droppedBackupDraft?.cleanup()
                                        droppedBackupDraft = draft
                                        null
                                    },
                                    onFailure = { err -> resolveBackupErrorMessage(err) },
                                )
                            }
                            is DroppedFileIntent.Unsupported ->
                                getString(Res.string.desktop_drop_unsupported, first.file.name)
                        }
                        if (message != null) {
                            snackbarHostState.showSnackbar(message)
                        }
                    }
                }
                onDispose {
                    mainAwtWindowRef.compareAndSet(window, null)
                    releaseWorkAreaBounds()
                    disposeFocusGuardian()
                    window.removeWindowStateListener(placementSyncListener)
                    window.removeWindowListener(stateListener)
                    dropTarget.isActive = false
                }
            }

            val imagePickerTitle = stringResource(Res.string.book_preset_pick_image)
            val multiImagePickerTitle = stringResource(Res.string.book_cover_add)
            val pickThemeImage: suspend () -> Pair<ByteArray, String>? = remember(window, imagePickerTitle) {
                {
                    withContext(Dispatchers.IO) {
                        val file = pickFileWithNativeDialog(window, imagePickerTitle, setOf("png", "jpg", "jpeg", "webp", "bmp"))
                            ?: return@withContext null
                        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@withContext null
                        val ext = file.extension.lowercase().ifBlank { "jpg" }
                        bytes to ext
                    }
                }
            }
            val pickMultipleImages: suspend () -> List<Pair<ByteArray, String>> = remember(window, multiImagePickerTitle) {
                {
                    withContext(Dispatchers.IO) {
                        pickFilesWithNativeDialog(
                            window,
                            multiImagePickerTitle,
                            setOf("png", "jpg", "jpeg", "webp", "bmp"),
                            multiple = true,
                        ).mapNotNull { file ->
                            val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@mapNotNull null
                            val ext = file.extension.lowercase().ifBlank { "jpg" }
                            bytes to ext
                        }
                    }
                }
            }
            CompositionLocalProvider(
                LocalSharedImageFilePicker provides pickThemeImage,
                LocalSharedMultiImageFilePicker provides pickMultipleImages,
                LocalDesktopSystemFrame provides systemFrame,
            ) {
            DesktopAppRoot(
                graph = graph,
                audioEngine = audioEngine,
                playback = playback,
                bookNarration = bookNarration,
                windowStore = windowStore,
                windowState = windowState,
                snackbarHostState = snackbarHostState,
                selectedTab = selectedTab,
                onSelectTab = { nextTab ->
                    selectedTab = nextTab
                    graph.contentModules.setLastTab(nextTab.name)
                    showPlayerOverlay = false
                    activeReaderSession = null
                },
                onReselectTab = { tab ->
                    showPlayerOverlay = false
                    activeReaderSession = null
                    when (tab) {
                        DesktopTab.Discover -> listenDetailStack = emptyList()
                        DesktopTab.Music -> musicDetailStack = emptyList()
                        DesktopTab.Book -> bookDetailStack = emptyList()
                        DesktopTab.Library -> libraryDetailStack = emptyList()
                        DesktopTab.Me -> Unit
                    }
                },
                selectedMeSection = selectedMeSection,
                onSelectMeSection = { selectedMeSection = it },
                listenDetailStack = listenDetailStack,
                onPushListenRoute = { route ->
                    if (listenDetailStack.lastOrNull() != route) {
                        listenDetailStack = listenDetailStack + route
                    }
                },
                onPopListenRoute = {
                    if (listenDetailStack.isNotEmpty()) listenDetailStack = listenDetailStack.dropLast(1)
                },
                musicDetailStack = musicDetailStack,
                onPushMusicRoute = { route ->
                    if (musicDetailStack.lastOrNull() != route) {
                        musicDetailStack = musicDetailStack + route
                    }
                },
                onPopMusicRoute = {
                    if (musicDetailStack.isNotEmpty()) musicDetailStack = musicDetailStack.dropLast(1)
                },
                bookDetailStack = bookDetailStack,
                onPushBookRoute = { route ->
                    if (bookDetailStack.lastOrNull() != route) {
                        bookDetailStack = bookDetailStack + route
                    }
                },
                onPopBookRoute = {
                    if (bookDetailStack.isNotEmpty()) bookDetailStack = bookDetailStack.dropLast(1)
                },
                libraryDetailStack = libraryDetailStack,
                onPushLibraryRoute = { route ->
                    if (libraryDetailStack.lastOrNull() != route) {
                        libraryDetailStack = libraryDetailStack + route
                    }
                },
                onPopLibraryRoute = {
                    if (libraryDetailStack.isNotEmpty()) libraryDetailStack = libraryDetailStack.dropLast(1)
                },
                activeReaderSession = activeReaderSession,
                onOpenReader = { book, chapterIndex ->
                    showPlayerOverlay = false
                    activeReaderSession = DesktopReaderSession(book = book, chapterIndex = chapterIndex)
                },
                onCloseReader = { activeReaderSession = null },
                readerCommandEvent = readerCommandEvent,
                onRequestImportLocalBook = { pickLocalBookFile(window) },
                onRequestImportBookSourceFile = { pickBookSourceFile(window) },
                onRequestImportPluginFile = { pickPluginFile(window) },
                onOpenExternalUrl = ::openExternalUrl,
                onOpenRssWeb = rssWebBridge::open,
                onRevealPath = ::revealPathInFileManager,
                onPickBackupExportPath = {
                    val title = getString(Res.string.backup_save_dialog_title)
                    withContext(Dispatchers.IO) {
                        saveFileWithNativeDialog(window, title, "listen-time-backup.zip")
                    }?.absolutePath
                },
                onPickBackupImportPath = {
                    val title = getString(Res.string.backup_open_dialog_title)
                    withContext(Dispatchers.IO) {
                        pickFileWithNativeDialog(window, title, setOf("zip"))
                    }?.absolutePath
                },
                onBeforeBackupRestore = {
                    if (playback.state.value.isPlaying) playback.togglePlayPause()
                    bookNarration.stop()
                },
                onAfterBackupRestore = windowStore::reloadAppearance,
                onShowSnackbar = { msg ->
                    uiScope.launch { snackbarHostState.showSnackbar(msg) }
                },
                searchTriggerNonce = searchTriggerNonce,
                musicSearchTriggerNonce = musicSearchTriggerNonce,
                librarySearchTriggerNonce = librarySearchTriggerNonce,
                focusTracker = focusTracker,
                backDispatcher = backDispatcher,
                clearFocusNonce = clearFocusNonce,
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
                updateState = SharedUpdateState(
                    autoCheck = updateState.autoCheck,
                    ignored = updateState.ignored,
                    checking = updateState.checking,
                    result = when (updateState.result) {
                        DesktopUpdateResult.Available -> SharedUpdateResult.Available
                        DesktopUpdateResult.Latest -> SharedUpdateResult.Latest
                        DesktopUpdateResult.Failed -> SharedUpdateResult.Failed
                        null -> null
                    },
                    releaseTag = updateState.releaseTag,
                    releaseVersion = updateState.releaseVersion,
                    assetUrl = updateState.assetUrl,
                    assetName = updateState.assetName,
                    downloading = updateState.downloading,
                    downloadProgress = updateState.downloadProgress,
                    downloadFailed = updateState.downloadFailed,
                ),
                onCheckUpdates = { updateService.check(manual = true) },
                onSetAutoCheck = updateService::setAutoCheck,
                onRestoreIgnoredUpdate = updateService::restoreIgnored,
                onDownloadUpdate = updateService::downloadAndOpen,
            )
            }

            droppedBackupDraft?.let { draft ->
                SharedBackupRestorePreviewDialog(
                    draft = draft,
                    busy = restoringDroppedBackup,
                    onDismiss = {
                        draft.cleanup()
                        droppedBackupDraft = null
                    },
                    onConfirmRestore = {
                        if (restoringDroppedBackup) return@SharedBackupRestorePreviewDialog
                        restoringDroppedBackup = true
                        uiScope.launch {
                            val result = runCatching {
                                graph.backup.restore(draft) {
                                    if (playback.state.value.isPlaying) playback.togglePlayPause()
                                    bookNarration.stop()
                                }
                            }
                            restoringDroppedBackup = false
                            droppedBackupDraft = null
                            val msg = result.fold(
                                onSuccess = {
                                    windowStore.reloadAppearance()
                                    getString(Res.string.backup_restore_done)
                                },
                                onFailure = { err -> resolveBackupErrorMessage(err) },
                            )
                            snackbarHostState.showSnackbar(msg)
                        }
                    },
                )
            }
        }

        val lyricsSystemDark = remember { isDesktopSystemDark() }
        val lyricsDarkTheme = when (themeMode) {
            DesktopThemeMode.System -> lyricsSystemDark
            DesktopThemeMode.Light -> false
            DesktopThemeMode.Dark -> true
        }
        ProvideSharedLocale(option = localeOption) {
            XmTheme(
                seedColor = seedColorArgb?.let { Color(it.toInt()) },
                darkTheme = lyricsDarkTheme,
                oledBlack = oledBlack,
            ) {
                val narrationActiveForLyrics = narrationState.active
                DesktopLyricOverlayWindow(
                    state = lyricsState,
                    nowPlaying = nowPlaying,
                    progressFlow = playback.progress,
                    narrationState = narrationState,
                    isPlaying = nowPlaying.isPlaying || (narrationState.active && narrationState.speaking && !narrationState.paused),
                    canPrevious = narrationActiveForLyrics || nowPlaying.canPrevious,
                    canNext = narrationActiveForLyrics || nowPlaying.canNext,
                    onPlayPause = {
                        if (narrationActiveForLyrics) {
                            bookNarration.togglePlayPause()
                        } else {
                            playback.togglePlayPause()
                        }
                    },
                    onPrevious = {
                        if (narrationActiveForLyrics) {
                            bookNarration.previousParagraph()
                        } else {
                            playback.previous()
                        }
                    },
                    onNext = {
                        if (narrationActiveForLyrics) {
                            bookNarration.nextParagraph()
                        } else {
                            playback.next()
                        }
                    },
                    onFontSizeChange = { nextSize -> windowStore.updateLyrics { it.copy(fontSizeSp = nextSize) } },
                    onToggleTranslation = {
                        windowStore.updateLyrics { it.copy(showTranslation = !it.showTranslation) }
                    },
                    onToggleLock = { windowStore.updateLyrics { it.copy(locked = !it.locked) } },
                    onClose = { windowStore.updateLyrics { it.copy(visible = false) } },
                    onPositionChanged = { x, y -> windowStore.updateLyrics { it.copy(x = x, y = y) } },
                    renderingPaused = !mainWindowVisible || mainWindowMinimized,
                )
            }
        }
    }
}

private fun isForwardableLocalFilePath(raw: String): Boolean {
    val file = runCatching { File(raw) }.getOrNull() ?: return false
    if (!file.isFile) return false
    return file.extension.lowercase() in setOf("js", "json", "txt", "epub", "zip")
}

private fun pickFileWithNativeDialog(owner: Frame, title: String, extensions: Set<String>): File? =
    pickFilesWithNativeDialog(owner, title, extensions, multiple = false).firstOrNull()

private fun pickFilesWithNativeDialog(
    owner: Frame,
    title: String,
    extensions: Set<String>,
    multiple: Boolean = true,
): List<File> {
    val dialog = FileDialog(owner, title, FileDialog.LOAD)
    dialog.isMultipleMode = multiple
    dialog.filenameFilter = FilenameFilter { _, name ->
        val ext = name.substringAfterLast('.', "").lowercase()
        ext in extensions
    }
    dialog.isVisible = true
    val files = dialog.files?.filter { it.isFile }.orEmpty()
    if (files.isNotEmpty()) return files
    val dir = dialog.directory ?: return emptyList()
    val file = dialog.file ?: return emptyList()
    return listOfNotNull(File(dir, file).takeIf { it.isFile })
}

private fun extractPluginUrlsFromManifest(rawJson: String): List<String> = runCatching {
    val regex = Regex(""""url"\s*:\s*"(https?://[^"]+)"""")
    regex.findAll(rawJson).map { it.groupValues[1] }.distinct().toList()
}.getOrDefault(emptyList())

private fun saveFileWithNativeDialog(owner: Frame, title: String, defaultFileName: String): File? {
    val dialog = FileDialog(owner, title, FileDialog.SAVE)
    dialog.file = defaultFileName
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val rawName = dialog.file ?: return null
    val finalName = if (rawName.endsWith(".zip", ignoreCase = true)) rawName else "$rawName.zip"
    return File(dir, finalName)
}

private fun revealPathInFileManager(path: String) {
    runCatching {
        val target = File(path)
        if (!target.exists()) return
        when (DesktopOs.current) {
            DesktopOs.Mac -> {
                if (target.isDirectory) {
                    ProcessBuilder("open", target.absolutePath).start()
                } else {
                    ProcessBuilder("open", "-R", target.absolutePath).start()
                }
            }
            DesktopOs.Windows -> {
                if (target.isDirectory) {
                    Desktop.getDesktop().open(target)
                } else {
                    ProcessBuilder("explorer.exe", "/select,${target.absolutePath}").start()
                }
            }
            DesktopOs.Linux -> {
                val dir = if (target.isDirectory) target else target.parentFile ?: target
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(dir)
                } else {
                    ProcessBuilder("xdg-open", dir.absolutePath).start()
                }
            }
        }
    }
}
