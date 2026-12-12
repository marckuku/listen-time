package io.github.marckuku.listentime.ui

import io.github.marckuku.listentime.core.media.MusicPlaySource
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.media.SongResume
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.*
import androidx.navigation3.ui.NavDisplay
import io.github.marckuku.listentime.XmApplication
import io.github.marckuku.listentime.account.AccountViewModel
import io.github.marckuku.listentime.browse.AlbumViewModel
import io.github.marckuku.listentime.browse.AllAlbumsViewModel
import io.github.marckuku.listentime.browse.AnchorViewModel
import io.github.marckuku.listentime.browse.CategoriesViewModel
import io.github.marckuku.listentime.browse.CategoryAlbumsViewModel
import io.github.marckuku.listentime.browse.DiscoverViewModel
import io.github.marckuku.listentime.browse.RankingsViewModel
import io.github.marckuku.listentime.browse.RouteStores
import io.github.marckuku.listentime.browse.SearchViewModel
import io.github.marckuku.listentime.core.account.AccountsState
import io.github.marckuku.listentime.core.designsystem.*
import io.github.marckuku.listentime.core.media.EpisodeMediaCache
import io.github.marckuku.listentime.core.media.PlaybackArbiter
import io.github.marckuku.listentime.core.media.PlaybackController
import io.github.marckuku.listentime.core.model.CategoryChannel
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.Playable
import io.github.marckuku.listentime.core.model.CategoryGroup
import io.github.marckuku.listentime.core.model.HotWord
import io.github.marckuku.listentime.core.protocol.XmlyTranscript
import io.github.marckuku.listentime.core.speech.TranscriptManager
import io.github.marckuku.listentime.library.CommentActions
import io.github.marckuku.listentime.library.LibraryActions
import io.github.marckuku.listentime.download.DownloadActions
import io.github.marckuku.listentime.download.DownloadsViewModel
import io.github.marckuku.listentime.library.LibraryViewModel
import io.github.marckuku.listentime.music.MusicBrowseViewModel
import io.github.marckuku.listentime.music.MusicDetailKind
import io.github.marckuku.listentime.music.MusicSearchViewModel
import io.github.marckuku.listentime.core.model.MusicAlbum
import io.github.marckuku.listentime.core.model.MusicArtist
import io.github.marckuku.listentime.core.model.MusicSheet
import io.github.marckuku.listentime.music.MusicDetailViewModel
import io.github.marckuku.listentime.music.musicDetailItem
import io.github.marckuku.listentime.music.routeRaw
import io.github.marckuku.listentime.core.model.PluginMedia
import io.github.marckuku.listentime.music.PluginsViewModel
import io.github.marckuku.listentime.ui.components.ImportSheetSheet
import io.github.marckuku.listentime.settings.AppLanguage
import io.github.marckuku.listentime.settings.ContentPreference
import io.github.marckuku.listentime.settings.setAppLanguage
import io.github.marckuku.listentime.update.UpdateService
import io.github.marckuku.listentime.ui.screens.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun XmApp() {
    val application = LocalContext.current.applicationContext as XmApplication
    val accounts: AccountViewModel = viewModel(
        factory = AccountViewModel.factory(application.accounts, application.login, application.playback, application.profile),
    )
    val discover: DiscoverViewModel = viewModel(factory = DiscoverViewModel.factory(application.home, application.browse, application.accounts))
    val search: SearchViewModel = viewModel(factory = SearchViewModel.factory(application.search, application.discovery, application.searchHistory))
    val allAlbums: AllAlbumsViewModel = viewModel(factory = AllAlbumsViewModel.factory(application.browse))
    val categories: CategoriesViewModel = viewModel(factory = CategoriesViewModel.factory(application.discovery))
    val categoryAlbums: CategoryAlbumsViewModel = viewModel(factory = CategoryAlbumsViewModel.factory(application.discovery))
    val rankings: RankingsViewModel = viewModel(factory = RankingsViewModel.factory(application.discovery))
    val library: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(application))
    val downloads: DownloadsViewModel = viewModel(factory = DownloadsViewModel.factory(application))
    val plugins: PluginsViewModel = viewModel(factory = PluginsViewModel.factory(application))
    val musicBrowse: MusicBrowseViewModel = viewModel(factory = MusicBrowseViewModel.factory(application))
    val musicSearch: MusicSearchViewModel = viewModel(factory = MusicSearchViewModel.factory(application))
    val preference by application.contentPreference.state.collectAsStateWithLifecycle()
    // A launch returns to the tab it was last on; the first launch opens on the kind that comes first.
    val start = remember {
        application.contentPreference.lastTab()?.let { name -> Destination.entries.firstOrNull { it.name == name } }
            ?: tabs(preference).first()
    }
    var selected by rememberSaveable { mutableStateOf(start) }
    LaunchedEffect(selected) { application.contentPreference.setLastTab(selected.name) }
    // Album and anchor pages live as long as their route is on the stack.
    val routeStores: RouteStores = viewModel()
    val albumPage: @Composable (AppRoute.AlbumPage) -> AlbumViewModel = { route ->
        viewModel(viewModelStoreOwner = routeStores.owner(route.contentKey), factory = AlbumViewModel.factory(route.albumId, application.album, application.accounts, application.libraryActions, application.downloadActions))
    }
    val anchorPage: @Composable (AppRoute.AnchorPage) -> AnchorViewModel = { route ->
        viewModel(viewModelStoreOwner = routeStores.owner(route.contentKey), factory = AnchorViewModel.factory(route, application.anchor, application.accounts, application.libraryActions))
    }
    val musicPage: @Composable (AppRoute.MusicDetail) -> MusicDetailViewModel? = { route ->
        val kind = MusicDetailKind.entries.firstOrNull { it.name == route.kind }
        val item = kind?.let { musicDetailItem(it, route.platform, route.raw) }
        if (kind == null || item == null) null
        else viewModel(viewModelStoreOwner = routeStores.owner(route.contentKey), factory = MusicDetailViewModel.factory(application.musicCatalog, kind, item))
    }
    // A song's artist or album, found in the song's plugin before the page loads.
    val musicLookupPage: @Composable (AppRoute.MusicLookup) -> MusicDetailViewModel? = { route ->
        val kind = MusicDetailKind.entries.firstOrNull { it.name == route.kind }
        val found = kind?.let { io.github.marckuku.listentime.music.musicLookupRoute(it, route.platform, route.song, route.name) }
        if (kind == null || found == null) null
        else viewModel(
            viewModelStoreOwner = routeStores.owner(route.contentKey),
            factory = MusicDetailViewModel.factory(application.musicCatalog, kind, found.first, found.second),
        )
    }
    // 下载 in every song menu and on the player reads the same tasks and the same download quality setting.
    val songDownloads = remember(application) {
        io.github.marckuku.listentime.ui.components.SongDownloads(
            application.downloadActions.tasks, application.musicQuality.download,
            application.downloadActions::downloadSong, application.downloadActions::pause, application.downloadActions::resume,
        )
    }
    val appSnackbar = remember { SnackbarHostState() }
    val appScope = rememberCoroutineScope()
    CompositionLocalProvider(
        io.github.marckuku.listentime.ui.components.LocalAppSnackbar provides appSnackbar,
        io.github.marckuku.listentime.ui.components.LocalAppSnackbarScope provides appScope,
        io.github.marckuku.listentime.ui.components.LocalMusicLibrary provides application.musicLibrary,
        io.github.marckuku.listentime.ui.components.LocalSongDownloads provides songDownloads,
    ) { XmAppContent(
        selected, { selected = it }, accounts, discover, search, allAlbums, categories, categoryAlbums, rankings, albumPage,
        anchorPage = anchorPage, onRoutePopped = routeStores::remove, playback = application.playback, library = library, downloads = downloads, downloadActions = application.downloadActions,
        transcript = application.transcript, speech = application.speech, episodeCache = application.episodeCache,
        libraryActions = application.libraryActions, comments = application.commentActions,
        plugins = plugins, musicBrowse = musicBrowse, musicPage = musicPage, musicLookupPage = musicLookupPage, musicSearch = musicSearch,
        musicPlayer = remember(application) {
            MusicPlayerDeps(application.music, application.musicLyrics, application.musicCatalog, application.musicLibrary)
        },
        arbiter = remember(application) { application.arbiter },
        updates = application.updates,
        contentPreference = preference,
        onContentPreference = application.contentPreference::set,
    ) }
}

@Composable
internal fun XmAppContent(
    selected: Destination,
    onSelect: (Destination) -> Unit,
    accounts: AccountViewModel? = null,
    discover: DiscoverViewModel? = null,
    search: SearchViewModel? = null,
    allAlbums: AllAlbumsViewModel? = null,
    categories: CategoriesViewModel? = null,
    categoryAlbums: CategoryAlbumsViewModel? = null,
    rankings: RankingsViewModel? = null,
    albumPage: @Composable (AppRoute.AlbumPage) -> AlbumViewModel? = { null },
    anchorPage: @Composable (AppRoute.AnchorPage) -> AnchorViewModel? = { null },
    onRoutePopped: (Any) -> Unit = {},
    playback: PlaybackController? = null,
    library: LibraryViewModel? = null,
    transcript: XmlyTranscript? = null,
    speech: TranscriptManager? = null,
    episodeCache: EpisodeMediaCache? = null,
    libraryActions: LibraryActions? = null,
    comments: CommentActions? = null,
    downloads: DownloadsViewModel? = null,
    downloadActions: DownloadActions? = null,
    plugins: PluginsViewModel? = null,
    musicBrowse: MusicBrowseViewModel? = null,
    musicPage: @Composable (AppRoute.MusicDetail) -> MusicDetailViewModel? = { null },
    musicLookupPage: @Composable (AppRoute.MusicLookup) -> MusicDetailViewModel? = { null },
    musicSearch: MusicSearchViewModel? = null,
    musicPlayer: MusicPlayerDeps? = null,
    updates: UpdateService? = null,
    contentPreference: ContentPreference = ContentPreference.Listen,
    onContentPreference: (ContentPreference) -> Unit = {},
    arbiter: PlaybackArbiter? = null,
) {
    val stack = rememberNavBackStack(AppRoute.Home)
    val navigator = remember(stack, accounts) {
        AccountNavigator(stack) { removed ->
            when (removed) {
                is AppRoute.ImportLogin -> accounts?.closeImport()
                AppRoute.PhoneLogin -> accounts?.closePhone()
                AppRoute.Search, is AppRoute.AllAlbums, is AppRoute.CategoryAlbums, is AppRoute.HotRanking,
                is AppRoute.AlbumPage, is AppRoute.AnchorPage, AppRoute.Player, AppRoute.Plugins, is AppRoute.MusicDetail, is AppRoute.MusicLookup, AppRoute.MusicSearch,
                AppRoute.Recent, is AppRoute.LibraryPage, is AppRoute.LocalSheet, AppRoute.LibrarySearch,
                AppRoute.Downloads, AppRoute.Appearance, AppRoute.ListenSettings, AppRoute.SpeechGlossaries, AppRoute.MusicSettings, AppRoute.About,
                is AppRoute.Licenses -> Unit
                else -> accounts?.clearError()
            }
        }
    }
    // Keep the underlying page and mini player in place while the player slides over them.
    val pages = stack.filterNot { it == AppRoute.Player }
    val isHome = pages.lastOrNull() == AppRoute.Home
    val isPlayer = stack.lastOrNull() == AppRoute.Player
    val stateHolder = rememberSaveableStateHolder()
    val security = rememberSensitiveWindow()
    val suite = rememberNavigationSuiteScaffoldState()
    val navigationType = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfoV2())
    val accountState = accounts?.accounts?.collectAsStateWithLifecycle()?.value ?: AccountsState.Ready(emptyList())
    val hotWords = search?.state?.collectAsStateWithLifecycle()?.value?.hotWords.orEmpty()
    // What the mini player shows, which is also what the player opens on and what the system session is keyed on. Lists
    // and pages read the same thing, so a song that is only waiting its turn is not marked as the one playing.
    val holding = arbiter?.nowPlaying?.collectAsStateWithLifecycle()?.value
    // Both players publish their position four times a second; the song does not change that often, so what is read
    // here changes only when it does. The arbiter owns this while it is around, and then nothing is subscribed at all.
    val songFlow = remember(musicPlayer) { musicPlayer?.playback?.state?.map { it.song }?.distinctUntilChanged() }
    val loadedSong = if (arbiter == null) songFlow?.collectAsStateWithLifecycle(null)?.value else null
    val playingSong = if (arbiter != null) (holding?.item as? Playable.Song)?.music else loadedSong
    val shownTrack = (holding?.item as? Playable.Episode)?.track?.id
    val trackFlow = remember(playback) { playback?.state?.map { it.selection?.track?.id }?.distinctUntilChanged() }
    val playingTrack = if (arbiter != null) shownTrack else trackFlow?.collectAsStateWithLifecycle(null)?.value
    val nowPlaying = if (playingSong != null) NowPlaying(songKey = playingSong.key) else NowPlaying(trackId = playingTrack)
    val installedPlugins = plugins?.plugins?.collectAsStateWithLifecycle()?.value.orEmpty()

    val tabOrder = tabs(contentPreference)
    // Back on the first tab of the preference goes there, not to 听书.
    val firstTab = tabOrder.first()
    BackHandler(enabled = !isPlayer && isHome && selected != firstTab) { onSelect(firstTab) }
    LaunchedEffect(isHome) { if (isHome) suite.show() else suite.hide() }
    LaunchedEffect(accounts?.importCompleted) {
        if (accounts?.importCompleted == true) {
            navigator.authenticated()
            accounts.consumeImport()
        }
    }
    fun openPhone() {
        accounts?.clearError()
        navigator.push(AppRoute.PhoneLogin)
    }
    fun openSearch() {
        search?.clear()
        navigator.push(AppRoute.Search)
    }
    fun openAllAlbums(categoryId: Int) {
        allAlbums?.start(categoryId)
        navigator.push(AppRoute.AllAlbums(categoryId))
    }
    fun openCategory(group: CategoryGroup, channel: CategoryChannel?) {
        categoryAlbums?.start(group.id, channel?.relationMetadataValueId)
        navigator.push(AppRoute.CategoryAlbums(group.id, group.title, channel?.relationMetadataValueId, channel?.title))
    }
    fun openAlbum(albumId: String) {
        navigator.push(AppRoute.AlbumPage(albumId))
    }
    fun openAnchor(uid: String) {
        navigator.push(AppRoute.AnchorPage(uid))
    }
    fun openMusic(kind: MusicDetailKind, item: PluginMedia) {
        navigator.push(AppRoute.MusicDetail(kind.name, item.platform, item.id, item.routeRaw()))
    }
    /** A song's artist or album: the page opens at once on [name] and finds the plugin's own object. */
    fun openLookup(kind: MusicDetailKind, song: io.github.marckuku.listentime.core.model.MusicItem, name: String) {
        navigator.push(AppRoute.MusicLookup(kind.name, song.platform, song.routeRaw(), name))
    }
    /** Nothing matched: the page gives way to a search for [route]'s name on its plugin, and back skips it. */
    fun lookupToSearch(route: AppRoute.MusicLookup) {
        val kind = MusicDetailKind.entries.firstOrNull { it.name == route.kind }
        val type = if (kind == MusicDetailKind.Album) io.github.marckuku.listentime.core.plugin.SearchType.Album
        else io.github.marckuku.listentime.core.plugin.SearchType.Artist
        musicSearch?.searchFor(route.name, route.platform, type)
        val index = stack.indexOf(route)
        if (index < 0) return
        if (AppRoute.MusicSearch in stack || index != stack.lastIndex) {
            stack.removeAt(index)
            navigator.push(AppRoute.MusicSearch)
        } else {
            stack[index] = AppRoute.MusicSearch
        }
    }
    fun openMusic(item: PluginMedia) = when (item) {
        is MusicSheet -> openMusic(MusicDetailKind.Sheet, item)
        is MusicAlbum -> openMusic(MusicDetailKind.Album, item)
        is MusicArtist -> openMusic(MusicDetailKind.Artist, item)
        else -> Unit
    }
    fun openAlbumAnchor(albumId: String, uid: String?) {
        if (uid != null) openAnchor(uid)
        else navigator.push(AppRoute.AnchorPage(albumId, resolveFromAlbum = true))
    }
    fun openPlayer() {
        if (stack.lastOrNull() == AppRoute.Player) return
        // An older saved stack may have left the player under an account page.
        stack.remove(AppRoute.Player)
        navigator.push(AppRoute.Player)
    }
    val links = DiscoverLinks(::openSearch, ::openAllAlbums, { navigator.push(AppRoute.HotRanking(it)) }, ::openCategory, ::openAlbum, ::openAnchor)
    fun playSaved(albumId: String, trackId: String, positionMs: Long) {
        playback?.playSaved(albumId, trackId, positionMs)
    }
    // 继续听 and 最近播放 bring a song back with the list it was played from, where it stopped.
    fun playSong(resume: SongResume) {
        musicPlayer?.playback?.playList(resume.songs, resume.index, source = resume.source, positionMs = resume.positionMs)
    }
    // 从链接导入 opens over the 听过 page; the sheet it creates opens on top of it.
    var importing by remember { mutableStateOf(false) }
    val libraryLinks = LibraryLinks(
        onOpenAlbum = ::openAlbum,
        onPlay = ::playSaved,
        onPlaySong = ::playSong,
        onOpenRecent = { navigator.push(AppRoute.Recent) },
        onOpenSection = { navigator.push(AppRoute.LibraryPage(it.name)) },
        onOpenStarred = { openMusic(MusicDetailKind.Sheet, it) },
        // Hooks for the next steps: library search and 导入.
        onOpenSheet = { navigator.push(AppRoute.LocalSheet(it)) },
        onSearch = { navigator.push(AppRoute.LibrarySearch) },
        onImportSheet = { importing = true },
        onPlayLikes = { songs -> musicPlayer?.playback?.playList(songs, 0, source = MusicPlaySource.Likes) },
        onLogin = ::openPhone,
    )
    val libraryTab: @Composable () -> Unit = {
        if (library != null) {
            LibraryScreen(
                library, musicPlayer?.library, accountState.hasAccounts, nowPlaying, libraryLinks,
                musicFirst = contentPreference == ContentPreference.Music,
            )
        }
    }
    fun openImport(identity: String? = null) {
        if (stack.lastOrNull() !is AppRoute.ImportLogin) accounts?.beginImport()
        navigator.push(AppRoute.ImportLogin(identity))
    }

    val colors = ShortNavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColorTopIconPosition = MaterialTheme.colorScheme.primary,
        selectedTextColorStartIconPosition = MaterialTheme.colorScheme.primary,
        selectedIndicatorColor = Color.Transparent,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val routeDecorator = remember(onRoutePopped) { NavEntryDecorator<NavKey>(onPop = onRoutePopped) { it.Content() } }
    NavigationSuiteScaffold(
        state = suite,
        navigationSuiteType = navigationType,
        navigationSuiteColors = NavigationSuiteDefaults.colors(shortNavigationBarContainerColor = MaterialTheme.colorScheme.surface),
        navigationItems = {
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                tabOrder.forEach { destination ->
                    val active = destination == selected
                    NavigationSuiteItem(
                        selected = active, onClick = { onSelect(destination) },
                        icon = { Icon(if (active) destination.selectedIcon else destination.icon, contentDescription = null) },
                        label = { Text(stringResource(destination.label)) },
                        colors = colors, navigationSuiteType = navigationType,
                    )
                }
            }
        },
    ) {
        // One player on every page, outside every entry transition. IME insets move it above the keyboard.
        Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.weight(1f)) {
            NavDisplay(
                backStack = pages,
                onBack = { if (!isPlayer) navigator.pop() },
                modifier = Modifier.fillMaxSize().clipToBounds(),
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), routeDecorator),
                transitionSpec = { openTransform(direction, spatial, effects) },
                // Back, by gesture from either edge or by button, is the opening slide in reverse (see BackMotion.kt).
                popTransitionSpec = { backTransform(direction, spatial, effects) },
                predictivePopTransitionSpec = { backTransform(direction, spatial, effects) },
                entryProvider = entryProvider {
                    entry<AppRoute.Home> {
                        Surface(Modifier.fillMaxSize()) {
                            Crossfade(selected, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "tab") { tab ->
                                TabContent(tab, stateHolder, accounts, discover, categories, rankings, hotWords, links,
                                    { navigator.push(AppRoute.Accounts) }, ::openPhone, library, downloads, ::openAlbum, ::openAnchor, { albumId, trackId, positionMs -> playback?.playSaved(albumId, trackId, positionMs) },
                                    { albumId, trackId -> playback?.playEpisode(albumId, trackId) },
                                    { songs -> musicPlayer?.playback?.playList(songs, 0, source = MusicPlaySource(MusicPlaySource.Type.Download)) }, plugins, { navigator.push(AppRoute.Plugins) }, musicBrowse,
                                    { sheet, ranking -> openMusic(if (ranking) MusicDetailKind.TopList else MusicDetailKind.Sheet, sheet) },
                                    { navigator.push(AppRoute.MusicSearch) }, libraryTab = libraryTab, onDownloads = { navigator.push(AppRoute.Downloads) },
                                    onAppearance = { navigator.push(AppRoute.Appearance) },
                                    onListenSettings = { navigator.push(AppRoute.ListenSettings) },
                                    onMusicSettings = { navigator.push(AppRoute.MusicSettings) },
                                    onBackup = { navigator.push(AppRoute.Backup) },
                                    onAbout = { navigator.push(AppRoute.About) },
                                    contentPreference = contentPreference, onContentPreference = onContentPreference)
                            }
                        }
                    }
                    entry<AppRoute.Search> {
                        Surface(Modifier.fillMaxSize()) { if (search != null) SearchScreen(search, ::openAlbum, ::openAnchor) { navigator.pop() } }
                    }
                    entry<AppRoute.AllAlbums> { route ->
                        Surface(Modifier.fillMaxSize()) { if (allAlbums != null) AllAlbumsScreen(allAlbums, route.categoryId, ::openAlbum) { navigator.pop() } }
                    }
                    entry<AppRoute.CategoryAlbums> { route ->
                        Surface(Modifier.fillMaxSize()) {
                            if (categoryAlbums != null) {
                                CategoryAlbumsScreen(categoryAlbums, route.groupId, route.groupTitle, route.channelId, route.channelTitle, ::openAlbum) { navigator.pop() }
                            }
                        }
                    }
                    entry<AppRoute.HotRanking> { route ->
                        Surface(Modifier.fillMaxSize()) { if (discover != null) HotRankingScreen(discover, route.pageId, ::openAlbum) { navigator.pop() } }
                    }
                    entry<AppRoute.AlbumPage>(clazzContentKey = { it.contentKey }) { route ->
                        Surface(Modifier.fillMaxSize()) {
                            albumPage(route)?.let { vm ->
                                AlbumScreen(
                                    vm, { navigator.pop() }, ::openAlbum,
                                    onOpenAnchor = { uid -> openAlbumAnchor(route.albumId, uid) },
                                    onPlayEpisode = { album, track -> playback?.playAlbum(album, track) },
                                )
                            }
                        }
                    }
                    entry<AppRoute.AnchorPage>(clazzContentKey = { it.contentKey }) { route ->
                        Surface(Modifier.fillMaxSize()) {
                            anchorPage(route)?.let { AnchorScreen(it, ::openAlbum) { navigator.pop() } }
                        }
                    }
                    entry<AppRoute.MusicSearch> {
                        Surface(Modifier.fillMaxSize()) {
                            if (musicSearch != null) {
                                MusicSearchScreen(musicSearch, plugins?.plugins?.collectAsStateWithLifecycle()?.value.orEmpty(), { navigator.pop() },
                                    onOpen = ::openMusic, onPlay = { musicPlayer?.playback?.playNow(it, MusicPlaySource(MusicPlaySource.Type.Search)) },
                                    onPlayNext = { musicPlayer?.playback?.addNext(it) }, playingKey = playingSong?.key,
                                    source = plugins?.source?.collectAsStateWithLifecycle()?.value, onSource = { plugins?.selectSource(it) })
                            }
                        }
                    }
                    entry<AppRoute.MusicLookup>(clazzContentKey = { it.contentKey }) { route ->
                        Surface(Modifier.fillMaxSize()) {
                            musicLookupPage(route)?.let { vm ->
                                val notFound by vm.notFound.collectAsStateWithLifecycle()
                                val message = stringResource(
                                    if (route.kind == MusicDetailKind.Album.name) io.github.marckuku.listentime.R.string.music_album_not_found
                                    else io.github.marckuku.listentime.R.string.music_artist_not_found,
                                )
                                val showMessage = io.github.marckuku.listentime.ui.components.rememberShowMessage()
                                LaunchedEffect(notFound) {
                                    if (notFound) {
                                        showMessage(message)
                                        lookupToSearch(route)
                                    }
                                }
                                MusicDetailScreen(
                                    vm, { navigator.pop() },
                                    onOpenAlbum = { openMusic(MusicDetailKind.Album, it) },
                                    onPlay = { songs, index -> musicPlayer?.playback?.playList(songs, index, vm.queuePages(), vm.playSource()) },
                                    onPlayNext = { musicPlayer?.playback?.addNext(it) },
                                    playingKey = playingSong?.key,
                                )
                            }
                        }
                    }
                    entry<AppRoute.MusicDetail>(clazzContentKey = { it.contentKey }) { route ->
                        Surface(Modifier.fillMaxSize()) {
                            musicPage(route)?.let { vm ->
                                MusicDetailScreen(
                                    vm, { navigator.pop() },
                                    onOpenAlbum = { openMusic(MusicDetailKind.Album, it) },
                                    onPlay = { songs, index -> musicPlayer?.playback?.playList(songs, index, vm.queuePages(), vm.playSource()) },
                                    onPlayNext = { musicPlayer?.playback?.addNext(it) },
                                    playingKey = playingSong?.key,
                                )
                            }
                        }
                    }
                    entry<AppRoute.LocalSheet> { route ->
                        Surface(Modifier.fillMaxSize()) {
                            val music = musicPlayer
                            if (music != null) {
                                LocalSheetScreen(
                                    music.library, route.id, { navigator.pop() },
                                    onPlay = { songs, index, source -> music.playback.playList(songs, index, source = source) },
                                    onPlayNext = { music.playback.addNext(it) },
                                    playingKey = playingSong?.key,
                                )
                            }
                        }
                    }
                    entry<AppRoute.LibrarySearch> {
                        Surface(Modifier.fillMaxSize()) {
                            val music = musicPlayer
                            if (library != null && music != null) {
                                LibrarySearchScreen(
                                    library, music.library, nowPlaying, { navigator.pop() }, ::openAlbum,
                                    onOpenSheet = { navigator.push(AppRoute.LocalSheet(it)) },
                                    onOpenStarred = { openMusic(MusicDetailKind.Sheet, it) },
                                    onPlayEpisode = ::playSaved,
                                    onPlaySong = ::playSong,
                                    onPlay = { music.playback.playNow(it, MusicPlaySource(MusicPlaySource.Type.Single)) },
                                    onPlayNext = { music.playback.addNext(it) },
                                )
                            }
                        }
                    }
                    entry<AppRoute.Recent> {
                        Surface(Modifier.fillMaxSize()) {
                            if (library != null) RecentScreen(library, nowPlaying, { navigator.pop() }, ::playSaved, ::playSong)
                        }
                    }
                    entry<AppRoute.LibraryPage> { route ->
                        Surface(Modifier.fillMaxSize()) {
                            val section = LibrarySection.entries.firstOrNull { it.name == route.section }
                            if (library != null && section != null) {
                                LibrarySectionScreen(library, section, { navigator.pop() }, ::openAlbum, ::openAnchor, ::playSaved)
                            }
                        }
                    }
                    entry<AppRoute.Plugins> {
                        Surface(Modifier.fillMaxSize()) { if (plugins != null) PluginsScreen(plugins) { navigator.pop() } }
                    }
                    entry<AppRoute.Downloads> {
                        Surface(Modifier.fillMaxSize()) {
                            if (downloads != null) DownloadsScreen(
                                downloads, ::openAlbum,
                                onPlay = { albumId, trackId -> playback?.playEpisode(albumId, trackId) },
                                onPlaySongs = { songs -> musicPlayer?.playback?.playList(songs, 0, source = MusicPlaySource(MusicPlaySource.Type.Download)) },
                                onBack = { navigator.pop() },
                            )
                        }
                    }
                    entry<AppRoute.Appearance> {
                        val app = LocalContext.current.applicationContext as XmApplication
                        Surface(Modifier.fillMaxSize()) { AppearanceScreen(app.appearance) { navigator.pop() } }
                    }
                    entry<AppRoute.ListenSettings> {
                        val app = LocalContext.current.applicationContext as XmApplication
                        Surface(Modifier.fillMaxSize()) {
                            ListenSettingsPage(
                                uploader = playback?.historyUpload,
                                episodeCache = app.episodeCache,
                                speech = app.speech,
                                onOpenGlossaries = { navigator.push(AppRoute.SpeechGlossaries) },
                            ) { navigator.pop() }
                        }
                    }
                    entry<AppRoute.SpeechGlossaries> {
                        val app = LocalContext.current.applicationContext as XmApplication
                        Surface(Modifier.fillMaxSize()) {
                            SpeechGlossariesPage(app.speech) { navigator.pop() }
                        }
                    }
                    entry<AppRoute.MusicSettings> {
                        val app = LocalContext.current.applicationContext as XmApplication
                        Surface(Modifier.fillMaxSize()) {
                            MusicSettingsPage(installedPlugins.count { it.enabled }, app.musicQuality, app.musicMediaCache,
                                { navigator.push(AppRoute.Plugins) }) { navigator.pop() }
                        }
                    }
                    entry<AppRoute.Backup> {
                        val app = LocalContext.current.applicationContext as XmApplication
                        Surface(Modifier.fillMaxSize()) {
                            BackupPage(app.backup) { navigator.pop() }
                        }
                    }
                    entry<AppRoute.About> {
                        val app = LocalContext.current.applicationContext as XmApplication
                        Surface(Modifier.fillMaxSize()) {
                            AboutPage(app.updates, { navigator.push(AppRoute.Licenses()) }) { navigator.pop() }
                        }
                    }
                    entry<AppRoute.Licenses> { route ->
                        Surface(Modifier.fillMaxSize()) {
                            val license = route.license?.let { name -> License.entries.firstOrNull { it.name == name } }
                            if (license == null) {
                                LicensesPage({ navigator.push(AppRoute.Licenses(it.name)) }) { navigator.pop() }
                            } else {
                                LicenseTextPage(license) { navigator.pop() }
                            }
                        }
                    }
                    entry<AppRoute.Accounts> {
                        Surface(Modifier.fillMaxSize()) {
                            AccountsContent(accountState, accounts?.busy == true, accounts?.errorCode,
                                { navigator.pop() }, ::openPhone, { accounts?.setPrimary(it) }, { accounts?.remove(it) },
                                { accounts?.refreshQuota(it) }, { accounts?.retryLoad() }, { openImport(it) },
                                { accounts?.claim(it) }, { accounts?.resumeRewards(it) }, { accounts?.setAutoClaim(it) },
                                avatars = accounts?.avatars.orEmpty())
                        }
                    }
                    entry<AppRoute.PhoneLogin> {
                        SensitiveEntry(security) {
                            Surface(Modifier.fillMaxSize()) {
                                PhoneLoginScreen(accounts, { navigator.pop() }, { openImport() })
                            }
                        }
                    }
                    entry<AppRoute.ImportLogin> { route ->
                        SensitiveEntry(security) {
                            Surface(Modifier.fillMaxSize()) {
                                var primary by rememberSaveable { mutableStateOf(true) }
                                ImportAccountContent(accounts?.draft.orEmpty(), primary, accounts?.busy == true,
                                    accounts?.errorCode, { accounts?.updateDraft(it) }, { primary = it },
                                    { accounts?.importCredentials(primary, route.recoveryIdentity) }, { navigator.pop() },
                                    recovery = route.recoveryIdentity != null, showPrimaryOption = accountState.hasAccounts,
                                    onPhoneLogin = ::openPhone)
                            }
                        }
                    }
                },
            )
            // Messages show just above the mini player and the bottom bar, never over them.
            io.github.marckuku.listentime.ui.components.LocalAppSnackbar.current?.let { host ->
                SnackbarHost(host, Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
            }
            }
            // The kind the queue was asked for, so a queue asked for as a song never opens for an episode.
            var miniQueue by androidx.compose.runtime.saveable.rememberSaveable {
                androidx.compose.runtime.mutableStateOf<ContentKind?>(null)
            }
            MiniPlayer(arbiter, onOpen = ::openPlayer, onQueue = { miniQueue = holding?.kind })
            if (importing && musicPlayer != null) {
                ImportSheetSheet(
                    plugins = installedPlugins, library = musicPlayer.library,
                    onImportSheet = musicPlayer.catalog::importSheet, onImportItem = musicPlayer.catalog::importItem,
                    onDismiss = { importing = false },
                    onCreated = { importing = false; navigator.push(AppRoute.LocalSheet(it)) },
                    onPlay = { musicPlayer.playback.playNow(it, MusicPlaySource(MusicPlaySource.Type.Single)) },
                    onPlugins = { importing = false; navigator.push(AppRoute.Plugins) },
                )
            }
            // The queue opens for what the mini player shows; asked for while nothing plays, it is dropped rather than
            // left pending and opening on its own later, and so is one asked for what has since stopped being shown.
            val nowKind = holding?.kind
            LaunchedEffect(nowKind) { if (nowKind == null || nowKind != miniQueue) miniQueue = null }
            if (miniQueue == ContentKind.Song && musicPlayer != null) {
                io.github.marckuku.listentime.ui.screens.MusicQueueSheet(
                    musicPlayer.playback, onClear = { miniQueue = null; musicPlayer.playback.clear() },
                    onDismiss = { miniQueue = null },
                )
            } else if (miniQueue == ContentKind.Episode && playback != null) {
                val episodeQueue by playback.queue.collectAsStateWithLifecycle()
                PlayerQueueSheet(
                    episodeQueue, onSelect = playback::playQueued, onCheckNew = playback::checkNewEpisodes,
                    onLoadMore = playback::loadMoreQueue, onDismiss = { miniQueue = null },
                )
            }
        }
    }
    // What the player opens on is what the mini player shows, so the two can never disagree.
    val songActive = playingSong != null
    // The players cover everything, so their messages show in the player itself.
    val playerSnackbar = remember { SnackbarHostState() }
    if (isPlayer && musicPlayer != null && songActive) {
        CompositionLocalProvider(io.github.marckuku.listentime.ui.components.LocalAppSnackbar provides playerSnackbar) { MusicPlayerSheet(
            musicPlayer,
            onDismiss = { stack.remove(AppRoute.Player) },
            onOpenMusic = ::openMusic,
            onLookup = ::openLookup,
        ) }
    } else if (isPlayer && playback != null) {
        CompositionLocalProvider(io.github.marckuku.listentime.ui.components.LocalAppSnackbar provides playerSnackbar) { PlayerSheet(
            playback,
            onDismiss = { stack.remove(AppRoute.Player) },
            onOpenAlbum = ::openAlbum,
            onOpenAnchor = ::openAlbumAnchor,
            onAccounts = { navigator.push(AppRoute.Accounts) },
            transcript = transcript,
            speech = speech,
            episodeCache = episodeCache,
            libraryActions = libraryActions,
            comments = comments,
            downloads = downloadActions,
        ) }
    }
    // 应用更新 shows wherever the listener is: the automatic check may have found a release while 关于 was closed.
    if (updates != null) io.github.marckuku.listentime.ui.components.UpdateDialogs(updates)
}

@Composable
private fun TabContent(destination: Destination, holder: SaveableStateHolder, accounts: AccountViewModel?, discover: DiscoverViewModel?,
    categories: CategoriesViewModel?, rankings: RankingsViewModel?, hotWords: List<HotWord>, links: DiscoverLinks,
    onAccounts: () -> Unit, onLogin: () -> Unit,
    library: LibraryViewModel?, downloads: DownloadsViewModel?, onAlbum: (String) -> Unit, onAnchor: (String) -> Unit, onPlay: (String, String, Long) -> Unit,
    onPlayEpisode: (String, String) -> Unit, onPlaySongs: (List<MusicItem>) -> Unit = {}, plugins: PluginsViewModel? = null, onPlugins: () -> Unit = {},
    musicBrowse: MusicBrowseViewModel? = null, onOpenSheet: (MusicSheet, Boolean) -> Unit = { _, _ -> }, onMusicSearch: () -> Unit = {},
    onDownloads: () -> Unit = {},
    onAppearance: () -> Unit = {}, onListenSettings: () -> Unit = {}, onMusicSettings: () -> Unit = {},
    onBackup: () -> Unit = {},
    onAbout: () -> Unit = {},
    contentPreference: ContentPreference = ContentPreference.Listen, onContentPreference: (ContentPreference) -> Unit = {},
    libraryTab: (@Composable () -> Unit)? = null) {
    val installed = plugins?.plugins?.collectAsStateWithLifecycle()?.value
    holder.SaveableStateProvider(destination.name) {
        when (destination) {
            Destination.Discover -> if (discover != null && categories != null && rankings != null) DiscoverScreen(discover, categories, rankings, hotWords, links) else EmptyTab(destination.label, destination.icon)
            Destination.Music -> MusicScreen(if (plugins == null) emptyList() else installed, onPlugins,
                source = plugins?.source?.collectAsStateWithLifecycle()?.value, onSource = { plugins?.selectSource(it) }, browse = musicBrowse, onOpenSheet = onOpenSheet, onSearch = onMusicSearch)
            Destination.Library -> if (library != null && libraryTab != null) libraryTab() else EmptyTab(destination.label, destination.icon)
            Destination.Me -> {
                val configuration = LocalConfiguration.current
                val language = remember(configuration) { AppLanguage.current() }
                var showLanguage by rememberSaveable { mutableStateOf(false) }
                MeScreen(
                    accounts, onAccounts, onLogin, language = language,
                    onLanguage = { showLanguage = true }, onDownloads = onDownloads,
                    onAppearance = onAppearance, onListen = onListenSettings, onMusic = onMusicSettings, onBackup = onBackup, onAbout = onAbout,
                    preference = contentPreference, onPreference = onContentPreference,
                )
                if (showLanguage) LanguageDialog(language, { showLanguage = false; setAppLanguage(it) }, { showLanguage = false })
            }
        }
    }
}

@XmDevicePreviews
@Composable
private fun XmAppPreview() = XmPreview { XmAppContent(Destination.Discover, {}) }

@XmPreviews
@Composable
private fun XmAppMePreview() = XmPreview { XmAppContent(Destination.Me, {}) }
