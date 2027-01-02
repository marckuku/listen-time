package io.github.marckuku.listentime.shared.playback

import io.github.marckuku.listentime.core.media.AlbumQueueCoordinator
import io.github.marckuku.listentime.core.media.AudioCacheBucket
import io.github.marckuku.listentime.core.media.AudioSourceSpec
import io.github.marckuku.listentime.core.media.MusicPlayMode
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.PlatformAudioEngine
import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import io.github.marckuku.listentime.core.media.PlaybackMaxSpeed
import io.github.marckuku.listentime.core.media.PlaybackMinSpeed
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.core.media.PlaybackQueueState
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.core.media.QueueChoice
import io.github.marckuku.listentime.core.media.SleepTimerController
import io.github.marckuku.listentime.core.media.SleepTimerState
import io.github.marckuku.listentime.core.media.SongQueue
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.AlbumSkip
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.platform.currentTimeMillis
import io.github.marckuku.listentime.core.plugin.LyricLine
import io.github.marckuku.listentime.core.plugin.MediaSource
import io.github.marckuku.listentime.core.plugin.ResolverConfig
import io.github.marckuku.listentime.core.plugin.SourceAttemptTrace
import io.github.marckuku.listentime.core.plugin.SourceResolveProgress
import io.github.marckuku.listentime.core.plugin.parseLrc
import io.github.marckuku.listentime.core.protocol.PlaybackAuthorization
import io.github.marckuku.listentime.core.speech.EpisodeTranscriptionState
import io.github.marckuku.listentime.core.speech.GlossaryCorrector
import io.github.marckuku.listentime.core.speech.TranscriptCueAlignment
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.WideDockState
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Active content held by [SharedPlaybackCoordinator]; strictly separates Ximalaya episodes from music songs. */
sealed interface SharedPlaybackContent {
    val title: String
    val subtitle: String
    val artworkUrl: String?

    data class Episode(
        val album: Album,
        val track: Track,
        val queue: List<Track>,
        val index: Int,
        val offline: Boolean,
    ) : SharedPlaybackContent {
        override val title: String get() = track.title
        override val subtitle: String get() = album.title.ifBlank { track.albumTitle.ifBlank { track.artist } }
        override val artworkUrl: String? get() = track.coverUrl ?: album.coverUrl
    }

    data class Song(
        val item: MusicItem,
        val queue: List<MusicItem>,
        val index: Int,
        val qualityKey: String? = null,
        val resolverPlatform: String? = null,
        val resolverName: String? = null,
        val isCrossSource: Boolean = false,
    ) : SharedPlaybackContent {
        override val title: String get() = item.title
        override val subtitle: String get() = item.artist
        override val artworkUrl: String? get() = item.artwork
    }
}

/** Finds the active lyric line index whose timestamp is `<= positionMs`, or `-1` if before the first line. */
fun findActiveLyricIndex(lines: List<LyricLine>, positionMs: Long): Int {
    if (lines.isEmpty()) return -1
    var lo = 0
    var hi = lines.lastIndex
    var best = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (lines[mid].timeMs <= positionMs) {
            best = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return best
}

/**
 * High-frequency playback position/duration tick isolated from [SharedNowPlayingState] so root scaffolds,
 * sidebars, artwork backdrops, and OS trays never recompose on 250ms playback ticks (`ui.md` §2.3).
 */
data class SharedPlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
) {
    val ratio: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/** Reactive cross-platform playback state rendered by [SharedWidePlaybackDock], player sheets, lyrics overlay, and OS trays. */
data class SharedNowPlayingState(
    val content: SharedPlaybackContent? = null,
    val phase: PlaybackPhase = PlaybackPhase.Idle,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val muted: Boolean = false,
    val albumSkip: AlbumSkip = AlbumSkip(),
    val playMode: MusicPlayMode = MusicPlayMode.Queue,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val episodeQueue: PlaybackQueueState = PlaybackQueueState(),
    val lyrics: List<LyricLine> = emptyList(),
    val translations: List<LyricLine> = emptyList(),
    val lyricsLoading: Boolean = false,
    val resolveProgress: SourceResolveProgress? = null,
    val resolveTrace: List<SourceAttemptTrace> = emptyList(),
    val errorCode: String? = null,
) {
    val isActive: Boolean get() = content != null
    val isPlaying: Boolean get() = phase == PlaybackPhase.Playing
    val isBusy: Boolean get() = phase == PlaybackPhase.Preparing || phase == PlaybackPhase.Buffering

    /** True when [lyrics] carry real timestamps rather than plain untimed text (all `timeMs == 0`). */
    val hasTimedLyrics: Boolean
        get() = lyrics.any { it.timeMs > 0L }

    fun activeLyricIndex(positionMs: Long): Int =
        if (hasTimedLyrics) findActiveLyricIndex(lyrics, positionMs) else -1

    fun activeLyricLine(positionMs: Long): String =
        activeLyricIndex(positionMs).takeIf { it in lyrics.indices }?.let { lyrics[it].text }.orEmpty()

    /** Matches a translation line within ±800ms of the currently active lyric line (never stale during interludes). */
    fun activeTranslationLine(positionMs: Long): String {
        if (translations.isEmpty() || !hasTimedLyrics) return ""
        val idx = activeLyricIndex(positionMs)
        val active = lyrics.getOrNull(idx) ?: return ""
        if (active.text.isBlank()) return ""
        val match = translations.minByOrNull { kotlin.math.abs(it.timeMs - active.timeMs) } ?: return ""
        return if (kotlin.math.abs(match.timeMs - active.timeMs) <= 800L) match.text else ""
    }

    val canPrevious: Boolean
        get() = when (val current = content) {
            is SharedPlaybackContent.Episode -> current.index > 0 || episodeQueue.hasEarlier ||
                (current.index < 0 && (current.track.officialPosition ?: current.track.orderNo ?: 1) > 1)
            is SharedPlaybackContent.Song -> current.queue.size > 1
            null -> false
        }

    val canNext: Boolean
        get() = when (val current = content) {
            is SharedPlaybackContent.Episode -> current.index in 0 until (current.queue.size - 1) || episodeQueue.hasNext
            is SharedPlaybackContent.Song -> current.queue.size > 1
            null -> false
        }

    fun toWideDockState(): WideDockState? {
        val current = content ?: return null
        val trackId = when (current) {
            is SharedPlaybackContent.Episode -> "ep:${current.track.id}"
            is SharedPlaybackContent.Song -> "song:${current.item.key}"
        }
        return WideDockState(
            trackId = trackId,
            title = current.title,
            subtitle = current.subtitle,
            isPlaying = isPlaying,
            isBusy = isBusy,
            durationMs = durationMs,
            canPrevious = canPrevious,
            canNext = canNext,
        )
    }
}

/**
 * Shared cross-platform playback coordinator connecting [AppGraph] (`UsageLedger`, `XmlyPlayback`, `AlbumAudioStore`,
 * `MusicSources`, `MusicLyrics`, `MusicLibrary`, `ListenHistoryStore`, `SleepTimerController`, `DownloadManager`)
 * to any [PlatformAudioEngine].
 *
 * Red-line invariants enforced:
 * - Listening-time metering (`UsageLedger`) applies strictly to Ximalaya online episodes; offline episodes and music
 *   songs NEVER touch `UsageLedger`.
 * - Only genuine playing seconds (scaled by playback speed) accumulate debt; buffering, pausing, and seeking never bill.
 * - Switching tracks, switching accounts, or exiting settles pending listening time deterministically.
 */
class SharedPlaybackCoordinator(
    private val graph: AppGraph,
    private val engine: PlatformAudioEngine,
    private val scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(SharedNowPlayingState())
    val state: StateFlow<SharedNowPlayingState> = mutableState.asStateFlow()

    private val mutableProgress = MutableStateFlow(SharedPlaybackProgress())
    val progress: StateFlow<SharedPlaybackProgress> = mutableProgress.asStateFlow()

    /**
     * Wired by the host arbiter (mirroring Android `PlaybackArbiter`): stops active novel narration
     * before audiobook or music claims the shared audio player.
     */
    var onBeforeClaimPlayback: () -> Unit = {}

    val sleepTimer = SleepTimerController(
        readMinutes = { graph.sleepTimerStore.minutes() },
        saveMinutes = { graph.sleepTimerStore.setMinutes(it) },
        scope = scope,
        onExpire = { pause() },
    )

    private var playJob: Job? = null
    private var lyricJob: Job? = null
    private var activeEpisodeAuth: PlaybackAuthorization? = null
    private var lastObservedPhase: PlaybackPhase = PlaybackPhase.Idle
    private var lastReportedHistorySecond: Long = -1L
    private var handledEndedForId: String? = null
    private var desiredVolume: Float = 1f
    private var playbackRevision: Long = 0L
    private var episodePrefetchTriggeredFor: Long = -1L
    private var episodePrefetchJob: Job? = null
    private var prefetchedEpisode: PrefetchedEpisode? = null
    private var musicPrefetchTriggeredFor: Long = -1L
    private var musicPrefetchJob: Job? = null
    private var prefetchedSong: PrefetchedSong? = null
    private var plannedNextSongIndex: Int? = null
    private var activeSongResolved: Triple<MusicItem, String, MediaSource>? = null
    private var activeSongConfirmed: Boolean = false
    private var activeSongQueue: SongQueue? = null
    private var albumQueueAlbumId: String? = null

    private val albumQueue = AlbumQueueCoordinator(
        accounts = graph.accounts,
        resolver = graph.playbackApi,
        catalogue = graph.album,
        awaitLedger = {},
        scope = scope,
        errorCodeOf = { err -> (err as? XmlyException)?.code ?: "network" },
        canMutate = { true },
        dispatcher = Dispatchers.Main,
    )

    init {
        scope.launch {
            sleepTimer.state.collect { timer ->
                mutableState.update { it.copy(sleepTimer = timer) }
            }
        }
        scope.launch {
            albumQueue.state.collect { qState ->
                mutableState.update { cur ->
                    val ep = cur.content as? SharedPlaybackContent.Episode
                    if (ep == null) {
                        if (cur.episodeQueue == PlaybackQueueState()) cur else cur.copy(episodeQueue = PlaybackQueueState())
                    } else {
                        // Ignore catalogue errors when playing an offline download with an intact local queue.
                        val sanitized = if (ep.offline && ep.queue.size > 1 && qState.items.isEmpty()) {
                            qState.copy(errorCode = null)
                        } else qState
                        if (cur.episodeQueue == sanitized) cur else cur.copy(episodeQueue = sanitized)
                    }
                }
            }
        }
        // Live-sync on-device ASR subtitles (and glossary edits / LLM refinement) into player preview & floating overlay.
        scope.launch {
            combine(
                mutableState.map { it.content as? SharedPlaybackContent.Episode }.distinctUntilChanged(),
                graph.speech.states,
                graph.speech.glossaries,
            ) { episode, speechStates, glossaries ->
                if (episode == null) return@combine null
                val epState = speechStates[episode.track.id] ?: return@combine null
                val rawCues = when (epState) {
                    is EpisodeTranscriptionState.Ready ->
                        TranscriptCueAlignment.mergeForDisplay(epState.transcript.cues, epState.transcript.refinedCues)
                    is EpisodeTranscriptionState.Running ->
                        TranscriptCueAlignment.mergeForDisplay(epState.cues, epState.refinedCues)
                    else -> emptyList()
                }
                if (rawCues.isEmpty()) return@combine null
                val entries = glossaries[episode.album.id]?.entries.orEmpty()
                val corrected = GlossaryCorrector.applyToCues(rawCues, entries)
                episode.track.id to corrected.map { cue ->
                    val prefix = cue.allSpeakers.takeIf { it.isNotEmpty() }?.joinToString("·")?.let { "$it：" }.orEmpty() // ui-text: data
                    LyricLine(timeMs = cue.startMs, text = prefix + cue.text)
                }
            }.collect { pair ->
                if (pair == null) return@collect
                val (trackId, lines) = pair
                mutableState.update { cur ->
                    val active = cur.content as? SharedPlaybackContent.Episode
                    if (active != null && active.track.id == trackId && cur.lyrics != lines) {
                        cur.copy(lyrics = lines, translations = emptyList())
                    } else cur
                }
            }
        }
        scope.launch {
            engine.snapshot.collect { snap ->
                val current = mutableState.value.content
                val effectiveDuration = snap.durationMs.takeIf { it > 0L }
                    ?: when (current) {
                        is SharedPlaybackContent.Episode -> (current.track.durationSeconds * 1000.0).toLong().coerceAtLeast(0L)
                        is SharedPlaybackContent.Song -> (current.item.durationSeconds * 1000.0).toLong().coerceAtLeast(0L)
                        null -> mutableState.value.durationMs
                    }
                val engineError = snap.lastError
                mutableProgress.value = SharedPlaybackProgress(
                    positionMs = snap.positionMs.coerceAtLeast(0L),
                    durationMs = effectiveDuration,
                )
                mutableState.update { cur ->
                    val resolvingInFlight = playJob?.isActive == true
                    val nextPhase = when {
                        cur.content == null && snap.phase == PlaybackPhase.Idle -> PlaybackPhase.Idle
                        resolvingInFlight && cur.phase == PlaybackPhase.Preparing && snap.phase == PlaybackPhase.Idle && engineError == null ->
                            PlaybackPhase.Preparing
                        else -> snap.phase
                    }
                    val nextError = when {
                        engineError != null -> engineError.code
                        nextPhase == PlaybackPhase.Playing || nextPhase == PlaybackPhase.Preparing || nextPhase == PlaybackPhase.Buffering -> null
                        else -> cur.errorCode
                    }
                    val nextVolume = if (cur.muted) cur.volume else snap.volume
                    if (
                        cur.phase == nextPhase &&
                        cur.durationMs == effectiveDuration &&
                        cur.speed == snap.speed &&
                        cur.volume == nextVolume &&
                        cur.errorCode == nextError
                    ) {
                        cur
                    } else {
                        cur.copy(
                            phase = nextPhase,
                            durationMs = effectiveDuration,
                            speed = snap.speed,
                            volume = nextVolume,
                            errorCode = nextError,
                        )
                    }
                }

                when (current) {
                    is SharedPlaybackContent.Episode -> {
                        val isPlaying = snap.phase == PlaybackPhase.Playing
                        val isBuffering = snap.phase == PlaybackPhase.Buffering || snap.phase == PlaybackPhase.Preparing
                        if (snap.phase != lastObservedPhase) {
                            lastObservedPhase = snap.phase
                            graph.usage.recordPlaybackState(
                                playing = isPlaying,
                                buffering = isBuffering,
                                speed = snap.speed.toDouble(),
                            )
                            launch {
                                runCatching {
                                    graph.usage.observe(
                                        playing = isPlaying,
                                        buffering = isBuffering,
                                        speed = snap.speed.toDouble(),
                                        stateAlreadyRecorded = true,
                                    )
                                }
                            }
                        }

                        if (isPlaying) {
                            activeEpisodeAuth?.let { auth ->
                                graph.historyUploader.observe(auth, current.album.id, 1, snap.positionMs)
                            }
                        }

                        val sec = snap.positionMs / 1_000L
                        if (snap.positionMs > 0L && sec != lastReportedHistorySecond && (sec % 5L == 0L || !isPlaying)) {
                            lastReportedHistorySecond = sec
                            graph.listens.observe(current.album, current.track, snap.positionMs, effectiveDuration)
                        }

                        pushMediaMetadata(current, isPlaying, snap.positionMs, effectiveDuration, snap.speed)

                        val skip = mutableState.value.albumSkip
                        val outroMs = skip.outroSeconds * 1_000L
                        val introMs = skip.introSeconds * 1_000L
                        if (isPlaying) {
                            maybePrefetchNextEpisode(current, snap.positionMs, effectiveDuration, skip)
                        }
                        val hitOutroSkip = isPlaying &&
                            outroMs > 0L &&
                            effectiveDuration > 0L &&
                            (introMs + outroMs) < effectiveDuration &&
                            snap.positionMs >= (effectiveDuration - outroMs) &&
                            handledEndedForId != current.track.id

                        if ((snap.phase == PlaybackPhase.Ended || hitOutroSkip) && handledEndedForId != current.track.id) {
                            handledEndedForId = current.track.id
                            graph.historyUploader.finishPlayback()
                            onEpisodeNaturalEnd(current)
                        }
                    }

                    is SharedPlaybackContent.Song -> {
                        val isPlaying = snap.phase == PlaybackPhase.Playing
                        if (engineError != null) {
                            activeSongResolved?.let { (failedSong, failedQuality, failedSource) ->
                                activeSongResolved = null
                                launch(Dispatchers.Default) {
                                    runCatching {
                                        graph.musicSources.invalidateCachedUrl(
                                            failedSong,
                                            failedQuality,
                                            failedSource.resolverPlatform,
                                        )
                                    }
                                }
                            }
                        } else if (isPlaying) {
                            if (!activeSongConfirmed) {
                                activeSongConfirmed = true
                                activeSongResolved?.let { (okSong, okQuality, okSource) ->
                                    launch(Dispatchers.Default) {
                                        runCatching { graph.musicSources.confirmPlayback(okSong, okQuality, okSource) }
                                    }
                                }
                            }
                            maybePrefetchNextSong(current, snap.positionMs, effectiveDuration)
                        }
                        val sec = snap.positionMs / 1_000L
                        if (snap.positionMs > 0L && sec != lastReportedHistorySecond && (sec % 10L == 0L || !isPlaying)) {
                            lastReportedHistorySecond = sec
                            val savedQueue = activeSongQueue?.takeIf { q -> q.songs.any { it.isSame(current.item) } }
                            graph.listens.observeSong(current.item, savedQueue, savedQueue?.source, snap.positionMs, effectiveDuration)
                        }

                        pushMediaMetadata(current, isPlaying, snap.positionMs, effectiveDuration, snap.speed)

                        if (snap.phase == PlaybackPhase.Ended && handledEndedForId != current.item.key) {
                            handledEndedForId = current.item.key
                            onSongNaturalEnd(current)
                        }
                    }

                    null -> Unit
                }
            }
        }
    }

    /**
     * Plays a Ximalaya episode, resolving offline downloads first and metering listening time strictly via [UsageLedger].
     * Always hydrates the official ascending 200-episode album window in the background (matching Android
     * `AlbumQueueCoordinator`) so resuming from Library / Bookmarks / Search / Anchor / Album detail always has a full
     * playable album queue with cross-page navigation and auto-advance.
     */
    fun playEpisode(
        album: Album,
        track: Track,
        queue: List<Track> = listOf(track),
        startPositionMs: Long = 0L,
        resumeIfLoaded: Boolean = false,
    ) {
        onBeforeClaimPlayback()
        if (resumeIfLoaded) {
            val active = mutableState.value.content as? SharedPlaybackContent.Episode
            if (active != null && active.track.id == track.id && active.album.id == album.id && mutableState.value.phase != PlaybackPhase.Failed) {
                if (!mutableState.value.isPlaying && !mutableState.value.isBusy) {
                    engine.play()
                }
                return
            }
        }
        val existingAlbumWindow = mutableState.value.episodeQueue.items
            .takeIf { albumQueueAlbumId == album.id && it.any { t -> t.id == track.id } }
        val normalizedQueue = when {
            existingAlbumWindow != null -> existingAlbumWindow
            queue.any { it.id == track.id } -> queue
            else -> listOf(track) + queue
        }
        val idx = normalizedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val rev = ++playbackRevision
        playJob?.cancel()
        lyricJob?.cancel()
        // Immediately stop any previous audio so track switching never bleeds stale playback during async resolve.
        engine.stop()
        dropMusicPrefetch()
        plannedNextSongIndex = null
        activeSongResolved = null
        activeSongConfirmed = false
        activeSongQueue = null
        val prefetchedMatch = prefetchedEpisode?.takeIf { it.albumId == album.id && it.trackId == track.id }
        if (prefetchedMatch == null) {
            dropEpisodePrefetch()
        }
        handledEndedForId = null
        lastReportedHistorySecond = -1L
        lastObservedPhase = PlaybackPhase.Preparing

        val albumAudio = graph.albumAudio.get(album.id)
        val albumSkip = graph.albumSkips.get(album.id)
        val expectedDurationMs = (track.durationSeconds * 1000.0).toLong().coerceAtLeast(0L)
        val effectiveStartMs = if (
            startPositionMs <= 0L &&
            albumSkip.introSeconds > 0 &&
            (expectedDurationMs == 0L || (albumSkip.introSeconds + albumSkip.outroSeconds) * 1_000L < expectedDurationMs)
        ) {
            albumSkip.introSeconds * 1_000L
        } else {
            startPositionMs.coerceAtLeast(0L)
        }
        desiredVolume = albumAudio.volume
        activeEpisodeAuth = null
        graph.historyUploader.finishPlayback()
        val offlinePath = graph.downloads.completedFilePath(track.id)
        val content = SharedPlaybackContent.Episode(
            album = album,
            track = track,
            queue = normalizedQueue,
            index = idx,
            offline = offlinePath != null,
        )
        mutableProgress.value = SharedPlaybackProgress(
            positionMs = effectiveStartMs,
            durationMs = expectedDurationMs,
        )
        mutableState.update {
            it.copy(
                content = content,
                phase = PlaybackPhase.Preparing,
                durationMs = expectedDurationMs,
                speed = albumAudio.speed,
                volume = albumAudio.volume,
                albumSkip = albumSkip,
                lyrics = emptyList(),
                translations = emptyList(),
                lyricsLoading = false,
                resolveProgress = null,
                resolveTrace = emptyList(),
                errorCode = null,
            )
        }
        loadEpisodeTimedTranscript(album, track)
        hydrateAlbumQueue(album = album, track = track, rev = rev)

        playJob = scope.launch(Dispatchers.Default) {
            try {
                runCatching { graph.usage.stopWatch() }

                val sourceSpec = if (offlinePath != null) {
                    dropEpisodePrefetch()
                    AudioSourceSpec(
                        uri = offlinePath,
                        isLocalFile = true,
                        startPositionMs = effectiveStartMs,
                    )
                } else {
                    val credentials = graph.accounts.primaryCredentials()
                    val reusedAuth = prefetchedMatch?.takeIf {
                        it.credentialsIdentity == credentials?.identity &&
                            currentTimeMillis() - it.createdAtMs <= EpisodePrefetchTtlMs
                    }?.auth
                    if (reusedAuth != null) {
                        prefetchedEpisode = null
                    } else {
                        dropEpisodePrefetch()
                    }
                    val auth = reusedAuth ?: graph.playbackApi.resolve(
                        trackId = track.id,
                        credentials = credentials,
                        quota = graph.usage::queryQuota,
                    )
                    val streamUrl = auth.url ?: throw XmlyException("unavailable")
                    activeEpisodeAuth = auth
                    if (auth.requiresListeningTime && credentials != null) {
                        graph.usage.startWatch(
                            identity = credentials.identity,
                            trackId = track.id,
                            requiresReward = true,
                            prepaid = false,
                            speed = albumAudio.speed.toDouble(),
                        )
                    }
                    val cachedPath = runCatching { graph.episodeStreamCache.cachedFilePath(track.key) }.getOrNull()
                    if (cachedPath != null) {
                        AudioSourceSpec(
                            uri = cachedPath,
                            isLocalFile = true,
                            startPositionMs = effectiveStartMs,
                        )
                    } else {
                        AudioSourceSpec(
                            uri = streamUrl,
                            isLocalFile = false,
                            cacheKey = track.key,
                            cacheBucket = AudioCacheBucket.Episode,
                            startPositionMs = effectiveStartMs,
                        )
                    }
                }

                engine.setSpeed(albumAudio.speed)
                engine.setVolume(if (mutableState.value.muted) 0f else albumAudio.volume)
                engine.prepare(sourceSpec, autoPlay = true)
                graph.listens.observe(
                    album,
                    track,
                    effectiveStartMs,
                    expectedDurationMs,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: XmlyException) {
                engine.stop()
                mutableState.update { it.copy(phase = PlaybackPhase.Failed, errorCode = e.code) }
            } catch (_: Throwable) {
                engine.stop()
                mutableState.update { it.copy(phase = PlaybackPhase.Failed, errorCode = "unavailable") }
            }
        }
    }

    /**
     * Plays a music track resolved through [MusicSources] (MusicFree / LX / Ceru).
     * Strictly never touches Ximalaya [UsageLedger].
     */
    fun playSong(
        song: MusicItem,
        queue: List<MusicItem> = listOf(song),
        preferredQuality: MusicQuality? = null,
        startPositionMs: Long = 0L,
    ) {
        onBeforeClaimPlayback()
        val normalizedQueue = if (queue.any { it.isSame(song) }) queue else listOf(song) + queue
        val idx = normalizedQueue.indexOfFirst { it.isSame(song) }.coerceAtLeast(0)
        val rev = ++playbackRevision
        playJob?.cancel()
        lyricJob?.cancel()
        // Immediately stop any previous audio so song switching never bleeds stale playback while resolving.
        engine.stop()
        dropEpisodePrefetch()
        albumQueueAlbumId = null
        scope.launch(Dispatchers.Main) { albumQueue.clear() }
        plannedNextSongIndex = null
        activeSongResolved = null
        activeSongConfirmed = false
        val savedQueue = if (normalizedQueue.size > 1) {
            val existing = activeSongQueue
            if (existing != null && existing.songs.size == normalizedQueue.size &&
                existing.songs.indices.all { existing.songs[it].isSame(normalizedQueue[it]) }
            ) {
                existing
            } else {
                SongQueue(
                    token = "q:${currentTimeMillis()}:${Random.nextInt(100_000, 999_999)}",
                    source = null,
                    songs = normalizedQueue,
                ).also { graph.listens.saveQueue(it) }
            }
        } else {
            activeSongQueue?.takeIf { q -> q.songs.any { it.isSame(song) } }
        }
        activeSongQueue = savedQueue
        val prefetchedMatch = prefetchedSong?.takeIf { it.songKey == song.key }
        if (prefetchedMatch == null) {
            dropMusicPrefetch()
        }
        handledEndedForId = null
        lastReportedHistorySecond = -1L
        lastObservedPhase = PlaybackPhase.Preparing

        activeEpisodeAuth = null
        graph.historyUploader.finishPlayback()
        val content = SharedPlaybackContent.Song(
            item = song,
            queue = normalizedQueue,
            index = idx,
        )
        val initialDurationMs = (song.durationSeconds * 1000.0).toLong().coerceAtLeast(0L)
        mutableProgress.value = SharedPlaybackProgress(
            positionMs = startPositionMs.coerceAtLeast(0L),
            durationMs = initialDurationMs,
        )
        mutableState.update {
            it.copy(
                content = content,
                phase = PlaybackPhase.Preparing,
                durationMs = initialDurationMs,
                albumSkip = AlbumSkip(),
                lyrics = emptyList(),
                translations = emptyList(),
                lyricsLoading = true,
                resolveProgress = null,
                resolveTrace = emptyList(),
                errorCode = null,
            )
        }

        playJob = scope.launch(Dispatchers.Default) {
            try {
                // Stop any prior audiobook watch cleanly before switching to music; songs never bill listening time.
                runCatching { graph.usage.stopWatch() }

                val quality = preferredQuality ?: graph.musicQuality.play.value
                val qualityKeys = graph.musicQuality.order(quality).map { it.key }
                val expectedScope = graph.musicSources.expectedResolverScope(song)
                val safeStartMs = startPositionMs.coerceAtLeast(0L)

                val downloadedPath = graph.downloads.completedSongFilePath(song)
                val cachedHit = if (downloadedPath == null) {
                    qualityKeys.firstNotNullOfOrNull { qKey ->
                        val path = runCatching {
                            graph.musicStreamCache.cachedFilePath(musicCacheKey(song, qKey, expectedScope))
                        }.getOrNull()
                        if (path != null) qKey to path else null
                    }
                } else null

                val matchedQuality: String
                val resolverPlatform: String?
                val resolverName: String?
                val isCrossSource: Boolean
                val sourceSpec: AudioSourceSpec

                if (downloadedPath != null) {
                    dropMusicPrefetch()
                    matchedQuality = quality.key
                    resolverPlatform = null
                    resolverName = null
                    isCrossSource = false
                    activeSongConfirmed = true
                    sourceSpec = AudioSourceSpec(
                        uri = downloadedPath,
                        isLocalFile = true,
                        startPositionMs = safeStartMs,
                    )
                } else if (cachedHit != null) {
                    // Cache-first offline playback: play straight from disk without asking any plugin.
                    dropMusicPrefetch()
                    matchedQuality = cachedHit.first
                    resolverPlatform = expectedScope.takeUnless { it == ResolverConfig.RouteOwn }
                    resolverName = graph.musicSources.resolverDisplayName(expectedScope)
                    isCrossSource = false
                    activeSongConfirmed = true
                    sourceSpec = AudioSourceSpec(
                        uri = cachedHit.second,
                        isLocalFile = true,
                        startPositionMs = safeStartMs,
                    )
                } else {
                    val freshPrefetch = prefetchedMatch?.takeIf {
                        it.expectedScope == expectedScope &&
                            currentTimeMillis() - it.createdAtMs <= MusicPrefetchTtlMs &&
                            (preferredQuality == null || it.qualityKey == preferredQuality.key)
                    }
                    val traceBuffer = mutableListOf<SourceAttemptTrace>()
                    val resolved = if (freshPrefetch != null) {
                        prefetchedSong = null
                        freshPrefetch.qualityKey to freshPrefetch.source
                    } else {
                        dropMusicPrefetch()
                        graph.musicSources.resolveAttempt(
                            song = song,
                            qualities = qualityKeys,
                            commitImmediately = false,
                            onProgress = { progress ->
                                if (rev == playbackRevision) {
                                    mutableState.update { it.copy(resolveProgress = progress) }
                                }
                            },
                            onAttempt = { trace ->
                                traceBuffer += trace
                                if (rev == playbackRevision) {
                                    mutableState.update { it.copy(resolveTrace = traceBuffer.toList()) }
                                }
                            },
                        )
                    }
                    if (rev != playbackRevision) return@launch
                    if (resolved == null) {
                        engine.stop()
                        mutableState.update {
                            it.copy(
                                phase = PlaybackPhase.Failed,
                                resolveProgress = null,
                                resolveTrace = traceBuffer.toList(),
                                errorCode = "plugin_source",
                            )
                        }
                        return@launch
                    }
                    matchedQuality = resolved.first
                    val mediaSource = resolved.second
                    resolverPlatform = mediaSource.resolverPlatform
                    resolverName = mediaSource.resolverName
                        ?: mediaSource.resolverPlatform?.let(graph.musicSources::resolverDisplayName)
                    isCrossSource = mediaSource.isCrossSource
                    val scopeId = mediaSource.resolverPlatform ?: ResolverConfig.RouteOwn
                    val cacheKey = musicCacheKey(song, matchedQuality, scopeId)
                    val localPath = mediaSource.localPath
                        ?.takeIf { it.isNotBlank() }
                        ?: runCatching { graph.musicStreamCache.cachedFilePath(cacheKey) }.getOrNull()
                    activeSongResolved = Triple(song, matchedQuality, mediaSource)
                    activeSongConfirmed = false
                    sourceSpec = if (!localPath.isNullOrBlank()) {
                        AudioSourceSpec(
                            uri = localPath,
                            isLocalFile = true,
                            startPositionMs = safeStartMs,
                        )
                    } else {
                        AudioSourceSpec(
                            uri = mediaSource.url,
                            isLocalFile = false,
                            headers = mediaSource.headers,
                            cacheKey = cacheKey,
                            cacheBucket = AudioCacheBucket.Music,
                            startPositionMs = safeStartMs,
                        )
                    }
                }

                mutableState.update { cur ->
                    val currentSong = cur.content as? SharedPlaybackContent.Song
                    if (currentSong != null && currentSong.item.isSame(song)) {
                        cur.copy(
                            content = currentSong.copy(
                                qualityKey = matchedQuality,
                                resolverPlatform = resolverPlatform,
                                resolverName = resolverName,
                                isCrossSource = isCrossSource,
                            ),
                            resolveProgress = null,
                        )
                    } else cur
                }

                engine.setSpeed(mutableState.value.speed.coerceIn(PlaybackMinSpeed, PlaybackMaxSpeed))
                engine.setVolume(if (mutableState.value.muted) 0f else desiredVolume)
                engine.prepare(sourceSpec, autoPlay = true)
                graph.listens.observeSong(
                    song,
                    savedQueue,
                    savedQueue?.source,
                    safeStartMs,
                    (song.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
                )
                loadLyricsForSong(song, resolverPlatform)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                engine.stop()
                mutableState.update { it.copy(phase = PlaybackPhase.Failed, errorCode = "plugin_source") }
            }
        }
    }

    /**
     * Resolves a local audio file for [track] without triggering extra playback authorization or listening-time debits:
     * returns completed downloads immediately, or waits calmly for playback's background [MediaStreamCache] entry.
     */
    suspend fun resolveEpisodeAudioPath(track: Track): String? {
        graph.downloads.completedFilePath(track.id)?.let { return it }
        repeat(150) {
            val cached = runCatching { graph.episodeStreamCache.entry(track.key) }.getOrNull()
            if (cached != null && cached.complete && !cached.filePath.endsWith(".bin", ignoreCase = true)) {
                return cached.filePath
            }
            val activeEpisode = mutableState.value.content as? SharedPlaybackContent.Episode
            if (activeEpisode == null || activeEpisode.track.id != track.id) return null
            delay(400L)
        }
        return runCatching { graph.episodeStreamCache.entry(track.key) }
            .getOrNull()
            ?.takeIf { it.complete && !it.filePath.endsWith(".bin", ignoreCase = true) }
            ?.filePath
    }

    /** Starts or retries on-device ASR transcription for the active audiobook episode (zero extra listening time). */
    fun transcribeCurrentEpisode(
        manual: Boolean = true,
        resetExisting: Boolean = false,
    ) {
        if (!graph.speech.supported) return
        val episode = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        val anchorMs = mutableProgress.value.positionMs.coerceAtLeast(0L)
        graph.speech.transcribeEpisode(
            albumId = episode.album.id,
            trackId = episode.track.id,
            anchorPositionMs = anchorMs,
            manual = manual,
            resetExisting = resetExisting,
            albumTitle = episode.album.title.ifBlank { episode.track.albumTitle },
            episodeTitle = episode.track.title,
            albumIntro = episode.album.intro,
            resolveAudioPath = { resolveEpisodeAudioPath(episode.track) },
        )
    }

    private fun loadEpisodeTimedTranscript(album: Album, track: Track) {
        lyricJob?.cancel()
        lyricJob = scope.launch(Dispatchers.Default) {
            val cachedGenerated = if (graph.speech.supported) {
                runCatching { graph.speech.loadCached(track.id) }.getOrNull()
            } else null
            val raw = runCatching { graph.transcript.manuscript(track.id) }.getOrNull().orEmpty()
            if (raw.isNotBlank()) {
                val parsed = parseLrc(raw)
                if (parsed.any { it.timeMs > 0L }) {
                    mutableState.update { cur ->
                        val active = cur.content as? SharedPlaybackContent.Episode
                        if (active != null && active.track.id == track.id) {
                            cur.copy(lyrics = parsed, translations = emptyList())
                        } else cur
                    }
                }
                return@launch
            }
            if (graph.speech.supported &&
                cachedGenerated?.complete != true &&
                graph.speech.autoTranscribe.value &&
                graph.speech.isModelInstalled() &&
                !graph.speech.isAutoSuppressed(track.id) &&
                !graph.speech.isRunning(track.id)
            ) {
                delay(1_200L)
                val active = mutableState.value.content as? SharedPlaybackContent.Episode
                if (active != null && active.track.id == track.id && active.album.id == album.id) {
                    transcribeCurrentEpisode(manual = false, resetExisting = false)
                }
            }
        }
    }

    private fun loadLyricsForSong(song: MusicItem, resolverPlatform: String?) {
        lyricJob?.cancel()
        mutableState.update { cur ->
            val active = cur.content as? SharedPlaybackContent.Song
            if (active != null && active.item.isSame(song)) cur.copy(lyricsLoading = true) else cur
        }
        lyricJob = scope.launch(Dispatchers.Default) {
            val source = runCatching { graph.musicLyrics.lyric(song, resolverPlatform) }.getOrNull()
            val (parsedMain, parsedTrans) = parseLyricWithInlineTranslation(source?.rawLrc, source?.translation)
            mutableState.update { cur ->
                val active = cur.content as? SharedPlaybackContent.Song
                if (active != null && active.item.isSame(song)) {
                    cur.copy(lyrics = parsedMain, translations = parsedTrans, lyricsLoading = false)
                } else cur
            }
        }
    }

    /**
     * Parses LRC + translation matching Android `MusicPlayerScreen.withInlineTranslation`:
     * supports translation-only sources and Kuwo/LX interleaved translations that reuse the next line's timestamp.
     */
    private fun parseLyricWithInlineTranslation(rawLrc: String?, rawTrans: String?): Pair<List<LyricLine>, List<LyricLine>> {
        val main = parseLrc(rawLrc)
        val trans = parseLrc(rawTrans)
        if (main.isEmpty() && trans.isEmpty()) return emptyList<LyricLine>() to emptyList()
        if (main.isEmpty()) return trans to emptyList()
        if (trans.isNotEmpty()) return main to trans
        val counts = main.groupingBy { it.timeMs }.eachCount()
        val shared = counts.count { it.value == 2 }
        if (shared < 3 || shared * 2 < counts.size) return main to emptyList()
        val seen = HashSet<Long>()
        val lines = mutableListOf<LyricLine>()
        val extracted = mutableListOf<LyricLine>()
        for (line in main) {
            if (!seen.add(line.timeMs) && lines.size >= 2) {
                val translation = lines.removeAt(lines.lastIndex)
                if (translation.text.isNotBlank()) {
                    extracted += LyricLine(lines.last().timeMs, translation.text)
                }
            }
            lines += line
        }
        if (lines.size >= 2 && counts[lines.last().timeMs] == 1 && extracted.none { it.timeMs == lines[lines.lastIndex - 1].timeMs }) {
            val translation = lines.removeAt(lines.lastIndex)
            if (translation.text.isNotBlank()) {
                extracted += LyricLine(lines.last().timeMs, translation.text)
            }
        }
        return lines to extracted
    }

    fun cyclePlayMode() {
        plannedNextSongIndex = null
        musicPrefetchTriggeredFor = -1L
        mutableState.update { it.copy(playMode = it.playMode.next) }
    }

    fun togglePlayPause() {
        val current = mutableState.value
        when {
            current.phase == PlaybackPhase.Playing -> pause()
            current.content != null && current.phase == PlaybackPhase.Failed -> retryCurrent()
            current.content != null -> {
                onBeforeClaimPlayback()
                engine.play()
            }
        }
    }

    /**
     * Yields exclusive player ownership to novel read-aloud (1:1 with Android `PlaybackArbiter.claimNarration()`):
     * cancels pending resolves, settles listening-time debt, flushes local history, stops audio, and clears active
     * episode/song ownership so pausing narration never bounces back to stale audio.
     */
    fun stopForNarration() {
        val current = mutableState.value.content
        if (current == null && playJob?.isActive != true) return
        playbackRevision++
        playJob?.cancel()
        lyricJob?.cancel()
        dropEpisodePrefetch()
        dropMusicPrefetch()
        plannedNextSongIndex = null
        activeSongResolved = null
        activeSongConfirmed = false
        albumQueueAlbumId = null
        sleepTimer.cancel()
        engine.stop()
        if (current is SharedPlaybackContent.Episode) {
            graph.usage.recordPlaybackState(playing = false, buffering = false, speed = mutableState.value.speed.toDouble())
            scope.launch {
                runCatching {
                    graph.usage.observe(
                        playing = false,
                        buffering = false,
                        speed = mutableState.value.speed.toDouble(),
                        stateAlreadyRecorded = true,
                    )
                    graph.usage.settle()
                }
            }
        }
        scope.launch {
            runCatching { graph.listens.flush() }
            albumQueue.clear()
        }
        engine.updateSessionMetadata(null)
        mutableProgress.value = SharedPlaybackProgress()
        mutableState.update {
            SharedNowPlayingState(
                volume = it.volume,
                muted = it.muted,
                playMode = it.playMode,
            )
        }
    }

    fun pause() {
        engine.pause()
        val current = mutableState.value.content
        if (current is SharedPlaybackContent.Episode) {
            graph.usage.recordPlaybackState(playing = false, buffering = false, speed = mutableState.value.speed.toDouble())
            scope.launch {
                runCatching {
                    graph.usage.observe(
                        playing = false,
                        buffering = false,
                        speed = mutableState.value.speed.toDouble(),
                        stateAlreadyRecorded = true,
                    )
                }
            }
        }
    }

    fun retryCurrent() {
        val pos = mutableProgress.value.positionMs
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode ->
                playEpisode(current.album, current.track, current.queue, pos)
            is SharedPlaybackContent.Song ->
                playSong(current.item, current.queue, startPositionMs = pos)
            null -> Unit
        }
    }

    fun seekTo(positionMs: Long) {
        val maxDuration = mutableProgress.value.durationMs.takeIf { it > 0L } ?: mutableState.value.durationMs
        val clamped = if (maxDuration > 0L) positionMs.coerceIn(0L, maxDuration) else positionMs.coerceAtLeast(0L)
        graph.historyUploader.resetPositionAnchor()
        mutableProgress.value = SharedPlaybackProgress(positionMs = clamped, durationMs = maxDuration)
        engine.seekTo(clamped)
    }

    fun seekBySeconds(deltaSeconds: Int) {
        seekTo(mutableProgress.value.positionMs + deltaSeconds * 1_000L)
    }

    fun skipBackward15s() = seekBySeconds(-PlaybackSkipSeconds)

    fun skipForward15s() = seekBySeconds(PlaybackSkipSeconds)

    fun previous() {
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode -> {
                if (albumQueueAlbumId == current.album.id && mutableState.value.episodeQueue.items.isNotEmpty()) {
                    moveEpisodeInAlbumQueue(current, forward = false, fromAutoAdvance = false)
                } else if (current.index > 0) {
                    playEpisode(current.album, current.queue[current.index - 1], current.queue, 0L)
                }
            }
            is SharedPlaybackContent.Song -> {
                if (current.queue.size > 1) {
                    val prevIdx = if (current.index > 0) current.index - 1 else current.queue.lastIndex
                    playSong(current.queue[prevIdx], current.queue, startPositionMs = 0L)
                }
            }
            null -> Unit
        }
    }

    fun next() {
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode -> {
                if (albumQueueAlbumId == current.album.id && mutableState.value.episodeQueue.items.isNotEmpty()) {
                    moveEpisodeInAlbumQueue(current, forward = true, fromAutoAdvance = false)
                } else if (current.index + 1 < current.queue.size) {
                    playEpisode(current.album, current.queue[current.index + 1], current.queue, 0L)
                }
            }
            is SharedPlaybackContent.Song -> {
                if (current.queue.size > 1) {
                    val nextIdx = nextSongIndex(current.index, current.queue.size, mutableState.value.playMode, manual = true)
                    playSong(current.queue[nextIdx], current.queue, startPositionMs = 0L)
                }
            }
            null -> Unit
        }
    }

    /** Loads the next (`forward = true`) or previous (`forward = false`) 200-episode album page into the queue window. */
    fun loadMoreEpisodeQueue(forward: Boolean) {
        val current = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        if (albumQueueAlbumId != current.album.id) return
        scope.launch(Dispatchers.Main) {
            albumQueue.loadMore(forward = forward, onApplied = ::applyAlbumQueueChoice)
        }
    }

    /** Jumps the episode queue window directly to a 1-based 200-episode [page] without interrupting current playback. */
    fun jumpToEpisodePage(page: Int) {
        val current = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        if (albumQueueAlbumId != current.album.id) return
        scope.launch(Dispatchers.Main) {
            albumQueue.jumpToPage(page = page, onApplied = ::applyAlbumQueueChoice)
        }
    }

    /** Reloads the currently playing episode's 200-episode page if the user browsed to a distant segment. */
    fun locateCurrentEpisode() {
        val current = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        if (albumQueueAlbumId != current.album.id) return
        scope.launch(Dispatchers.Main) {
            albumQueue.locateTrack(track = current.track, onApplied = ::applyAlbumQueueChoice)
        }
    }

    /** Refreshes the tail of the active album queue to pick up newly published episodes. */
    fun checkNewEpisodes() {
        val current = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        if (albumQueueAlbumId != current.album.id) return
        scope.launch(Dispatchers.Main) {
            albumQueue.checkNewEpisodes(onApplied = ::applyAlbumQueueChoice)
        }
    }

    private fun hydrateAlbumQueue(album: Album, track: Track, rev: Long) {
        val albumId = album.id.trim()
        if (albumId.isEmpty() || albumId == track.id && track.albumId.isBlank()) {
            albumQueueAlbumId = null
            scope.launch(Dispatchers.Main) { albumQueue.clear() }
            return
        }
        scope.launch(Dispatchers.Main) {
            if (rev != playbackRevision) return@launch
            if (albumQueueAlbumId == albumId) {
                val inWindow = albumQueue.selectInWindow(track.id)
                if (inWindow != null) {
                    applyAlbumQueueChoice(inWindow.copy(keepLoaded = true), expectedRev = rev)
                    return@launch
                }
            }
            albumQueue.clear()
            albumQueueAlbumId = albumId
            albumQueue.readQueue(
                onApplied = { choice -> applyAlbumQueueChoice(choice, expectedRev = rev) },
            ) { credentials ->
                val detail = graph.album.detail(albumId)
                albumQueue.readChoice(
                    detail = detail,
                    trackId = track.id,
                    known = track,
                    credentials = credentials,
                    keepLoaded = true,
                    positionMs = null,
                )
            }
        }
    }

    private fun moveEpisodeInAlbumQueue(
        current: SharedPlaybackContent.Episode,
        forward: Boolean,
        fromAutoAdvance: Boolean,
    ) {
        scope.launch(Dispatchers.Main) {
            albumQueue.move(
                current = current.track,
                forward = forward,
                fromAutoAdvance = fromAutoAdvance,
                onBeforeMove = {},
                onApplied = { choice -> applyAlbumQueueChoice(choice, expectedRev = null) },
                onAutoAdvanceError = {},
                onNoAction = {
                    val nextIdx = if (forward) current.index + 1 else current.index - 1
                    if (nextIdx in current.queue.indices) {
                        playEpisode(current.album, current.queue[nextIdx], current.queue, 0L)
                    }
                },
            )
        }
    }

    private fun applyAlbumQueueChoice(choice: QueueChoice, expectedRev: Long? = null) {
        if (expectedRev != null && expectedRev != playbackRevision) return
        val active = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        val choiceAlbumId = choice.queue.detail.album.id
        if (active.album.id != choiceAlbumId) return
        val target = choice.target
        val currentId = target?.id ?: active.track.id
        albumQueueAlbumId = choiceAlbumId
        albumQueue.publishWindow(choice.queue, currentId, added = choice.added)
        val items = choice.queue.items
        val newIdx = items.indexOfFirst { it.id == currentId }
        if (target == null || (choice.keepLoaded && target.id == active.track.id)) {
            val resolvedTrack = if (newIdx >= 0) items[newIdx] else active.track
            mutableState.update { cur ->
                val ep = cur.content as? SharedPlaybackContent.Episode
                if (ep != null && ep.album.id == choiceAlbumId && ep.track.id == active.track.id) {
                    cur.copy(
                        content = ep.copy(
                            album = choice.queue.detail.album,
                            track = resolvedTrack,
                            queue = items,
                            index = newIdx,
                        ),
                    )
                } else cur
            }
        } else {
            playEpisode(
                album = choice.queue.detail.album,
                track = target,
                queue = items,
                startPositionMs = choice.positionMs ?: 0L,
            )
        }
    }

    fun playQueuedIndex(index: Int) {
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode -> {
                if (index in current.queue.indices) {
                    playEpisode(current.album, current.queue[index], current.queue, 0L)
                }
            }
            is SharedPlaybackContent.Song -> {
                if (index in current.queue.indices) {
                    playSong(current.queue[index], current.queue, startPositionMs = 0L)
                }
            }
            null -> Unit
        }
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(PlaybackMinSpeed, PlaybackMaxSpeed)
        engine.setSpeed(clamped)
        val current = mutableState.value.content
        if (current is SharedPlaybackContent.Episode) {
            graph.albumAudio.setSpeed(current.album.id, clamped)
            val playing = mutableState.value.phase == PlaybackPhase.Playing
            val buffering = mutableState.value.isBusy
            graph.usage.recordPlaybackState(playing = playing, buffering = buffering, speed = clamped.toDouble())
        }
        mutableState.update { it.copy(speed = clamped) }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        desiredVolume = clamped
        if (!mutableState.value.muted) {
            engine.setVolume(clamped)
        }
        val current = mutableState.value.content
        if (current is SharedPlaybackContent.Episode) {
            graph.albumAudio.setVolume(current.album.id, clamped)
        }
        mutableState.update { it.copy(volume = clamped) }
    }

    fun setMuted(muted: Boolean) {
        engine.setVolume(if (muted) 0f else desiredVolume)
        mutableState.update { it.copy(muted = muted) }
    }

    fun toggleMute() = setMuted(!mutableState.value.muted)

    fun setAlbumSkip(skip: AlbumSkip) {
        val current = mutableState.value.content as? SharedPlaybackContent.Episode ?: return
        val coerced = skip.coerced()
        graph.albumSkips.set(current.album.id, coerced)
        mutableState.update { it.copy(albumSkip = coerced) }
    }

    /**
     * Switches the active song's quality without interrupting playback if the requested quality isn't available.
     * Invokes [onResult] with `true` when switched, `false` when kept on the current quality.
     */
    fun switchSongQuality(quality: MusicQuality, onResult: ((Boolean) -> Unit)? = null) {
        val current = mutableState.value.content as? SharedPlaybackContent.Song ?: return
        if (current.qualityKey == quality.key) {
            onResult?.invoke(true)
            return
        }
        val wasPlaying = mutableState.value.isPlaying
        scope.launch(Dispatchers.Default) {
            val expectedScope = graph.musicSources.expectedResolverScope(current.item)
            val cachedPath = runCatching {
                graph.musicStreamCache.cachedFilePath(musicCacheKey(current.item, quality.key, expectedScope))
            }.getOrNull()
            val pos = mutableProgress.value.positionMs.coerceAtLeast(0L)
            if (cachedPath != null) {
                val activeNow = mutableState.value.content as? SharedPlaybackContent.Song
                if (activeNow == null || !activeNow.item.isSame(current.item)) return@launch
                val resolverPlatform = expectedScope.takeUnless { it == ResolverConfig.RouteOwn }
                activeSongResolved = null
                activeSongConfirmed = true
                mutableState.update { cur ->
                    val active = cur.content as? SharedPlaybackContent.Song
                    if (active != null && active.item.isSame(current.item)) {
                        cur.copy(
                            content = active.copy(
                                qualityKey = quality.key,
                                resolverPlatform = resolverPlatform,
                                resolverName = graph.musicSources.resolverDisplayName(expectedScope),
                                isCrossSource = false,
                            ),
                        )
                    } else cur
                }
                engine.prepare(AudioSourceSpec(uri = cachedPath, isLocalFile = true, startPositionMs = pos), autoPlay = wasPlaying)
                onResult?.invoke(true)
                return@launch
            }
            val resolved = runCatching {
                graph.musicSources.mediaSourceAcrossQualities(current.item, listOf(quality.key))
            }.getOrNull()
            if (resolved == null) {
                onResult?.invoke(false)
                return@launch
            }
            val (matchedQuality, mediaSource) = resolved
            val activeNow = mutableState.value.content as? SharedPlaybackContent.Song
            if (activeNow == null || !activeNow.item.isSame(current.item)) return@launch
            val scopeId = mediaSource.resolverPlatform ?: ResolverConfig.RouteOwn
            val cacheKey = musicCacheKey(current.item, matchedQuality, scopeId)
            val localPath = mediaSource.localPath
                ?.takeIf { it.isNotBlank() }
                ?: runCatching { graph.musicStreamCache.cachedFilePath(cacheKey) }.getOrNull()
            activeSongResolved = Triple(current.item, matchedQuality, mediaSource)
            activeSongConfirmed = false
            val sourceSpec = if (!localPath.isNullOrBlank()) {
                AudioSourceSpec(uri = localPath, isLocalFile = true, startPositionMs = pos)
            } else {
                AudioSourceSpec(
                    uri = mediaSource.url,
                    isLocalFile = false,
                    headers = mediaSource.headers,
                    cacheKey = cacheKey,
                    cacheBucket = AudioCacheBucket.Music,
                    startPositionMs = pos,
                )
            }
            mutableState.update { cur ->
                val active = cur.content as? SharedPlaybackContent.Song
                if (active != null && active.item.isSame(current.item)) {
                    cur.copy(
                        content = active.copy(
                            qualityKey = matchedQuality,
                            resolverPlatform = mediaSource.resolverPlatform,
                            resolverName = mediaSource.resolverName
                                ?: mediaSource.resolverPlatform?.let(graph.musicSources::resolverDisplayName),
                            isCrossSource = mediaSource.isCrossSource,
                        ),
                    )
                } else cur
            }
            engine.prepare(sourceSpec, autoPlay = wasPlaying)
            onResult?.invoke(true)
        }
    }

    /**
     * Switches the active song to a user-chosen resolver without dropping current playback if the new resolver fails,
     * matching Android `MusicPlayback.reloadCurrentSource`.
     */
    fun switchSongResolver(chosenResolver: String, onResult: ((Boolean) -> Unit)? = null) {
        val current = mutableState.value.content as? SharedPlaybackContent.Song ?: return
        val previousOverride = graph.musicSources.songResolverOverride(current.item.key)
        graph.musicSources.setSongResolverOverride(current.item.key, chosenResolver)
        val wasPlaying = mutableState.value.isPlaying || mutableState.value.phase == PlaybackPhase.Failed
        val startPos = mutableProgress.value.positionMs.coerceAtLeast(0L)
        val rev = playbackRevision
        scope.launch(Dispatchers.Default) {
            val quality = MusicQuality.fromKey(current.qualityKey) ?: graph.musicQuality.play.value
            val qualityKeys = graph.musicQuality.order(quality).map { it.key }
            val traceBuffer = mutableListOf<SourceAttemptTrace>()
            val resolved = runCatching {
                graph.musicSources.resolveAttempt(
                    song = current.item,
                    qualities = qualityKeys,
                    commitImmediately = false,
                    onProgress = { progress ->
                        if (rev == playbackRevision) {
                            mutableState.update { it.copy(resolveProgress = progress) }
                        }
                    },
                    onAttempt = { trace ->
                        traceBuffer += trace
                        if (rev == playbackRevision) {
                            mutableState.update { it.copy(resolveTrace = traceBuffer.toList()) }
                        }
                    },
                )
            }.getOrNull()
            if (rev != playbackRevision) return@launch
            if (resolved == null) {
                graph.musicSources.setSongResolverOverride(current.item.key, previousOverride)
                mutableState.update { it.copy(resolveProgress = null) }
                onResult?.invoke(false)
                return@launch
            }
            val (matchedQuality, mediaSource) = resolved
            val scopeId = mediaSource.resolverPlatform ?: ResolverConfig.RouteOwn
            val cacheKey = musicCacheKey(current.item, matchedQuality, scopeId)
            val localPath = mediaSource.localPath
                ?.takeIf { it.isNotBlank() }
                ?: runCatching { graph.musicStreamCache.cachedFilePath(cacheKey) }.getOrNull()
            activeSongResolved = Triple(current.item, matchedQuality, mediaSource)
            activeSongConfirmed = false
            val sourceSpec = if (!localPath.isNullOrBlank()) {
                AudioSourceSpec(uri = localPath, isLocalFile = true, startPositionMs = startPos)
            } else {
                AudioSourceSpec(
                    uri = mediaSource.url,
                    isLocalFile = false,
                    headers = mediaSource.headers,
                    cacheKey = cacheKey,
                    cacheBucket = AudioCacheBucket.Music,
                    startPositionMs = startPos,
                )
            }
            mutableState.update { cur ->
                val active = cur.content as? SharedPlaybackContent.Song
                if (active != null && active.item.isSame(current.item)) {
                    cur.copy(
                        content = active.copy(
                            qualityKey = matchedQuality,
                            resolverPlatform = mediaSource.resolverPlatform,
                            resolverName = mediaSource.resolverName
                                ?: mediaSource.resolverPlatform?.let(graph.musicSources::resolverDisplayName),
                            isCrossSource = mediaSource.isCrossSource,
                        ),
                        resolveProgress = null,
                        resolveTrace = traceBuffer.toList(),
                        errorCode = null,
                    )
                } else cur
            }
            engine.prepare(sourceSpec, autoPlay = wasPlaying)
            loadLyricsForSong(current.item, mediaSource.resolverPlatform)
            onResult?.invoke(true)
        }
    }

    fun reloadLyrics() {
        val current = mutableState.value.content as? SharedPlaybackContent.Song ?: return
        loadLyricsForSong(current.item, current.resolverPlatform)
    }

    fun removeFromQueue(index: Int) {
        plannedNextSongIndex = null
        episodePrefetchTriggeredFor = -1L
        musicPrefetchTriggeredFor = -1L
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode -> {
                if (index !in current.queue.indices) return
                val nextQueue = current.queue.toMutableList().apply { removeAt(index) }
                if (nextQueue.isEmpty()) {
                    clearQueue()
                    return
                }
                if (index == current.index) {
                    val nextIdx = index.coerceAtMost(nextQueue.lastIndex)
                    playEpisode(current.album, nextQueue[nextIdx], nextQueue, 0L)
                } else {
                    val nextIdx = if (index < current.index) current.index - 1 else current.index
                    mutableState.update {
                        it.copy(content = current.copy(queue = nextQueue, index = nextIdx))
                    }
                }
            }
            is SharedPlaybackContent.Song -> {
                if (index !in current.queue.indices) return
                val nextQueue = current.queue.toMutableList().apply { removeAt(index) }
                if (nextQueue.isEmpty()) {
                    clearQueue()
                    return
                }
                if (index == current.index) {
                    val nextIdx = index.coerceAtMost(nextQueue.lastIndex)
                    playSong(nextQueue[nextIdx], nextQueue, startPositionMs = 0L)
                } else {
                    val nextIdx = if (index < current.index) current.index - 1 else current.index
                    updateSavedSongQueue(nextQueue)
                    mutableState.update {
                        it.copy(content = current.copy(queue = nextQueue, index = nextIdx))
                    }
                }
            }
            null -> Unit
        }
    }

    fun moveQueueItem(from: Int, to: Int) {
        if (from == to) return
        plannedNextSongIndex = null
        episodePrefetchTriggeredFor = -1L
        musicPrefetchTriggeredFor = -1L
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode -> {
                if (from !in current.queue.indices || to !in current.queue.indices) return
                val nextQueue = current.queue.toMutableList()
                val moved = nextQueue.removeAt(from)
                nextQueue.add(to, moved)
                val newIdx = when {
                    current.index == from -> to
                    from < current.index && to >= current.index -> current.index - 1
                    from > current.index && to <= current.index -> current.index + 1
                    else -> current.index
                }
                mutableState.update { it.copy(content = current.copy(queue = nextQueue, index = newIdx)) }
            }
            is SharedPlaybackContent.Song -> {
                if (from !in current.queue.indices || to !in current.queue.indices) return
                val nextQueue = current.queue.toMutableList()
                val moved = nextQueue.removeAt(from)
                nextQueue.add(to, moved)
                val newIdx = when {
                    current.index == from -> to
                    from < current.index && to >= current.index -> current.index - 1
                    from > current.index && to <= current.index -> current.index + 1
                    else -> current.index
                }
                updateSavedSongQueue(nextQueue)
                mutableState.update { it.copy(content = current.copy(queue = nextQueue, index = newIdx)) }
            }
            null -> Unit
        }
    }

    private fun updateSavedSongQueue(nextQueue: List<MusicItem>) {
        if (nextQueue.size <= 1) {
            activeSongQueue = null
            return
        }
        val token = activeSongQueue?.token ?: "q:${currentTimeMillis()}:${Random.nextInt(100_000, 999_999)}"
        val updated = SongQueue(token = token, source = activeSongQueue?.source, songs = nextQueue)
        activeSongQueue = updated
        graph.listens.saveQueue(updated)
    }

    fun clearQueue() {
        playbackRevision++
        playJob?.cancel()
        lyricJob?.cancel()
        dropEpisodePrefetch()
        dropMusicPrefetch()
        albumQueueAlbumId = null
        scope.launch(Dispatchers.Main) { albumQueue.clear() }
        plannedNextSongIndex = null
        activeSongResolved = null
        activeSongConfirmed = false
        activeSongQueue = null
        activeEpisodeAuth = null
        graph.historyUploader.finishPlayback()
        engine.stop()
        scope.launch { runCatching { graph.usage.stopWatch() } }
        engine.updateSessionMetadata(null)
        mutableProgress.value = SharedPlaybackProgress()
        mutableState.update {
            it.copy(
                content = null,
                phase = PlaybackPhase.Idle,
                durationMs = 0L,
                episodeQueue = PlaybackQueueState(),
                lyrics = emptyList(),
                translations = emptyList(),
                resolveProgress = null,
                resolveTrace = emptyList(),
                errorCode = null,
            )
        }
    }

    /** Pauses playback and settles listening time before switching or removing a Ximalaya account. */
    suspend fun settleBeforeAccountMutation(identity: String? = null) {
        dropEpisodePrefetch()
        pause()
        runCatching { graph.usage.stopWatch() }
        if (identity != null) {
            runCatching { graph.usage.settleBeforeAccountChange(identity) }
        } else {
            runCatching { graph.usage.settle() }
        }
    }

    /** Deterministically stops playback, flushes local history, and settles usage ledger before exit. */
    suspend fun shutdown() {
        playbackRevision++
        playJob?.cancel()
        lyricJob?.cancel()
        dropEpisodePrefetch()
        dropMusicPrefetch()
        plannedNextSongIndex = null
        activeSongResolved = null
        activeSongConfirmed = false
        sleepTimer.cancel()
        pause()
        runCatching { graph.usage.stopWatch() }
        runCatching { graph.usage.settleForExit() }
        runCatching { graph.listens.flush() }
        engine.updateSessionMetadata(null)
    }

    private fun onEpisodeNaturalEnd(current: SharedPlaybackContent.Episode) {
        if (sleepTimer.consumeEpisodeEnd()) {
            pause()
            return
        }
        if (albumQueueAlbumId == current.album.id && mutableState.value.episodeQueue.items.isNotEmpty()) {
            moveEpisodeInAlbumQueue(current, forward = true, fromAutoAdvance = true)
        } else if (current.index + 1 < current.queue.size) {
            playEpisode(current.album, current.queue[current.index + 1], current.queue, 0L)
        }
    }

    private fun onSongNaturalEnd(current: SharedPlaybackContent.Song) {
        if (sleepTimer.consumeEpisodeEnd()) {
            pause()
            return
        }
        val mode = mutableState.value.playMode
        if (mode == MusicPlayMode.Single) {
            seekTo(0L)
            engine.play()
            handledEndedForId = null
            return
        }
        if (current.queue.size > 1) {
            val planned = plannedNextSongIndex?.takeIf { it in current.queue.indices && it != current.index }
            plannedNextSongIndex = null
            val nextIdx = planned ?: nextSongIndex(current.index, current.queue.size, mode, manual = false)
            playSong(current.queue[nextIdx], current.queue, startPositionMs = 0L)
        }
    }

    private fun musicCacheKey(song: MusicItem, qualityKey: String, resolverScope: String): String =
        "${song.key}:$qualityKey:$resolverScope"

    private fun dropEpisodePrefetch() {
        episodePrefetchJob?.cancel()
        episodePrefetchJob = null
        prefetchedEpisode = null
    }

    private fun dropMusicPrefetch() {
        musicPrefetchJob?.cancel()
        musicPrefetchJob = null
        prefetchedSong = null
    }

    /**
     * Prefetches the next audiobook episode's authorization and stream into [AppGraph.episodeStreamCache] once the
     * active episode reaches 90% or 30 s before its effective end (including outro skip), matching Android
     * `EpisodePrefetcher`. Never starts listening-time metering until playback actually switches to that episode.
     */
    private fun maybePrefetchNextEpisode(
        current: SharedPlaybackContent.Episode,
        positionMs: Long,
        durationMs: Long,
        skip: AlbumSkip,
    ) {
        val rev = playbackRevision
        if (episodePrefetchTriggeredFor == rev) return
        if (sleepTimer.state.value.atEpisodeEnd) return
        if (durationMs <= 0L) return
        val introMs = skip.introSeconds * 1_000L
        val outroMs = skip.outroSeconds * 1_000L
        val endingMs = if (outroMs > 0L && (introMs + outroMs) < durationMs) {
            (durationMs - outroMs).coerceAtLeast(0L)
        } else {
            durationMs
        }
        val triggerAt = minOf(
            (durationMs * EpisodePrefetchTriggerFraction).toLong(),
            (endingMs - EpisodePrefetchLeadMs).coerceAtLeast(0L),
        )
        if (positionMs < triggerAt) return
        episodePrefetchTriggeredFor = rev
        val nextTrack = if (current.index >= 0) {
            current.queue.getOrNull(current.index + 1)
        } else {
            albumQueue.neighbor(current.track.id, forward = true)
        }
        if (nextTrack == null) {
            // Crossing a 200-episode page boundary: load the next page ahead of episode completion.
            if (current.index >= 0 && albumQueueAlbumId == current.album.id && !mutableState.value.episodeQueue.reachedEnd) {
                loadMoreEpisodeQueue(forward = true)
            }
            return
        }
        if (graph.downloads.completedFilePath(nextTrack.id) != null) return
        dropEpisodePrefetch()
        val albumId = current.album.id
        episodePrefetchJob = scope.launch(Dispatchers.Default) {
            try {
                val credentials = graph.accounts.primaryCredentials()
                val auth = graph.playbackApi.resolve(
                    trackId = nextTrack.id,
                    credentials = credentials,
                    quota = graph.usage::queryQuota,
                )
                if (rev != playbackRevision) return@launch
                val url = auth.url?.takeIf { it.isNotBlank() } ?: return@launch
                prefetchedEpisode = PrefetchedEpisode(
                    albumId = albumId,
                    trackId = nextTrack.id,
                    credentialsIdentity = credentials?.identity,
                    auth = auth,
                    createdAtMs = currentTimeMillis(),
                )
                if (graph.episodeStreamCache.cachedFilePath(nextTrack.key) == null) {
                    graph.episodeStreamCache.fetchToCache(key = nextTrack.key, url = url)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Best-effort read-ahead optimization only.
            }
        }
    }

    /**
     * Prefetches the next song's resolved link and full audio into [AppGraph.musicStreamCache] at 90% progress,
     * matching Android `MusicPlayback.prefetchNext`. Skipped on single-track loop, stop-at-end timer, or when the
     * next song is already downloaded or cached on disk.
     */
    private fun maybePrefetchNextSong(
        current: SharedPlaybackContent.Song,
        positionMs: Long,
        durationMs: Long,
    ) {
        val rev = playbackRevision
        if (musicPrefetchTriggeredFor == rev) return
        if (durationMs <= 0L || positionMs < (durationMs * MusicPrefetchTriggerFraction).toLong()) return
        musicPrefetchTriggeredFor = rev
        val mode = mutableState.value.playMode
        if (mode == MusicPlayMode.Single || sleepTimer.state.value.atEpisodeEnd) return
        if (current.queue.size <= 1) return
        val nextIdx = nextSongIndex(current.index, current.queue.size, mode, manual = false)
        val nextSong = current.queue.getOrNull(nextIdx) ?: return
        if (nextSong.isSame(current.item)) return
        plannedNextSongIndex = nextIdx
        dropMusicPrefetch()
        musicPrefetchJob = scope.launch(Dispatchers.Default) {
            try {
                if (graph.downloads.completedSongFilePath(nextSong) != null) return@launch
                val quality = graph.musicQuality.play.value
                val qualityKeys = graph.musicQuality.order(quality).map { it.key }
                val expectedScope = graph.musicSources.expectedResolverScope(nextSong)
                val alreadyCached = qualityKeys.any { qKey ->
                    graph.musicStreamCache.cachedFilePath(musicCacheKey(nextSong, qKey, expectedScope)) != null
                }
                if (alreadyCached) return@launch
                val resolved = graph.musicSources.mediaSourceAcrossQualities(nextSong, qualityKeys) ?: return@launch
                if (rev != playbackRevision) return@launch
                val (matchedQuality, mediaSource) = resolved
                prefetchedSong = PrefetchedSong(
                    songKey = nextSong.key,
                    expectedScope = expectedScope,
                    qualityKey = matchedQuality,
                    source = mediaSource,
                    createdAtMs = currentTimeMillis(),
                )
                if (mediaSource.localPath.isNullOrBlank()) {
                    val scopeId = mediaSource.resolverPlatform ?: ResolverConfig.RouteOwn
                    val cacheKey = musicCacheKey(nextSong, matchedQuality, scopeId)
                    graph.musicStreamCache.fetchToCache(
                        key = cacheKey,
                        url = mediaSource.url,
                        headers = mediaSource.headers,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Best-effort read-ahead optimization only.
            }
        }
    }

    private companion object {
        const val EpisodePrefetchTriggerFraction = 0.9
        const val EpisodePrefetchLeadMs = 30_000L
        const val EpisodePrefetchTtlMs = 30 * 60_000L
        const val MusicPrefetchTriggerFraction = 0.9
        const val MusicPrefetchTtlMs = 10 * 60_000L
    }

    private data class PrefetchedEpisode(
        val albumId: String,
        val trackId: String,
        val credentialsIdentity: String?,
        val auth: PlaybackAuthorization,
        val createdAtMs: Long,
    )

    private data class PrefetchedSong(
        val songKey: String,
        val expectedScope: String,
        val qualityKey: String,
        val source: MediaSource,
        val createdAtMs: Long,
    )

    private fun nextSongIndex(currentIndex: Int, size: Int, mode: MusicPlayMode, manual: Boolean): Int {
        if (size <= 1) return 0
        if (mode == MusicPlayMode.Shuffle) {
            var candidate = Random.nextInt(size)
            if (candidate == currentIndex) candidate = (candidate + 1) % size
            return candidate
        }
        return if (!manual && mode == MusicPlayMode.Single) currentIndex else (currentIndex + 1) % size
    }

    private fun pushMediaMetadata(
        content: SharedPlaybackContent,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        speed: Float,
    ) {
        engine.updateSessionMetadata(
            PlatformMediaSessionMetadata(
                title = content.title,
                artist = content.subtitle,
                album = when (content) {
                    is SharedPlaybackContent.Episode -> content.album.title
                    is SharedPlaybackContent.Song -> content.item.album
                },
                artworkUrl = content.artworkUrl,
                durationMs = durationMs,
                positionMs = positionMs,
                isPlaying = isPlaying,
                playbackSpeed = speed,
            ),
        )
    }
}
