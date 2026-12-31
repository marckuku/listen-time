package io.github.marckuku.listentime.core.media

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

const val OpenPlayerAction = "io.github.marckuku.listentime.OPEN_PLAYER"

interface PlaybackOwner {
    val playback: PlaybackController
    val music: MusicPlayback
    /** Decides which source holds the player, and what both the UI and the system session show. */
    val arbiter: PlaybackArbiter
    /** The cache episodes are read and written through; songs have a cache of their own. */
    val episodeCache: EpisodeMediaCache
}

/** Hosts the only ExoPlayer. The service stays foreground while media is playing. */
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var sessionPlayer: SessionPlayer
    private lateinit var session: MediaSession
    private val arbiter get() = (application as PlaybackOwner).arbiter
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        val cache = (application as PlaybackOwner).episodeCache
        player = createPlayer(this, cache)
        // Attach controllers BEFORE building MediaSession so PlaybackController/MusicPlayback mark
        // autoAdvancing and acquire TransitionWakeLock on STATE_ENDED before MediaSession sees it.
        arbiter.attach(player)
        sessionPlayer = SessionPlayer(player, arbiter)
        val builder = MediaSession.Builder(this, sessionPlayer)
        packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
            val openApp = PendingIntent.getActivity(
                this, 0, intent.setAction(OpenPlayerAction).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setSessionActivity(openApp)
        }
        session = builder.build()
        // What the session may do comes from the album, the queue and the holder rather than the player, so the session
        // is told whenever any of them changes.
        scope.launch { arbiter.commits.distinctUntilChanged().collect { sessionPlayer.refreshCommands() } }
    }

    // Media3 passes the async callback's flag to its notification manager after the legacy callback returns.
    override fun onUpdateNotificationAsync(session: MediaSession, startInForegroundRequired: Boolean) =
        super.onUpdateNotificationAsync(session, startInForegroundRequired || arbiter.isTransitioning())

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        if (controllerInfo.isTrusted || controllerInfo.packageName == packageName) session else null

    override fun onDestroy() {
        scope.cancel()
        arbiter.detach(player)
        session.release()
        player.release()
        super.onDestroy()
    }
}

/** A system client may control the selected episode, never install media or play before authorization. */
@UnstableApi
private class SessionPlayer(
    player: Player,
    private val arbiter: PlaybackArbiter,
) : ForwardingSimpleBasePlayer(player) {
    /** Last non-empty playlist held while transitioning so Media3 never sees an empty playlist with STATE_BUFFERING. */
    private var lastPlaylist: List<MediaItemData> = emptyList()

    override fun getState(): State {
        val now = arbiter.nowPlaying.value
        if (now.holder == PlaybackHolder.Narration && now.item != null) {
            lastPlaylist = emptyList()
            return narrationState(now, now.item)
        }
        val current = super.getState()
        if (current.playlist.isNotEmpty()) {
            lastPlaylist = current.playlist
        }
        val commands = Player.Commands.Builder()
        for (index in 0 until current.availableCommands.size()) {
            val command = current.availableCommands[index]
            if (command in SystemCommands) commands.add(command)
        }
        // The player holds one episode; the album decides what comes before and after it.
        commands.add(Player.COMMAND_SEEK_TO_PREVIOUS)
        commands.add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        if (arbiter.hasNext()) {
            commands.add(Player.COMMAND_SEEK_TO_NEXT)
            commands.add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        }
        val builder = current.buildUpon().setAvailableCommands(commands.build())
        // While auto-advancing or resolving the next episode/song, report BUFFERING + playWhenReady = true so
        // MediaSessionService stays foreground on a locked screen instead of calling stopForeground / stopSelf.
        if (arbiter.isTransitioning() && current.playerError == null) {
            val hasPlaylist = if (current.playlist.isNotEmpty()) {
                true
            } else if (lastPlaylist.isNotEmpty()) {
                builder.setPlaylist(lastPlaylist).setCurrentMediaItemIndex(0)
                true
            } else {
                false
            }
            if (hasPlaylist && (!current.playWhenReady || current.playbackState == Player.STATE_ENDED || current.playbackState == Player.STATE_IDLE)) {
                builder
                    .setPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
                    .setPlaybackState(Player.STATE_BUFFERING)
            }
        }
        return builder.build()
    }

    // Both TTS engines expose one estimated chapter timeline. Never expose an individual HTTP clip.
    private fun narrationState(now: NowPlaying, item: io.github.marckuku.listentime.core.model.PlaybackItem): State {
        val commands = Player.Commands.Builder()
            .addAll(Player.COMMAND_PLAY_PAUSE, Player.COMMAND_STOP, Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA, Player.COMMAND_GET_AUDIO_ATTRIBUTES)
        if (now.canSeek) commands.add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
        if (now.previous != null) commands.addAll(Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        if (now.next != null) commands.addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        val metadata = MediaMetadata.Builder().setTitle(item.title).setArtist(item.subtitle)
            .setArtworkUri(item.coverUrl?.let(android.net.Uri::parse)).build()
        val media = MediaItem.Builder().setMediaId(item.key).setMediaMetadata(metadata).build()
        val chapter = MediaItemData.Builder(item.key).setMediaItem(media).setMediaMetadata(metadata)
            .setIsSeekable(now.canSeek)
            .apply { if (now.durationMs > 0) setDurationUs(now.durationMs * 1000) }
            .build()
        return State.Builder().setAvailableCommands(commands.build())
            .setAudioAttributes(SpeechAttributes)
            .setPlaylist(listOf(chapter)).setCurrentMediaItemIndex(0)
            .setContentPositionMs(now.positionMs)
            .setPlayWhenReady(now.wantsToPlay, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(if (now.phase == PlaybackPhase.Preparing) Player.STATE_BUFFERING else Player.STATE_READY)
            .build()
    }

    /** Asks the session to read the state again. Forwarded player events do not cover a change in the album's queue. */
    fun refreshCommands() = invalidateState()

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) arbiter.play() else arbiter.pause()
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> arbiter.next()
            // Like a player's previous key: restart an episode that is under way, go back from its beginning.
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> arbiter.previous()
            else -> {
                if (arbiter.nowPlaying.value.holder != PlaybackHolder.Narration) {
                    return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
                }
                if (seekCommand == Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) arbiter.seekNarration(positionMs)
            }
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        arbiter.stop()
        return Futures.immediateVoidFuture()
    }

    private companion object {
        val SystemCommands = setOf(
            Player.COMMAND_PLAY_PAUSE, Player.COMMAND_STOP, Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
            Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA, Player.COMMAND_GET_AUDIO_ATTRIBUTES,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM, Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
            Player.COMMAND_SEEK_BACK, Player.COMMAND_SEEK_FORWARD,
        )
    }
}
