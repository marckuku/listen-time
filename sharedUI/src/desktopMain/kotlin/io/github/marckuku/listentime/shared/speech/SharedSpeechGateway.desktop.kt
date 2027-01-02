package io.github.marckuku.listentime.shared.speech

import io.github.marckuku.listentime.core.ai.AiSettingsStore
import io.github.marckuku.listentime.core.ai.LlmClient
import io.github.marckuku.listentime.core.data.AppDirectories
import io.github.marckuku.listentime.core.data.KeyValueStoreFactory
import io.github.marckuku.listentime.core.speech.AlbumGlossary
import io.github.marckuku.listentime.core.speech.DesktopTranscriptManager
import io.github.marckuku.listentime.core.speech.EpisodeTranscriptionState
import io.github.marckuku.listentime.core.speech.GeneratedTranscript
import io.github.marckuku.listentime.core.speech.GlossaryEntry
import io.github.marckuku.listentime.core.speech.GlossaryExtractState
import io.github.marckuku.listentime.core.speech.GlossaryPronoun
import io.github.marckuku.listentime.core.speech.ModelDownloadState
import io.github.marckuku.listentime.core.speech.TranscriptRefineState
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

private class DesktopSharedSpeechGateway(
    private val manager: DesktopTranscriptManager,
) : SharedSpeechGateway {
    override val supported: Boolean get() = manager.models.isPlatformSupported
    override val modelState: StateFlow<ModelDownloadState> get() = manager.models.state
    override val packSizeBytes: Long get() = manager.models.packSizeBytes
    override val autoTranscribe: StateFlow<Boolean> get() = manager.autoTranscribe
    override val states: StateFlow<Map<String, EpisodeTranscriptionState>> get() = manager.states
    override val refiningStates: StateFlow<Map<String, TranscriptRefineState>> get() = manager.refiningStates
    override val glossaryExtractStates: StateFlow<Map<String, GlossaryExtractState>> get() = manager.glossaryExtractStates
    override val glossaries: StateFlow<Map<String, AlbumGlossary>> get() = manager.glossaries.glossaries
    override fun exportGlossaries(): List<AlbumGlossary> = manager.glossaries.allModified()
    override fun replaceGlossaries(glossaries: List<AlbumGlossary>) = manager.glossaries.replaceAll(glossaries)

    override fun isModelInstalled(): Boolean = manager.models.isInstalled()
    override fun startModelDownload() = manager.models.startDownload()
    override fun cancelModelDownload() = manager.models.cancelDownload()
    override fun deleteModel() = manager.deleteModel()

    override fun setAutoTranscribe(enabled: Boolean) = manager.setAutoTranscribe(enabled)
    override fun shouldPromptAutoTranscribe(): Boolean = manager.shouldPromptAutoTranscribe()
    override fun markAutoTranscribePrompted() = manager.markAutoTranscribePrompted()
    override fun isAutoSuppressed(trackId: String): Boolean = manager.isAutoSuppressed(trackId)
    override fun isRunning(trackId: String): Boolean = manager.isRunning(trackId)
    override fun loadCached(trackId: String): GeneratedTranscript? = manager.loadCached(trackId)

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
    ) {
        manager.transcribeEpisode(
            albumId = albumId,
            trackId = trackId,
            anchorPositionMs = anchorPositionMs,
            manual = manual,
            resetExisting = resetExisting,
            albumTitle = albumTitle,
            episodeTitle = episodeTitle,
            albumIntro = albumIntro,
            resolveLocalAudioFile = { resolveAudioPath()?.let(::File) },
        )
    }

    override fun cancel(trackId: String?, byUser: Boolean) = manager.cancel(trackId, byUser)
    override fun pauseAutoIfRunning() = manager.pauseAutoIfRunning()
    override fun deleteTranscript(trackId: String) = manager.deleteTranscript(trackId)
    override fun clearAllTranscripts() = manager.clearAllTranscripts()
    override fun cacheUsedBytes(): Long = manager.store.usedBytes()
    override fun cacheCount(): Int = manager.store.count()

    override fun refineEpisode(
        albumId: String,
        albumTitle: String,
        trackId: String,
        episodeTitle: String,
        albumIntro: String?,
        resetExisting: Boolean,
        skipIfActive: Boolean,
    ) = manager.refineEpisode(albumId, albumTitle, trackId, episodeTitle, albumIntro, resetExisting, skipIfActive)

    override fun cancelRefine(trackId: String) = manager.cancelRefine(trackId)
    override fun dismissRefineNotice(trackId: String) = manager.dismissRefineNotice(trackId)

    override fun entriesFor(albumId: String): List<GlossaryEntry> = manager.glossaries.entriesFor(albumId)
    override fun addTerms(albumId: String, albumTitle: String, rawInput: String): Int =
        manager.glossaries.addTerms(albumId, albumTitle, rawInput)

    override fun addAlias(albumId: String, albumTitle: String, wrongWord: String, correctTerm: String): Boolean =
        manager.glossaries.addAlias(albumId, albumTitle, wrongWord, correctTerm)

    override fun updateEntry(
        albumId: String,
        albumTitle: String,
        term: String,
        strict: Boolean,
        pronoun: GlossaryPronoun,
        protagonist: Boolean,
        nicknames: List<String>?,
    ) = manager.glossaries.updateEntry(albumId, albumTitle, term, strict, pronoun, protagonist, nicknames)

    override fun removeTerm(albumId: String, term: String) = manager.glossaries.removeTerm(albumId, term)
    override fun clearAlbumGlossary(albumId: String) = manager.glossaries.clearAlbum(albumId)

    override fun startExtractGlossaryFromAlbum(
        albumId: String,
        albumTitle: String,
        albumIntro: String?,
        includeImages: Boolean,
        fetchRichIntro: suspend () -> String?,
    ) = manager.startExtractGlossaryFromAlbum(albumId, albumTitle, albumIntro, includeImages, fetchRichIntro)

    override fun dismissGlossaryExtractNotice(albumId: String) = manager.dismissGlossaryExtractNotice(albumId)
    override suspend fun shutdown() = manager.shutdown()
}

actual fun createSharedSpeechGateway(
    directories: AppDirectories,
    kvFactory: KeyValueStoreFactory,
    scope: CoroutineScope,
    aiSettings: AiSettingsStore,
    aiClient: LlmClient,
): SharedSpeechGateway = DesktopSharedSpeechGateway(
    DesktopTranscriptManager(
        directories = directories,
        prefs = kvFactory.open("speech-prefs"),
        scope = scope,
        aiSettings = aiSettings,
        aiClient = aiClient,
    ),
)
