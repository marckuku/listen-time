package io.github.marckuku.listentime.core.media

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.github.marckuku.listentime.core.account.AccountRepository
import io.github.marckuku.listentime.core.data.AndroidSharedPreferencesStore
import io.github.marckuku.listentime.core.protocol.XmlyHistory
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Android Context factory shims preserving 100% zero-migration paths & SharedPreferences names.

fun AlbumAudioStore(context: Context): AlbumAudioStore =
    AlbumAudioStore(AndroidSharedPreferencesStore(context.applicationContext.getSharedPreferences("album-audio", Context.MODE_PRIVATE)))

fun AlbumSkipStore(context: Context): AlbumSkipStore =
    AlbumSkipStore(AndroidSharedPreferencesStore(context.applicationContext.getSharedPreferences("album-skip", Context.MODE_PRIVATE)))

internal fun PlaybackKindStore(context: Context): PlaybackKindStore =
    PlaybackKindStore(AndroidSharedPreferencesStore(context.applicationContext.getSharedPreferences("playback-kind", Context.MODE_PRIVATE)))

fun SleepTimerStore(context: Context): SleepTimerStore =
    SleepTimerStore(AndroidSharedPreferencesStore(context.applicationContext.getSharedPreferences("sleep-timer", Context.MODE_PRIVATE)))

fun MusicQualitySettings(context: Context): MusicQualitySettings =
    MusicQualitySettings(AndroidSharedPreferencesStore(context.applicationContext.getSharedPreferences("music-quality", Context.MODE_PRIVATE)))

internal fun MusicSessionStore(context: Context): MusicSessionStore = MusicSessionStore(
    noBackupDir = context.applicationContext.noBackupFilesDir.absolutePath,
    preferences = AndroidSharedPreferencesStore(context.applicationContext.getSharedPreferences("music-playback", Context.MODE_PRIVATE)),
)

fun PlaybackSessionStore(context: Context): PlaybackSessionStore =
    PlaybackSessionStore(context.applicationContext.noBackupFilesDir.absolutePath)

fun MusicLibrary(context: Context): MusicLibrary =
    MusicLibrary(context.applicationContext.filesDir.absolutePath)

fun PlaybackProgressStore(context: Context): PlaybackProgressStore =
    PlaybackProgressStore(context.applicationContext.noBackupFilesDir.absolutePath)

internal fun HistoryUploadStore(context: Context): HistoryUploadStore =
    HistoryUploadStore(context.applicationContext.noBackupFilesDir.absolutePath)

fun HistoryUploader(context: Context, accounts: AccountRepository, history: XmlyHistory): HistoryUploader =
    HistoryUploader(
        databasesDir = context.applicationContext.noBackupFilesDir.absolutePath,
        accounts = accounts,
        history = history,
        clock = System::currentTimeMillis,
        elapsed = SystemClock::elapsedRealtime,
    )

fun PlaybackBookmarkStore(context: Context): PlaybackBookmarkStore =
    PlaybackBookmarkStore(context.applicationContext.noBackupFilesDir.absolutePath)

fun ListenHistoryStore(context: Context): ListenHistoryStore =
    ListenHistoryStore(
        databasesDir = context.applicationContext.noBackupFilesDir.absolutePath,
        clock = System::currentTimeMillis,
        elapsed = SystemClock::elapsedRealtime,
    )

// File compatibility shims for Android callers.

fun EpisodeAudioSource.LocalFile(file: File): EpisodeAudioSource.LocalFile =
    EpisodeAudioSource.LocalFile(file.absolutePath)

val EpisodeAudioSource.LocalFile.file: File
    get() = File(path)

fun ResolvedSong(
    url: String,
    headers: Map<String, String> = emptyMap(),
    localFile: File?,
    cached: Boolean = false,
    resolverPlatform: String? = null,
    resolverName: String? = null,
    isCrossSource: Boolean = false,
): ResolvedSong = ResolvedSong(
    url = url,
    headers = headers,
    localPath = localFile?.absolutePath,
    cached = cached,
    resolverPlatform = resolverPlatform,
    resolverName = resolverName,
    isCrossSource = isCrossSource,
)

val ResolvedSong.localFile: File?
    get() = localPath?.let(::File)

/**
 * Android [PlatformAudioEngine] adapter wrapping an existing Media3 [ExoPlayer] instance.
 * Bridges the cross-platform playback contract to Android's native Media3 runtime.
 */
class AndroidAudioEngine(private val player: ExoPlayer) : PlatformAudioEngine {
    private val mutableSnapshot = MutableStateFlow(readSnapshot())
    override val snapshot: StateFlow<AudioEngineSnapshot> = mutableSnapshot.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            mutableSnapshot.value = readSnapshot()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            mutableSnapshot.value = readSnapshot()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            mutableSnapshot.value = readSnapshot()
        }

        override fun onPlayerError(error: PlaybackException) {
            mutableSnapshot.value = readSnapshot(
                lastError = AudioEngineError(code = error.errorCodeName, message = error.message),
            )
        }
    }

    init {
        player.addListener(listener)
    }

    override fun prepare(source: AudioSourceSpec, autoPlay: Boolean) {
        val uri = if (source.isLocalFile) Uri.fromFile(File(source.uri)) else Uri.parse(source.uri)
        val item = MediaItem.Builder().setUri(uri).apply {
            source.cacheKey?.let(::setCustomCacheKey)
        }.build()
        player.setMediaItem(item, source.startPositionMs)
        player.playWhenReady = autoPlay
        player.prepare()
        mutableSnapshot.value = readSnapshot()
    }

    override fun play() {
        player.playWhenReady = true
        player.play()
        mutableSnapshot.value = readSnapshot()
    }

    override fun pause() {
        player.playWhenReady = false
        player.pause()
        mutableSnapshot.value = readSnapshot()
    }

    override fun stop() {
        player.stop()
        player.clearMediaItems()
        mutableSnapshot.value = readSnapshot()
    }

    override fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
        mutableSnapshot.value = readSnapshot()
    }

    override fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed.coerceIn(PlaybackMinSpeed, PlaybackMaxSpeed))
        mutableSnapshot.value = readSnapshot()
    }

    override fun setVolume(volume: Float) {
        player.volume = volume.coerceIn(0f, 1f)
        mutableSnapshot.value = readSnapshot()
    }

    override fun release() {
        player.removeListener(listener)
    }

    private fun readSnapshot(lastError: AudioEngineError? = null): AudioEngineSnapshot {
        val phase = when {
            lastError != null || player.playerError != null -> PlaybackPhase.Failed
            player.playbackState == Player.STATE_BUFFERING -> PlaybackPhase.Buffering
            player.playbackState == Player.STATE_ENDED -> PlaybackPhase.Ended
            player.playbackState == Player.STATE_READY && player.playWhenReady -> PlaybackPhase.Playing
            player.playbackState == Player.STATE_READY -> PlaybackPhase.Paused
            else -> PlaybackPhase.Idle
        }
        return AudioEngineSnapshot(
            phase = phase,
            playWhenReady = player.playWhenReady,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.coerceAtLeast(0L),
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L),
            speed = player.playbackParameters.speed,
            volume = player.volume,
            lastError = lastError,
        )
    }
}
