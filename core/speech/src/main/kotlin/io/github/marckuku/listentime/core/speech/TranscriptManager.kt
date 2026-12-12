package io.github.marckuku.listentime.core.speech

import android.content.Context
import android.media.MediaDataSource
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class TranscriptError {
    ModelMissing,
    AudioUnavailable,
    DecodeFailed,
    RecognitionFailed,
}

sealed interface EpisodeTranscriptionState {
    data object Idle : EpisodeTranscriptionState
    data class Running(
        val cues: List<TranscriptCue>,
        val progress: Float,
    ) : EpisodeTranscriptionState
    data class Ready(val transcript: GeneratedTranscript) : EpisodeTranscriptionState
    data class Failed(val error: TranscriptError) : EpisodeTranscriptionState
}

/**
 * Coordinates on-device episode transcription, model lifecycle, cached transcripts and per-album glossaries.
 */
class TranscriptManager(
    context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    val models = SpeechModelManager(context, scope)
    val glossaries = AlbumGlossaryStore(context)
    val store = GeneratedTranscriptStore(context)

    private val preferences = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    private val mutableAutoTranscribe = MutableStateFlow(preferences.getBoolean(AutoTranscribeKey, true))
    /** Whether missing official transcripts should be transcribed automatically while in the foreground. */
    val autoTranscribe: StateFlow<Boolean> = mutableAutoTranscribe.asStateFlow()

    private val transcriber = SherpaTranscriber()
    private val lock = Any()
    private var activeJob: Job? = null
    private var activeTrack: String? = null
    private var activeAlbumId: String? = null
    private var activeIsManual: Boolean = false
    private var activeLatestCues: List<TranscriptCue> = emptyList()
    private var idleReleaseJob: Job? = null
    private val suppressedAutoTracks = HashSet<String>()
    private val failedAutoTracks = HashSet<String>()

    private val mutableStates = MutableStateFlow<Map<String, EpisodeTranscriptionState>>(emptyMap())
    val states: StateFlow<Map<String, EpisodeTranscriptionState>> = mutableStates.asStateFlow()

    fun setAutoTranscribe(enabled: Boolean) {
        if (mutableAutoTranscribe.value == enabled) return
        mutableAutoTranscribe.value = enabled
        preferences.edit().putBoolean(AutoTranscribeKey, enabled).apply()
        if (!enabled) pauseAutoIfRunning()
    }

    /** True when the user stopped, deleted, or failed an automatic run on [trackId] during this session. */
    fun isAutoSuppressed(trackId: String): Boolean = synchronized(lock) {
        trackId in suppressedAutoTracks || trackId in failedAutoTracks
    }

    /** True when [trackId] already has a complete generated transcript on disk or in memory. */
    fun hasCompletedTranscript(trackId: String): Boolean {
        val current = mutableStates.value[trackId]
        if (current is EpisodeTranscriptionState.Ready && current.transcript.complete) return true
        return store.read(trackId)?.complete == true
    }

    /** True when [trackId] is currently being transcribed. */
    fun isRunning(trackId: String): Boolean = synchronized(lock) { activeTrack == trackId }

    /** Loads any persisted transcript for [trackId] into [states] if not already running. */
    fun loadCached(trackId: String): GeneratedTranscript? {
        val current = mutableStates.value[trackId]
        if (current is EpisodeTranscriptionState.Ready) return current.transcript
        if (current is EpisodeTranscriptionState.Running) return null
        val saved = store.read(trackId) ?: return null
        setState(trackId, EpisodeTranscriptionState.Ready(saved))
        return saved
    }

    /**
     * Starts on-device transcription for [albumId]/[trackId] using either a local [File] or random-access [MediaDataSource].
     * Cancels any other running transcription so CPU and memory stay bounded on mobile devices.
     */
    fun transcribeFile(
        albumId: String,
        trackId: String,
        file: File,
        anchorPositionMs: Long,
        manual: Boolean = true,
    ) {
        startTranscription(albumId, trackId, anchorPositionMs, manual) { AudioPcmDecoder.Input.LocalFile(file) }
    }

    fun transcribeDataSource(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        manual: Boolean = true,
        sourceFactory: () -> MediaDataSource,
    ) {
        startTranscription(albumId, trackId, anchorPositionMs, manual) { AudioPcmDecoder.Input.DataSource(sourceFactory) }
    }

    fun reportAudioUnavailable(trackId: String) {
        setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.AudioUnavailable))
    }

    /**
     * Pauses any currently running automatic transcription (e.g. after leaving foreground/screen off) while leaving
     * user-initiated manual transcriptions untouched. Partial cues are preserved on disk for seamless resume.
     */
    fun pauseAutoIfRunning() {
        synchronized(lock) {
            if (activeTrack == null || activeIsManual) return
            cancelLocked(suppressForUser = false)
        }
    }

    fun cancel(trackId: String? = null, byUser: Boolean = true) {
        synchronized(lock) {
            if (trackId != null && activeTrack != trackId) return
            cancelLocked(suppressForUser = byUser)
        }
    }

    fun deleteTranscript(trackId: String) {
        synchronized(lock) {
            suppressedAutoTracks += trackId
            if (activeTrack == trackId) cancelLocked(suppressForUser = true)
        }
        store.delete(trackId)
        setState(trackId, EpisodeTranscriptionState.Idle)
    }

    fun clearAllTranscripts() {
        cancel(byUser = false)
        store.clearAll()
        mutableStates.value = emptyMap()
    }

    fun deleteModel() {
        cancel(byUser = false)
        scope.launch {
            transcriber.release()
            models.deleteModel()
        }
    }

    private fun cancelLocked(suppressForUser: Boolean) {
        val cancelledTrack = activeTrack ?: return
        val cancelledAlbum = activeAlbumId
        val partialCues = activeLatestCues
        activeJob?.cancel()
        activeJob = null
        activeTrack = null
        activeAlbumId = null
        activeIsManual = false
        activeLatestCues = emptyList()
        if (suppressForUser) suppressedAutoTracks += cancelledTrack
        val saved = if (partialCues.isNotEmpty() && cancelledAlbum != null) {
            GeneratedTranscript(
                trackId = cancelledTrack,
                albumId = cancelledAlbum,
                cues = partialCues,
                updatedAtMs = System.currentTimeMillis(),
                complete = false,
            ).also(store::save)
        } else {
            store.read(cancelledTrack)
        }
        if (saved != null) {
            setState(cancelledTrack, EpisodeTranscriptionState.Ready(saved))
        } else {
            setState(cancelledTrack, EpisodeTranscriptionState.Idle)
        }
        scheduleIdleReleaseLocked()
    }

    private fun startTranscription(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        manual: Boolean,
        inputFactory: () -> AudioPcmDecoder.Input,
    ) {
        val paths = models.modelPaths()
        if (paths == null) {
            if (manual) setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.ModelMissing))
            return
        }
        synchronized(lock) {
            if (manual) {
                suppressedAutoTracks -= trackId
                failedAutoTracks -= trackId
            } else {
                if (trackId in suppressedAutoTracks || trackId in failedAutoTracks) return
                if (activeTrack == trackId) return
                // Never interrupt a user-initiated manual transcription with an automatic one.
                if (activeTrack != null && activeIsManual) return
            }
            idleReleaseJob?.cancel()
            idleReleaseJob = null
            if (activeTrack != null && activeTrack != trackId) {
                cancelLocked(suppressForUser = false)
            } else {
                activeJob?.cancel()
            }
            val seedCues = store.read(trackId)?.takeIf { !it.complete }?.cues.orEmpty()
            activeTrack = trackId
            activeAlbumId = albumId
            activeIsManual = manual
            activeLatestCues = seedCues
            setState(trackId, EpisodeTranscriptionState.Running(seedCues, 0f))
            activeJob = scope.launch(Dispatchers.Default) {
                var lastSavedCount = 0
                try {
                    val cues = transcriber.transcribe(
                        paths = paths,
                        input = inputFactory(),
                        anchorPositionMs = anchorPositionMs,
                        glossaryProvider = { glossaries.entriesFor(albumId) },
                        onProgress = { partialCues, fraction ->
                            synchronized(lock) {
                                if (activeTrack == trackId) activeLatestCues = partialCues
                            }
                            setState(trackId, EpisodeTranscriptionState.Running(partialCues, fraction))
                            if (partialCues.size - lastSavedCount >= PartialSaveBatch) {
                                lastSavedCount = partialCues.size
                                store.save(
                                    GeneratedTranscript(
                                        trackId = trackId,
                                        albumId = albumId,
                                        cues = partialCues,
                                        updatedAtMs = System.currentTimeMillis(),
                                        complete = false,
                                    ),
                                )
                            }
                        },
                    )
                    val finished = GeneratedTranscript(
                        trackId = trackId,
                        albumId = albumId,
                        cues = cues,
                        updatedAtMs = System.currentTimeMillis(),
                        complete = true,
                    )
                    store.save(finished)
                    setState(trackId, EpisodeTranscriptionState.Ready(finished))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: IOException) {
                    if (!manual) synchronized(lock) { failedAutoTracks += trackId }
                    setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.DecodeFailed))
                } catch (_: Throwable) {
                    if (!manual) synchronized(lock) { failedAutoTracks += trackId }
                    setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.RecognitionFailed))
                } finally {
                    synchronized(lock) {
                        if (activeTrack == trackId) {
                            activeTrack = null
                            activeAlbumId = null
                            activeIsManual = false
                            activeLatestCues = emptyList()
                            activeJob = null
                            scheduleIdleReleaseLocked()
                        }
                    }
                }
            }
        }
    }

    private fun scheduleIdleReleaseLocked() {
        idleReleaseJob?.cancel()
        idleReleaseJob = scope.launch {
            delay(IdleReleaseMs)
            transcriber.release()
        }
    }

    private fun setState(trackId: String, state: EpisodeTranscriptionState) {
        synchronized(lock) {
            val next = mutableStates.value.toMutableMap()
            if (state is EpisodeTranscriptionState.Idle) next.remove(trackId) else next[trackId] = state
            mutableStates.value = next
        }
    }

    companion object {
        private const val PrefsName = "speech-settings"
        private const val AutoTranscribeKey = "auto_transcribe"
        private const val PartialSaveBatch = 10
        private const val IdleReleaseMs = 90_000L
    }
}
