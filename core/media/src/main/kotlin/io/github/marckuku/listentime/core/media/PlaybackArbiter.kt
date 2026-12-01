package io.github.marckuku.listentime.core.media

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.annotation.MainThread
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import io.github.marckuku.listentime.core.model.ContentKind
import io.github.marckuku.listentime.core.model.Playable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Which kind of content holds the player; [None] while nothing has asked for it yet. */
enum class PlaybackHolder { None, Episode, Song }

/**
 * Everything the mini player, the full player and the system notification show, from one place: whichever kind holds
 * the player is the only one in it, so the three of them cannot disagree about what is playing.
 */
data class NowPlaying(
    val item: Playable? = null,
    val holder: PlaybackHolder = PlaybackHolder.None,
    val phase: PlaybackPhase = PlaybackPhase.Idle,
    val wantsToPlay: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val canSeek: Boolean = false,
    val errorCode: String? = null,
    /** 听书 is still reading an album's queue, so the play key has nothing to toggle yet. */
    val isLoadingQueue: Boolean = false,
    /**
     * What the keys would move to, so the mini player can show the neighbour under the listener's finger before the
     * next episode or song is really there. Null where it is not known, an album's next page being the usual case.
     */
    val previous: Playable? = null,
    val next: Playable? = null,
) {
    val kind: ContentKind? get() = item?.kind
    val active: Boolean get() = item != null
}

/** From where a previous episode or song starts again instead of going back, as the system's player keys do. */
const val PlaybackRestartThresholdMs = 3_000L

/**
 * Owns the one player 听书 and 音乐 share, and answers for both of them: which of the two is playing, what the mini
 * player and the notification show, and what the keys do. Each side keeps its own queue and its own rules; only the
 * turn at the player and the published state are decided here.
 */
@MainThread
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackArbiter(
    context: Context,
    private val episodes: PlaybackController,
    private val songs: MusicPlayback,
    private val cache: EpisodeMediaCache,
) {
    private val appContext = context.applicationContext
    private val lastPlayed = PlaybackKindStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watchJob: Job? = null
    private val mutableNow = MutableStateFlow(NowPlaying())
    /** What is playing, whichever kind it is: the only state the UI and the system session read. */
    val nowPlaying: StateFlow<NowPlaying> = mutableNow.asStateFlow()

    /** Each side says so when it starts, so a launch shows the kind that was heard last. */
    private fun remember(kind: ContentKind) = lastPlayed.set(kind)

    init {
        // The hand-over both ways: whichever starts stops the other before it touches the player, and is what the next
        // launch shows even when both brought a queue back.
        songs.stopEpisodes = {
            remember(ContentKind.Song)
            episodes.stopForSong()
        }
        episodes.stopMusic = {
            remember(ContentKind.Episode)
            songs.stopForEpisode()
        }
        scope.launch {
            combine(episodes.state, songs.state, episodes.queue, songs.queue, lastPlayed.last) { episode, song, queue, songQueue, last ->
                val songLoaded = song.song != null
                val episodeLoaded = episode.selection != null
                when {
                    // Starting either side stops the other, so only one is loaded once one of them plays. A song that
                    // is loaded without the other having stopped is the one the listener last heard.
                    songLoaded && (!episodeLoaded || last != ContentKind.Episode) -> NowPlaying(
                        item = Playable.Song(song.song), holder = PlaybackHolder.Song, phase = song.phase,
                        wantsToPlay = song.wantsToPlay, positionMs = song.positionMs, durationMs = song.durationMs,
                        canSeek = true, errorCode = song.errorCode,
                        previous = songNeighbour(songQueue, step = -1),
                        next = songNeighbour(songQueue, step = 1),
                    )
                    episodeLoaded -> NowPlaying(
                        item = episode.selection, holder = PlaybackHolder.Episode, phase = episode.phase,
                        wantsToPlay = episode.wantsToPlay, positionMs = episode.positionMs, durationMs = episode.durationMs,
                        canSeek = episode.canSeek, errorCode = episode.errorCode, isLoadingQueue = queue.isLoading,
                        previous = episodeNeighbour(episode.selection, queue, step = -1),
                        next = episodeNeighbour(episode.selection, queue, step = 1),
                    )
                    else -> NowPlaying()
                }
            }.collect { mutableNow.value = it }
        }
    }

    /** A song one step away in the queue, wrapping as the queue itself does when a song ends. */
    private fun songNeighbour(queue: MusicQueueState, step: Int): Playable? {
        val items = queue.items
        val index = queue.currentKey?.let { key -> items.indexOfFirst { it.key == key } } ?: -1
        if (index < 0 || items.size < 2) return null
        val size = items.size
        return Playable.Song(items[((index + step) % size + size) % size])
    }

    /** An episode one step away in the album's queue; it does not wrap, an album starting and ending where it does. */
    private fun episodeNeighbour(selection: Playable.Episode, queue: PlaybackQueueState, step: Int): Playable? {
        val index = queue.items.indexOfFirst { it.id == selection.track.id }
        if (index < 0) return null
        return queue.items.getOrNull(index + step)?.let { track -> Playable.Episode(track, selection.album) }
    }

    /** The one player is attached here, so both kinds see it come and go together. */
    internal fun attach(player: ExoPlayer) {
        episodes.attach(player, cacheSourceFactory(appContext, audioDataSource(), cache))
        songs.attach(player)
        watch(player)
    }

    internal fun detach(player: ExoPlayer) {
        watchJob?.cancel()
        watchJob = null
        songs.detach(player)
        episodes.detach(player)
    }

    /**
     * Debug builds only: both kinds write to one player, so a media item belonging to the other one means the player and
     * what the app shows have parted ways. Nothing is corrected here; the log is what says it happened.
     */
    private fun watch(player: ExoPlayer) {
        if ((appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) == 0) return
        watchJob?.cancel()
        watchJob = scope.launch {
            while (true) {
                delay(2_000)
                val now = mutableNow.value
                if (now.phase == PlaybackPhase.Idle || now.phase == PlaybackPhase.Preparing) continue
                val id = runCatching { player.currentMediaItem?.mediaId }.getOrNull() ?: continue
                val holds = when (now.holder) {
                    PlaybackHolder.Song -> id.startsWith(SongMediaId)
                    PlaybackHolder.Episode -> id.toLongOrNull() != null
                    PlaybackHolder.None -> false
                }
                if (!holds) Log.e(Tag, "the player holds $id while ${now.holder} is shown")
            }
        }
    }

    fun toggle() {
        if (songAvailable()) songs.toggle() else episodes.toggle()
    }

    fun play() {
        if (songAvailable()) songs.resume() else episodes.resume()
    }

    fun pause() {
        if (songAvailable()) songs.pause() else episodes.pause()
    }

    /** The system's stop: 听书 puts the episode away keeping its progress, a song stays where it was left. */
    fun stop() {
        if (songAvailable()) songs.pause() else episodes.stop()
    }

    fun next() {
        if (songHolds()) songs.next() else episodes.nextEpisode()
    }

    /**
     * The previous item itself, for the mini player: a listener who swiped back has already seen what it holds, so it
     * goes back rather than starting the current one again as the system's previous key does.
     */
    fun previousItem() {
        if (songHolds()) songs.previous() else episodes.previousEpisode()
    }

    /** The previous key of a player: one that is under way starts again, one that has not begun goes back. */
    fun previous() {
        if (songHolds()) {
            if (songs.state.value.positionMs > PlaybackRestartThresholdMs) songs.seekTo(0) else songs.previous()
        } else {
            if (episodes.state.value.positionMs > PlaybackRestartThresholdMs) episodes.seekTo(0) else episodes.previousEpisode()
        }
    }

    fun seekToStart() {
        if (songHolds()) songs.seekTo(0) else episodes.seekTo(0)
    }

    /** Whether a next episode or song exists, which the album and the queue decide rather than the player. */
    fun hasNext(): Boolean = if (songHolds()) songs.queue.value.items.isNotEmpty() else episodes.queue.value.hasNext

    /** Whether a next episode or song exists, and which kind the session is keyed on, as they change. */
    internal val commits: Flow<Pair<Boolean, PlaybackHolder>> =
        combine(nowPlaying, songs.queue, episodes.queue) { now, songQueue, episodeQueue ->
            val next = if (now.holder == PlaybackHolder.Song) songQueue.items.isNotEmpty() else episodeQueue.hasNext
            next to now.holder
        }

    /** Whether a song is what the mini player shows, not merely one that was brought back and is waiting its turn. */
    private fun songHolds(): Boolean = nowPlaying.value.holder == PlaybackHolder.Song

    /**
     * The play and stop keys go to a song that is shown or brought back, since starting it is how it becomes what is
     * shown again.
     */
    private fun songAvailable() = songHolds() || (nowPlaying.value.holder == PlaybackHolder.None && songs.state.value.song != null)

    private companion object {
        const val Tag = "PlaybackArbiter"
        /** The prefix [MusicPlayback] gives its media items; an episode's id is its request number. */
        const val SongMediaId = "song:"
    }
}
