package io.github.marckuku.listentime.shared.playback

import io.github.marckuku.listentime.core.media.AudioCacheBucket
import io.github.marckuku.listentime.core.media.AudioSourceSpec
import io.github.marckuku.listentime.core.media.MusicPlayMode
import io.github.marckuku.listentime.core.media.MusicQuality
import io.github.marckuku.listentime.core.media.PlatformAudioEngine
import io.github.marckuku.listentime.core.media.PlatformMediaSessionMetadata
import io.github.marckuku.listentime.core.media.PlaybackMaxSpeed
import io.github.marckuku.listentime.core.media.PlaybackMinSpeed
import io.github.marckuku.listentime.core.media.PlaybackPhase
import io.github.marckuku.listentime.core.media.PlaybackSkipSeconds
import io.github.marckuku.listentime.core.media.SleepTimerController
import io.github.marckuku.listentime.core.media.SleepTimerState
import io.github.marckuku.listentime.core.model.Album
import io.github.marckuku.listentime.core.model.MusicItem
import io.github.marckuku.listentime.core.model.Track
import io.github.marckuku.listentime.core.model.XmlyException
import io.github.marckuku.listentime.core.plugin.LyricLine
import io.github.marckuku.listentime.core.plugin.parseLrc
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.WideDockState
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

/** Reactive cross-platform playback state rendered by [SharedWidePlaybackDock], player sheets, lyrics overlay, and OS trays. */
data class SharedNowPlayingState(
    val content: SharedPlaybackContent? = null,
    val phase: PlaybackPhase = PlaybackPhase.Idle,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val playMode: MusicPlayMode = MusicPlayMode.Queue,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val lyrics: List<LyricLine> = emptyList(),
    val translations: List<LyricLine> = emptyList(),
    val errorCode: String? = null,
) {
    val isActive: Boolean get() = content != null
    val isPlaying: Boolean get() = phase == PlaybackPhase.Playing
    val isBusy: Boolean get() = phase == PlaybackPhase.Preparing || phase == PlaybackPhase.Buffering

    val activeLyricIndex: Int get() = findActiveLyricIndex(lyrics, positionMs)
    val activeLyricLine: String
        get() = activeLyricIndex.takeIf { it in lyrics.indices }?.let { lyrics[it].text }.orEmpty()
    val activeTranslationLine: String
        get() {
            if (translations.isEmpty()) return ""
            val idx = findActiveLyricIndex(translations, positionMs)
            return idx.takeIf { it in translations.indices }?.let { translations[it].text }.orEmpty()
        }

    val canPrevious: Boolean
        get() = when (val current = content) {
            is SharedPlaybackContent.Episode -> current.index > 0
            is SharedPlaybackContent.Song -> current.queue.size > 1
            null -> false
        }

    val canNext: Boolean
        get() = when (val current = content) {
            is SharedPlaybackContent.Episode -> current.index in 0 until (current.queue.size - 1)
            is SharedPlaybackContent.Song -> current.queue.size > 1
            null -> false
        }

    fun toWideDockState(): WideDockState? {
        val current = content ?: return null
        val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        return WideDockState(
            title = current.title,
            subtitle = current.subtitle,
            isPlaying = isPlaying,
            isBusy = isBusy,
            progress = progress,
            positionMs = positionMs,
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

    val sleepTimer = SleepTimerController(
        readMinutes = { graph.sleepTimerStore.minutes() },
        saveMinutes = { graph.sleepTimerStore.setMinutes(it) },
        scope = scope,
        onExpire = { pause() },
    )

    private var playJob: Job? = null
    private var lyricJob: Job? = null
    private var lastObservedPhase: PlaybackPhase = PlaybackPhase.Idle
    private var lastReportedHistorySecond: Long = -1L
    private var handledEndedForId: String? = null

    init {
        scope.launch {
            sleepTimer.state.collect { timer ->
                mutableState.update { it.copy(sleepTimer = timer) }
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
                mutableState.update { cur ->
                    val nextPhase = if (cur.content == null && snap.phase == PlaybackPhase.Idle) PlaybackPhase.Idle else snap.phase
                    val nextError = when {
                        engineError != null -> engineError.code
                        nextPhase == PlaybackPhase.Playing || nextPhase == PlaybackPhase.Preparing || nextPhase == PlaybackPhase.Buffering -> null
                        else -> cur.errorCode
                    }
                    cur.copy(
                        phase = nextPhase,
                        positionMs = snap.positionMs,
                        durationMs = effectiveDuration,
                        speed = snap.speed,
                        volume = snap.volume,
                        errorCode = nextError,
                    )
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

                        val sec = snap.positionMs / 1_000L
                        if (snap.positionMs > 0L && sec != lastReportedHistorySecond && (sec % 5L == 0L || !isPlaying)) {
                            lastReportedHistorySecond = sec
                            graph.listens.observe(current.album, current.track, snap.positionMs, effectiveDuration)
                        }

                        pushMediaMetadata(current, isPlaying, snap.positionMs, effectiveDuration, snap.speed)

                        if (snap.phase == PlaybackPhase.Ended && handledEndedForId != current.track.id) {
                            handledEndedForId = current.track.id
                            onEpisodeNaturalEnd(current)
                        }
                    }

                    is SharedPlaybackContent.Song -> {
                        val isPlaying = snap.phase == PlaybackPhase.Playing
                        val sec = snap.positionMs / 1_000L
                        if (snap.positionMs > 0L && sec != lastReportedHistorySecond && (sec % 10L == 0L || !isPlaying)) {
                            lastReportedHistorySecond = sec
                            graph.listens.observeSong(current.item, null, null, snap.positionMs, effectiveDuration)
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

    /** Plays a Ximalaya episode, resolving offline downloads first and metering listening time strictly via [UsageLedger]. */
    fun playEpisode(
        album: Album,
        track: Track,
        queue: List<Track> = listOf(track),
        startPositionMs: Long = 0L,
    ) {
        val normalizedQueue = if (queue.any { it.id == track.id }) queue else listOf(track) + queue
        val idx = normalizedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playJob?.cancel()
        lyricJob?.cancel()
        handledEndedForId = null
        lastReportedHistorySecond = -1L
        lastObservedPhase = PlaybackPhase.Preparing

        val albumAudio = graph.albumAudio.get(album.id)
        val offlinePath = graph.downloads.completedFilePath(track.id)
        val content = SharedPlaybackContent.Episode(
            album = album,
            track = track,
            queue = normalizedQueue,
            index = idx,
            offline = offlinePath != null,
        )
        mutableState.update {
            it.copy(
                content = content,
                phase = PlaybackPhase.Preparing,
                positionMs = startPositionMs.coerceAtLeast(0L),
                durationMs = (track.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
                speed = albumAudio.speed,
                volume = albumAudio.volume,
                lyrics = emptyList(),
                translations = emptyList(),
                errorCode = null,
            )
        }

        playJob = scope.launch(Dispatchers.Default) {
            try {
                runCatching { graph.usage.stopWatch() }

                val sourceSpec = if (offlinePath != null) {
                    AudioSourceSpec(
                        uri = offlinePath,
                        isLocalFile = true,
                        startPositionMs = startPositionMs.coerceAtLeast(0L),
                    )
                } else {
                    val credentials = graph.accounts.primaryCredentials()
                    val auth = graph.playbackApi.resolve(
                        trackId = track.id,
                        credentials = credentials,
                        quota = graph.usage::queryQuota,
                    )
                    val streamUrl = auth.url ?: throw XmlyException("unavailable")
                    if (auth.requiresListeningTime && credentials != null) {
                        graph.usage.startWatch(
                            identity = credentials.identity,
                            trackId = track.id,
                            requiresReward = true,
                            prepaid = false,
                            speed = albumAudio.speed.toDouble(),
                        )
                    }
                    AudioSourceSpec(
                        uri = streamUrl,
                        isLocalFile = false,
                        cacheKey = track.key,
                        cacheBucket = AudioCacheBucket.Episode,
                        startPositionMs = startPositionMs.coerceAtLeast(0L),
                    )
                }

                engine.setSpeed(albumAudio.speed)
                engine.setVolume(albumAudio.volume)
                engine.prepare(sourceSpec, autoPlay = true)
                graph.listens.observe(
                    album,
                    track,
                    startPositionMs.coerceAtLeast(0L),
                    (track.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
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
        val normalizedQueue = if (queue.any { it.isSame(song) }) queue else listOf(song) + queue
        val idx = normalizedQueue.indexOfFirst { it.isSame(song) }.coerceAtLeast(0)
        playJob?.cancel()
        lyricJob?.cancel()
        handledEndedForId = null
        lastReportedHistorySecond = -1L
        lastObservedPhase = PlaybackPhase.Preparing

        val content = SharedPlaybackContent.Song(
            item = song,
            queue = normalizedQueue,
            index = idx,
        )
        mutableState.update {
            it.copy(
                content = content,
                phase = PlaybackPhase.Preparing,
                positionMs = startPositionMs.coerceAtLeast(0L),
                durationMs = (song.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
                lyrics = emptyList(),
                translations = emptyList(),
                errorCode = null,
            )
        }

        playJob = scope.launch(Dispatchers.Default) {
            try {
                // Stop any prior audiobook watch cleanly before switching to music; songs never bill listening time.
                runCatching { graph.usage.stopWatch() }

                val quality = preferredQuality ?: graph.musicQuality.play.value
                val qualityKeys = graph.musicQuality.order(quality).map { it.key }
                val resolved = graph.musicSources.mediaSourceAcrossQualities(song, qualityKeys)
                if (resolved == null) {
                    engine.stop()
                    mutableState.update { it.copy(phase = PlaybackPhase.Failed, errorCode = "plugin_source") }
                    return@launch
                }
                val (matchedQuality, mediaSource) = resolved
                val localPath = mediaSource.localPath
                val sourceSpec = if (!localPath.isNullOrBlank()) {
                    AudioSourceSpec(
                        uri = localPath,
                        isLocalFile = true,
                        startPositionMs = startPositionMs.coerceAtLeast(0L),
                    )
                } else {
                    AudioSourceSpec(
                        uri = mediaSource.url,
                        isLocalFile = false,
                        headers = mediaSource.headers,
                        cacheKey = "${song.key}:$matchedQuality",
                        cacheBucket = AudioCacheBucket.Music,
                        startPositionMs = startPositionMs.coerceAtLeast(0L),
                    )
                }

                mutableState.update { cur ->
                    val currentSong = cur.content as? SharedPlaybackContent.Song
                    if (currentSong != null && currentSong.item.isSame(song)) {
                        cur.copy(
                            content = currentSong.copy(
                                qualityKey = matchedQuality,
                                resolverPlatform = mediaSource.resolverPlatform,
                            ),
                        )
                    } else cur
                }

                engine.setSpeed(1f)
                engine.prepare(sourceSpec, autoPlay = true)
                runCatching { graph.musicSources.confirmPlayback(song, matchedQuality, mediaSource) }
                graph.listens.observeSong(
                    song,
                    null,
                    null,
                    startPositionMs.coerceAtLeast(0L),
                    (song.durationSeconds * 1000.0).toLong().coerceAtLeast(0L),
                )
                loadLyricsForSong(song, mediaSource.resolverPlatform)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                engine.stop()
                mutableState.update { it.copy(phase = PlaybackPhase.Failed, errorCode = "plugin_source") }
            }
        }
    }

    private fun loadLyricsForSong(song: MusicItem, resolverPlatform: String?) {
        lyricJob?.cancel()
        lyricJob = scope.launch(Dispatchers.Default) {
            val source = runCatching { graph.musicLyrics.lyric(song, resolverPlatform) }.getOrNull()
            if (source == null || source.isEmpty) return@launch
            val parsedMain = parseLrc(source.rawLrc)
            val parsedTrans = parseLrc(source.translation)
            mutableState.update { cur ->
                val active = cur.content as? SharedPlaybackContent.Song
                if (active != null && active.item.isSame(song)) {
                    cur.copy(lyrics = parsedMain, translations = parsedTrans)
                } else cur
            }
        }
    }

    fun cyclePlayMode() {
        mutableState.update { it.copy(playMode = it.playMode.next) }
    }

    fun togglePlayPause() {
        val current = mutableState.value
        when {
            current.phase == PlaybackPhase.Playing -> pause()
            current.content != null && current.phase == PlaybackPhase.Failed -> retryCurrent()
            current.content != null -> engine.play()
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
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode ->
                playEpisode(current.album, current.track, current.queue, mutableState.value.positionMs)
            is SharedPlaybackContent.Song ->
                playSong(current.item, current.queue, startPositionMs = mutableState.value.positionMs)
            null -> Unit
        }
    }

    fun seekTo(positionMs: Long) {
        val maxDuration = mutableState.value.durationMs
        val clamped = if (maxDuration > 0L) positionMs.coerceIn(0L, maxDuration) else positionMs.coerceAtLeast(0L)
        engine.seekTo(clamped)
    }

    fun seekBySeconds(deltaSeconds: Int) {
        seekTo(mutableState.value.positionMs + deltaSeconds * 1_000L)
    }

    fun skipBackward15s() = seekBySeconds(-PlaybackSkipSeconds)

    fun skipForward15s() = seekBySeconds(PlaybackSkipSeconds)

    fun previous() {
        when (val current = mutableState.value.content) {
            is SharedPlaybackContent.Episode -> {
                if (current.index > 0) {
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
                if (current.index + 1 < current.queue.size) {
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
        engine.setVolume(clamped)
        val current = mutableState.value.content
        if (current is SharedPlaybackContent.Episode) {
            graph.albumAudio.setVolume(current.album.id, clamped)
        }
        mutableState.update { it.copy(volume = clamped) }
    }

    /** Pauses playback and settles listening time before switching or removing a Ximalaya account. */
    suspend fun settleBeforeAccountMutation(identity: String? = null) {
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
        playJob?.cancel()
        lyricJob?.cancel()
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
        if (current.index + 1 < current.queue.size) {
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
            val nextIdx = nextSongIndex(current.index, current.queue.size, mode, manual = false)
            playSong(current.queue[nextIdx], current.queue, startPositionMs = 0L)
        }
    }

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
