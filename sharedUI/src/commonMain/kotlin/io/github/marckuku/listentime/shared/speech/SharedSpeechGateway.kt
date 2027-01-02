package io.github.marckuku.listentime.shared.speech

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.data.AppDirectories
import io.github.marckuku.listentime.core.data.KeyValueStoreFactory
import io.github.marckuku.listentime.core.speech.AlbumGlossary
import io.github.marckuku.listentime.core.speech.EpisodeTranscriptionState
import io.github.marckuku.listentime.core.speech.GeneratedTranscript
import io.github.marckuku.listentime.core.speech.GlossaryEntry
import io.github.marckuku.listentime.core.speech.GlossaryExtractState
import io.github.marckuku.listentime.core.speech.GlossaryPronoun
import io.github.marckuku.listentime.core.speech.ModelDownloadState
import io.github.marckuku.listentime.core.speech.TranscriptRefineState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Cross-platform facade over local on-device ASR model management, episode transcription,
 * per-album glossaries, and LLM transcript refinement.
 */
interface SharedSpeechGateway {
    val supported: Boolean
    val modelState: StateFlow<ModelDownloadState>
    val packSizeBytes: Long
    val autoTranscribe: StateFlow<Boolean>
    val states: StateFlow<Map<String, EpisodeTranscriptionState>>
    val refiningStates: StateFlow<Map<String, TranscriptRefineState>>
    val glossaryExtractStates: StateFlow<Map<String, GlossaryExtractState>>
    val glossaries: StateFlow<Map<String, AlbumGlossary>>

    fun exportGlossaries(): List<AlbumGlossary>
    fun replaceGlossaries(glossaries: List<AlbumGlossary>)

    fun isModelInstalled(): Boolean
    fun startModelDownload()
    fun cancelModelDownload()
    fun deleteModel()

    fun setAutoTranscribe(enabled: Boolean)
    fun shouldPromptAutoTranscribe(): Boolean
    fun markAutoTranscribePrompted()
    fun isAutoSuppressed(trackId: String): Boolean
    fun isRunning(trackId: String): Boolean
    fun loadCached(trackId: String): GeneratedTranscript?

    fun transcribeEpisode(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        manual: Boolean = true,
        resetExisting: Boolean = false,
        albumTitle: String = "",
        episodeTitle: String = "",
        albumIntro: String? = null,
        resolveAudioPath: suspend () -> String?,
    )

    fun cancel(trackId: String? = null, byUser: Boolean = true)
    fun pauseAutoIfRunning()
    fun deleteTranscript(trackId: String)
    fun clearAllTranscripts()
    fun cacheUsedBytes(): Long
    fun cacheCount(): Int

    fun refineEpisode(
        albumId: String,
        albumTitle: String,
        trackId: String,
        episodeTitle: String = "",
        albumIntro: String? = null,
        resetExisting: Boolean = true,
        skipIfActive: Boolean = false,
    )

    fun cancelRefine(trackId: String)
    fun dismissRefineNotice(trackId: String)

    fun entriesFor(albumId: String): List<GlossaryEntry>
    fun addTerms(albumId: String, albumTitle: String, rawInput: String): Int
    fun addAlias(albumId: String, albumTitle: String, wrongWord: String, correctTerm: String): Boolean
    fun updateEntry(
        albumId: String,
        albumTitle: String,
        term: String,
        strict: Boolean,
        pronoun: GlossaryPronoun,
        protagonist: Boolean = false,
        nicknames: List<String>? = null,
    )

    fun removeTerm(albumId: String, term: String)
    fun clearAlbumGlossary(albumId: String)

    fun startExtractGlossaryFromAlbum(
        albumId: String,
        albumTitle: String,
        albumIntro: String?,
        includeImages: Boolean = false,
        fetchRichIntro: suspend () -> String?,
    )

    fun dismissGlossaryExtractNotice(albumId: String)
    suspend fun shutdown()
}

internal object UnsupportedSharedSpeechGateway : SharedSpeechGateway {
    override val supported: Boolean = false
    override val modelState: StateFlow<ModelDownloadState> = MutableStateFlow(ModelDownloadState.NotInstalled)
    override val packSizeBytes: Long = 0L
    override val autoTranscribe: StateFlow<Boolean> = MutableStateFlow(false)
    override val states: StateFlow<Map<String, EpisodeTranscriptionState>> = MutableStateFlow(emptyMap())
    override val refiningStates: StateFlow<Map<String, TranscriptRefineState>> = MutableStateFlow(emptyMap())
    override val glossaryExtractStates: StateFlow<Map<String, GlossaryExtractState>> = MutableStateFlow(emptyMap())
    override val glossaries: StateFlow<Map<String, AlbumGlossary>> = MutableStateFlow(emptyMap())
    override fun exportGlossaries(): List<AlbumGlossary> = emptyList()
    override fun replaceGlossaries(glossaries: List<AlbumGlossary>) = Unit

    override fun isModelInstalled(): Boolean = false
    override fun startModelDownload() = Unit
    override fun cancelModelDownload() = Unit
    override fun deleteModel() = Unit
    override fun setAutoTranscribe(enabled: Boolean) = Unit
    override fun shouldPromptAutoTranscribe(): Boolean = false
    override fun markAutoTranscribePrompted() = Unit
    override fun isAutoSuppressed(trackId: String): Boolean = false
    override fun isRunning(trackId: String): Boolean = false
    override fun loadCached(trackId: String): GeneratedTranscript? = null
    override fun transcribeEpisode(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        manual: Boolean,
        resetExisting: Boolean,
        albumTitle: String,
        episodeTitle: String,
        albumIntro: String?,
        resolveAudioPath: suspend () -> String?,
    ) = Unit

    override fun cancel(trackId: String?, byUser: Boolean) = Unit
    override fun pauseAutoIfRunning() = Unit
    override fun deleteTranscript(trackId: String) = Unit
    override fun clearAllTranscripts() = Unit
    override fun cacheUsedBytes(): Long = 0L
    override fun cacheCount(): Int = 0
    override fun refineEpisode(
        albumId: String,
        albumTitle: String,
        trackId: String,
        episodeTitle: String,
        albumIntro: String?,
        resetExisting: Boolean,
        skipIfActive: Boolean,
    ) = Unit

    override fun cancelRefine(trackId: String) = Unit
    override fun dismissRefineNotice(trackId: String) = Unit
    override fun entriesFor(albumId: String): List<GlossaryEntry> = emptyList()
    override fun addTerms(albumId: String, albumTitle: String, rawInput: String): Int = 0
    override fun addAlias(albumId: String, albumTitle: String, wrongWord: String, correctTerm: String): Boolean = false
    override fun updateEntry(
        albumId: String,
        albumTitle: String,
        term: String,
        strict: Boolean,
        pronoun: GlossaryPronoun,
        protagonist: Boolean,
        nicknames: List<String>?,
    ) = Unit

    override fun removeTerm(albumId: String, term: String) = Unit
    override fun clearAlbumGlossary(albumId: String) = Unit
    override fun startExtractGlossaryFromAlbum(
        albumId: String,
        albumTitle: String,
        albumIntro: String?,
        includeImages: Boolean,
        fetchRichIntro: suspend () -> String?,
    ) = Unit

    override fun dismissGlossaryExtractNotice(albumId: String) = Unit
    override suspend fun shutdown() = Unit
}

expect fun createSharedSpeechGateway(
    directories: AppDirectories,
    kvFactory: KeyValueStoreFactory,
    scope: CoroutineScope,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedSpeechGateway
