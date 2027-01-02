package io.github.marckuku.listentime.shared

import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.account.AccountStore
import io.github.marckuku.listentime.core.account.BalanceLocks
import io.github.marckuku.listentime.core.account.UsageLedger
import io.github.marckuku.listentime.core.account.UsageService
import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.ai.OpenAiCompatClient
import io.github.marckuku.listentime.core.book.engine.BookRuleEngine
import io.github.marckuku.listentime.core.book.engine.createBookRuleEngine
import io.github.marckuku.listentime.shared.backup.SharedBackupGateway
import io.github.marckuku.listentime.shared.backup.createSharedBackupGateway
import io.github.marckuku.listentime.shared.book.SharedBookGateway
import io.github.marckuku.listentime.shared.book.createSharedBookGateway
import io.github.marckuku.listentime.shared.settings.SharedCacheLimitsStore
import io.github.marckuku.listentime.shared.settings.SharedContentModulesStore
import io.github.marckuku.listentime.shared.settings.SharedMusicBrowsePrefs
import io.github.marckuku.listentime.shared.speech.SharedSpeechGateway
import io.github.marckuku.listentime.shared.speech.createSharedSpeechGateway
import io.github.marckuku.listentime.core.data.AppDirectories
import io.github.marckuku.listentime.core.data.KeyValueStoreFactory
import io.github.marckuku.listentime.core.data.createSecureAccountStore
import io.github.marckuku.listentime.core.download.DownloadManager
import io.github.marckuku.listentime.core.download.DownloadStore
import io.github.marckuku.listentime.core.download.SongSource
import io.github.marckuku.listentime.core.media.AlbumAudioStore
import io.github.marckuku.listentime.core.media.AlbumSkipStore
import io.github.marckuku.listentime.core.media.HistoryUploader
import io.github.marckuku.listentime.core.media.ListenHistoryStore
import io.github.marckuku.listentime.core.media.MediaStreamCache
import io.github.marckuku.listentime.core.media.MusicLibrary
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.MusicQualitySettings
import io.github.marckuku.listentime.core.media.PlaybackBookmarkStore
import io.github.marckuku.listentime.core.media.PlaybackProgressStore
import io.github.marckuku.listentime.core.media.PlaybackSessionStore
import io.github.marckuku.listentime.core.media.SleepTimerStore
import io.github.marckuku.listentime.core.model.Credentials
import io.github.marckuku.listentime.core.model.Quota
import io.github.marckuku.listentime.core.platform.PlatformFiles
import io.github.marckuku.listentime.core.platform.createPlatformHttpClient
import io.github.marckuku.listentime.core.plugin.MusicCatalog
import io.github.marckuku.listentime.core.plugin.MusicLyrics
import io.github.marckuku.listentime.core.plugin.MusicSources
import io.github.marckuku.listentime.core.plugin.PluginManager
import io.github.marckuku.listentime.core.protocol.XmlyAlbum
import io.github.marckuku.listentime.core.protocol.XmlyAnchor
import io.github.marckuku.listentime.core.protocol.XmlyBrowse
import io.github.marckuku.listentime.core.protocol.XmlyComments
import io.github.marckuku.listentime.core.protocol.XmlyDiscovery
import io.github.marckuku.listentime.core.protocol.XmlyHistory
import io.github.marckuku.listentime.core.protocol.XmlyHome
import io.github.marckuku.listentime.core.protocol.XmlyHttp
import io.github.marckuku.listentime.core.protocol.XmlyLibrary
import io.github.marckuku.listentime.core.protocol.XmlyLogin
import io.github.marckuku.listentime.core.protocol.XmlyPlayback
import io.github.marckuku.listentime.core.protocol.XmlyProfile
import io.github.marckuku.listentime.core.protocol.XmlyQuotaClient
import io.github.marckuku.listentime.core.protocol.XmlyRewards
import io.github.marckuku.listentime.core.protocol.XmlySearch
import io.github.marckuku.listentime.core.protocol.XmlySkip
import io.github.marckuku.listentime.core.protocol.XmlyTranscript
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Shared cross-platform application dependency graph wired via manual `by lazy` composition
 * (zero reflection / zero DI code-gen overhead), used by Desktop (`:desktopApp`), iOS (`:iosApp`),
 * and shared Android lifecycle hooks.
 *
 * Call [startup] on launch to recover persisted ledger/download/plugin state, and [shutdown] before
 * process exit (especially Desktop window close / tray quit) to flush history, pause transfers,
 * and release native QuickJS runtimes cleanly.
 */
class AppGraph(
    val directories: AppDirectories,
    val kvFactory: KeyValueStoreFactory,
    private val accountStore: AccountStore = createSecureAccountStore(directories),
    val processScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    @Volatile
    private var shutDown = false

    val localeController by lazy { LocaleController(kvFactory.open("app-locale")) }
    val contentModules by lazy { SharedContentModulesStore(kvFactory.open("content-modules")) }
    val cacheLimits by lazy { SharedCacheLimitsStore(kvFactory.open("cache-limits")) }
    val musicBrowsePrefs by lazy { SharedMusicBrowsePrefs(kvFactory.open("music")) }

    val http by lazy { XmlyHttp() }
    private val quotaClient by lazy { XmlyQuotaClient(http) }

    val home by lazy { XmlyHome(http) }
    val browse by lazy { XmlyBrowse(http) }
    val discovery by lazy { XmlyDiscovery(http) }
    val search by lazy { XmlySearch(http) }
    val album by lazy { XmlyAlbum(http) }
    val playbackApi by lazy { XmlyPlayback(http) }
    val anchor by lazy { XmlyAnchor(http) }
    val profile by lazy { XmlyProfile(http) }
    val transcript by lazy { XmlyTranscript(http) }
    val library by lazy { XmlyLibrary(http) }
    val comments by lazy { XmlyComments(http) }
    val history by lazy { XmlyHistory(http) }
    val skipApi by lazy { XmlySkip(http) }
    val login by lazy { XmlyLogin() }

    val aiSettings by lazy { AiSettingsStore(directories.dataDir) }
    val aiClient: LlmClient by lazy { OpenAiCompatClient(aiSettings) }

    private val balanceLocks = BalanceLocks()

    val accounts: AccountRepository by lazy {
        AccountRepository(
            store = accountStore,
            quotaReader = quotaClient::queryQuota,
            rewards = XmlyRewards(http)::claim,
            locks = balanceLocks,
        )
    }

    private val rewardScheduler by lazy { SharedRewardScheduler(accounts, processScope) }

    val usage: UsageLedger by lazy {
        UsageLedger(
            store = accounts,
            service = object : UsageService {
                override suspend fun quota(credentials: Credentials): Quota = quotaClient.queryQuota(credentials)
                override suspend fun debit(credentials: Credentials, seconds: Int, newDevice: Boolean): Quota =
                    quotaClient.debit(credentials, seconds, newDevice)
            },
            locks = balanceLocks,
        )
    }

    val plugins: PluginManager by lazy {
        PluginManager(
            filesDirPath = directories.dataDir,
            httpClient = createPlatformHttpClient(),
        )
    }

    val musicCatalog: MusicCatalog by lazy { MusicCatalog(plugins) }

    val musicQuality: MusicQualitySettings by lazy {
        MusicQualitySettings(kvFactory.open("music-quality"))
    }

    val musicSources: MusicSources by lazy {
        MusicSources(
            filesDirPath = directories.dataDir,
            manager = plugins,
            catalog = musicCatalog,
            localFilePath = { song -> downloads.completedSongFilePath(song) },
        )
    }

    val musicLyrics: MusicLyrics by lazy {
        MusicLyrics(
            filesDirPath = directories.dataDir,
            cacheDirPath = directories.cacheDir,
            manager = plugins,
            catalog = musicCatalog,
        )
    }

    val musicLibrary: MusicLibrary by lazy { MusicLibrary(directories.dataDir) }

    val downloads: DownloadManager by lazy {
        DownloadManager(
            folderPath = directories.downloadsDir,
            store = DownloadStore(PlatformFiles.join(directories.dataDir, "downloads", "tasks.json")),
            accounts = accounts,
            playback = playbackApi,
            ledger = usage,
            scope = processScope,
            songSource = { song, quality ->
                val preferred = MusicQuality.fromKey(quality) ?: MusicQuality.Standard
                val order = musicQuality.order(preferred).map { it.key }
                musicSources.mediaSourceAcrossQualities(song, order)?.second
                    ?.takeIf { it.localPath == null }
                    ?.let { SongSource(it.url, it.headers) }
            },
            songLyric = { song -> musicLyrics.lyric(song)?.rawLrc },
            songQuality = { musicQuality.download.value.key },
        )
    }

    val listens: ListenHistoryStore by lazy { ListenHistoryStore(directories.databasesDir) }
    val historyUploader: HistoryUploader by lazy { HistoryUploader(directories.databasesDir, accounts, history) }
    val bookmarks: PlaybackBookmarkStore by lazy { PlaybackBookmarkStore(directories.databasesDir) }
    val playbackProgress: PlaybackProgressStore by lazy { PlaybackProgressStore(directories.databasesDir) }
    val albumSkips: AlbumSkipStore by lazy { AlbumSkipStore(kvFactory.open("album-skip")) }
    val albumAudio: AlbumAudioStore by lazy { AlbumAudioStore(kvFactory.open("album-audio")) }
    val sleepTimerStore: SleepTimerStore by lazy { SleepTimerStore(kvFactory.open("sleep-timer")) }
    val playbackSession: PlaybackSessionStore by lazy { PlaybackSessionStore(directories.noBackupDir) }

    val episodeStreamCache: MediaStreamCache by lazy {
        MediaStreamCache(
            cacheDir = PlatformFiles.join(directories.cacheDir, "episode-stream-cache"),
            initialMaxBytes = cacheLimits.episodeLimitBytes.value,
        )
    }
    val musicStreamCache: MediaStreamCache by lazy {
        MediaStreamCache(
            cacheDir = PlatformFiles.join(directories.cacheDir, "music-stream-cache"),
            initialMaxBytes = cacheLimits.musicLimitBytes.value,
        )
    }

    val bookRuleEngine: BookRuleEngine by lazy { createBookRuleEngine() }

    val books: SharedBookGateway by lazy {
        createSharedBookGateway(
            directories = directories,
            aiSettings = aiSettings,
            aiClient = aiClient,
        )
    }

    val speech: SharedSpeechGateway by lazy {
        createSharedSpeechGateway(
            directories = directories,
            kvFactory = kvFactory,
            scope = processScope,
            aiSettings = aiSettings,
            aiClient = aiClient,
        )
    }

    val backup: SharedBackupGateway by lazy { createSharedBackupGateway(this) }

    /** Recovers persisted accounts, interrupted usage debits, paused downloads, and installed music plugins. */
    suspend fun startup() {
        rewardScheduler
        accounts.load()
        usage.load()
        downloads.start()
        plugins.start()
        processScope.launch(Dispatchers.IO) {
            runCatching { plugins.prewarmAssets() }
        }
    }

    /**
     * Deterministic graceful exit hook required on Desktop (window close / tray exit) and mobile termination:
     * flushes pending local history writes, pauses running downloads cleanly, and destroys QuickJS contexts.
     */
    suspend fun shutdown() {
        if (shutDown) return
        shutDown = true
        runCatching { usage.stopWatch() }
        runCatching { usage.settleForExit() }
        runCatching { listens.flush() }
        runCatching { speech.shutdown() }
        runCatching { downloads.pauseAll() }
        runCatching { plugins.closeAll() }
        processScope.cancel()
    }
}
