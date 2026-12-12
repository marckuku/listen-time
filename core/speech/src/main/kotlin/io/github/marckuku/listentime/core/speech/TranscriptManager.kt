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

    private val transcriber = SherpaTranscriber()
    private val lock = Any()
    private var activeJob: Job? = null
    private var activeTrack: String? = null
    private var idleReleaseJob: Job? = null

    private val mutableStates = MutableStateFlow<Map<String, EpisodeTranscriptionState>>(emptyMap())
    val states: StateFlow<Map<String, EpisodeTranscriptionState>> = mutableStates.asStateFlow()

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
    fun transcribeFile(albumId: String, trackId: String, file: File, anchorPositionMs: Long) {
        startTranscription(albumId, trackId, anchorPositionMs) { AudioPcmDecoder.Input.LocalFile(file) }
    }

    fun transcribeDataSource(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        sourceFactory: () -> MediaDataSource,
    ) {
        startTranscription(albumId, trackId, anchorPositionMs) { AudioPcmDecoder.Input.DataSource(sourceFactory) }
    }

    fun reportAudioUnavailable(trackId: String) {
        setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.AudioUnavailable))
    }

    fun cancel(trackId: String? = null) {
        synchronized(lock) {
            if (trackId != null && activeTrack != trackId) return
            val cancelledTrack = activeTrack
            activeJob?.cancel()
            activeJob = null
            activeTrack = null
            if (cancelledTrack != null) {
                val saved = store.read(cancelledTrack)
                if (saved != null) {
                    setState(cancelledTrack, EpisodeTranscriptionState.Ready(saved))
                } else {
                    setState(cancelledTrack, EpisodeTranscriptionState.Idle)
                }
            }
            scheduleIdleReleaseLocked()
        }
    }

    fun deleteTranscript(trackId: String) {
        cancel(trackId)
        store.delete(trackId)
        setState(trackId, EpisodeTranscriptionState.Idle)
    }

    fun clearAllTranscripts() {
        cancel()
        store.clearAll()
        mutableStates.value = emptyMap()
    }

    fun deleteModel() {
        cancel()
        scope.launch {
            transcriber.release()
            models.deleteModel()
        }
    }

    private fun startTranscription(
        albumId: String,
        trackId: String,
        anchorPositionMs: Long,
        inputFactory: () -> AudioPcmDecoder.Input,
    ) {
        val paths = models.modelPaths()
        if (paths == null) {
            setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.ModelMissing))
            return
        }
        synchronized(lock) {
            idleReleaseJob?.cancel()
            idleReleaseJob = null
            val previousTrack = activeTrack
            activeJob?.cancel()
            if (previousTrack != null && previousTrack != trackId) {
                val prevSaved = store.read(previousTrack)
                setState(
                    previousTrack,
                    if (prevSaved != null) EpisodeTranscriptionState.Ready(prevSaved) else EpisodeTranscriptionState.Idle,
                )
            }
            activeTrack = trackId
            setState(trackId, EpisodeTranscriptionState.Running(emptyList(), 0f))
            activeJob = scope.launch(Dispatchers.Default) {
                var lastSavedCount = 0
                try {
                    val cues = transcriber.transcribe(
                        paths = paths,
                        input = inputFactory(),
                        anchorPositionMs = anchorPositionMs,
                        glossaryProvider = { glossaries.entriesFor(albumId) },
                        onProgress = { partialCues, fraction ->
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
                    setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.DecodeFailed))
                } catch (_: Throwable) {
                    setState(trackId, EpisodeTranscriptionState.Failed(TranscriptError.RecognitionFailed))
                } finally {
                    synchronized(lock) {
                        if (activeTrack == trackId) {
                            activeTrack = null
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
        private const val PartialSaveBatch = 10
        private const val IdleReleaseMs = 90_000L
    }
}
