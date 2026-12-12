package io.github.marckuku.listentime.core.speech

import kotlinx.serialization.Serializable

/** One timestamped line produced by on-device speech recognition. */
@Serializable
data class TranscriptCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

/** On-device transcript persisted for one episode. */
@Serializable
data class GeneratedTranscript(
    val trackId: String,
    val albumId: String,
    val cues: List<TranscriptCue>,
    val updatedAtMs: Long,
    val complete: Boolean = true,
)

/** Preferred third-person pronoun for a glossary term when resolving ambiguous Chinese "ta" (他/她/它). */
@Serializable
enum class GlossaryPronoun {
    None,
    He,
    She,
    It,
}

/**
 * One proper noun (character name, cultivation art, place name) configured for an album.
 *
 * [term] is the preferred spelling. [aliases] holds explicit misrecognitions mapped directly to [term].
 * When [strict] is true, 2-character terms also replace homophones that collide with common words.
 * [pronoun] optionally hints whether references to this term should use 他 / 她 / 它.
 */
@Serializable
data class GlossaryEntry(
    val term: String,
    val aliases: List<String> = emptyList(),
    val strict: Boolean = false,
    val pronoun: GlossaryPronoun = GlossaryPronoun.None,
)

/** All custom proper-noun rules saved for one album. */
@Serializable
data class AlbumGlossary(
    val albumId: String,
    val albumTitle: String = "",
    val entries: List<GlossaryEntry> = emptyList(),
    val updatedAtMs: Long = 0L,
)

enum class ModelError {
    Network,
    Checksum,
    Storage,
    Unknown,
}

sealed interface ModelDownloadState {
    data object NotInstalled : ModelDownloadState
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : ModelDownloadState {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class Ready(val sizeBytes: Long) : ModelDownloadState
    data class Failed(val error: ModelError) : ModelDownloadState
}
