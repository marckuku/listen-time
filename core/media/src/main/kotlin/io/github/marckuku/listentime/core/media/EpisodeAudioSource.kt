package io.github.marckuku.listentime.core.media

import java.io.File

/**
 * Already-available audio for an episode, obtained without resolving a new paid link or charging listening time.
 */
sealed interface EpisodeAudioSource {
    data class LocalFile(val file: File) : EpisodeAudioSource
    data class CachedStream(val cacheKey: String, val url: String?) : EpisodeAudioSource
}
