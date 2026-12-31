package io.github.marckuku.listentime.core.media

import kotlinx.coroutines.flow.StateFlow

/** Separates audiobook and music stream caches so cache limits and clearing never cross-contaminate. */
enum class AudioCacheBucket {
    Episode,
    Music,
}

/** Content audio source passed to a platform native player engine (Media3 / AVPlayer / libmpv). */
data class AudioSourceSpec(
    val uri: String,
    val isLocalFile: Boolean = false,
    val headers: Map<String, String> = emptyMap(),
    val cacheKey: String? = null,
    val cacheBucket: AudioCacheBucket = AudioCacheBucket.Episode,
    val startPositionMs: Long = 0L,
)

/** Metadata pushed to OS media controls (Android MediaSession / macOS & iOS NowPlaying / Windows SMTC / Linux MPRIS2). */
data class PlatformMediaSessionMetadata(
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1f,
)

/** Normalized error signal raised by any native audio backend. */
data class AudioEngineError(
    val code: String,
    val httpStatus: Int? = null,
    val message: String? = null,
)

/** Observable snapshot published by a [PlatformAudioEngine]. */
data class AudioEngineSnapshot(
    val phase: PlaybackPhase = PlaybackPhase.Idle,
    val playWhenReady: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val lastError: AudioEngineError? = null,
)

/**
 * Platform-native audio playback contract implemented per OS:
 * - Android: Media3 ExoPlayer (`AndroidAudioEngine`)
 * - macOS / iOS: `AVQueuePlayer` + `AVAssetResourceLoaderDelegate`
 * - Windows / Linux: `libmpv`
 */
interface PlatformAudioEngine {
    val snapshot: StateFlow<AudioEngineSnapshot>

    fun prepare(source: AudioSourceSpec, autoPlay: Boolean)
    fun play()
    fun pause()
    fun stop()
    fun seekTo(positionMs: Long)
    fun setSpeed(speed: Float)
    fun setVolume(volume: Float)
    fun updateSessionMetadata(metadata: PlatformMediaSessionMetadata?) {}
    fun release()
}
