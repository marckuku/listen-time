package io.github.marckuku.listentime.shared.playback

import io.github.marckuku.listentime.core.media.AudioSourceSpec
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
import io.github.marckuku.listentime.shared.AppGraph
import io.github.marckuku.listentime.shared.WideDockState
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
    ) : SharedPlaybackContent {
        override val title: String get() = item.title
        override val subtitle: String get() = item.artist
        override val artworkUrl: String? get() = item.artwork
    }
}

/** Reactive cross-platform playback state rendered by [SharedWidePlaybackDock], player sheets, and OS trays. */
data class SharedNowPlayingState(
    val content: SharedPlaybackContent? = null,
    val phase: PlaybackPhase = PlaybackPhase.Idle,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val errorCode: String? = null,
) {
    val isActive: Boolean get() = content != null
    val isPlaying: Boolean get() = phase == PlaybackPhase.Playing
    val isBusy: Boolean get() = phase == PlaybackPhase.Preparing || phase == PlaybackPhase.Buffering

    val canPrevious: Boolean
        get() = when (val current = content) {
            is SharedPlaybackContent.Episode -> current.index > 0
            is SharedPlaybackContent.Song -> current.index > 0
            null -> false
        }

    val canNext: Boolean
        get() = when (val current = content) {
            is SharedPlaybackContent.Episode -> current.index in 0 until (current.queue.size - 1)
            is SharedPlaybackContent.Song -> current.index in 0 until (current.queue.size - 1)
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
 * `ListenHistoryStore`, `SleepTimerController`, `DownloadManager`) to any [PlatformAudioEngine].
 *
 * Red-line invariants enforced:
 * - Listening-time metering (`UsageLedger`) applies strictly to Ximalaya online episodes; offline episodes and music
 *   never touch `UsageLedger`.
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
                        else -> mutableState.value.durationMs
                    }
                mutableState.update { cur ->
                    cur.copy(
                        phase = if (cur.content == null && snap.phase == PlaybackPhase.Idle) PlaybackPhase.Idle else snap.phase,
                        positionMs = snap.positionMs,
                        durationMs = effectiveDuration,
                        speed = snap.speed,
                        volume = snap.volume,
                        errorCode = snap.lastError?.code ?: cur.errorCode,
                    )
                }

                if (current is SharedPlaybackContent.Episode) {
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
                    if (snap.positionMs > 0L && (sec != lastReportedHistorySecond && (sec % 5L == 0L || !isPlaying))) {
                        lastReportedHistorySecond = sec
                        graph.listens.observe(current.album, current.track, snap.positionMs, effectiveDuration)
                    }

                    pushMediaMetadata(current, snap.phase == PlaybackPhase.Playing, snap.positionMs, effectiveDuration, snap.speed)

                    if (snap.phase == PlaybackPhase.Ended && handledEndedForId != current.track.id) {
                        handledEndedForId = current.track.id
                        onEpisodeNaturalEnd(current)
                    }
                } else if (current is SharedPlaybackContent.Song) {
                    pushMediaMetadata(current, snap.phase == PlaybackPhase.Playing, snap.positionMs, effectiveDuration, snap.speed)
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
                errorCode = null,
            )
        }

        playJob = scope.launch(Dispatchers.Default) {
            try {
                // Always stop any prior watch before switching tracks so no debt leaks across episodes.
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
        val current = mutableState.value.content ?: return
        if (current is SharedPlaybackContent.Episode) {
            playEpisode(current.album, current.track, current.queue, mutableState.value.positionMs)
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
        val current = mutableState.value.content ?: return
        if (current is SharedPlaybackContent.Episode && current.index > 0) {
            playEpisode(current.album, current.queue[current.index - 1], current.queue, 0L)
        }
    }

    fun next() {
        val current = mutableState.value.content ?: return
        if (current is SharedPlaybackContent.Episode && current.index + 1 < current.queue.size) {
            playEpisode(current.album, current.queue[current.index + 1], current.queue, 0L)
        }
    }

    fun playQueuedIndex(index: Int) {
        val current = mutableState.value.content ?: return
        if (current is SharedPlaybackContent.Episode && index in current.queue.indices) {
            playEpisode(current.album, current.queue[index], current.queue, 0L)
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
                album = if (content is SharedPlaybackContent.Episode) content.album.title else "",
                artworkUrl = content.artworkUrl,
                durationMs = durationMs,
                positionMs = positionMs,
                isPlaying = isPlaying,
                playbackSpeed = speed,
            ),
        )
    }
}
